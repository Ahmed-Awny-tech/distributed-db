package com.example.ironvault.chaos.domain.model;

import java.time.Duration;
import java.util.Objects;
import java.util.Set;

/**
 * Single scheduled fault injection within a scenario.
 *
 * @param actionId stable action identifier
 * @param faultType fault type
 * @param targetNodes targeted nodes on the primary side of the fault
 * @param startAfter delay before injection
 * @param duration active duration before heal
 * @param parameters optional fault parameters
 */
public record FaultAction(
    String actionId,
    FaultType faultType,
    Set<String> targetNodes,
    Duration startAfter,
    Duration duration,
    FaultParameters parameters) {

  /**
   * Creates a fault action.
   *
   * @param actionId action identifier
   * @param faultType fault type
   * @param targetNodes primary target nodes
   * @param startAfter delay before injection
   * @param duration duration of the fault
   * @param parameters optional parameters
   */
  public FaultAction {
    actionId = Objects.requireNonNull(actionId, "actionId");
    faultType = Objects.requireNonNull(faultType, "faultType");
    targetNodes = Set.copyOf(Objects.requireNonNull(targetNodes, "targetNodes"));
    startAfter = Objects.requireNonNull(startAfter, "startAfter");
    duration = Objects.requireNonNull(duration, "duration");
    parameters = parameters == null ? FaultParameters.defaults() : parameters;
    if (actionId.isBlank()) {
      throw new IllegalArgumentException("actionId must not be blank");
    }
    if (targetNodes.isEmpty()) {
      throw new IllegalArgumentException("targetNodes must not be empty");
    }
    if (targetNodes.stream().anyMatch(String::isBlank)) {
      throw new IllegalArgumentException("targetNodes must not contain blank node ids");
    }
    if (startAfter.isNegative() || duration.isNegative()) {
      throw new IllegalArgumentException("Durations must not be negative");
    }
    validateFaultParameters(faultType, targetNodes, parameters);
  }

  private static void validateFaultParameters(
      FaultType faultType, Set<String> targetNodes, FaultParameters parameters) {
    switch (faultType) {
      case RANDOM_NODE_TERMINATION -> {
        if (parameters.terminationCount() <= 0) {
          throw new IllegalArgumentException("terminationCount must be positive");
        }
      }
      case NETWORK_PARTITION -> {
        if (parameters.partitionPeerNodes().stream().anyMatch(String::isBlank)) {
          throw new IllegalArgumentException("partitionPeerNodes must not contain blank node ids");
        }
        if (!java.util.Collections.disjoint(targetNodes, parameters.partitionPeerNodes())) {
          throw new IllegalArgumentException("partition sides must not overlap");
        }
      }
      case PACKET_DROP -> {
        if (parameters.packetDropProbability() <= 0.0) {
          throw new IllegalArgumentException("packetDropProbability must be positive");
        }
      }
      case MESSAGE_DELAY -> {
        if (parameters.messageDelay().isZero()) {
          throw new IllegalArgumentException("messageDelay must be positive");
        }
      }
      case DISK_STALL -> {
        if (parameters.diskStallDuration().isZero()) {
          throw new IllegalArgumentException("diskStallDuration must be positive");
        }
      }
    }
  }
}
