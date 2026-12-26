package com.example.ironvault.chaos.domain.port;

import com.example.ironvault.chaos.domain.model.FaultAction;
import com.example.ironvault.chaos.domain.model.RecoveryReport;
import com.example.ironvault.chaos.domain.model.ScenarioStatus;

/**
 * Reports chaos execution metrics.
 */
public interface MetricsReporter {

  /**
   * Records a scenario status transition.
   *
   * @param scenarioId scenario id
   * @param status new status
   */
  void recordScenarioStatus(String scenarioId, ScenarioStatus status);

  /**
   * Records a fault injection.
   *
   * @param scenarioId scenario id
   * @param action injected action
   */
  void recordFaultInjected(String scenarioId, FaultAction action);

  /**
   * Records a healed fault.
   *
   * @param scenarioId scenario id
   * @param action healed action
   */
  void recordFaultHealed(String scenarioId, FaultAction action);

  /**
   * Records a recovery-validation outcome.
   *
   * @param scenarioId scenario id
   * @param report recovery report
   */
  void recordRecoveryValidation(String scenarioId, RecoveryReport report);
}

