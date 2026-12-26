package com.example.ironvault.chaos.domain.model;

import java.time.Duration;

/**
 * Optional parameters controlling the strength and scope of a fault injection.
 *
 * @param packetDropProbability probability from 0.0 to 1.0 inclusive
 * @param messageDelay delay added to affected messages
 * @param diskStallDuration duration each disk operation is stalled
 * @param terminationCount number of nodes to terminate when random termination is used
 * @param partitionPeerNodes secondary side of a network partition
 * @param autoRestart whether terminated nodes should be restarted during heal
 */
public record FaultParameters(
    double packetDropProbability,
    Duration messageDelay,
    Duration diskStallDuration,
    int terminationCount,
    java.util.Set<String> partitionPeerNodes,
    boolean autoRestart) {

  /**
   * Returns default fault parameters.
   *
   * @return default parameters
   */
  public static FaultParameters defaults() {
    return builder().build();
  }

  /**
   * Starts building fault parameters.
   *
   * @return mutable builder
   */
  public static Builder builder() {
    return new Builder();
  }

  public FaultParameters {
    messageDelay = messageDelay == null ? Duration.ZERO : messageDelay;
    diskStallDuration = diskStallDuration == null ? Duration.ZERO : diskStallDuration;
    partitionPeerNodes = java.util.Set.copyOf(partitionPeerNodes == null ? java.util.Set.of() : partitionPeerNodes);
    if (packetDropProbability < 0.0 || packetDropProbability > 1.0) {
      throw new IllegalArgumentException("packetDropProbability must be between 0.0 and 1.0");
    }
    if (messageDelay.isNegative() || diskStallDuration.isNegative()) {
      throw new IllegalArgumentException("Durations must not be negative");
    }
    if (terminationCount < 0) {
      throw new IllegalArgumentException("terminationCount must not be negative");
    }
  }

  /** Builder for {@link FaultParameters}. */
  public static final class Builder {

    private double packetDropProbability;
    private Duration messageDelay = Duration.ZERO;
    private Duration diskStallDuration = Duration.ZERO;
    private int terminationCount = 1;
    private java.util.Set<String> partitionPeerNodes = java.util.Set.of();
    private boolean autoRestart = true;

    public Builder packetDropProbability(double value) {
      this.packetDropProbability = value;
      return this;
    }

    public Builder messageDelay(Duration value) {
      this.messageDelay = value;
      return this;
    }

    public Builder diskStallDuration(Duration value) {
      this.diskStallDuration = value;
      return this;
    }

    public Builder terminationCount(int value) {
      this.terminationCount = value;
      return this;
    }

    public Builder partitionPeerNodes(java.util.Set<String> value) {
      this.partitionPeerNodes = value;
      return this;
    }

    public Builder autoRestart(boolean value) {
      this.autoRestart = value;
      return this;
    }

    public FaultParameters build() {
      return new FaultParameters(
          packetDropProbability,
          messageDelay,
          diskStallDuration,
          terminationCount,
          partitionPeerNodes,
          autoRestart);
    }
  }
}

