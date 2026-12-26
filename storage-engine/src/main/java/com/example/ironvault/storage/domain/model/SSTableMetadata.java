package com.example.ironvault.storage.domain.model;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.Objects;

/**
 * Immutable metadata describing a persisted SSTable.
 *
 * @param tableId monotonically increasing table identifier
 * @param level level in the LSM hierarchy
 * @param filePath on-disk SSTable path
 * @param minKey smallest key stored in the table
 * @param maxKey largest key stored in the table
 * @param entryCount number of persisted records
 * @param minSequenceNumber smallest sequence number in the table
 * @param maxSequenceNumber largest sequence number in the table
 * @param createdAtEpochMillis creation time for tie-breaking
 */
public record SSTableMetadata(
    long tableId,
    int level,
    Path filePath,
    byte[] minKey,
    byte[] maxKey,
    long entryCount,
    long minSequenceNumber,
    long maxSequenceNumber,
    long createdAtEpochMillis) {

  /**
   * Creates immutable metadata.
   *
   * @param tableId table identifier
   * @param level table level
   * @param filePath file path
   * @param minKey smallest key
   * @param maxKey largest key
   * @param entryCount entry count
   * @param minSequenceNumber smallest sequence number
   * @param maxSequenceNumber largest sequence number
   * @param createdAtEpochMillis creation time
   */
  public SSTableMetadata {
    filePath = Objects.requireNonNull(filePath, "filePath");
    minKey = Arrays.copyOf(Objects.requireNonNull(minKey, "minKey"), minKey.length);
    maxKey = Arrays.copyOf(Objects.requireNonNull(maxKey, "maxKey"), maxKey.length);
  }

  @Override
  public byte[] minKey() {
    return Arrays.copyOf(minKey, minKey.length);
  }

  @Override
  public byte[] maxKey() {
    return Arrays.copyOf(maxKey, maxKey.length);
  }
}
