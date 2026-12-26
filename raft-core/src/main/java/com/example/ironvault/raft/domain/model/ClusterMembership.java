package com.example.ironvault.raft.domain.model;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable cluster membership including voting members and learners.
 */
public record ClusterMembership(Set<NodeId> votingMembers, Set<NodeId> learners) {

  /**
   * Creates immutable membership.
   *
   * @param votingMembers voting members
   * @param learners non-voting members
   */
  public ClusterMembership {
    votingMembers = Set.copyOf(new LinkedHashSet<>(Objects.requireNonNull(votingMembers, "votingMembers")));
    learners = Set.copyOf(new LinkedHashSet<>(Objects.requireNonNull(learners, "learners")));
    if (votingMembers.isEmpty()) {
      throw new IllegalArgumentException("At least one voting member is required");
    }
    if (!disjoint(votingMembers, learners)) {
      throw new IllegalArgumentException("Voting members and learners must be disjoint");
    }
  }

  /**
   * Creates a membership containing only voters.
   *
   * @param voters voting nodes
   * @return immutable membership
   */
  public static ClusterMembership ofVoters(Set<NodeId> voters) {
    return new ClusterMembership(voters, Set.of());
  }

  /**
   * Returns whether a node is part of the configuration.
   *
   * @param nodeId node id
   * @return {@code true} when present
   */
  public boolean contains(NodeId nodeId) {
    return votingMembers.contains(nodeId) || learners.contains(nodeId);
  }

  /**
   * Returns all known members.
   *
   * @return immutable union of voters and learners
   */
  public Set<NodeId> allMembers() {
    LinkedHashSet<NodeId> all = new LinkedHashSet<>(votingMembers);
    all.addAll(learners);
    return Set.copyOf(all);
  }

  /**
   * Returns the majority threshold for the current voting set.
   *
   * @return number of votes required for quorum
   */
  public int quorumSize() {
    return (votingMembers.size() / 2) + 1;
  }

  /**
   * Adds a learner.
   *
   * @param nodeId node id
   * @return new membership
   */
  public ClusterMembership withLearner(NodeId nodeId) {
    LinkedHashSet<NodeId> updatedLearners = new LinkedHashSet<>(learners);
    updatedLearners.add(nodeId);
    return new ClusterMembership(votingMembers, updatedLearners);
  }

  /**
   * Adds a voting member.
   *
   * @param nodeId node id
   * @return new membership
   */
  public ClusterMembership withVotingMember(NodeId nodeId) {
    LinkedHashSet<NodeId> updatedVoters = new LinkedHashSet<>(votingMembers);
    updatedVoters.add(nodeId);
    LinkedHashSet<NodeId> updatedLearners = new LinkedHashSet<>(learners);
    updatedLearners.remove(nodeId);
    return new ClusterMembership(updatedVoters, updatedLearners);
  }

  /**
   * Removes a member from the cluster.
   *
   * @param nodeId node id
   * @return new membership
   */
  public ClusterMembership without(NodeId nodeId) {
    LinkedHashSet<NodeId> updatedVoters = new LinkedHashSet<>(votingMembers);
    LinkedHashSet<NodeId> updatedLearners = new LinkedHashSet<>(learners);
    updatedVoters.remove(nodeId);
    updatedLearners.remove(nodeId);
    if (updatedVoters.isEmpty()) {
      throw new IllegalArgumentException("Cannot remove the last voting member");
    }
    return new ClusterMembership(updatedVoters, updatedLearners);
  }

  private static boolean disjoint(Set<NodeId> left, Set<NodeId> right) {
    for (NodeId nodeId : left) {
      if (right.contains(nodeId)) {
        return false;
      }
    }
    return true;
  }
}

