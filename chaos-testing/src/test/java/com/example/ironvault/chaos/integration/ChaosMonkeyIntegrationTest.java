package com.example.ironvault.chaos.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.ironvault.chaos.api.ChaosScenario;
import com.example.ironvault.chaos.domain.model.FaultAction;
import com.example.ironvault.chaos.domain.model.FaultParameters;
import com.example.ironvault.chaos.domain.model.FaultType;
import com.example.ironvault.chaos.domain.model.RecoveryExpectation;
import com.example.ironvault.chaos.infrastructure.BasicRecoveryValidator;
import com.example.ironvault.chaos.infrastructure.ChaosMonkey;
import com.example.ironvault.chaos.infrastructure.InMemoryClusterSimulator;
import com.example.ironvault.chaos.infrastructure.InMemoryMetricsReporter;
import com.example.ironvault.chaos.infrastructure.SimulatorBackedFaultInjector;
import java.time.Duration;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ChaosMonkeyIntegrationTest {

  @Test
  void shouldHandleMixedFaultScenarioAndValidateRecovery() {
    InMemoryClusterSimulator simulator =
        new InMemoryClusterSimulator(Set.of("node-a", "node-b", "node-c", "node-d"));
    InMemoryMetricsReporter metricsReporter = new InMemoryMetricsReporter();
    ChaosMonkey chaosMonkey =
        new ChaosMonkey(
            new SimulatorBackedFaultInjector(simulator, new java.util.Random(3L)),
            simulator,
            new BasicRecoveryValidator(),
            metricsReporter);

    ChaosScenario scenario =
        new ChaosScenario(
            "mixed-faults",
            java.util.List.of(
                new FaultAction(
                    "terminate",
                    FaultType.RANDOM_NODE_TERMINATION,
                    Set.of("node-a", "node-b", "node-c"),
                    Duration.ZERO,
                    Duration.ofMillis(30),
                    FaultParameters.builder().terminationCount(1).autoRestart(true).build()),
                new FaultAction(
                    "partition",
                    FaultType.NETWORK_PARTITION,
                    Set.of("node-a", "node-b"),
                    Duration.ofMillis(5),
                    Duration.ofMillis(35),
                    FaultParameters.builder().partitionPeerNodes(Set.of("node-c", "node-d")).build()),
                new FaultAction(
                    "drop",
                    FaultType.PACKET_DROP,
                    Set.of("node-c"),
                    Duration.ofMillis(10),
                    Duration.ofMillis(20),
                    FaultParameters.builder().packetDropProbability(0.8).build()),
                new FaultAction(
                    "delay",
                    FaultType.MESSAGE_DELAY,
                    Set.of("node-d"),
                    Duration.ofMillis(15),
                    Duration.ofMillis(25),
                    FaultParameters.builder().messageDelay(Duration.ofMillis(40)).build()),
                new FaultAction(
                    "disk-stall",
                    FaultType.DISK_STALL,
                    Set.of("node-b"),
                    Duration.ofMillis(20),
                    Duration.ofMillis(25),
                    FaultParameters.builder().diskStallDuration(Duration.ofMillis(35)).build())),
            new RecoveryExpectation(true, true, 4, Duration.ofSeconds(5)));

    var report = chaosMonkey.start(scenario).join();

    assertThat(report.recoveryReport().successful()).isTrue();
    assertThat(report.injectedActions())
        .containsExactlyInAnyOrder("terminate", "partition", "drop", "delay", "disk-stall");
    assertThat(metricsReporter.snapshot().faultsInjected()).isEqualTo(5L);
    assertThat(metricsReporter.snapshot().faultsHealed()).isEqualTo(5L);
    assertThat(metricsReporter.snapshot().successfulRecoveries()).isEqualTo(1L);
    assertThat(simulator.snapshot().runningNodes()).hasSize(4);
    chaosMonkey.close();
  }
}
