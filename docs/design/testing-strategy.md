# Testing Strategy

## Unit Tests

- Domain record contracts
- Election and replication state machines
- WAL and compaction planners
- Observability event emission

## Integration Tests

- Three-node and five-node cluster scenarios
- Leader failover correctness
- Recovery after crash/restart
- Snapshot catch-up of lagging followers
- Dynamic membership transitions

## Chaos Tests

- Packet delay and drop injection
- Network partitions
- Crash and restart orchestration
- Multi-fault recovery scenarios

## Quality Gates

- `mvn test` for fast feedback
- `mvn verify` for full module verification
- CI formatting and style validation

