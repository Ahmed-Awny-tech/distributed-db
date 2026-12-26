package com.example.ironvault.chaos.infrastructure;

import com.example.ironvault.chaos.domain.model.FaultAction;
import com.example.ironvault.chaos.domain.model.FaultType;
import com.example.ironvault.chaos.domain.port.ClusterSimulator;
import com.example.ironvault.chaos.domain.port.FaultInjector;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Fault injector backed by a cluster-simulator port.
 */
public final class SimulatorBackedFaultInjector implements FaultInjector {

  private final ClusterSimulator clusterSimulator;
  private final Random random;
  private final Map<String, Set<String>> terminatedNodesByActionId = new ConcurrentHashMap<>();

  /**
   * Creates a simulator-backed fault injector.
   *
   * @param clusterSimulator target simulator
   */
  public SimulatorBackedFaultInjector(ClusterSimulator clusterSimulator) {
    this(clusterSimulator, new Random());
  }

  SimulatorBackedFaultInjector(ClusterSimulator clusterSimulator, Random random) {
    this.clusterSimulator = Objects.requireNonNull(clusterSimulator, "clusterSimulator");
    this.random = Objects.requireNonNull(random, "random");
  }

  @Override
  public void inject(FaultAction action) {
    switch (action.faultType()) {
      case RANDOM_NODE_TERMINATION -> terminateRandomNodes(action);
      case NETWORK_PARTITION -> clusterSimulator.partition(action.targetNodes(), partitionPeers(action));
      case PACKET_DROP ->
          clusterSimulator.setPacketDropProbability(
              action.targetNodes(), action.parameters().packetDropProbability());
      case MESSAGE_DELAY ->
          clusterSimulator.setMessageDelay(action.targetNodes(), action.parameters().messageDelay());
      case DISK_STALL ->
          clusterSimulator.setDiskStall(action.targetNodes(), action.parameters().diskStallDuration());
    }
  }

  @Override
  public void heal(FaultAction action) {
    switch (action.faultType()) {
      case RANDOM_NODE_TERMINATION -> {
        if (action.parameters().autoRestart()) {
          for (String nodeId : terminatedNodesByActionId.getOrDefault(action.actionId(), Set.of())) {
            clusterSimulator.restartNode(nodeId);
          }
        }
        terminatedNodesByActionId.remove(action.actionId());
      }
      case NETWORK_PARTITION -> clusterSimulator.healPartitions();
      case PACKET_DROP -> clusterSimulator.clearPacketDrop(action.targetNodes());
      case MESSAGE_DELAY -> clusterSimulator.clearMessageDelay(action.targetNodes());
      case DISK_STALL -> clusterSimulator.clearDiskStall(action.targetNodes());
    }
  }

  private void terminateRandomNodes(FaultAction action) {
    Set<String> runningNodes = clusterSimulator.snapshot().runningNodes();
    List<String> candidates =
        action.targetNodes().stream().filter(runningNodes::contains).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
    Collections.shuffle(candidates, random);
    int toTerminate = Math.min(action.parameters().terminationCount(), candidates.size());
    Set<String> terminatedNodes = new HashSet<>();
    for (int index = 0; index < toTerminate; index++) {
      String nodeId = candidates.get(index);
      clusterSimulator.terminateNode(nodeId);
      terminatedNodes.add(nodeId);
    }
    terminatedNodesByActionId.put(action.actionId(), Set.copyOf(terminatedNodes));
  }

  private Set<String> partitionPeers(FaultAction action) {
    if (!action.parameters().partitionPeerNodes().isEmpty()) {
      return action.parameters().partitionPeerNodes();
    }
    Set<String> peers = new HashSet<>(clusterSimulator.nodeIds());
    peers.removeAll(action.targetNodes());
    if (peers.isEmpty()) {
      throw new IllegalArgumentException("network partition requires peer nodes");
    }
    return Set.copyOf(peers);
  }
}
