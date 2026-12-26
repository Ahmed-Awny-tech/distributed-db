package com.example.ironvault.raft.domain.model;

import java.util.Arrays;
import java.util.Objects;

/**
 * Replicated Raft log entry.
 *
 * @param index log index
 * @param term leader term that created the entry
 * @param payload opaque state-machine command or membership payload
 * @param entryKind semantic type of the entry
 */
public record LogEntry(long index, long term, byte[] payload, EntryKind entryKind) {

  /**
   * Creates a log entry.
   *
   * @param index log index
   * @param term term
   * @param payload opaque payload
   * @param entryKind entry type
   */
  public LogEntry {
    payload = Arrays.copyOf(Objects.requireNonNull(payload, "payload"), payload.length);
    entryKind = Objects.requireNonNull(entryKind, "entryKind");
    if (index < 0 || term < 0) {
      throw new IllegalArgumentException("index and term must be non-negative");
    }
  }

  @Override
  public byte[] payload() {
    return Arrays.copyOf(payload, payload.length);
  }

  /**
   * Returns the internal payload without copying. Intended for internal hot paths only.
   *
   * @return internal payload bytes
   */
  public byte[] unsafePayloadView() {
    return payload;
  }

  /** Raft log entry type. */
  public enum EntryKind {
    COMMAND,
    CONFIGURATION_CHANGE,
    NO_OP
  }
}

