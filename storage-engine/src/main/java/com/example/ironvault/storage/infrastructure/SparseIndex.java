package com.example.ironvault.storage.infrastructure;

import java.util.ArrayList;
import java.util.List;

/**
 * Immutable sparse index mapping sampled keys to file offsets in an SSTable.
 */
public final class SparseIndex {

  private final List<IndexEntry> entries;

  /**
   * Creates a sparse index from sorted index entries.
   *
   * @param entries sorted index entries
   */
  public SparseIndex(List<IndexEntry> entries) {
    this.entries = List.copyOf(entries);
  }

  /**
   * Returns the nearest offset at or before the supplied key.
   *
   * @param key target key
   * @return file offset to start scanning from
   */
  public long floorOffset(byte[] key) {
    if (entries.isEmpty()) {
      return SSTableWriter.HEADER_SIZE;
    }
    int low = 0;
    int high = entries.size() - 1;
    long candidate = entries.get(0).offset();
    while (low <= high) {
      int middle = (low + high) >>> 1;
      IndexEntry entry = entries.get(middle);
      int comparison = ByteArrayWrapper.compare(entry.key(), key);
      if (comparison <= 0) {
        candidate = entry.offset();
        low = middle + 1;
      } else {
        high = middle - 1;
      }
    }
    return candidate;
  }

  /**
   * Returns the entries for serialization.
   *
   * @return immutable entries
   */
  public List<IndexEntry> entries() {
    return entries;
  }

  static SparseIndex empty() {
    return new SparseIndex(List.of());
  }

  static List<IndexEntry> mutableEntries() {
    return new ArrayList<>();
  }

  /**
   * Immutable sparse-index entry.
   *
   * @param key sampled key
   * @param offset file offset
   */
  public record IndexEntry(byte[] key, long offset) {

    public IndexEntry {
      key = java.util.Arrays.copyOf(key, key.length);
    }

    @Override
    public byte[] key() {
      return java.util.Arrays.copyOf(key, key.length);
    }
  }
}
