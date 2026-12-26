package com.example.ironvault.chaos.infrastructure;

import com.example.ironvault.chaos.domain.model.FaultAction;
import com.example.ironvault.chaos.domain.model.RecoveryReport;
import com.example.ironvault.chaos.domain.model.ScenarioStatus;
import com.example.ironvault.chaos.domain.port.MetricsReporter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Thread-safe in-memory metrics reporter suitable for tests and lightweight local runs.
 */
public final class InMemoryMetricsReporter implements MetricsReporter {

  private final AtomicLong scenariosStarted = new AtomicLong();
  private final AtomicLong scenariosCompleted = new AtomicLong();
  private final AtomicLong scenariosFailed = new AtomicLong();
  private final AtomicLong faultsInjected = new AtomicLong();
  private final AtomicLong faultsHealed = new AtomicLong();
  private final AtomicLong successfulRecoveries = new AtomicLong();
  private final AtomicLong failedRecoveries = new AtomicLong();
  private final Map<String, ScenarioStatus> latestStatusByScenario = new ConcurrentHashMap<>();

  @Override
  public void recordScenarioStatus(String scenarioId, ScenarioStatus status) {
    latestStatusByScenario.put(scenarioId, status);
    if (status == ScenarioStatus.RUNNING) {
      scenariosStarted.incrementAndGet();
    } else if (status == ScenarioStatus.COMPLETED) {
      scenariosCompleted.incrementAndGet();
    } else if (status == ScenarioStatus.FAILED) {
      scenariosFailed.incrementAndGet();
    }
  }

  @Override
  public void recordFaultInjected(String scenarioId, FaultAction action) {
    faultsInjected.incrementAndGet();
  }

  @Override
  public void recordFaultHealed(String scenarioId, FaultAction action) {
    faultsHealed.incrementAndGet();
  }

  @Override
  public void recordRecoveryValidation(String scenarioId, RecoveryReport report) {
    if (report.successful()) {
      successfulRecoveries.incrementAndGet();
    } else {
      failedRecoveries.incrementAndGet();
    }
  }

  /**
   * Returns the current metrics snapshot.
   *
   * @return immutable metrics
   */
  public MetricsSnapshot snapshot() {
    return new MetricsSnapshot(
        scenariosStarted.get(),
        scenariosCompleted.get(),
        scenariosFailed.get(),
        faultsInjected.get(),
        faultsHealed.get(),
        successfulRecoveries.get(),
        failedRecoveries.get(),
        Map.copyOf(latestStatusByScenario));
  }

  /**
   * Immutable metrics snapshot.
   *
   * @param scenariosStarted total started scenarios
   * @param scenariosCompleted total completed scenarios
   * @param scenariosFailed total failed scenarios
   * @param faultsInjected total injected faults
   * @param faultsHealed total healed faults
   * @param successfulRecoveries total successful recoveries
   * @param failedRecoveries total failed recoveries
   * @param latestStatusByScenario latest scenario status
   */
  public record MetricsSnapshot(
      long scenariosStarted,
      long scenariosCompleted,
      long scenariosFailed,
      long faultsInjected,
      long faultsHealed,
      long successfulRecoveries,
      long failedRecoveries,
      Map<String, ScenarioStatus> latestStatusByScenario) {}
}

