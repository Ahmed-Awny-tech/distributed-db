# Contributing

distributedDB is an active infrastructure project. Contributions should improve correctness, testability, operational clarity, or documentation quality.

## Good First Areas

| Area | Examples |
| --- | --- |
| Storage | JMH benchmarks, compaction tests, range-scan design, recovery edge cases |
| Raft | Persistent log adapter, term-store adapter, linearizability tests, snapshot transfer tests |
| Runtime | Packaged node process, CLI config, graceful shutdown, health endpoint |
| Observability | Metric names, Prometheus exporter wiring, Grafana dashboard JSON |
| Documentation | Diagrams, walkthroughs, benchmark methodology, failure-mode explanations |

## Development Workflow

1. Keep changes focused on one module or one cross-module behavior.
2. Add or update tests when behavior changes.
3. Avoid unsupported claims in docs; mark incomplete work as planned.
4. Run the verification commands before opening a PR.

```bash
mvn clean verify
mvn spotless:check
```

## Review Expectations

Pull requests should explain:

- What behavior changed.
- Why the change is needed.
- How correctness was validated.
- What remains out of scope.

For distributed-systems changes, include the failure mode being handled. For storage changes, include the recovery and compaction implications.
