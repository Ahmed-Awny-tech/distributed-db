package com.example.ironvault.storage.domain.service;

import java.util.concurrent.CompletableFuture;

/**
 * Rebuilds in-memory state from persisted WAL and SSTable files.
 */
public interface RecoveryManager {

  /**
   * Performs storage-engine recovery.
   *
   * @return completion future
   */
  CompletableFuture<Void> recover();
}
