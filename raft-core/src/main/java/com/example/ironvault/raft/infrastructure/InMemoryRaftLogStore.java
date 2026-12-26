package com.example.ironvault.raft.infrastructure;

import com.example.ironvault.raft.domain.model.LogEntry;
import com.example.ironvault.raft.domain.port.RaftLogStore;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;

/**
 * Thread-safe in-memory log store.
 */
public final class InMemoryRaftLogStore implements RaftLogStore {

  private final LinkedList<LogEntry> entries = new LinkedList<>();
  private long snapshotIndex;
  private long snapshotTerm;

  @Override
  public synchronized void append(List<LogEntry> newEntries) {
    entries.addAll(newEntries);
  }

  @Override
  public synchronized Optional<LogEntry> get(long index) {
    if (index == snapshotIndex) {
      return Optional.of(new LogEntry(snapshotIndex, snapshotTerm, new byte[0], LogEntry.EntryKind.NO_OP));
    }
    if (index <= snapshotIndex) {
      return Optional.empty();
    }
    int offset = (int) (index - snapshotIndex - 1);
    if (offset < 0 || offset >= entries.size()) {
      return Optional.empty();
    }
    return Optional.of(entries.get(offset));
  }

  @Override
  public synchronized void truncateFrom(long startIndex) {
    if (startIndex <= snapshotIndex) {
      entries.clear();
      return;
    }
    int from = (int) (startIndex - snapshotIndex - 1);
    if (from < 0 || from > entries.size()) {
      return;
    }
    while (entries.size() > from) {
      entries.removeLast();
    }
  }

  @Override
  public synchronized long lastIndex() {
    return snapshotIndex + entries.size();
  }

  @Override
  public synchronized long lastTerm() {
    return entries.isEmpty() ? snapshotTerm : entries.getLast().term();
  }

  @Override
  public synchronized List<LogEntry> slice(long fromInclusive, int maxEntries) {
    if (fromInclusive > lastIndex()) {
      return List.of();
    }
    int start = (int) Math.max(0, fromInclusive - snapshotIndex - 1);
    int end = Math.min(entries.size(), start + maxEntries);
    return List.copyOf(new ArrayList<>(entries.subList(start, end)));
  }

  @Override
  public synchronized List<LogEntry> committedThrough(long inclusiveMaxIndex) {
    if (inclusiveMaxIndex <= snapshotIndex) {
      return List.of();
    }
    int end = (int) Math.min(entries.size(), inclusiveMaxIndex - snapshotIndex);
    return List.copyOf(new ArrayList<>(entries.subList(0, end)));
  }

  @Override
  public synchronized void pruneThrough(long inclusiveIndex) {
    if (inclusiveIndex <= snapshotIndex) {
      return;
    }
    Optional<LogEntry> snapshotBoundary = get(inclusiveIndex);
    long newSnapshotTerm = snapshotBoundary.map(LogEntry::term).orElse(snapshotTerm);
    int removeCount = (int) Math.min(entries.size(), inclusiveIndex - snapshotIndex);
    for (int index = 0; index < removeCount; index++) {
      entries.removeFirst();
    }
    snapshotIndex = inclusiveIndex;
    snapshotTerm = newSnapshotTerm;
  }

  synchronized void installSnapshotBoundary(long lastIncludedIndex, long lastIncludedTerm) {
    entries.clear();
    snapshotIndex = lastIncludedIndex;
    snapshotTerm = lastIncludedTerm;
  }

  synchronized long snapshotIndex() {
    return snapshotIndex;
  }

  synchronized long snapshotTerm() {
    return snapshotTerm;
  }
}

