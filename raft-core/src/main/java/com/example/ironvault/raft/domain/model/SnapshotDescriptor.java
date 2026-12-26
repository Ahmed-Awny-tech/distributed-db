package com.example.ironvault.raft.domain.model;

import java.util.Objects;

/**
 * Snapshot metadata for state transfer and local snapshot management.
 *
 * @param lastIncludedIndex highest log index included in the snapshot
 * @param lastIncludedTerm term associated with {@code lastIncludedIndex}
 * @param snapshotId stable snapshot identifier
 * @param sizeBytes total snapshot byte size
 * @param membership membership captured by the snapshot
 */
public record SnapshotDescriptor(
    long lastIncludedIndex,
    long lastIncludedTerm,
    String snapshotId,
    long sizeBytes,
    ClusterMembership membership) {

  /**
   * Creates a snapshot descriptor.
   *
   * @param lastIncludedIndex highest included index
   * @param lastIncludedTerm highest included term
   * @param snapshotId snapshot id
   * @param sizeBytes total snapshot size
   * @param membership membership captured in the snapshot
   */
  public SnapshotDescriptor {
    snapshotId = Objects.requireNonNull(snapshotId, "snapshotId");
    membership = Objects.requireNonNull(membership, "membership");
    if (lastIncludedIndex < 0 || lastIncludedTerm < 0 || sizeBytes < 0) {
      throw new IllegalArgumentException("Snapshot values must be non-negative");
    }
  }
}

