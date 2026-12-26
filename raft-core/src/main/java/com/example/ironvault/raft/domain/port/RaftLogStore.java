package com.example.ironvault.raft.domain.port;

import com.example.ironvault.raft.domain.model.LogEntry;
import java.util.List;
import java.util.Optional;

/**
 * Log storage abstraction.
 */
public interface RaftLogStore {

  /**
   * Appends entries to the log.
   *
   * @param entries entries to append
   */
  void append(List<LogEntry> entries);

  /**
   * Returns a log entry by index.
   *
   * @param index log index
   * @return entry if present
   */
  Optional<LogEntry> get(long index);

  /**
   * Truncates the log from {@code startIndex} onward.
   *
   * @param startIndex first index to discard
   */
  void truncateFrom(long startIndex);

  /**
   * Returns the last log index.
   *
   * @return last log index
   */
  long lastIndex();

  /**
   * Returns the last log term.
   *
   * @return last log term
   */
  long lastTerm();

  /**
   * Returns a slice of entries in ascending order.
   *
   * @param fromInclusive first index to include
   * @param maxEntries maximum number of entries
   * @return immutable log slice
   */
  List<LogEntry> slice(long fromInclusive, int maxEntries);

  /**
   * Returns all entries through the supplied index.
   *
   * @param inclusiveMaxIndex max index
   * @return immutable entries
   */
  List<LogEntry> committedThrough(long inclusiveMaxIndex);

  /**
   * Prunes entries up to the supplied index after snapshotting.
   *
   * @param inclusiveIndex highest index to remove
   */
  void pruneThrough(long inclusiveIndex);
}

