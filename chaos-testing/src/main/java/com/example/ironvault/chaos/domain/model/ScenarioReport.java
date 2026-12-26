package com.example.ironvault.chaos.domain.model;

import java.time.Instant;
import java.util.List;

/**
 * Immutable execution report for a chaos scenario.
 *
 * @param scenarioId scenario id
 * @param status final status
 * @param startedAt start time
 * @param completedAt completion time
 * @param injectedActions injected action ids
 * @param recoveryReport recovery validation outcome
 */
public record ScenarioReport(
    String scenarioId,
    ScenarioStatus status,
    Instant startedAt,
    Instant completedAt,
    List<String> injectedActions,
    RecoveryReport recoveryReport) {

  public ScenarioReport {
    injectedActions = List.copyOf(injectedActions);
  }
}

