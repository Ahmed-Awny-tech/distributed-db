package com.example.ironvault.chaos.application;

import com.example.ironvault.chaos.api.ChaosScenario;
import com.example.ironvault.chaos.domain.model.ScenarioReport;
import java.util.concurrent.CompletableFuture;

/**
 * Starts, stops, and reports chaos scenarios.
 */
public interface ChaosOrchestrator extends AutoCloseable {

  /**
   * Starts a scenario asynchronously.
   *
   * @param scenario scenario to execute
   * @return future execution report
   */
  CompletableFuture<ScenarioReport> start(ChaosScenario scenario);

  /**
   * Stops a running scenario and heals outstanding faults.
   *
   * @param scenarioId scenario identifier
   * @return future completion signal
   */
  CompletableFuture<Void> stop(String scenarioId);

  /**
   * Returns the latest scenario report if available.
   *
   * @param scenarioId scenario identifier
   * @return latest report or {@code null}
   */
  ScenarioReport latestReport(String scenarioId);
}

