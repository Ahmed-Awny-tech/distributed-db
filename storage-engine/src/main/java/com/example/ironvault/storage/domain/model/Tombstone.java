package com.example.ironvault.storage.domain.model;

import java.util.Arrays;
import java.util.Objects;

/**
 * Immutable deletion marker retained during flush and compaction until it is safe to purge it.
 *
 * @param key deleted key
 * @param sequenceNumber sequence number associated with the delete
 */
public record Tombstone(byte[] key, long sequenceNumber) {

  /**
   * Creates a tombstone with a defensive copy of the key.
   *
   * @param key deleted key
   * @param sequenceNumber deletion sequence number
   */
  public Tombstone {
    key = Arrays.copyOf(Objects.requireNonNull(key, "key"), key.length);
  }

  @Override
  public byte[] key() {
    return Arrays.copyOf(key, key.length);
  }
}
