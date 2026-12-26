# ADR 0001: Use A Maven Multi-Module Monorepo

## Status

Accepted

## Context

IronVault spans consensus, storage, networking, observability, chaos engineering, and integration testing. These concerns evolve at different cadences but must remain tightly versioned.

## Decision

Use a single Maven multi-module repository with a parent POM that enforces:

- Java 21 baseline
- Shared dependency management
- Shared test tooling
- Shared style and validation rules

## Consequences

- Enables consistent builds and version alignment across modules
- Makes cross-module refactors easier during early architecture phases
- Keeps implementation details isolated while sharing build conventions

