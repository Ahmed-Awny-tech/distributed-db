# Showcase Asset Plan

This document lists diagrams, screenshots, GIFs, and benchmark graphics that would make distributedDB easier to evaluate from the GitHub landing page.

## Additional Diagrams to Create

| Diagram                    | Purpose                                                                                            |
| -------------------------- | -------------------------------------------------------------------------------------------------- |
| Raft election timeline     | Show follower timeout, candidate vote requests, majority election, and heartbeat stabilization.    |
| Raft replication timeline  | Show leader append, follower replication, quorum commit, and state-machine apply.                  |
| LSM storage layout         | Show WAL, memtable, level-0 SSTables, lower levels, bloom filters, sparse indexes, and compaction. |
| Crash recovery flow        | Show restart, SSTable loading, WAL replay, sequence-number restoration, and readiness.             |
| Chaos testing model        | Show fault injector, cluster simulator, recovery validator, and metrics reporter.                  |
| Target deployment topology | Show three nodes, gRPC traffic, client API, Prometheus, persistent volumes, and future Grafana.    |

## Screenshots and GIFs to Record

| Asset | What to capture |
| --- | --- |
| Build verification GIF | `mvn clean verify` completing successfully. |
| Storage benchmark GIF | Running the storage benchmark with throughput output. |
| Raft failover GIF | Future runnable cluster electing a new leader after one node stops. |
| Prometheus screenshot | Targets page with all node endpoints healthy after runtime metrics are wired. |
| Grafana dashboard screenshot | Commit latency, append rate, WAL size, compaction activity, and node health. |
| Cluster topology screenshot | Docker Compose or future Kubernetes view of all nodes and monitoring services. |

## Benchmark Graphs to Publish

| Graph | Axes |
| --- | --- |
| Storage write throughput | operations/sec by memtable flush threshold |
| Point-read latency | p50/p95/p99 by SSTable count |
| Bloom-filter effectiveness | false-positive rate and skipped SSTables by filter size |
| WAL replay time | recovery seconds by WAL size |
| Compaction cost | bytes compacted/sec and write amplification over time |
| Raft commit latency | p50/p95/p99 by cluster size and network delay |
| Failover recovery | unavailable window by failure type |

## Documentation Files to Add

| File | Purpose |
| --- | --- |
| `docs/design/runtime-node.md` | Explain the packaged server process once implemented. |
| `docs/design/client-api.md` | Define client request semantics, errors, redirects, and consistency modes. |
| `docs/design/persistent-raft-log.md` | Specify durable Raft metadata and log layout. |
| `docs/operations/docker.md` | Document local Docker deployment after the runtime exists. |
| `docs/operations/kubernetes.md` | Track future StatefulSet, probes, volumes, and disruption budgets. |
| `docs/operations/monitoring.md` | Define metric names, alerts, dashboards, and SLO-style signals. |
| `docs/testing/linearizability.md` | Document the linearizability test approach and failure matrix. |
| `docs/benchmarks/results.md` | Publish repeatable benchmark results with hardware and JVM details. |
