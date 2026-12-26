package com.example.ironvault.networking.application;

import com.example.ironvault.networking.domain.model.RpcPeer;
import com.example.ironvault.raft.domain.model.AppendEntriesRequest;
import com.example.ironvault.raft.domain.model.AppendEntriesResponse;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Coordinates asynchronous append replication to multiple peers.
 */
public interface ReplicationCoordinator {

  /**
   * Replicates an append request to the supplied peers.
   *
   * @param peers target peers
   * @param request append request
   * @return future of responses keyed by peer
   */
  CompletableFuture<Map<RpcPeer, AppendEntriesResponse>> replicate(
      List<RpcPeer> peers, AppendEntriesRequest request);
}

