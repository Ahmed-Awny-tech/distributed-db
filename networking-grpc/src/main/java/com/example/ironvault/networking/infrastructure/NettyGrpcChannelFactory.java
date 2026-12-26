package com.example.ironvault.networking.infrastructure;

import com.example.ironvault.networking.domain.model.RpcPeer;
import com.example.ironvault.networking.domain.port.GrpcChannelFactory;
import io.grpc.ManagedChannel;
import io.grpc.netty.shaded.io.grpc.netty.NettyChannelBuilder;

/**
 * Netty-backed channel factory for production gRPC clients.
 */
public final class NettyGrpcChannelFactory implements GrpcChannelFactory {

  @Override
  public ManagedChannel create(RpcPeer peer) {
    return NettyChannelBuilder.forAddress(peer.host(), peer.port()).usePlaintext().build();
  }
}

