package com.example.ironvault.raft.domain.port;

import com.example.ironvault.raft.domain.model.LogEntry;
import com.example.ironvault.raft.domain.model.SnapshotDescriptor;

/**
 * Application state machine applied by committed Raft log entries.
 */
public interface StateMachine {

  /**
   * Applies a committed command entry.
   *
   * @param entry committed entry
   */
  void apply(LogEntry entry);

  /**
   * Creates a point-in-time snapshot of the state machine.
   *
   * @param snapshotId snapshot id
   * @param lastIncludedIndex highest included index
   * @param lastIncludedTerm highest included term
   * @return snapshot bytes
   */
  byte[] snapshot(String snapshotId, long lastIncludedIndex, long lastIncludedTerm);

  /**
   * Restores the state machine from snapshot bytes.
   *
   * @param descriptor snapshot metadata
   * @param snapshotBytes snapshot bytes
   */
  void installSnapshot(SnapshotDescriptor descriptor, byte[] snapshotBytes);
}

