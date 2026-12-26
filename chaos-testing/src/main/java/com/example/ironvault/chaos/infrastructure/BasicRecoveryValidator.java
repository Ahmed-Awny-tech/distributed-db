package com.example.ironvault.chaos.infrastructure;

import com.example.ironvault.chaos.api.ChaosScenario;
import com.example.ironvault.chaos.domain.model.RecoveryExpectation;
import com.example.ironvault.chaos.domain.model.RecoveryReport;
import com.example.ironvault.chaos.domain.port.ClusterState;
import com.example.ironvault.chaos.domain.port.RecoveryValidator;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Baseline recovery validator based on simulator state only.
 */
public final class BasicRecoveryValidator implements RecoveryValidator {

  @Override
  public RecoveryReport validate(ChaosScenario scenario, ClusterState clusterState) {
    Objects.requireNonNull(scenario, "scenario");
    Objects.requireNonNull(clusterState, "clusterState");
    Instant started = Instant.now();
    List<String> messages = new ArrayList<>();
    boolean successful = true;
    RecoveryExpectation expectation = scenario.recoveryExpectation();

    if (expectation.requireQuorumAvailable()) {
      int quorum = (clusterState.allNodes().size() / 2) + 1;
      if (clusterState.runningNodes().size() < quorum) {
        successful = false;
        messages.add("Quorum is not available after recovery");
      }
    }
    if (expectation.requireAllNodesRunning()
        && clusterState.runningNodes().size() < clusterState.allNodes().size()) {
      successful = false;
      messages.add("Not all targeted nodes are running after recovery");
    }
    if (clusterState.runningNodes().size() < expectation.minimumHealthyNodes()) {
      successful = false;
      messages.add("Healthy-node count is below the minimum expectation");
    }
    if (!clusterState.partitionGroups().isEmpty()) {
      successful = false;
      messages.add("Network partitions remain active after healing");
    }
    if (!clusterState.packetDropProbabilityByNode().isEmpty()) {
      successful = false;
      messages.add("Packet-drop settings remain active after healing");
    }
    if (!clusterState.messageDelayByNode().isEmpty()) {
      successful = false;
      messages.add("Message-delay settings remain active after healing");
    }
    if (!clusterState.diskStallByNode().isEmpty()) {
      successful = false;
      messages.add("Disk-stall settings remain active after healing");
    }

    Duration duration = Duration.between(started, Instant.now());
    return successful
        ? RecoveryReport.success(duration, messages.isEmpty() ? List.of("Recovery validated") : messages)
        : RecoveryReport.failure(duration, messages);
  }
}
