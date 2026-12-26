package com.example.ironvault.chaos.domain.port;

import java.time.Duration;
import java.util.Map;
import java.util.Set;

/**
 * Immutable simulator state snapshot used by metrics and recovery validation.
 *
 * @param allNodes all nodes known to the simulator
 * @param runningNodes currently running nodes
 * @param partitionGroups active partition pairs
 * @param packetDropProbabilityByNode packet-drop settings
 * @param messageDelayByNode delay settings
 * @param diskStallByNode disk-stall settings
 */
public record ClusterState(
    Set<String> allNodes,
    Set<String> runningNodes,
    Set<PartitionGroup> partitionGroups,
    Map<String, Double> packetDropProbabilityByNode,
    Map<String, Duration> messageDelayByNode,
    Map<String, Duration> diskStallByNode) {

  public ClusterState {
    allNodes = Set.copyOf(allNodes);
    runningNodes = Set.copyOf(runningNodes);
    partitionGroups = Set.copyOf(partitionGroups);
    packetDropProbabilityByNode = Map.copyOf(packetDropProbabilityByNode);
    messageDelayByNode = Map.copyOf(messageDelayByNode);
    diskStallByNode = Map.copyOf(diskStallByNode);
  }

  /**
   * Immutable partition group.
   *
   * @param left left side
   * @param right right side
   */
  public record PartitionGroup(Set<String> left, Set<String> right) {

    public PartitionGroup {
      left = Set.copyOf(left);
      right = Set.copyOf(right);
    }
  }
}
