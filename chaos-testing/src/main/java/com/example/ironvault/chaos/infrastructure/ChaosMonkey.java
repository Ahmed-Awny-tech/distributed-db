package com.example.ironvault.chaos.infrastructure;

import com.example.ironvault.chaos.api.ChaosScenario;
import com.example.ironvault.chaos.application.ChaosOrchestrator;
import com.example.ironvault.chaos.domain.model.FaultAction;
import com.example.ironvault.chaos.domain.model.RecoveryReport;
import com.example.ironvault.chaos.domain.model.ScenarioReport;
import com.example.ironvault.chaos.domain.model.ScenarioStatus;
import com.example.ironvault.chaos.domain.port.ClusterSimulator;
import com.example.ironvault.chaos.domain.port.FaultInjector;
import com.example.ironvault.chaos.domain.port.MetricsReporter;
import com.example.ironvault.chaos.domain.port.RecoveryValidator;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;

/**
 * Production-oriented chaos orchestrator that schedules faults, heals them, and validates
 * recovery using a cluster simulator.
 */
public final class ChaosMonkey implements ChaosOrchestrator {

  private final FaultInjector faultInjector;
  private final ClusterSimulator clusterSimulator;
  private final RecoveryValidator recoveryValidator;
  private final MetricsReporter metricsReporter;
  private final ScheduledExecutorService scheduler;
  private final ExecutorService executor;
  private final ChaosMonkeyConfiguration configuration;
  private final Clock clock;
  private final Map<String, RunningScenario> runningScenarios = new ConcurrentHashMap<>();
  private final Map<String, ScenarioReport> reports = new ConcurrentHashMap<>();

  /**
   * Creates a chaos monkey runtime.
   *
   * @param faultInjector fault injector
   * @param clusterSimulator cluster simulator
   * @param recoveryValidator recovery validator
   * @param metricsReporter metrics reporter
   */
  public ChaosMonkey(
      FaultInjector faultInjector,
      ClusterSimulator clusterSimulator,
      RecoveryValidator recoveryValidator,
      MetricsReporter metricsReporter) {
    this(faultInjector, clusterSimulator, recoveryValidator, metricsReporter, Clock.systemUTC());
  }

  /**
   * Creates a chaos monkey runtime.
   *
   * @param faultInjector fault injector
   * @param clusterSimulator cluster simulator
   * @param recoveryValidator recovery validator
   * @param metricsReporter metrics reporter
   * @param configuration runtime configuration
   */
  public ChaosMonkey(
      FaultInjector faultInjector,
      ClusterSimulator clusterSimulator,
      RecoveryValidator recoveryValidator,
      MetricsReporter metricsReporter,
      ChaosMonkeyConfiguration configuration) {
    this(
        faultInjector,
        clusterSimulator,
        recoveryValidator,
        metricsReporter,
        Clock.systemUTC(),
        configuration);
  }

  ChaosMonkey(
      FaultInjector faultInjector,
      ClusterSimulator clusterSimulator,
      RecoveryValidator recoveryValidator,
      MetricsReporter metricsReporter,
      Clock clock) {
    this(
        faultInjector,
        clusterSimulator,
        recoveryValidator,
        metricsReporter,
        clock,
        ChaosMonkeyConfiguration.defaults());
  }

  ChaosMonkey(
      FaultInjector faultInjector,
      ClusterSimulator clusterSimulator,
      RecoveryValidator recoveryValidator,
      MetricsReporter metricsReporter,
      Clock clock,
      ChaosMonkeyConfiguration configuration) {
    this.faultInjector = Objects.requireNonNull(faultInjector, "faultInjector");
    this.clusterSimulator = Objects.requireNonNull(clusterSimulator, "clusterSimulator");
    this.recoveryValidator = Objects.requireNonNull(recoveryValidator, "recoveryValidator");
    this.metricsReporter = Objects.requireNonNull(metricsReporter, "metricsReporter");
    this.clock = Objects.requireNonNull(clock, "clock");
    this.configuration = Objects.requireNonNull(configuration, "configuration");
    this.scheduler =
        Executors.newScheduledThreadPool(configuration.schedulerThreads(), namedThreadFactory());
    this.executor = Executors.newVirtualThreadPerTaskExecutor();
  }

  @Override
  public CompletableFuture<ScenarioReport> start(ChaosScenario scenario) {
    return CompletableFuture.supplyAsync(() -> startScenario(scenario), executor)
        .thenCompose(reportFuture -> reportFuture);
  }

