# distributedDB

![Java 21](https://img.shields.io/badge/Java-21-007396?style=for-the-badge)
![Maven](https://img.shields.io/badge/Build-Maven-C71A36?style=for-the-badge)
![CI](https://img.shields.io/badge/CI-GitHub%20Actions-blue?style=for-the-badge)
![License](https://img.shields.io/badge/License-MIT-green?style=for-the-badge)
![Raft](https://img.shields.io/badge/Consensus-Raft-0052CC?style=for-the-badge)
![LSM Tree](https://img.shields.io/badge/Storage-LSM--Tree-2E7D32?style=for-the-badge)

> A Java 21 foundation for a strongly consistent distributed key-value store—built around Raft consensus, an LSM storage engine, gRPC transport adapters, observability boundaries, and chaos-testing scaffolding.

`distributedDB` is a modular systems project that isolates consensus, local storage, transport, observability, and failure testing behind explicit interfaces so each subsystem can be reasoned about and tested independently.

> [!IMPORTANT]
> **Current State:** This repository is not yet a packaged production server. It contains the core modules, test scaffolding, and target deployment topology, while the runnable node process is still in progress.

---

## Architecture & Repository Layout

### System Diagram

```mermaid
flowchart TB
  client[Client / Benchmark Driver]
  raft[raft-core<br/>Raft state machine]
  storage[storage-engine<br/>WAL, memtable, SSTables]
  net[networking-grpc<br/>Protobuf + gRPC]
  obs[observability<br/>Metrics, health, logs]
  chaos[chaos-testing<br/>Fault injection]
  tests[integration-tests<br/>Cluster verification]

  client --> raft
  raft --> storage
  raft <--> net
  raft --> obs
  storage --> obs
  chaos --> raft
  chaos --> net
  tests --> chaos
```

### Module Structure

```text
distributedDB/
├── raft-core/          # Raft domain model, node implementation, consensus tests
├── storage-engine/     # WAL, memtable, SSTables, bloom filters, compaction
├── networking-grpc/    # Protobuf contracts and gRPC transport adapters
├── observability/      # Metrics, health, telemetry, structured logging ports
├── chaos-testing/      # Fault injection and recovery validation primitives
├── integration-tests/  # Cross-module cluster-level verification
├── docs/               # Design docs, ADRs, roadmap, benchmarks, showcase plan
├── docker-compose.yml  # Local topology scaffold
└── pom.xml             # Multi-module Maven build
```

### How It Works

**Write & Replication Flow**
1. A client write reaches the Raft leader.
2. The leader appends the command to the replicated log and replicates it to a quorum.
3. Once committed, the command is applied in log order.
4. The storage engine persists the write through WAL, memtable, SSTable flush, and compaction.
5. Observability hooks emit metrics, health, and structured logs along the path.

**Storage Path Mechanics**
- **Durability first:** Writes append to the WAL before mutating in-memory state.
- **Read path:** Lookups check the memtable first, then SSTables, using bloom filters and sparse indexes to skip unnecessary scans.
- **Deletes:** Tombstones preserve delete semantics until compaction can safely discard older versions.

**Runtime Design Notes**
- Java 21 virtual threads handle orchestration boundaries.
- Shared mutable state relies on explicit locking where correctness requires it.
- gRPC/protobuf stays confined to the transport boundary, keeping consensus transport-agnostic.

---

## Getting Started

### Prerequisites
- **Java 21+**
- **Maven 3.9+**
- **Docker** *(optional; only needed for the topology scaffold and Prometheus)*

### Common Commands

| Task | Command |
| --- | --- |
| Full build & verification | `mvn clean verify` |
| Run all tests | `mvn test` |
| Test a specific module | `mvn -pl raft-core test`<br/>`mvn -pl storage-engine test`<br/>`mvn -pl networking-grpc test`<br/>`mvn -pl chaos-testing test` |
| Check code formatting | `mvn spotless:check` |
| Generate gRPC sources | `mvn -pl networking-grpc generate-sources` |

### Local Topology Scaffold

The `docker-compose.yml` file provides a topology scaffold for the intended three-node deployment plus Prometheus. It does not start a functional `distributedDB` server yet.

```bash
docker compose up
docker compose down
```

---

## Implementation Status & Roadmap

### What Exists Today

| Area | Status | Notes | Deep Dive |
| --- | --- | --- | --- |
| **Consensus** | Implemented in-process | Leader election, AppendEntries, snapshots, membership APIs, and test-friendly state machines | [`raft-core.md`](docs/design/raft-core.md), [`raft-core-state-machines.md`](docs/design/raft-core-state-machines.md) |
| **Storage** | Implemented | WAL-backed LSM engine with memtable, SSTables, bloom filters, sparse index, tombstones, recovery, and compaction | [`storage-engine.md`](docs/design/storage-engine.md), [`storage-engine-implementation.md`](docs/design/storage-engine-implementation.md) |
| **Transport** | Implemented | Protobuf contracts and gRPC adapters for Raft RPCs | [`networking-grpc.md`](docs/design/networking-grpc.md) |
| **Observability** | Implemented as a boundary | Metrics, health, telemetry, and structured logging ports with Prometheus config | [`observability.md`](docs/design/observability.md) |
| **Reliability** | Implemented as scaffolding | Fault-injection and recovery-validation primitives | [`testing-strategy.md`](docs/design/testing-strategy.md) |
| **Integration** | Implemented | Cross-module cluster foundation tests | [`testing-strategy.md`](docs/design/testing-strategy.md) |

### Still In Progress

| Area | Status | Why It Matters |
| --- | --- | --- |
| **Packaged node runtime** | Planned | Wires client API, Raft, storage, gRPC, and metrics into one executable node |
| **Persistent Raft metadata** | Planned | Makes term, vote, and log state durable across restarts |
| **Benchmark publication** | Planned | Adds repeatable numbers with fixed hardware and dataset assumptions |
| **Production dashboards and alerts** | Planned | Turns observability boundaries into operational signals |
| **Kubernetes manifests** | Planned | Follows after the local runtime stabilizes |

### Roadmap Horizons

| Horizon | Focus Areas |
| --- | --- |
| **Near term** | Packaged node runtime, client API wiring, metrics endpoint, durable Raft state |
| **Reliability** | Linearizability tests, crash/restart tests, reusable chaos scenarios |
| **Performance** | JMH suites, benchmark dashboards, compaction and Raft latency measurement |
| **Operations** | Grafana dashboards, alert rules, health probes, graceful drain, Kubernetes manifests |
| **Scalability** | Read-index or lease reads, backpressure, range scans, compaction throttling |

---

## At a Glance: Project Highlights

- **Strong-consistency foundation:** Replicated key-value store built with Raft leader election, quorum commit, snapshots, and membership APIs.
- **Storage & durability depth:** WAL recovery, memtable, SSTables, bloom filters, sparse indexes, tombstones, and compaction using binary file formats.
- **Clean architecture & tradeoffs:** Explicit module ownership with replaceable ports; in-memory test doubles today, persistent infrastructure adapters planned.
- **Modern tooling:** Java 21 concurrency, Maven multi-module build, gRPC/protobuf transport, and chaos-testing primitives.
- **Transparent scope:** Honest implementation status and a clear roadmap—built as a strong signal for infrastructure, storage, and distributed-systems roles.

---

## Documentation & Showcase

### Design & Planning Docs

| Topic | File |
| --- | --- |
| System overview | [`docs/design/overview.md`](docs/design/overview.md) |
| Raft design | [`docs/design/raft-core.md`](docs/design/raft-core.md) |
| Storage design | [`docs/design/storage-engine.md`](docs/design/storage-engine.md) |
| Storage implementation | [`docs/design/storage-engine-implementation.md`](docs/design/storage-engine-implementation.md) |
| Networking | [`docs/design/networking-grpc.md`](docs/design/networking-grpc.md) |
| Observability | [`docs/design/observability.md`](docs/design/observability.md) |
| Testing strategy | [`docs/design/testing-strategy.md`](docs/design/testing-strategy.md) |
| Benchmarks | [`docs/benchmarks.md`](docs/benchmarks.md) |
| Showcase assets | [`docs/showcase-assets.md`](docs/showcase-assets.md) |
| Roadmap | [`docs/roadmap.md`](docs/roadmap.md) |
| Backlog | [`docs/github-issues-backlog.md`](docs/github-issues-backlog.md) |

### Planned Landing-Page Showcase Assets

Track details and source notes in [`docs/showcase-assets.md`](docs/showcase-assets.md):

| Asset | Purpose |
| --- | --- |
| Architecture image | Fast visual summary of the module layout |
| Three-node cluster diagram | Shows client, Raft, storage, and Prometheus flow |
| Raft election timeline | Explains leader election and failover behavior |
| Storage benchmark graph | Demonstrates write, read, and compaction behavior |
| Build verification GIF | Shows `mvn clean verify` passing end to end |
| Prometheus / Grafana screenshots | Prove the operational surface once metrics are wired |

---

## Contributing

The highest-impact contributions move `distributedDB` from subsystem foundation to a runnable database:

- Persistent Raft log and term-store adapters
- Runnable node packaging and CLI configuration
- JMH benchmark suites
- Grafana dashboard JSON after metrics are wired
- Linearizability and crash/restart tests

Before opening a pull request, ensure verification and formatting pass:

```bash
mvn clean verify
mvn spotless:check
```