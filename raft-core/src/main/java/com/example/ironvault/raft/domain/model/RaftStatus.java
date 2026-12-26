package com.example.ironvault.raft.domain.model;

import java.util.Map;

/**
 * Immutable view of a node's replicated-state status.
 *
 * @param nodeId node id
 * @param role current role
 * @param currentTerm durable term
 * @param leaderId known leader, or {@code null}
 * @param commitIndex committed index
 * @param lastAppliedIndex last applied index
 * @param lastLogIndex highest local log index
 * @param snapshotIndex highest local snapshot index
 * @param membership active membership
 * @param matchIndexByFollower leader replication progress
 */
public record RaftStatus(
    NodeId nodeId,
    RaftRole role,
    long currentTerm,
    NodeId leaderId,
    long commitIndex,
    long lastAppliedIndex,
    long lastLogIndex,
    long snapshotIndex,
    ClusterMembership membership,
    Map<NodeId, Long> matchIndexByFollower) {

  public RaftStatus {
    matchIndexByFollower = Map.copyOf(matchIndexByFollower);
  }
}