  @Override
  public CompletableFuture<Void> stop(String scenarioId) {
    return CompletableFuture.runAsync(
        () -> stopScenario(scenarioId, ScenarioStatus.CANCELLED),
        executor);
  }

  @Override
  public ScenarioReport latestReport(String scenarioId) {
    return reports.get(scenarioId);
  }

  @Override
  public void close() {
    runningScenarios.keySet().forEach(id -> stopScenario(id, ScenarioStatus.CANCELLED));
    scheduler.shutdownNow();
    executor.shutdown();
    try {
      if (!executor.awaitTermination(
          configuration.shutdownTimeout().toMillis(), TimeUnit.MILLISECONDS)) {
        executor.shutdownNow();
      }
      scheduler.awaitTermination(configuration.shutdownTimeout().toMillis(), TimeUnit.MILLISECONDS);
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      executor.shutdownNow();
    }
  }

  private CompletableFuture<ScenarioReport> startScenario(ChaosScenario scenario) {
    Objects.requireNonNull(scenario, "scenario");
    Instant startedAt = clock.instant();
    RunningScenario runningScenario = new RunningScenario(scenario, startedAt);
    if (runningScenarios.putIfAbsent(scenario.scenarioId(), runningScenario) != null) {
      throw new IllegalStateException("Scenario is already running: " + scenario.scenarioId());
    }
    metricsReporter.recordScenarioStatus(scenario.scenarioId(), ScenarioStatus.RUNNING);

    CompletableFuture<ScenarioReport> completion = new CompletableFuture<>();
    runningScenario.completion = completion;
    for (FaultAction action : scenario.actions()) {
      ScheduledFuture<?> injectFuture =
          scheduler.schedule(
              () -> safeRun(runningScenario, () -> injectAction(runningScenario, action)),
              action.startAfter().toMillis(),
              TimeUnit.MILLISECONDS);
      ScheduledFuture<?> healFuture =
          scheduler.schedule(
              () -> safeRun(runningScenario, () -> healAction(runningScenario, action)),
              action.startAfter().plus(action.duration()).toMillis(),
              TimeUnit.MILLISECONDS);
      runningScenario.scheduledTasks.add(injectFuture);
      runningScenario.scheduledTasks.add(healFuture);
    }

    long finalDelayMillis =
        scenario.actions().stream()
            .mapToLong(
                action -> action.startAfter().plus(action.duration()).toMillis())
            .max()
            .orElse(0L);
    ScheduledFuture<?> validationFuture =
        scheduler.schedule(
            () ->
                safeRun(
                    runningScenario,
                    () -> validateAndComplete(runningScenario, ScenarioStatus.COMPLETED)),
            finalDelayMillis + configuration.validationGracePeriod().toMillis(),
            TimeUnit.MILLISECONDS);
    runningScenario.scheduledTasks.add(validationFuture);

    return completion;
  }

  private void safeRun(RunningScenario runningScenario, Runnable operation) {
    try {
      operation.run();
    } catch (RuntimeException exception) {
      failScenario(runningScenario, exception);
    }
  }

  private void injectAction(RunningScenario runningScenario, FaultAction action) {
    synchronized (runningScenario) {
      if (runningScenario.terminal) {
        return;
      }
      faultInjector.inject(action);
      runningScenario.activeActions.add(action);
      runningScenario.injectedActions.add(action.actionId());
      metricsReporter.recordFaultInjected(runningScenario.scenario.scenarioId(), action);
    }
  }

  private void healAction(RunningScenario runningScenario, FaultAction action) {
    synchronized (runningScenario) {
      if (runningScenario.terminal) {
        return;
      }
      if (!runningScenario.activeActions.contains(action)) {
        return;
      }
      faultInjector.heal(action);
      runningScenario.activeActions.remove(action);
      metricsReporter.recordFaultHealed(runningScenario.scenario.scenarioId(), action);
    }
  }

