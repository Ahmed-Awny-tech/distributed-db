package com.example.ironvault.raft.domain.service;

import java.util.concurrent.CompletableFuture;

/** Election-specific service surface. */
public interface LeaderElectionService {

  /**
   * Triggers a local election immediately.
   *
   * @return completion future
   */
  CompletableFuture<Void> triggerElection();

  /**
   * Records the arrival of a valid leader heartbeat.
   *
   * @return completion future
   */
  CompletableFuture<Void> recordHeartbeat();
}

