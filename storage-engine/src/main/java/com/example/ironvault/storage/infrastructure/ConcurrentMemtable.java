package com.example.ironvault.storage.infrastructure;

import com.example.ironvault.storage.domain.model.ValueRecord;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Concurrent in-memory write buffer ordered by unsigned lexicographic key ordering.
 */
public final class ConcurrentMemtable {

  private final ConcurrentSkipListMap<ByteArrayWrapper, ValueRecord> records =
      new ConcurrentSkipListMap<>();
  private final AtomicLong approximateSizeBytes = new AtomicLong();

  /**
   * Applies a record to the memtable.
   *
   * @param record value record
   */
  public void put(ValueRecord record) {
    ByteArrayWrapper key = ByteArrayWrapper.wrapUnsafe(record.unsafeKeyView());
    ValueRecord previous = records.put(key, record);
    approximateSizeBytes.addAndGet(sizeDelta(previous, record));
  }

  /**
   * Looks up the latest version of a key.
   *
   * @param key binary key
   * @return latest record if present
   */
  public Optional<ValueRecord> get(byte[] key) {
    return Optional.ofNullable(records.get(ByteArrayWrapper.copyOf(key)));
  }

  /**
   * Returns a sorted snapshot of all records.
   *
   * @return sorted immutable snapshot
   */
  public List<ValueRecord> snapshot() {
    return List.copyOf(new ArrayList<>(records.values()));
  }

  /**
   * Clears the memtable.
   */
  public void clear() {
    records.clear();
    approximateSizeBytes.set(0L);
  }

  /**
   * Returns whether the memtable is empty.
   *
   * @return {@code true} when empty
   */
  public boolean isEmpty() {
    return records.isEmpty();
  }

  /**
   * Returns the approximate in-memory size.
   *
   * @return size in bytes
   */
  public long approximateSizeBytes() {
    return approximateSizeBytes.get();
  }

  private long sizeDelta(ValueRecord previous, ValueRecord current) {
    long delta = estimateSize(current);
    if (previous != null) {
      delta -= estimateSize(previous);
    }
    return delta;
  }

  private long estimateSize(ValueRecord record) {
    return record.unsafeKeyView().length
        + (record.unsafeValueView() == null ? 0 : record.unsafeValueView().length)
        + 48L;
  }
}
