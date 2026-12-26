# Storage Engine Design

## Responsibilities

- WAL append and sync discipline
- Mutable memtable management
- Immutable SSTable metadata and lifecycle
- Bloom-filter-assisted read path
- Tombstone retention and compaction
- Crash recovery

## Write Path

1. Append write batch to WAL
2. Optionally sync according to durability policy
3. Apply batch to active memtable
4. Flush memtable to SSTable when thresholds are crossed
5. Schedule compaction based on level pressure

## Read Path

1. Check mutable and immutable memtables
2. Consult bloom filters before touching candidate SSTables
3. Merge latest visible version while honoring tombstones

## Risks To Handle Later

- Sequence-number ordering
- Compaction correctness
- SSTable block format choices
- Recovery idempotence

