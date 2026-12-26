package com.example.ironvault.raft.application;

import com.example.ironvault.raft.domain.model.ClusterMembership;
import com.example.ironvault.raft.domain.model.NodeId;
import java.util.concurrent.CompletableFuture;

/**
 * Cluster orchestration API for membership changes.
 */
public interface RaftClusterOrchestrator {

  /**
   * Boots a cluster with the supplied initial membership.
   *
   * @param initialMembership initial membership
   * @return completion future
   */
  CompletableFuture<Void> bootstrap(ClusterMembership initialMembership);

  /**
   * Adds a voting member.
   *
   * @param nodeId node to add
   * @return completion future
   */
  CompletableFuture<Void> addVotingMember(NodeId nodeId);

  /**
   * Removes a member.
   *
   * @param nodeId node to remove
   * @return completion future
   */
  CompletableFuture<Void> removeVotingMember(NodeId nodeId);
}

