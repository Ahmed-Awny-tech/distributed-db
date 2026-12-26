package com.example.ironvault.raft.domain.service;

import com.example.ironvault.raft.domain.model.SnapshotDescriptor;
import java.util.concurrent.CompletableFuture;

/** Snapshot lifecycle service surface. */
public interface SnapshotService {

  /**
   * Creates a snapshot.
   *
   * @return descriptor future
   */
  CompletableFuture<SnapshotDescriptor> createSnapshot();

  /**
   * Prunes log entries covered by a snapshot.
   *
   * @param lastIncludedIndex highest snapshot index
   * @return completion future
   */
  CompletableFuture<Void> pruneLogUpTo(long lastIncludedIndex);
}

