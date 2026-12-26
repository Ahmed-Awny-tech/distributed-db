package com.example.ironvault.networking.infrastructure;

import com.example.ironvault.networking.proto.AppendEntriesRequest;
import com.example.ironvault.networking.proto.AppendEntriesResponse;
import com.example.ironvault.networking.proto.ClusterMembership;
import com.example.ironvault.networking.proto.InstallSnapshotRequest;
import com.example.ironvault.networking.proto.InstallSnapshotResponse;
import com.example.ironvault.networking.proto.LogEntry;
import com.example.ironvault.networking.proto.RequestVoteRequest;
import com.example.ironvault.networking.proto.RequestVoteResponse;
import com.example.ironvault.networking.proto.SnapshotDescriptor;
import com.google.protobuf.ByteString;
import java.util.stream.Collectors;

/**
 * Maps between protobuf transport messages and raft-core domain messages.
 */
public final class GrpcRaftMapper {

  /**
   * Maps a domain vote request into protobuf.
   *
   * @param request domain request
   * @return protobuf request
   */
  public RequestVoteRequest toProto(com.example.ironvault.raft.domain.model.RequestVoteRequest request) {
    return RequestVoteRequest.newBuilder()
        .setCandidateId(request.candidateId().value())
        .setTerm(request.term())
        .setLastLogIndex(request.lastLogIndex())
        .setLastLogTerm(request.lastLogTerm())
        .build();
  }

  /**
   * Maps a protobuf vote request into the domain model.
   *
   * @param request protobuf request
   * @return domain request
   */
  public com.example.ironvault.raft.domain.model.RequestVoteRequest fromProto(RequestVoteRequest request) {
    return new com.example.ironvault.raft.domain.model.RequestVoteRequest(
        new com.example.ironvault.raft.domain.model.NodeId(request.getCandidateId()),
        request.getTerm(),
        request.getLastLogIndex(),
        request.getLastLogTerm());
  }

  public RequestVoteResponse toProto(com.example.ironvault.raft.domain.model.RequestVoteResponse response) {
    return RequestVoteResponse.newBuilder()
        .setResponderId(response.responderId().value())
        .setTerm(response.term())
        .setVoteGranted(response.voteGranted())
        .build();
  }

  public com.example.ironvault.raft.domain.model.RequestVoteResponse fromProto(RequestVoteResponse response) {
    return new com.example.ironvault.raft.domain.model.RequestVoteResponse(
        new com.example.ironvault.raft.domain.model.NodeId(response.getResponderId()),
        response.getTerm(),
        response.getVoteGranted());
  }

  public AppendEntriesRequest toProto(com.example.ironvault.raft.domain.model.AppendEntriesRequest request) {
    AppendEntriesRequest.Builder builder =
        AppendEntriesRequest.newBuilder()
            .setLeaderId(request.leaderId().value())
            .setTerm(request.term())
            .setPrevLogIndex(request.prevLogIndex())
            .setPrevLogTerm(request.prevLogTerm())
            .setLeaderCommitIndex(request.leaderCommitIndex());
    for (com.example.ironvault.raft.domain.model.LogEntry entry : request.entries()) {
      builder.addEntries(toProto(entry));
    }
    return builder.build();
  }

  public com.example.ironvault.raft.domain.model.AppendEntriesRequest fromProto(AppendEntriesRequest request) {
    return new com.example.ironvault.raft.domain.model.AppendEntriesRequest(
        new com.example.ironvault.raft.domain.model.NodeId(request.getLeaderId()),
        request.getTerm(),
        request.getPrevLogIndex(),
        request.getPrevLogTerm(),
        request.getEntriesList().stream().map(this::fromProto).toList(),
        request.getLeaderCommitIndex());
  }

  public AppendEntriesResponse toProto(com.example.ironvault.raft.domain.model.AppendEntriesResponse response) {
    return AppendEntriesResponse.newBuilder()
        .setResponderId(response.responderId().value())
        .setTerm(response.term())
        .setSuccess(response.success())
        .setMatchIndex(response.matchIndex())
        .setRejectHintIndex(response.rejectHintIndex())
        .build();
  }

  public com.example.ironvault.raft.domain.model.AppendEntriesResponse fromProto(
      AppendEntriesResponse response) {
    return new com.example.ironvault.raft.domain.model.AppendEntriesResponse(
        new com.example.ironvault.raft.domain.model.NodeId(response.getResponderId()),
        response.getTerm(),
        response.getSuccess(),
        response.getMatchIndex(),
        response.getRejectHintIndex());
  }

