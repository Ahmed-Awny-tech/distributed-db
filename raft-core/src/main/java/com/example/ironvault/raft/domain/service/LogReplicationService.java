package com.example.ironvault.raft.domain.service;

import com.example.ironvault.raft.domain.model.LogEntry;
import java.util.concurrent.CompletableFuture;

/** Log-replication service surface. */
public interface LogReplicationService {

  /**
   * Replicates a log entry.
   *
   * @param entry entry to replicate
   * @return completion future
   */
  CompletableFuture<Void> replicate(LogEntry entry);

  /**
   * Advances the leader's commit index.
   *
   * @param newCommitIndex new commit index
   * @return completion future
   */
  CompletableFuture<Void> advanceCommitIndex(long newCommitIndex);
}

