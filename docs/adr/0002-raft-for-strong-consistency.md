# ADR 0002: Use Raft As The Consensus Algorithm

## Status

Accepted

## Context

IronVault must provide strong consistency, understandable failure semantics, and a design that is credible for production operations and interviews.

## Decision

Adopt Raft for:

- Leader election
- Heartbeats
- Log replication
- Commit advancement
- Snapshot installation
- Dynamic membership changes

## Consequences

- Provides a well-understood, operationally approachable consensus model
- Aligns naturally with a replicated log over a key-value state machine
- Requires careful work later on around timing, persistence, and membership transitions

