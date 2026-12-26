package com.example.ironvault.chaos.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.ironvault.chaos.api.ChaosScenario;
import com.example.ironvault.chaos.domain.model.FaultAction;
import com.example.ironvault.chaos.domain.model.FaultParameters;
import com.example.ironvault.chaos.domain.model.FaultType;
import com.example.ironvault.chaos.domain.model.RecoveryExpectation;
import com.example.ironvault.chaos.domain.model.ScenarioReport;
import com.example.ironvault.chaos.domain.model.ScenarioStatus;
import com.example.ironvault.chaos.domain.port.ClusterState;
import java.time.Duration;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ChaosMonkeyTest {

  @Test
  void shouldInjectHealAndValidateScenario() {
    InMemoryClusterSimulator simulator =
        new InMemoryClusterSimulator(Set.of("node-a", "node-b", "node-c"));
    InMemoryMetricsReporter metricsReporter = new InMemoryMetricsReporter();
    ChaosMonkey chaosMonkey =
        new ChaosMonkey(
            new SimulatorBackedFaultInjector(simulator, new java.util.Random(7L)),
            simulator,
            new BasicRecoveryValidator(),
            metricsReporter);

    ChaosScenario scenario =
        new ChaosScenario(
            "scenario-1",
            java.util.List.of(
                new FaultAction(
                    "drop",
                    FaultType.PACKET_DROP,
                    Set.of("node-a", "node-b"),
                    Duration.ZERO,
                    Duration.ofMillis(50),
                    FaultParameters.builder().packetDropProbability(0.45).build()),
                new FaultAction(
                    "delay",
                    FaultType.MESSAGE_DELAY,
                    Set.of("node-c"),
                    Duration.ofMillis(10),
                    Duration.ofMillis(40),
                    FaultParameters.builder().messageDelay(Duration.ofMillis(25)).build())),
            RecoveryExpectation.defaults());

    ScenarioReport report = chaosMonkey.start(scenario).join();

    assertThat(report.status()).isEqualTo(ScenarioStatus.COMPLETED);
    assertThat(report.recoveryReport().successful()).isTrue();
    assertThat(simulator.snapshot().packetDropProbabilityByNode()).isEmpty();
    assertThat(simulator.snapshot().messageDelayByNode()).isEmpty();
    assertThat(metricsReporter.snapshot().faultsInjected()).isEqualTo(2L);
    assertThat(metricsReporter.snapshot().faultsHealed()).isGreaterThanOrEqualTo(2L);
    chaosMonkey.close();
  }

  @Test
  void shouldCancelAndHealRunningScenario() throws Exception {
    InMemoryClusterSimulator simulator =
        new InMemoryClusterSimulator(Set.of("node-a", "node-b", "node-c"));
    ChaosMonkey chaosMonkey =
        new ChaosMonkey(
            new SimulatorBackedFaultInjector(simulator, new java.util.Random(9L)),
            simulator,
            new BasicRecoveryValidator(),
            new InMemoryMetricsReporter());

    ChaosScenario scenario =
        new ChaosScenario(
            "scenario-2",
            java.util.List.of(
                new FaultAction(
                    "stall",
                    FaultType.DISK_STALL,
                    Set.of("node-a"),
                    Duration.ZERO,
                    Duration.ofSeconds(5),
                    FaultParameters.builder().diskStallDuration(Duration.ofMillis(100)).build())),
            RecoveryExpectation.defaults());

    Thread thread = Thread.ofVirtual().start(() -> chaosMonkey.start(scenario).join());
    Thread.sleep(100L);
    chaosMonkey.stop("scenario-2").join();
    thread.join();

    assertThat(chaosMonkey.latestReport("scenario-2").status()).isEqualTo(ScenarioStatus.CANCELLED);
    assertThat(simulator.snapshot().diskStallByNode()).isEmpty();
    chaosMonkey.close();
  }

  @Test
  void shouldRestartOnlyNodesTerminatedByRandomSelection() {
    InMemoryClusterSimulator simulator =
        new InMemoryClusterSimulator(Set.of("node-a", "node-b", "node-c", "node-d"));
    SimulatorBackedFaultInjector injector =
        new SimulatorBackedFaultInjector(simulator, new java.util.Random(11L));
    FaultAction action =
        new FaultAction(
            "terminate-one",
            FaultType.RANDOM_NODE_TERMINATION,
            Set.of("node-a", "node-b", "node-c"),
            Duration.ZERO,
            Duration.ofMillis(10),
            FaultParameters.builder().terminationCount(1).autoRestart(true).build());

    injector.inject(action);
    assertThat(simulator.snapshot().runningNodes()).hasSize(3);

    injector.heal(action);

    assertThat(simulator.snapshot().runningNodes()).containsExactlyInAnyOrderElementsOf(simulator.nodeIds());
  }

  @Test
  void shouldDerivePartitionPeersFromSimulatorWhenNotConfigured() {
    InMemoryClusterSimulator simulator =
        new InMemoryClusterSimulator(Set.of("node-a", "node-b", "node-c"));
    SimulatorBackedFaultInjector injector =
        new SimulatorBackedFaultInjector(simulator, new java.util.Random(1L));
    FaultAction action =
        new FaultAction(
            "partition",
            FaultType.NETWORK_PARTITION,
            Set.of("node-a"),
            Duration.ZERO,
            Duration.ofMillis(10),
            FaultParameters.defaults());

    injector.inject(action);

    assertThat(simulator.snapshot().partitionGroups())
        .containsExactly(
            new ClusterState.PartitionGroup(Set.of("node-a"), Set.of("node-b", "node-c")));

    injector.heal(action);
    assertThat(simulator.snapshot().partitionGroups()).isEmpty();
  }

  @Test
  void shouldReportRecoveryFailureWhenQuorumIsUnavailable() {
    InMemoryClusterSimulator simulator =
        new InMemoryClusterSimulator(Set.of("node-a", "node-b", "node-c"));
    ChaosMonkey chaosMonkey =
        new ChaosMonkey(
            new SimulatorBackedFaultInjector(simulator, new java.util.Random(5L)),
            simulator,
            new BasicRecoveryValidator(),
            new InMemoryMetricsReporter(),
            new ChaosMonkeyConfiguration(1, Duration.ZERO, Duration.ofSeconds(1)));

    ChaosScenario scenario =
        new ChaosScenario(
            "no-quorum",
            java.util.List.of(
                new FaultAction(
                    "terminate-two",
                    FaultType.RANDOM_NODE_TERMINATION,
                    Set.of("node-a", "node-b", "node-c"),
                    Duration.ZERO,
                    Duration.ofMillis(10),
                    FaultParameters.builder().terminationCount(2).autoRestart(false).build())),
            new RecoveryExpectation(true, false, 1, Duration.ofSeconds(1)));

    ScenarioReport report = chaosMonkey.start(scenario).join();

    assertThat(report.status()).isEqualTo(ScenarioStatus.FAILED);
    assertThat(report.recoveryReport().messages()).contains("Quorum is not available after recovery");
    chaosMonkey.close();
  }

  @Test
  void shouldRejectAmbiguousScenarioConfiguration() {
    FaultAction action =
        new FaultAction(
            "drop",
            FaultType.PACKET_DROP,
            Set.of("node-a"),
            Duration.ZERO,
            Duration.ofMillis(1),
            FaultParameters.builder().packetDropProbability(0.1).build());

    assertThatThrownBy(
            () ->
                new ChaosScenario(
                    "duplicate-actions",
                    java.util.List.of(action, action),
                    RecoveryExpectation.defaults()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("actionId must be unique");

    assertThatThrownBy(
            () ->
                new FaultAction(
                    "bad-delay",
                    FaultType.MESSAGE_DELAY,
                    Set.of("node-a"),
                    Duration.ZERO,
                    Duration.ofMillis(1),
                    FaultParameters.defaults()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("messageDelay must be positive");
  }
}
