package com.example.ironvault.chaos.domain.port;

import java.time.Duration;
import java.util.Set;

/**
 * Cluster simulator port driven by the chaos layer.
 */
public interface ClusterSimulator {

  /**
   * Returns all known node ids.
   *
   * @return known node ids
   */
  Set<String> nodeIds();

  /**
   * Terminates a node.
   *
   * @param nodeId node id
   */
  void terminateNode(String nodeId);

  /**
   * Restarts a node.
   *
   * @param nodeId node id
   */
  void restartNode(String nodeId);

  /**
   * Creates a network partition between two node sets.
   *
   * @param left left side
   * @param right right side
   */
  void partition(Set<String> left, Set<String> right);

  /**
   * Removes all active network partitions.
   */
  void healPartitions();

  /**
   * Configures packet drop probability on target nodes.
   *
   * @param nodeIds target nodes
   * @param probability drop probability
   */
  void setPacketDropProbability(Set<String> nodeIds, double probability);

  /**
   * Clears packet-drop settings for target nodes.
   *
   * @param nodeIds target nodes
   */
  void clearPacketDrop(Set<String> nodeIds);

  /**
   * Configures message delay for target nodes.
   *
   * @param nodeIds target nodes
   * @param delay delay duration
   */
  void setMessageDelay(Set<String> nodeIds, Duration delay);

  /**
   * Clears message-delay settings.
   *
   * @param nodeIds target nodes
   */
  void clearMessageDelay(Set<String> nodeIds);

  /**
   * Configures disk stalls for target nodes.
   *
   * @param nodeIds target nodes
   * @param stallDuration stall duration
   */
  void setDiskStall(Set<String> nodeIds, Duration stallDuration);

  /**
   * Clears disk-stall settings.
   *
   * @param nodeIds target nodes
   */
  void clearDiskStall(Set<String> nodeIds);

  /**
   * Returns the current observable cluster state.
   *
   * @return immutable cluster state
   */
  ClusterState snapshot();
}

