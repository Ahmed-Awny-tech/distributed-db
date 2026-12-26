package com.example.ironvault.storage.domain.model;

import java.util.Arrays;
import java.util.Objects;

/**
 * Immutable value version stored in the IronVault storage engine.
 *
 * <p>Records are ordered by key in the memtable and SSTables, while {@code sequenceNumber} provides
 * last-writer-wins resolution across WAL replay, flushes, and compaction.
 */
public final class ValueRecord {

  private final byte[] key;
  private final byte[] value;
  private final long sequenceNumber;
  private final boolean deleted;

  /**
   * Creates a live value record.
   *
   * @param key binary key
   * @param value binary value
   * @param sequenceNumber monotonically increasing sequence number
   * @return immutable value record
   */
  public static ValueRecord live(byte[] key, byte[] value, long sequenceNumber) {
    return new ValueRecord(key, value, sequenceNumber, false);
  }

  /**
   * Creates a tombstone record.
   *
   * @param key binary key
   * @param sequenceNumber monotonically increasing sequence number
   * @return tombstone record
   */
  public static ValueRecord tombstone(byte[] key, long sequenceNumber) {
    return new ValueRecord(key, null, sequenceNumber, true);
  }

  /**
   * Creates an immutable record.
   *
   * @param key binary key
   * @param value binary value, or {@code null} for tombstones
   * @param sequenceNumber monotonically increasing sequence number
   * @param deleted whether the record represents a tombstone
   */
  public ValueRecord(byte[] key, byte[] value, long sequenceNumber, boolean deleted) {
    this.key = Arrays.copyOf(Objects.requireNonNull(key, "key"), key.length);
    this.value = value == null ? null : Arrays.copyOf(value, value.length);
    this.sequenceNumber = sequenceNumber;
    this.deleted = deleted;
    if (!deleted && value == null) {
      throw new IllegalArgumentException("Live records must contain a value");
    }
    if (deleted && value != null && value.length > 0) {
      throw new IllegalArgumentException("Tombstones must not carry a value payload");
    }
  }

  /**
   * Returns a defensive copy of the record key.
   *
   * @return key bytes
   */
  public byte[] key() {
    return Arrays.copyOf(key, key.length);
  }

  /**
   * Returns a defensive copy of the record value.
   *
   * @return value bytes, or {@code null} when deleted
   */
  public byte[] value() {
    return value == null ? null : Arrays.copyOf(value, value.length);
  }

  /**
   * Returns the record sequence number.
   *
   * @return sequence number
   */
  public long sequenceNumber() {
    return sequenceNumber;
  }

  /**
   * Returns whether the record is deleted.
   *
   * @return {@code true} when this record is a tombstone
   */
  public boolean deleted() {
    return deleted;
  }

  /**
   * Returns whether the record contains a live value.
   *
   * @return {@code true} for live values
   */
  public boolean hasValue() {
    return !deleted;
  }

  /**
   * Returns the serialized size of the record when persisted in the WAL or an SSTable.
   *
   * @return record size in bytes
   */
  public int serializedSizeBytes() {
    return Integer.BYTES * 2 + Long.BYTES + key.length + (value == null ? 0 : value.length);
  }

  /**
   * Returns the internal key array without copying.
   *
   * <p>This is intended for package-crossing infrastructure code on hot IO paths and must not be
   * mutated by callers.
   *
   * @return internal key bytes
   */
  public byte[] unsafeKeyView() {
    return key;
  }

  /**
   * Returns the internal value array without copying.
   *
   * <p>This is intended for package-crossing infrastructure code on hot IO paths and must not be
   * mutated by callers.
   *
   * @return internal value bytes, or {@code null} for tombstones
   */
  public byte[] unsafeValueView() {
    return value;
  }
}
