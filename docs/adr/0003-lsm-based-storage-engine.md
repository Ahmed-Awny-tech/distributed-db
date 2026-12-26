# ADR 0003: Use An LSM-Inspired Storage Engine

## Status

Accepted

## Context

The storage layer must support high write throughput, crash recovery, tombstones, bloom-filter-assisted reads, and compaction-friendly persistence.

## Decision

Build the storage engine around:

- Write-ahead logging
- In-memory memtables backed by `ConcurrentSkipListMap`
- Immutable SSTables
- Bloom filters
- Levelled compaction
- Tombstones and recovery workflows

## Consequences

- Write path remains sequential and recovery-friendly
- Read amplification must be controlled through compaction and filters
- Compaction strategy becomes a major correctness and performance concern later

