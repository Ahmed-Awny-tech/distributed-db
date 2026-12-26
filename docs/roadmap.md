# distributedDB Development Roadmap

## Milestone 0: Repository Foundation

- Establish module structure
- Define contracts and package boundaries
- Add build, CI, ADRs, and local-cluster scaffolding

## Milestone 1: Raft Core State Machine

- Persistent term and vote model
- Election timeout and leader election flow
- Heartbeat scheduling
- In-memory replicated log

## Milestone 2: Durable Storage Engine

- WAL record format
- Memtable implementation
- Recovery bootstrap
- SSTable writer and reader contracts

## Milestone 3: Transport And Replication

- gRPC server and client adapters
- CompletableFuture-based quorum replication
- Snapshot streaming primitives

## Milestone 4: End-To-End Consistency

- Apply committed log entries to storage engine
- Linearizable read strategy
- Failure recovery workflows

## Milestone 5: Operational Hardening

- Prometheus dashboards
- Structured logging schema
- Health and readiness endpoints
- Chaos test harness

## Milestone 6: Production Readiness

- Benchmarking
- Capacity and durability tuning
- Security and authentication layers
- Deployment packaging

