# Release Checklist

Use this checklist before tagging a public release.

## Code

- `mvn clean verify` passes.
- `mvn spotless:check` passes.
- `mvn checkstyle:check` passes.
- No new TODO or placeholder text remains in public-facing docs.
- Public APIs have JavaDoc where they are part of the exported surface.

## Repository Hygiene

- `LICENSE` is present and correct.
- `CONTRIBUTING.md`, `CODE_OF_CONDUCT.md`, `SECURITY.md`, and `CHANGELOG.md` are present.
- `.gitignore` excludes build output and local IDE files.
- GitHub issue and pull request templates are present.

## Public Presentation

- README badges render correctly.
- README links to docs resolve.
- Repository description is concise and accurate.
- Topics reflect Raft, storage, Java, and distributed systems.
- Release notes summarize the user-visible changes.
