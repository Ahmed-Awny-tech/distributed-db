package com.example.ironvault.raft.domain.port;

import com.example.ironvault.raft.domain.model.AppendEntriesRequest;
import com.example.ironvault.raft.domain.model.AppendEntriesResponse;
import com.example.ironvault.raft.domain.model.InstallSnapshotRequest;
import com.example.ironvault.raft.domain.model.InstallSnapshotResponse;
import com.example.ironvault.raft.domain.model.NodeId;
import com.example.ironvault.raft.domain.model.RequestVoteRequest;
import com.example.ironvault.raft.domain.model.RequestVoteResponse;
import java.util.concurrent.CompletableFuture;

/**
 * RPC transport abstraction used by the Raft core.
 */
public interface RaftTransport {

  /**
   * Sends a RequestVote RPC.
   *
   * @param target remote node
   * @param request request payload
   * @return future response
   */
  CompletableFuture<RequestVoteResponse> requestVote(NodeId target, RequestVoteRequest request);

  /**
   * Sends an AppendEntries RPC.
   *
   * @param target remote node
   * @param request request payload
   * @return future response
   */
  CompletableFuture<AppendEntriesResponse> appendEntries(NodeId target, AppendEntriesRequest request);

  /**
   * Sends an InstallSnapshot RPC chunk.
   *
   * @param target remote node
   * @param request snapshot request chunk
   * @return future response
   */
  CompletableFuture<InstallSnapshotResponse> installSnapshot(
      NodeId target, InstallSnapshotRequest request);
}

