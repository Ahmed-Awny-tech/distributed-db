package com.example.ironvault.storage.infrastructure;

/**
 * Unchecked wrapper for storage-engine failures surfaced through asynchronous APIs.
 */
public final class StorageException extends RuntimeException {

  public StorageException(String message, Throwable cause) {
    super(message, cause);
  }

  public StorageException(String message) {
    super(message);
  }
}
