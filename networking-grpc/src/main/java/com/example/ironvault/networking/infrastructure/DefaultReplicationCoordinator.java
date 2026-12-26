package com.example.ironvault.networking.infrastructure;

import com.example.ironvault.networking.api.RaftRpcClient;
import com.example.ironvault.networking.application.ReplicationCoordinator;
import com.example.ironvault.networking.domain.model.RpcPeer;
import com.example.ironvault.raft.domain.model.AppendEntriesRequest;
import com.example.ironvault.raft.domain.model.AppendEntriesResponse;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Simple asynchronous replication coordinator backed by {@link RaftRpcClient}.
 */
public final class DefaultReplicationCoordinator implements ReplicationCoordinator {

  private final RaftRpcClient rpcClient;

  /**
   * Creates a replication coordinator.
   *
   * @param rpcClient Raft RPC client
   */
  public DefaultReplicationCoordinator(RaftRpcClient rpcClient) {
    this.rpcClient = rpcClient;
  }

  @Override
  public CompletableFuture<Map<RpcPeer, AppendEntriesResponse>> replicate(
      List<RpcPeer> peers, AppendEntriesRequest request) {
    Map<RpcPeer, CompletableFuture<AppendEntriesResponse>> futures = new LinkedHashMap<>();
    for (RpcPeer peer : peers) {
      futures.put(peer, rpcClient.appendEntries(peer, request));
    }
    return CompletableFuture.allOf(futures.values().toArray(CompletableFuture[]::new))
        .thenApply(
            ignored -> {
              Map<RpcPeer, AppendEntriesResponse> responses = new LinkedHashMap<>();
              for (Map.Entry<RpcPeer, CompletableFuture<AppendEntriesResponse>> entry : futures.entrySet()) {
                responses.put(entry.getKey(), entry.getValue().join());
              }
              return Map.copyOf(responses);
            });
  }
}

