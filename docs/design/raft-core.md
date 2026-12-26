# Raft Core Design

## Responsibilities

- Election timeouts and leader election
- Heartbeat scheduling
- Replicated log coordination
- Commit index advancement
- Snapshot lifecycle
- Membership change workflows

## Key Domain Concepts

- `NodeId`
- `TermState`
- `LogEntry`
- `ClusterMembership`
- `SnapshotDescriptor`

## Planned Extension Points

- Persistent term and vote storage
- Pluggable election clock for deterministic testing
- Transport abstraction for production and in-memory test adapters
- Snapshot persistence and chunk streaming

## Safety Notes

- All state transitions should be modeled to preserve Raft invariants
- Membership change implementation should support joint consensus rather than naive replacement
- Commit advancement must separate replicated and applied indexes

## Implementation Notes

- `DefaultRaftNode` is a thread-safe core implementation using `ReentrantReadWriteLock`.
- Election and heartbeat work are scheduled on a single timer thread, while RPC fan-out uses virtual threads.
- Persistent seams are modeled by `PersistentTermStore`, `RaftLogStore`, `SnapshotStore`, and `StateMachine`.
- The current implementation supports replicated membership changes with learner-first promotion.
- State-machine diagrams are documented in [docs/design/raft-core-state-machines.md](raft-core-state-machines.md).

