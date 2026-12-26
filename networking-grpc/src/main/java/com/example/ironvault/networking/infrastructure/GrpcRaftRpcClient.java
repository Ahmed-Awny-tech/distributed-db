package com.example.ironvault.networking.infrastructure;

import com.example.ironvault.networking.api.RaftRpcClient;
import com.example.ironvault.networking.domain.model.RpcPeer;
import com.example.ironvault.networking.domain.port.GrpcChannelFactory;
import com.example.ironvault.networking.proto.RaftTransportServiceGrpc;
import com.example.ironvault.raft.domain.model.AppendEntriesRequest;
import com.example.ironvault.raft.domain.model.AppendEntriesResponse;
import com.example.ironvault.raft.domain.model.InstallSnapshotRequest;
import com.example.ironvault.raft.domain.model.InstallSnapshotResponse;
import com.example.ironvault.raft.domain.model.NodeId;
import com.example.ironvault.raft.domain.model.RequestVoteRequest;
import com.example.ironvault.raft.domain.model.RequestVoteResponse;
import com.example.ironvault.raft.domain.port.RaftTransport;
import io.grpc.ManagedChannel;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * gRPC client that implements the raft-core {@link RaftTransport} port.
 */
public final class GrpcRaftRpcClient implements RaftRpcClient, RaftTransport {

  private final Map<NodeId, RpcPeer> peerDirectory;
  private final GrpcChannelFactory channelFactory;
  private final GrpcRaftMapper mapper;
  private final Map<NodeId, ManagedChannel> channels = new ConcurrentHashMap<>();
  private final Map<NodeId, RaftTransportServiceGrpc.RaftTransportServiceFutureStub> stubs =
      new ConcurrentHashMap<>();

  /**
   * Creates a gRPC Raft client.
   *
   * @param peerDirectory known peers by node id
   * @param channelFactory managed channel factory
   * @param mapper request/response mapper
   */
  public GrpcRaftRpcClient(
      Map<NodeId, RpcPeer> peerDirectory, GrpcChannelFactory channelFactory, GrpcRaftMapper mapper) {
    this.peerDirectory = Map.copyOf(peerDirectory);
    this.channelFactory = channelFactory;
    this.mapper = mapper;
  }

  @Override
  public CompletableFuture<RequestVoteResponse> requestVote(
      RpcPeer peer, RequestVoteRequest request) {
    return CompletableFutureAdapter.fromListenableFuture(stub(peer).requestVote(mapper.toProto(request)))
        .thenApply(mapper::fromProto);
  }

  @Override
  public CompletableFuture<AppendEntriesResponse> appendEntries(
      RpcPeer peer, AppendEntriesRequest request) {
    return CompletableFutureAdapter.fromListenableFuture(stub(peer).appendEntries(mapper.toProto(request)))
        .thenApply(mapper::fromProto);
  }

  @Override
  public CompletableFuture<InstallSnapshotResponse> installSnapshot(
      RpcPeer peer, InstallSnapshotRequest request) {
    return CompletableFutureAdapter.fromListenableFuture(stub(peer).installSnapshot(mapper.toProto(request)))
        .thenApply(mapper::fromProto);
  }

  @Override
  public CompletableFuture<RequestVoteResponse> requestVote(NodeId target, RequestVoteRequest request) {
    return requestVote(resolve(target), request);
  }

  @Override
  public CompletableFuture<AppendEntriesResponse> appendEntries(
      NodeId target, AppendEntriesRequest request) {
    return appendEntries(resolve(target), request);
  }

  @Override
  public CompletableFuture<InstallSnapshotResponse> installSnapshot(
      NodeId target, InstallSnapshotRequest request) {
    return installSnapshot(resolve(target), request);
  }

  @Override
  public void close() {
    channels.values().forEach(ManagedChannel::shutdownNow);
    channels.clear();
    stubs.clear();
  }

  private RpcPeer resolve(NodeId nodeId) {
    RpcPeer peer = peerDirectory.get(nodeId);
    if (peer == null) {
      throw new IllegalArgumentException("Unknown peer: " + nodeId.value());
    }
    return peer;
  }

  private RaftTransportServiceGrpc.RaftTransportServiceFutureStub stub(RpcPeer peer) {
    return stubs.computeIfAbsent(
        peer.nodeId(),
        ignored ->
            RaftTransportServiceGrpc.newFutureStub(
                channels.computeIfAbsent(peer.nodeId(), key -> channelFactory.create(peer))));
  }
}

