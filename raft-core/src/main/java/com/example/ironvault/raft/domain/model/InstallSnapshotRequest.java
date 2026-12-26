package com.example.ironvault.raft.domain.model;

import java.util.Arrays;
import java.util.Objects;

/**
 * InstallSnapshot RPC request.
 *
 * @param leaderId leader sending the snapshot
 * @param term leader term
 * @param snapshotDescriptor snapshot metadata
 * @param offset byte offset of the chunk
 * @param chunkBytes snapshot chunk payload
 * @param done whether this is the final chunk
 */
public record InstallSnapshotRequest(
    NodeId leaderId,
    long term,
    SnapshotDescriptor snapshotDescriptor,
    long offset,
    byte[] chunkBytes,
    boolean done) {

  public InstallSnapshotRequest {
    leaderId = Objects.requireNonNull(leaderId, "leaderId");
    snapshotDescriptor = Objects.requireNonNull(snapshotDescriptor, "snapshotDescriptor");
    chunkBytes = Arrays.copyOf(Objects.requireNonNull(chunkBytes, "chunkBytes"), chunkBytes.length);
  }

  @Override
  public byte[] chunkBytes() {
    return Arrays.copyOf(chunkBytes, chunkBytes.length);
  }
}

