package com.example.ironvault.chaos.infrastructure;

import com.example.ironvault.chaos.domain.port.ClusterSimulator;
import com.example.ironvault.chaos.domain.port.ClusterState;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class InMemoryClusterSimulator implements ClusterSimulator {

  private final Set<String> allNodes;
  private final Set<String> runningNodes = ConcurrentHashMap.newKeySet();
  private final Set<ClusterState.PartitionGroup> partitions = ConcurrentHashMap.newKeySet();
  private final Map<String, Double> packetDropByNode = new ConcurrentHashMap<>();
  private final Map<String, Duration> messageDelayByNode = new ConcurrentHashMap<>();
  private final Map<String, Duration> diskStallByNode = new ConcurrentHashMap<>();

  public InMemoryClusterSimulator(Set<String> nodeIds) {
    this.allNodes = Set.copyOf(Objects.requireNonNull(nodeIds, "nodeIds"));
    if (this.allNodes.isEmpty()) {
      throw new IllegalArgumentException("nodeIds must not be empty");
    }
    this.runningNodes.addAll(nodeIds);
  }

  @Override
  public Set<String> nodeIds() {
    return allNodes;
  }

  @Override
  public void terminateNode(String nodeId) {
    requireKnownNode(nodeId);
    runningNodes.remove(nodeId);
  }

  @Override
  public void restartNode(String nodeId) {
    requireKnownNode(nodeId);
    runningNodes.add(nodeId);
  }

  @Override
  public void partition(Set<String> left, Set<String> right) {
    requireKnownNodes(left);
    requireKnownNodes(right);
    partitions.add(new ClusterState.PartitionGroup(left, right));
  }

  @Override
  public void healPartitions() {
    partitions.clear();
  }

  @Override
  public void setPacketDropProbability(Set<String> nodeIds, double probability) {
    requireKnownNodes(nodeIds);
    if (probability < 0.0 || probability > 1.0) {
      throw new IllegalArgumentException("probability must be between 0.0 and 1.0");
    }
    for (String nodeId : nodeIds) {
      packetDropByNode.put(nodeId, probability);
    }
  }

  @Override
  public void clearPacketDrop(Set<String> nodeIds) {
    requireKnownNodes(nodeIds);
    nodeIds.forEach(packetDropByNode::remove);
  }

  @Override
  public void setMessageDelay(Set<String> nodeIds, Duration delay) {
    requireKnownNodes(nodeIds);
    Objects.requireNonNull(delay, "delay");
    for (String nodeId : nodeIds) {
      messageDelayByNode.put(nodeId, delay);
    }
  }

  @Override
  public void clearMessageDelay(Set<String> nodeIds) {
    requireKnownNodes(nodeIds);
    nodeIds.forEach(messageDelayByNode::remove);
  }

  @Override
  public void setDiskStall(Set<String> nodeIds, Duration stallDuration) {
    requireKnownNodes(nodeIds);
    Objects.requireNonNull(stallDuration, "stallDuration");
    for (String nodeId : nodeIds) {
      diskStallByNode.put(nodeId, stallDuration);
    }
  }

  @Override
  public void clearDiskStall(Set<String> nodeIds) {
    requireKnownNodes(nodeIds);
    nodeIds.forEach(diskStallByNode::remove);
  }

  @Override
  public ClusterState snapshot() {
    return new ClusterState(
        Set.copyOf(allNodes),
        Set.copyOf(runningNodes),
        Set.copyOf(partitions),
        Map.copyOf(packetDropByNode),
        Map.copyOf(messageDelayByNode),
        Map.copyOf(diskStallByNode));
  }

  private void requireKnownNodes(Set<String> nodeIds) {
    Objects.requireNonNull(nodeIds, "nodeIds");
    nodeIds.forEach(this::requireKnownNode);
  }

  private void requireKnownNode(String nodeId) {
    Objects.requireNonNull(nodeId, "nodeId");
    if (!allNodes.contains(nodeId)) {
      throw new IllegalArgumentException("Unknown node: " + nodeId);
    }
  }
}
