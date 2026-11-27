# Galleries agent guide

Galleries indexes local images and videos, exposes a browsing API and admin UI,
and processes RabbitMQ scan requests, including scheduled scans.

## Navigate

- Architecture: `docs/architecture.md`.
- Setup, tests, and image builds: `docs/development.md`.
- Before changing scan intake, discovery, reconciliation, events, or stats, read
  `docs/scanner.md`.
- Feature history and requirements: `.github/specs/` (specs may be historical).

Verify documentation against the current code and `build.gradle`. When a
documented behavior or contract changes, update its guide in the same change.

## Boundaries

- Keep `api` and `admin.controllers` focused on transport; use services for
  orchestration and repositories for persistence. Keep storage-specific query
  details in the persistence layer and API docs backend-agnostic unless needed.
- Keep filesystem discovery in `LocalMediaScanner` and scan side effects in
  listeners behind `ScanEventsHub`. Prefer existing interfaces such as
  `MediaScanner`, `MediaMetaExtractor`, and `ThumbnailsService`.
- Follow nearby Spring conventions: constructor injection, records for simple
  DTOs, Lombok where established, and the project's `dto.Page.from(...)` for API
  pagination. Keep lines within 80 characters.
- Preserve AMQP queue/property names and `ScanRequest`/`ThumbnailsRequest`
  payloads unless a contract change is requested. Configure scanner settings
  through `galleries.scanner.*` and its properties classes.

## Safety

- Inspect databases read-only by default. Ask for explicit confirmation before
  database writes or resets outside isolated tests; `scripts/dev_data_reset.sh`
  deletes development data.
- Keep credentials and local `.env` values out of logs, output, and commits.
  Preserve existing user data and unrelated changes.

## Verification

Add or update tests for changed behavior; cover query changes with integration
tests. Run both suites for major scanner or persistence changes. See
`docs/development.md` for commands and prerequisites. Report checks not run or
blocked.

## Agent skills

### Issue tracker

Issues and specs live in local Markdown files. See
`docs/agents/issue-tracker.md`.

### Triage labels

Triage uses the five default roles. See `docs/agents/triage-labels.md`.

### Domain docs

This is a single-context repo. See `docs/agents/domain.md`.
