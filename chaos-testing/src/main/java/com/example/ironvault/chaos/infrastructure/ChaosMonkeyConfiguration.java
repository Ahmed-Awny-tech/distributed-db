package com.example.ironvault.chaos.infrastructure;

import java.time.Duration;

/**
 * Runtime configuration for {@link ChaosMonkey}.
 *
 * @param schedulerThreads number of scheduler threads used to trigger fault events
 * @param validationGracePeriod delay between the final heal event and recovery validation
 * @param shutdownTimeout maximum time to wait for orderly executor shutdown
 */
public record ChaosMonkeyConfiguration(
    int schedulerThreads, Duration validationGracePeriod, Duration shutdownTimeout) {

  /** Returns conservative defaults suitable for local and CI chaos runs. */
  public static ChaosMonkeyConfiguration defaults() {
    return new ChaosMonkeyConfiguration(4, Duration.ofMillis(25), Duration.ofSeconds(5));
  }

  public ChaosMonkeyConfiguration {
    validationGracePeriod =
        validationGracePeriod == null ? Duration.ofMillis(25) : validationGracePeriod;
    shutdownTimeout = shutdownTimeout == null ? Duration.ofSeconds(5) : shutdownTimeout;
    if (schedulerThreads <= 0) {
      throw new IllegalArgumentException("schedulerThreads must be positive");
    }
    if (validationGracePeriod.isNegative()) {
      throw new IllegalArgumentException("validationGracePeriod must not be negative");
    }
    if (shutdownTimeout.isNegative() || shutdownTimeout.isZero()) {
      throw new IllegalArgumentException("shutdownTimeout must be positive");
    }
  }
}
