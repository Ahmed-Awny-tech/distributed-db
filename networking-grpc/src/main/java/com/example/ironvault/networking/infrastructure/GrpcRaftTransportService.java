package com.example.ironvault.networking.infrastructure;

import com.example.ironvault.networking.proto.AppendEntriesRequest;
import com.example.ironvault.networking.proto.InstallSnapshotRequest;
import com.example.ironvault.networking.proto.RaftTransportServiceGrpc;
import com.example.ironvault.networking.proto.RequestVoteRequest;
import com.example.ironvault.raft.api.RaftNode;
import io.grpc.stub.StreamObserver;

/**
 * Server-side gRPC adapter that delegates transport calls into a {@link RaftNode}.
 */
public final class GrpcRaftTransportService extends RaftTransportServiceGrpc.RaftTransportServiceImplBase {

  private final RaftNode delegate;
  private final GrpcRaftMapper mapper;

  /**
   * Creates a gRPC transport service.
   *
   * @param delegate raft node delegate
   * @param mapper protobuf mapper
   */
  public GrpcRaftTransportService(RaftNode delegate, GrpcRaftMapper mapper) {
    this.delegate = delegate;
    this.mapper = mapper;
  }

  @Override
  public void requestVote(
      RequestVoteRequest request,
      StreamObserver<com.example.ironvault.networking.proto.RequestVoteResponse> responseObserver) {
    delegate
        .requestVote(mapper.fromProto(request))
        .thenApply(mapper::toProto)
        .whenComplete((response, throwable) -> complete(responseObserver, response, throwable));
  }

  @Override
  public void appendEntries(
      AppendEntriesRequest request,
      StreamObserver<com.example.ironvault.networking.proto.AppendEntriesResponse> responseObserver) {
    delegate
        .appendEntries(mapper.fromProto(request))
        .thenApply(mapper::toProto)
        .whenComplete((response, throwable) -> complete(responseObserver, response, throwable));
  }

  @Override
  public void installSnapshot(
      InstallSnapshotRequest request,
      StreamObserver<com.example.ironvault.networking.proto.InstallSnapshotResponse> responseObserver) {
    delegate
        .installSnapshot(mapper.fromProto(request))
        .thenApply(mapper::toProto)
        .whenComplete((response, throwable) -> complete(responseObserver, response, throwable));
  }

  private static <T> void complete(
      StreamObserver<T> responseObserver, T response, Throwable throwable) {
    if (throwable != null) {
      responseObserver.onError(throwable);
      return;
    }
    responseObserver.onNext(response);
    responseObserver.onCompleted();
  }
}

