# IronVault Design Overview

## System Goals

- Strong consistency for reads and writes
- Predictable failure recovery semantics
- Clear module boundaries with clean architecture
- Production-friendly operational surfaces

## High-Level Request Flow

1. A client write is accepted by the current Raft leader.
2. The leader appends the command to the replicated log.
3. The command is replicated to followers over gRPC.
4. Once committed by quorum, the command is applied to the storage engine.
5. The storage engine persists through WAL, memtable, and eventual SSTable compaction.
6. Metrics, structured logs, and health signals are emitted along the path.

## Module Interaction

- `raft-core` owns consensus semantics and replicated-log boundaries.
- `networking-grpc` owns transport contracts and asynchronous RPC execution.
- `storage-engine` owns local durability and read/write path persistence concerns.
- `observability` owns operational signals and tracing hooks.
- `chaos-testing` owns adversarial test controls.
- `integration-tests` owns cluster-level verification of safety and recovery.

## Concurrency Model

Java 21 virtual threads are the default execution model for blocking orchestration boundaries such as RPC fan-out, storage coordination, and integration-test harness workflows. Internal lock discipline and bounded backpressure remain explicit design concerns even when virtual threads reduce thread-management cost.

