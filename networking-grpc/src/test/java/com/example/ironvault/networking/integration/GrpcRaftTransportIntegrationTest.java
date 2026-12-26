package com.example.ironvault.networking.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.ironvault.networking.domain.model.RpcPeer;
import com.example.ironvault.networking.domain.port.GrpcChannelFactory;
import com.example.ironvault.networking.infrastructure.GrpcRaftMapper;
import com.example.ironvault.networking.infrastructure.GrpcRaftRpcClient;
import com.example.ironvault.networking.infrastructure.GrpcRaftTransportService;
import com.example.ironvault.raft.api.RaftNode;
import com.example.ironvault.raft.domain.model.AppendEntriesRequest;
import com.example.ironvault.raft.domain.model.AppendEntriesResponse;
import com.example.ironvault.raft.domain.model.ClusterMembership;
import com.example.ironvault.raft.domain.model.InstallSnapshotRequest;
import com.example.ironvault.raft.domain.model.InstallSnapshotResponse;
import com.example.ironvault.raft.domain.model.LogEntry;
import com.example.ironvault.raft.domain.model.NodeId;
import com.example.ironvault.raft.domain.model.RequestVoteRequest;
import com.example.ironvault.raft.domain.model.RequestVoteResponse;
import com.example.ironvault.raft.domain.model.SnapshotDescriptor;
import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class GrpcRaftTransportIntegrationTest {

  private Server server;
  private ManagedChannel channel;

  @AfterEach
  void tearDown() {
    if (channel != null) {
      channel.shutdownNow();
    }
    if (server != null) {
      server.shutdownNow();
    }
  }

  @Test
  void shouldRoundTripRequestVoteOverGrpc() throws Exception {
    String serverName = InProcessServerBuilder.generateName();
    TestRaftNode raftNode = new TestRaftNode();
    server =
        InProcessServerBuilder.forName(serverName)
            .directExecutor()
            .addService(new GrpcRaftTransportService(raftNode, new GrpcRaftMapper()))
            .build()
            .start();

    GrpcChannelFactory channelFactory =
        peer -> {
          channel = InProcessChannelBuilder.forName(serverName).directExecutor().build();
          return channel;
        };
    try (GrpcRaftRpcClient client =
        new GrpcRaftRpcClient(
            Map.of(new NodeId("node-b"), new RpcPeer(new NodeId("node-b"), "in-process", 1)),
            channelFactory,
            new GrpcRaftMapper())) {
      RequestVoteResponse response =
          client
              .requestVote(
                  new NodeId("node-b"),
                  new RequestVoteRequest(new NodeId("node-a"), 4L, 10L, 3L))
              .join();
      assertThat(response.voteGranted()).isTrue();
      assertThat(response.term()).isEqualTo(4L);
    }
  }

  @Test
  void shouldRoundTripAppendEntriesAndInstallSnapshot() throws Exception {
    String serverName = InProcessServerBuilder.generateName();
    TestRaftNode raftNode = new TestRaftNode();
    server =
        InProcessServerBuilder.forName(serverName)
            .directExecutor()
            .addService(new GrpcRaftTransportService(raftNode, new GrpcRaftMapper()))
            .build()
            .start();

    GrpcChannelFactory channelFactory =
        peer -> {
          channel = InProcessChannelBuilder.forName(serverName).directExecutor().build();
          return channel;
        };
    try (GrpcRaftRpcClient client =
        new GrpcRaftRpcClient(
            Map.of(new NodeId("node-b"), new RpcPeer(new NodeId("node-b"), "in-process", 1)),
            channelFactory,
            new GrpcRaftMapper())) {
      AppendEntriesResponse appendResponse =
          client
              .appendEntries(
                  new NodeId("node-b"),
                  new AppendEntriesRequest(
                      new NodeId("node-a"),
                      9L,
                      12L,
                      8L,
                      java.util.List.of(
                          new LogEntry(13L, 9L, "cmd".getBytes(), LogEntry.EntryKind.COMMAND)),
                      13L))
              .join();
      assertThat(appendResponse.success()).isTrue();
      assertThat(appendResponse.matchIndex()).isEqualTo(13L);

      InstallSnapshotResponse snapshotResponse =
          client
              .installSnapshot(
                  new NodeId("node-b"),
                  new InstallSnapshotRequest(
                      new NodeId("node-a"),
                      9L,
                      new SnapshotDescriptor(
                          20L,
                          9L,
                          "snapshot-20",
                          4L,
                          ClusterMembership.ofVoters(Set.of(new NodeId("node-a"), new NodeId("node-b")))),
                      0L,
                      "snap".getBytes(),
                      true))
              .join();
      assertThat(snapshotResponse.accepted()).isTrue();
      assertThat(snapshotResponse.lastAppliedIndex()).isEqualTo(20L);
    }
  }

  private static final class TestRaftNode implements RaftNode {

    @Override
    public NodeId nodeId() {
      return new NodeId("node-b");
    }

    @Override
    public ClusterMembership membership() {
      return ClusterMembership.ofVoters(Set.of(new NodeId("node-a"), new NodeId("node-b")));
    }

    @Override
    public CompletableFuture<Void> start() {
      return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Void> stop() {
      return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<LogEntry> append(byte[] payload) {
      return CompletableFuture.failedFuture(new UnsupportedOperationException());
    }

    @Override
    public CompletableFuture<Void> addVotingMember(NodeId nodeId) {
      return CompletableFuture.failedFuture(new UnsupportedOperationException());
    }

    @Override
    public CompletableFuture<Void> removeMember(NodeId nodeId) {
      return CompletableFuture.failedFuture(new UnsupportedOperationException());
    }

    @Override
    public CompletableFuture<SnapshotDescriptor> createSnapshot() {
      return CompletableFuture.failedFuture(new UnsupportedOperationException());
    }

    @Override
    public CompletableFuture<RequestVoteResponse> requestVote(RequestVoteRequest request) {
      return CompletableFuture.completedFuture(
          new RequestVoteResponse(new NodeId("node-b"), request.term(), true));
    }

    @Override
    public CompletableFuture<AppendEntriesResponse> appendEntries(AppendEntriesRequest request) {
      long matchIndex =
          request.entries().isEmpty() ? request.prevLogIndex() : request.entries().getLast().index();
      return CompletableFuture.completedFuture(
          new AppendEntriesResponse(new NodeId("node-b"), request.term(), true, matchIndex, matchIndex));
    }

    @Override
    public CompletableFuture<InstallSnapshotResponse> installSnapshot(InstallSnapshotRequest request) {
      return CompletableFuture.completedFuture(
          new InstallSnapshotResponse(
              new NodeId("node-b"),
              request.term(),
              true,
              request.snapshotDescriptor().lastIncludedIndex()));
    }

    @Override
    public java.util.Optional<NodeId> knownLeader() {
      return java.util.Optional.of(new NodeId("node-a"));
    }

    @Override
    public java.util.List<LogEntry> readCommittedLog() {
      return java.util.List.of();
    }

    @Override
    public com.example.ironvault.raft.domain.model.RaftStatus status() {
      throw new UnsupportedOperationException();
    }

    @Override
    public void close() {}
  }
}
