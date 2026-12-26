package com.example.ironvault.chaos.domain.model;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

/**
 * Outcome of a recovery validation.
 *
 * @param successful whether validation passed
 * @param validationDuration how long validation took
 * @param messages human-readable validation messages
 */
public record RecoveryReport(boolean successful, Duration validationDuration, List<String> messages) {

  /**
   * Creates a successful recovery report.
   *
   * @param validationDuration validation duration
   * @param messages detail messages
   * @return successful report
   */
  public static RecoveryReport success(Duration validationDuration, List<String> messages) {
    return new RecoveryReport(true, validationDuration, messages);
  }

  /**
   * Creates a failed recovery report.
   *
   * @param validationDuration validation duration
   * @param messages detail messages
   * @return failed report
   */
  public static RecoveryReport failure(Duration validationDuration, List<String> messages) {
    return new RecoveryReport(false, validationDuration, messages);
  }

  public RecoveryReport {
    validationDuration = Objects.requireNonNull(validationDuration, "validationDuration");
    messages = List.copyOf(Objects.requireNonNull(messages, "messages"));
    if (validationDuration.isNegative()) {
      throw new IllegalArgumentException("validationDuration must not be negative");
    }
  }
}
