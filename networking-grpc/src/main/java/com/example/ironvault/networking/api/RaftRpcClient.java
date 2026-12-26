package com.example.ironvault.networking.api;

import com.example.ironvault.networking.domain.model.RpcPeer;
import com.example.ironvault.raft.domain.model.AppendEntriesRequest;
import com.example.ironvault.raft.domain.model.AppendEntriesResponse;
import com.example.ironvault.raft.domain.model.InstallSnapshotRequest;
import com.example.ironvault.raft.domain.model.InstallSnapshotResponse;
import com.example.ironvault.raft.domain.model.RequestVoteRequest;
import com.example.ironvault.raft.domain.model.RequestVoteResponse;
import java.util.concurrent.CompletableFuture;

/**
 * Asynchronous gRPC client surface for Raft RPCs.
 */
public interface RaftRpcClient extends AutoCloseable {

  /**
   * Dispatches a RequestVote RPC.
   *
   * @param peer target peer
   * @param request vote request
   * @return future vote response
   */
  CompletableFuture<RequestVoteResponse> requestVote(RpcPeer peer, RequestVoteRequest request);

  /**
   * Dispatches an AppendEntries RPC.
   *
   * @param peer target peer
   * @param request append request
   * @return future append response
   */
  CompletableFuture<AppendEntriesResponse> appendEntries(
      RpcPeer peer, AppendEntriesRequest request);

  /**
   * Dispatches an InstallSnapshot RPC chunk.
   *
   * @param peer target peer
   * @param request snapshot chunk
   * @return future snapshot response
   */
  CompletableFuture<InstallSnapshotResponse> installSnapshot(
      RpcPeer peer, InstallSnapshotRequest request);
}

