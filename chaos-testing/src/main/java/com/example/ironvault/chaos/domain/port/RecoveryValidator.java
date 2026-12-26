package com.example.ironvault.chaos.domain.port;

import com.example.ironvault.chaos.api.ChaosScenario;
import com.example.ironvault.chaos.domain.model.RecoveryReport;

/**
 * Validates cluster recovery after a scenario completes.
 */
public interface RecoveryValidator {

  /**
   * Validates cluster recovery.
   *
   * @param scenario executed scenario
   * @param clusterState post-heal cluster state
   * @return recovery report
   */
  RecoveryReport validate(ChaosScenario scenario, ClusterState clusterState);
}