  private void validateAndComplete(RunningScenario runningScenario, ScenarioStatus terminalStatus) {
    synchronized (runningScenario) {
      if (runningScenario.terminal) {
        return;
      }
      runningScenario.terminal = true;
    }
    metricsReporter.recordScenarioStatus(runningScenario.scenario.scenarioId(), ScenarioStatus.VALIDATING);
    RecoveryReport recoveryReport =
        recoveryValidator.validate(runningScenario.scenario, clusterSimulator.snapshot());
    metricsReporter.recordRecoveryValidation(runningScenario.scenario.scenarioId(), recoveryReport);
    ScenarioStatus finalStatus = recoveryReport.successful() ? terminalStatus : ScenarioStatus.FAILED;
    metricsReporter.recordScenarioStatus(runningScenario.scenario.scenarioId(), finalStatus);
    ScenarioReport report =
        new ScenarioReport(
            runningScenario.scenario.scenarioId(),
            finalStatus,
            runningScenario.startedAt,
            clock.instant(),
            List.copyOf(runningScenario.injectedActions),
            recoveryReport);
    reports.put(runningScenario.scenario.scenarioId(), report);
    runningScenarios.remove(runningScenario.scenario.scenarioId());
    runningScenario.completion.complete(report);
  }

  private void failScenario(RunningScenario runningScenario, RuntimeException cause) {
    synchronized (runningScenario) {
      if (runningScenario.terminal) {
        return;
      }
      runningScenario.terminal = true;
      runningScenario.scheduledTasks.forEach(task -> task.cancel(false));
      for (FaultAction action : new HashSet<>(runningScenario.activeActions)) {
        try {
          faultInjector.heal(action);
          metricsReporter.recordFaultHealed(runningScenario.scenario.scenarioId(), action);
        } catch (RuntimeException ignored) {
          // Best-effort healing after injection failure.
        }
      }
      runningScenario.activeActions.clear();
    }
    String scenarioId = runningScenario.scenario.scenarioId();
    metricsReporter.recordScenarioStatus(scenarioId, ScenarioStatus.FAILED);
    RecoveryReport recoveryReport =
        RecoveryReport.failure(
            Duration.ZERO, List.of("Scenario failed: " + cause.getMessage()));
    ScenarioReport report =
        new ScenarioReport(
            scenarioId,
            ScenarioStatus.FAILED,
            runningScenario.startedAt,
            clock.instant(),
            List.copyOf(runningScenario.injectedActions),
            recoveryReport);
    metricsReporter.recordRecoveryValidation(scenarioId, recoveryReport);
    reports.put(scenarioId, report);
    runningScenarios.remove(scenarioId);
    runningScenario.completion.complete(report);
  }

  private void stopScenario(String scenarioId, ScenarioStatus terminalStatus) {
    RunningScenario runningScenario = runningScenarios.get(scenarioId);
    if (runningScenario == null) {
      return;
    }
    synchronized (runningScenario) {
      if (runningScenario.terminal) {
        return;
      }
      runningScenario.terminal = true;
      runningScenario.scheduledTasks.forEach(task -> task.cancel(false));
      for (FaultAction action : new HashSet<>(runningScenario.activeActions)) {
        try {
          faultInjector.heal(action);
          metricsReporter.recordFaultHealed(scenarioId, action);
        } catch (RuntimeException ignored) {
          // Best-effort healing on stop.
        }
      }
      runningScenario.activeActions.clear();
    }
    metricsReporter.recordScenarioStatus(scenarioId, ScenarioStatus.HEALING);
    RecoveryReport recoveryReport =
        recoveryValidator.validate(runningScenario.scenario, clusterSimulator.snapshot());
    metricsReporter.recordRecoveryValidation(scenarioId, recoveryReport);
    ScenarioStatus finalStatus = recoveryReport.successful() ? terminalStatus : ScenarioStatus.FAILED;
    metricsReporter.recordScenarioStatus(scenarioId, finalStatus);
    ScenarioReport report =
        new ScenarioReport(
            scenarioId,
            finalStatus,
            runningScenario.startedAt,
            clock.instant(),
            List.copyOf(runningScenario.injectedActions),
            recoveryReport);
    reports.put(scenarioId, report);
    runningScenarios.remove(scenarioId);
    runningScenario.completion.complete(report);
  }

  private static final class RunningScenario {

    private final ChaosScenario scenario;
    private final Instant startedAt;
    private final List<ScheduledFuture<?>> scheduledTasks = new ArrayList<>();
    private final List<String> injectedActions = new ArrayList<>();
    private final Set<FaultAction> activeActions = new HashSet<>();
    private CompletableFuture<ScenarioReport> completion;
    private boolean terminal;

    private RunningScenario(ChaosScenario scenario, Instant startedAt) {
      this.scenario = scenario;
      this.startedAt = startedAt;
    }
  }

  private static ThreadFactory namedThreadFactory() {
    return Thread.ofPlatform().name("ironvault-chaos-scheduler-", 0).factory();
  }
}
