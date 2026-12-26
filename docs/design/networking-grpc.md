# Networking gRPC Design

## Responsibilities

- Protobuf contract ownership
- Asynchronous Raft RPC dispatch
- Virtual-thread-friendly orchestration seams
- Replication futures and retry policy hooks

## RPC Surface

- `RequestVote`
- `AppendEntries`
- `InstallSnapshot`

## Design Notes

- Networking module should remain transport-focused rather than leaking consensus decisions
- Request/response models must carry enough metadata for retries and observability correlation
- Snapshot transfer will require chunking, flow control, and resumability decisions later

