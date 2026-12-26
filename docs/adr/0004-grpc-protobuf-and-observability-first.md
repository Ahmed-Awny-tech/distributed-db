# ADR 0004: Use gRPC, Protocol Buffers, And Observability Hooks From Day One

## Status

Accepted

## Context

Distributed systems are difficult to evolve once networking and observability are bolted on after core logic.

## Decision

- Use Protocol Buffers to define cluster RPC contracts
- Use gRPC for inter-node communication
- Reserve dedicated observability contracts for metrics, health, tracing, and structured logs

## Consequences

- API contracts become explicit and testable early
- Networking can evolve independently from consensus logic
- Operational instrumentation is designed in rather than retrofitted

