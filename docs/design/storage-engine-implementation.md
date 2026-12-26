# Storage Engine Implementation Notes

## Overview

The IronVault storage engine is implemented as a lock-coordinated LSM tree:

- Writes are appended to a CRC-protected WAL before becoming visible.
- A concurrent memtable stores the latest key version in memory using `ConcurrentSkipListMap`.
- Flushes create immutable SSTables that embed:
  - Sorted key/value records
  - A sparse index for targeted scanning
  - A persisted bloom filter for negative lookups
- Levelled compaction merges SSTables into deeper levels and can purge bottom-level tombstones.

## Thread Safety

- The engine uses `ReentrantReadWriteLock` for cross-structure consistency.
- Point reads take the read lock and consult the memtable first, then SSTables.
- Writes, recovery, flushes, and compaction take the write lock so WAL, memtable, and SSTable registry updates remain atomic.
- `ConcurrentSkipListMap` keeps the memtable safe for concurrent access even though higher-level ordering is still coordinated by the engine lock.

## WAL Format

Each WAL batch is encoded as:

1. Batch header: magic, version, payload length, CRC32C
2. Batch payload:
   - record count
   - repeated records with sequence number, tombstone flag, key length, value length, key bytes, and value bytes

Crash recovery replays the WAL in append order and restores the memtable exactly as it existed before shutdown.

## SSTable Format

Each SSTable file contains:

1. Fixed header
2. Sorted data records
3. Metadata block
4. Sparse-index block
5. Bloom-filter block
6. Fixed footer with section offsets

`SSTableReader` uses the bloom filter to reject most negative lookups, then uses the sparse index to jump near the target key and scan forward.

## Compaction

- Level 0 compaction triggers when SSTable count crosses the configured threshold.
- The planner selects all level-0 tables and overlapping next-level tables.
- The compactor resolves conflicts by keeping the highest sequence number for each key.
- Tombstones can be dropped only at the bottom-most level, preventing resurrection from older files.

## Direct Byte Buffers

Direct buffers are used on the file IO path for:

- WAL batch headers
- SSTable headers and footers
- SSTable record writes and fixed-size record reads

This keeps the code aligned with production-style `FileChannel` usage without overcomplicating buffer lifecycle management.

