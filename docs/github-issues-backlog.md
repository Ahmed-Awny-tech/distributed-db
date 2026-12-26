# GitHub Issues Backlog

## Epic: Consensus Foundation

1. Implement persistent Raft term and vote state store
2. Implement election timer strategy with deterministic test clock
3. Implement leader election state transitions
4. Implement heartbeat broadcast scheduling
5. Implement append-only replicated log abstraction
6. Implement quorum-based commit index advancement
7. Implement snapshot creation and installation workflow
8. Implement joint-consensus membership changes

## Epic: Storage Engine

9. Design WAL binary record format and checksum strategy
10. Implement WAL writer, reader, and recovery replay
11. Implement mutable memtable using `ConcurrentSkipListMap`
12. Implement SSTable metadata catalog and manifest
13. Implement bloom filter abstraction and adapter
14. Implement levelled compaction planner
15. Implement tombstone retention policy and compaction cleanup
16. Implement crash recovery bootstrap sequence

## Epic: Networking

17. Generate gRPC stubs from `raft.proto`
18. Implement `RaftRpcClient` adapter with deadlines and tracing hooks
19. Implement server-side RPC handlers for vote, append, and snapshot
20. Add replication retry, timeout, and backpressure policies

## Epic: Observability

21. Define Micrometer meter names and tags
22. Implement structured logging event taxonomy
23. Expose Prometheus scrape endpoint
24. Implement cluster/node health indicators
25. Add tracing context propagation hooks

## Epic: Chaos And Integration

26. Build network partition injector for local clusters
27. Add artificial latency and packet-drop controls
28. Add node crash/restart orchestration
29. Implement multi-node consistency verification suite
30. Add linearizability harness for client workloads
31. Add recovery regression tests for quorum loss and rejoin

## Epic: Delivery

32. Add Dockerfiles for runnable nodes
33. Add GitHub release workflow
34. Add benchmark profile and performance CI job

