# Benchmark Plan

This document tracks the benchmark methodology IronVault should use before publishing performance claims in the README.

## Principles

- Publish methodology before publishing numbers.
- Pin Java, Maven, operating system, CPU, memory, disk type, and JVM flags.
- Separate local storage benchmarks from replicated Raft benchmarks.
- Report latency percentiles, not only throughput.
- Include dataset size, key/value size, read/write ratio, compaction configuration, and warm-up time.
- Mark every result as local, single-node, or replicated cluster.

## Metrics to Publish

| Area | Metrics |
| --- | --- |
| Storage writes | ops/sec, p50/p95/p99 latency, WAL bytes/sec, flush count |
| Storage reads | ops/sec, p50/p95/p99 latency, bloom-filter rejection rate, SSTables touched per read |
| WAL recovery | replayed records/sec, recovery time by WAL size, corrupted-record handling |
| SSTables | lookup latency by table count, sparse-index hit behavior, bloom-filter false-positive rate |
| Compaction | bytes compacted/sec, write amplification, space amplification, tombstones reclaimed |
| Raft | leader election time, append-to-commit latency, follower catch-up time, snapshot install time |
| Chaos | unavailable window, recovery time, successful commits after healing, data divergence checks |

## Placeholder Result Tables

### Storage Engine

| Workload | Dataset | Throughput | p50 | p95 | p99 | Notes |
| --- | --- | --- | --- | --- | --- | --- |
| Sequential writes | Not published yet | Not published yet | Not published yet | Not published yet | Not published yet | Pending JMH harness |
| Random point reads | Not published yet | Not published yet | Not published yet | Not published yet | Not published yet | Pending JMH harness |
| Mixed 80/20 read/write | Not published yet | Not published yet | Not published yet | Not published yet | Not published yet | Pending workload driver |

### Raft Cluster

| Topology | Workload | Commit latency p50 | Commit latency p95 | Failover time | Notes |
| --- | --- | --- | --- | --- | --- |
| 3 nodes | Not published yet | Not published yet | Not published yet | Not published yet | Pending runnable node |
| 5 nodes | Not published yet | Not published yet | Not published yet | Not published yet | Future scalability target |

## Benchmark Commands

Storage example:

```bash
mvn -pl storage-engine test-compile exec:java \
  -Dexec.mainClass=com.example.ironvault.storage.benchmark.StorageEngineBenchmarkExample \
  -Dexec.args=50000
```

Raft example:

```bash
mvn -pl raft-core test-compile exec:java \
  -Dexec.mainClass=com.example.ironvault.raft.benchmark.RaftBenchmarkExample
```

## Next Work

- Add JMH modules for WAL append, WAL replay, SSTable lookup, bloom filters, memtable writes, and compaction.
- Add an end-to-end workload driver after the packaged node runtime exists.
- Export benchmark results as CSV and generate charts under `docs/assets/benchmarks/`.
- Track benchmark regressions in CI only after the suite is stable and not noisy.
