package com.example.ironvault.storage.api;

import com.example.ironvault.storage.application.StorageEngineFacade;
import com.example.ironvault.storage.domain.model.ValueRecord;
import com.example.ironvault.storage.domain.model.WriteBatch;
import com.example.ironvault.storage.infrastructure.LsmStorageEngine;
import java.io.IOException;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Public entry point for the IronVault storage engine.
 *
 * <p>This class exposes asynchronous operations backed by a synchronous, lock-based LSM engine
 * implementation.
 */
public final class IronVaultStorageEngine implements KeyValueStore, StorageEngineFacade, AutoCloseable {

  private final LsmStorageEngine delegate;

  private IronVaultStorageEngine(LsmStorageEngine delegate) {
    this.delegate = delegate;
  }

  /**
   * Opens a storage engine rooted at the configured data directory.
   *
   * @param config engine configuration
   * @return opened storage engine
   * @throws IOException when opening persisted files fails
   */
  public static IronVaultStorageEngine open(StorageEngineConfig config) throws IOException {
    return new IronVaultStorageEngine(LsmStorageEngine.open(config));
  }

  @Override
  public CompletableFuture<Void> put(byte[] key, byte[] value) {
    return delegate.put(key, value);
  }

  @Override
  public CompletableFuture<Optional<ValueRecord>> get(byte[] key) {
    return delegate.get(key);
  }

  @Override
  public CompletableFuture<Void> delete(byte[] key) {
    return delegate.delete(key);
  }

  @Override
  public CompletableFuture<Void> apply(WriteBatch writeBatch) {
    return delegate.apply(writeBatch);
  }

  @Override
  public CompletableFuture<Void> flushMemtable() {
    return delegate.flushMemtable();
  }

  @Override
  public CompletableFuture<Void> recover() {
    return delegate.recover();
  }

  @Override
  public CompletableFuture<Void> compact() {
    return delegate.compact();
  }

  @Override
  public void close() throws Exception {
    delegate.close();
  }
}
