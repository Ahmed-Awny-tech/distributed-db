package com.example.ironvault.chaos.domain.model;

import java.time.Duration;

/**
 * Expected recovery properties that should hold after a scenario is healed.
 *
 * @param requireQuorumAvailable whether a quorum must be reachable
 * @param requireAllNodesRunning whether all nodes must be restarted
 * @param minimumHealthyNodes minimum expected healthy-node count
 * @param validationTimeout maximum time allowed for validation
 */
public record RecoveryExpectation(
    boolean requireQuorumAvailable,
    boolean requireAllNodesRunning,
    int minimumHealthyNodes,
    Duration validationTimeout) {

  /**
   * Returns a conservative default recovery expectation.
   *
   * @return default expectation
   */
  public static RecoveryExpectation defaults() {
    return new RecoveryExpectation(true, true, 1, Duration.ofSeconds(10));
  }

  public RecoveryExpectation {
    validationTimeout = validationTimeout == null ? Duration.ofSeconds(10) : validationTimeout;
    if (minimumHealthyNodes < 0) {
      throw new IllegalArgumentException("minimumHealthyNodes must not be negative");
    }
    if (validationTimeout.isNegative() || validationTimeout.isZero()) {
      throw new IllegalArgumentException("validationTimeout must be positive");
    }
  }
}

