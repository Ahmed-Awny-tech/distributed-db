# Observability Design

## Responsibilities

- Micrometer metrics definitions
- Prometheus scraping integration
- Structured log event vocabulary
- Health indicators
- Distributed tracing extension points

## Initial Metric Families

- Raft election counters and term gauges
- Replication latency histograms
- WAL append and fsync latency
- Memtable flush duration
- Compaction queue depth
- RPC success, failure, and timeout counts

## Logging Principles

- Use event-oriented structured logs
- Include node id, term, request id, and peer id where relevant
- Avoid high-cardinality field explosions

