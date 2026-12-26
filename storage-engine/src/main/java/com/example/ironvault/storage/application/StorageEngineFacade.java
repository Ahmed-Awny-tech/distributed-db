package com.example.ironvault.storage.application;

import com.example.ironvault.storage.domain.model.WriteBatch;
import java.util.concurrent.CompletableFuture;

/**
 * Higher-level lifecycle and maintenance operations for the storage engine.
 */
public interface StorageEngineFacade {

  /**
   * Applies a batch atomically.
   *
   * @param writeBatch batch to apply
   * @return completion future
   */
  CompletableFuture<Void> apply(WriteBatch writeBatch);

  /**
   * Flushes the active memtable into a new SSTable.
   *
   * @return completion future
   */
  CompletableFuture<Void> flushMemtable();

  /**
   * Rebuilds the storage engine from persisted state.
   *
   * @return completion future
   */
  CompletableFuture<Void> recover();

  /**
   * Triggers synchronous levelled compaction when required.
   *
   * @return completion future
   */
  CompletableFuture<Void> compact();
}
