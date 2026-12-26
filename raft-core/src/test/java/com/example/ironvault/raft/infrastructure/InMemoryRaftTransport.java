package com.example.ironvault.raft.infrastructure;

import com.example.ironvault.raft.api.RaftNode;
import com.example.ironvault.raft.domain.model.AppendEntriesRequest;
import com.example.ironvault.raft.domain.model.AppendEntriesResponse;
import com.example.ironvault.raft.domain.model.InstallSnapshotRequest;
import com.example.ironvault.raft.domain.model.InstallSnapshotResponse;
import com.example.ironvault.raft.domain.model.NodeId;
import com.example.ironvault.raft.domain.model.RequestVoteRequest;
import com.example.ironvault.raft.domain.model.RequestVoteResponse;
import com.example.ironvault.raft.domain.port.RaftTransport;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

final class InMemoryRaftTransport implements RaftTransport {

  private final Map<NodeId, RaftNode> nodes = new ConcurrentHashMap<>();
  private final Set<Link> droppedLinks = ConcurrentHashMap.newKeySet();
  private volatile long artificialDelayMillis;

  void register(RaftNode node) {
    nodes.put(node.nodeId(), node);
  }

  void dropBothDirections(NodeId left, NodeId right) {
    droppedLinks.add(new Link(left, right));
    droppedLinks.add(new Link(right, left));
  }

  void heal() {
    droppedLinks.clear();
    artificialDelayMillis = 0L;
  }

  void setArtificialDelayMillis(long artificialDelayMillis) {
    this.artificialDelayMillis = artificialDelayMillis;
  }

  @Override
  public CompletableFuture<RequestVoteResponse> requestVote(NodeId target, RequestVoteRequest request) {
    return maybeDeliver(target, request.candidateId(), () -> nodes.get(target).requestVote(request));
  }

  @Override
  public CompletableFuture<AppendEntriesResponse> appendEntries(
      NodeId target, AppendEntriesRequest request) {
    return maybeDeliver(target, request.leaderId(), () -> nodes.get(target).appendEntries(request));
  }

  @Override
  public CompletableFuture<InstallSnapshotResponse> installSnapshot(
      NodeId target, InstallSnapshotRequest request) {
    return maybeDeliver(target, request.leaderId(), () -> nodes.get(target).installSnapshot(request));
  }

  private <T> CompletableFuture<T> maybeDeliver(
      NodeId target, NodeId source, java.util.function.Supplier<CompletableFuture<T>> delivery) {
    if (droppedLinks.contains(new Link(source, target))) {
      return CompletableFuture.failedFuture(new IllegalStateException("link dropped"));
    }
    if (artificialDelayMillis > 0L) {
      try {
        Thread.sleep(artificialDelayMillis);
      } catch (InterruptedException exception) {
        Thread.currentThread().interrupt();
        return CompletableFuture.failedFuture(exception);
      }
    }
    return delivery.get();
  }

  private record Link(NodeId source, NodeId target) {}
}

