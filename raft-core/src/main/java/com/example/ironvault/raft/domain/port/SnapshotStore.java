package com.example.ironvault.raft.domain.port;

import com.example.ironvault.raft.domain.model.SnapshotDescriptor;
import java.util.Optional;

/**
 * Snapshot persistence abstraction.
 */
public interface SnapshotStore {

  /**
   * Saves a snapshot.
   *
   * @param descriptor snapshot descriptor
   * @param snapshotBytes full snapshot bytes
   */
  void save(SnapshotDescriptor descriptor, byte[] snapshotBytes);

  /**
   * Loads the latest snapshot if present.
   *
   * @return latest snapshot
   */
  Optional<StoredSnapshot> loadLatest();

  /**
   * Immutable stored snapshot.
   *
   * @param descriptor snapshot metadata
   * @param snapshotBytes full snapshot bytes
   */
  record StoredSnapshot(SnapshotDescriptor descriptor, byte[] snapshotBytes) {}
}

