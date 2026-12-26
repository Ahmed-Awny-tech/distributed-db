package com.example.ironvault.networking.domain.port;

import com.example.ironvault.networking.domain.model.RpcPeer;
import io.grpc.ManagedChannel;

/**
 * Factory for creating gRPC channels to Raft peers.
 */
public interface GrpcChannelFactory {

  /**
   * Creates a managed channel for the supplied peer.
   *
   * @param peer target peer
   * @return managed channel
   */
  ManagedChannel create(RpcPeer peer);
}

