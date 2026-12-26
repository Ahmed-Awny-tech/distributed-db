package com.example.ironvault.storage.api;

import com.example.ironvault.storage.domain.model.ValueRecord;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Asynchronous key-value operations exposed by the storage engine.
 */
public interface KeyValueStore {

  /**
   * Writes a live value for the supplied key.
   *
   * @param key binary key
   * @param value binary value
   * @return completion future
   */
  CompletableFuture<Void> put(byte[] key, byte[] value);

  /**
   * Reads the latest visible version of a key.
   *
   * @param key binary key
   * @return optional live record
   */
  CompletableFuture<Optional<ValueRecord>> get(byte[] key);

  /**
   * Writes a tombstone for the supplied key.
   *
   * @param key binary key
   * @return completion future
   */
  CompletableFuture<Void> delete(byte[] key);
}
