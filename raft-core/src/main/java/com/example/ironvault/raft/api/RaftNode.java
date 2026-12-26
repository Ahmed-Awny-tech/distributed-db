package com.example.ironvault.raft.api;

import com.example.ironvault.raft.domain.model.AppendEntriesRequest;
import com.example.ironvault.raft.domain.model.AppendEntriesResponse;
import com.example.ironvault.raft.domain.model.ClusterMembership;
import com.example.ironvault.raft.domain.model.InstallSnapshotRequest;
import com.example.ironvault.raft.domain.model.InstallSnapshotResponse;
import com.example.ironvault.raft.domain.model.LogEntry;
import com.example.ironvault.raft.domain.model.NodeId;
import com.example.ironvault.raft.domain.model.RaftStatus;
import com.example.ironvault.raft.domain.model.RequestVoteRequest;
import com.example.ironvault.raft.domain.model.RequestVoteResponse;
import com.example.ironvault.raft.domain.model.SnapshotDescriptor;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Public API for a single Raft node.
 */
public interface RaftNode extends AutoCloseable {

  /**
   * Returns the local node id.
   *
   * @return local node id
   */
  NodeId nodeId();

  /**
   * Returns the active cluster membership.
   *
   * @return current membership
   */
  ClusterMembership membership();

  /**
   * Starts election and heartbeat scheduling.
   *
   * @return completion future
   */
  CompletableFuture<Void> start();

  /**
   * Stops the node.
   *
   * @return completion future
   */
  CompletableFuture<Void> stop();

  /**
   * Appends a client command on the leader.
   *
   * @param payload opaque command payload
   * @return completion future containing the committed log entry
   */
  CompletableFuture<LogEntry> append(byte[] payload);

  /**
   * Adds a new learner and promotes it to a voter through replicated membership changes.
   *
   * @param nodeId node id to add
   * @return completion future
   */
  CompletableFuture<Void> addVotingMember(NodeId nodeId);

  /**
   * Removes a member from the cluster.
   *
   * @param nodeId node id to remove
   * @return completion future
   */
  CompletableFuture<Void> removeMember(NodeId nodeId);

  /**
   * Creates a snapshot and prunes covered log entries.
   *
   * @return snapshot descriptor
   */
  CompletableFuture<SnapshotDescriptor> createSnapshot();

  /**
   * Handles a RequestVote RPC.
   *
   * @param request request payload
   * @return response future
   */
  CompletableFuture<RequestVoteResponse> requestVote(RequestVoteRequest request);

  /**
   * Handles an AppendEntries RPC.
   *
   * @param request request payload
   * @return response future
   */
  CompletableFuture<AppendEntriesResponse> appendEntries(AppendEntriesRequest request);

  /**
   * Handles an InstallSnapshot RPC chunk.
   *
   * @param request request payload
   * @return response future
   */
  CompletableFuture<InstallSnapshotResponse> installSnapshot(InstallSnapshotRequest request);

  /**
   * Returns the currently known leader if any.
   *
   * @return leader id
   */
  Optional<NodeId> knownLeader();

  /**
   * Returns committed log entries retained locally.
   *
   * @return committed entries
   */
  List<LogEntry> readCommittedLog();

  /**
   * Returns an immutable status snapshot.
   *
   * @return status view
   */
  RaftStatus status();
}