  public InstallSnapshotRequest toProto(com.example.ironvault.raft.domain.model.InstallSnapshotRequest request) {
    return InstallSnapshotRequest.newBuilder()
        .setLeaderId(request.leaderId().value())
        .setTerm(request.term())
        .setSnapshot(toProto(request.snapshotDescriptor()))
        .setOffset(request.offset())
        .setChunkBytes(ByteString.copyFrom(request.chunkBytes()))
        .setDone(request.done())
        .build();
  }

  public com.example.ironvault.raft.domain.model.InstallSnapshotRequest fromProto(
      InstallSnapshotRequest request) {
    return new com.example.ironvault.raft.domain.model.InstallSnapshotRequest(
        new com.example.ironvault.raft.domain.model.NodeId(request.getLeaderId()),
        request.getTerm(),
        fromProto(request.getSnapshot()),
        request.getOffset(),
        request.getChunkBytes().toByteArray(),
        request.getDone());
  }

  public InstallSnapshotResponse toProto(
      com.example.ironvault.raft.domain.model.InstallSnapshotResponse response) {
    return InstallSnapshotResponse.newBuilder()
        .setResponderId(response.responderId().value())
        .setTerm(response.term())
        .setAccepted(response.accepted())
        .setLastAppliedIndex(response.lastAppliedIndex())
        .build();
  }

  public com.example.ironvault.raft.domain.model.InstallSnapshotResponse fromProto(
      InstallSnapshotResponse response) {
    return new com.example.ironvault.raft.domain.model.InstallSnapshotResponse(
        new com.example.ironvault.raft.domain.model.NodeId(response.getResponderId()),
        response.getTerm(),
        response.getAccepted(),
        response.getLastAppliedIndex());
  }

  public LogEntry toProto(com.example.ironvault.raft.domain.model.LogEntry entry) {
    return LogEntry.newBuilder()
        .setIndex(entry.index())
        .setTerm(entry.term())
        .setPayload(ByteString.copyFrom(entry.payload()))
        .setEntryKind(entry.entryKind().name())
        .build();
  }

  public com.example.ironvault.raft.domain.model.LogEntry fromProto(LogEntry entry) {
    return new com.example.ironvault.raft.domain.model.LogEntry(
        entry.getIndex(),
        entry.getTerm(),
        entry.getPayload().toByteArray(),
        com.example.ironvault.raft.domain.model.LogEntry.EntryKind.valueOf(entry.getEntryKind()));
  }

  public SnapshotDescriptor toProto(com.example.ironvault.raft.domain.model.SnapshotDescriptor descriptor) {
    return SnapshotDescriptor.newBuilder()
        .setLastIncludedIndex(descriptor.lastIncludedIndex())
        .setLastIncludedTerm(descriptor.lastIncludedTerm())
        .setSnapshotId(descriptor.snapshotId())
        .setSizeBytes(descriptor.sizeBytes())
        .setMembership(toProto(descriptor.membership()))
        .build();
  }

  public com.example.ironvault.raft.domain.model.SnapshotDescriptor fromProto(SnapshotDescriptor descriptor) {
    return new com.example.ironvault.raft.domain.model.SnapshotDescriptor(
        descriptor.getLastIncludedIndex(),
        descriptor.getLastIncludedTerm(),
        descriptor.getSnapshotId(),
        descriptor.getSizeBytes(),
        fromProto(descriptor.getMembership()));
  }

  public ClusterMembership toProto(com.example.ironvault.raft.domain.model.ClusterMembership membership) {
    return ClusterMembership.newBuilder()
        .addAllVotingMembers(
            membership.votingMembers().stream()
                .map(com.example.ironvault.raft.domain.model.NodeId::value)
                .collect(Collectors.toList()))
        .addAllLearners(
            membership.learners().stream()
                .map(com.example.ironvault.raft.domain.model.NodeId::value)
                .collect(Collectors.toList()))
        .build();
  }

  public com.example.ironvault.raft.domain.model.ClusterMembership fromProto(ClusterMembership membership) {
    return new com.example.ironvault.raft.domain.model.ClusterMembership(
        membership.getVotingMembersList().stream()
            .map(com.example.ironvault.raft.domain.model.NodeId::new)
            .collect(Collectors.toCollection(java.util.LinkedHashSet::new)),
        membership.getLearnersList().stream()
            .map(com.example.ironvault.raft.domain.model.NodeId::new)
            .collect(Collectors.toCollection(java.util.LinkedHashSet::new)));
  }
}

