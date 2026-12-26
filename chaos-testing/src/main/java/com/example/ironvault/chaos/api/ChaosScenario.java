package com.example.ironvault.chaos.api;

import com.example.ironvault.chaos.domain.model.FaultAction;
import com.example.ironvault.chaos.domain.model.RecoveryExpectation;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable chaos scenario consisting of one or more scheduled fault actions.
 *
 * @param scenarioId stable scenario identifier
 * @param actions scheduled fault actions
 * @param recoveryExpectation post-heal recovery expectations
 */
public record ChaosScenario(
    String scenarioId, List<FaultAction> actions, RecoveryExpectation recoveryExpectation) {

  /**
   * Creates a chaos scenario.
   *
   * @param scenarioId scenario id
   * @param actions scheduled actions
   * @param recoveryExpectation recovery expectations
   */
  public ChaosScenario {
    scenarioId = Objects.requireNonNull(scenarioId, "scenarioId");
    actions = List.copyOf(Objects.requireNonNull(actions, "actions"));
    recoveryExpectation =
        recoveryExpectation == null ? RecoveryExpectation.defaults() : recoveryExpectation;
    if (scenarioId.isBlank()) {
      throw new IllegalArgumentException("scenarioId must not be blank");
    }
    if (actions.isEmpty()) {
      throw new IllegalArgumentException("actions must not be empty");
    }
    Set<String> actionIds = new HashSet<>();
    for (FaultAction action : actions) {
      if (!actionIds.add(action.actionId())) {
        throw new IllegalArgumentException("actionId must be unique within a scenario");
      }
    }
  }
}
