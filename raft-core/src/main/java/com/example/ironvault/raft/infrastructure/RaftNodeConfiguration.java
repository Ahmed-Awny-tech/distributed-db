package com.example.ironvault.raft.infrastructure;

import java.time.Duration;

/**
 * Runtime configuration for a Raft node.
 */
public record RaftNodeConfiguration(
    Duration minElectionTimeout,
    Duration maxElectionTimeout,
    Duration heartbeatInterval,
    int maxAppendEntriesBatchSize,
    int snapshotChunkSizeBytes,
    int snapshotThresholdEntries) {

  /**
   * Returns a conservative default configuration.
   *
   * @return defaults
   */
  public static RaftNodeConfiguration defaults() {
    return new RaftNodeConfiguration(
        Duration.ofMillis(150),
        Duration.ofMillis(300),
        Duration.ofMillis(50),
        64,
        32 * 1024,
        256);
  }

  public RaftNodeConfiguration {
    if (minElectionTimeout.isNegative()
        || maxElectionTimeout.isNegative()
        || heartbeatInterval.isNegative()) {
      throw new IllegalArgumentException("Durations must be non-negative");
    }
    if (minElectionTimeout.compareTo(maxElectionTimeout) > 0) {
      throw new IllegalArgumentException("minElectionTimeout must be <= maxElectionTimeout");
    }
    if (maxAppendEntriesBatchSize <= 0 || snapshotChunkSizeBytes <= 0 || snapshotThresholdEntries <= 0) {
      throw new IllegalArgumentException("Batch, chunk, and threshold values must be positive");
    }
  }
}

