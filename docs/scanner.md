# Scanner

## Scan behavior

1. `ScanRequestsListener` receives a RabbitMQ request. `ScanService` rejects
   unregistered directories and those already marked `SCAN_IN_PROGRESS`.
2. `LocalMediaScanner` discovers files and classifies images and videos as new,
   updated, or unchanged. It compares file size and last modified time from
   `FingerprintService` with stored values, rather than hashing file contents.
3. `ScanEventsHub` dispatches discovery and lifecycle events. Listeners update
   storage, metrics, and scan statistics, run directory post-processors, and
   request thumbnail work asynchronously.
4. `GalleriesScanEventsListener` marks existing children `VERIFYING` at the
   start of each directory scan. On completion, it removes missing records and
   requests thumbnail deletion. Directory failures are marked `SCAN_FAILED`.

Preserve these behaviors and the `DirStatus` and `MediaFileStatus` transitions
unless a change is requested. `ScanStatsContext` holds per-request counters;
`StatsScanEventsListener` persists them on scan completion.

## Changing scan events

Keep discovery in the scanner and side effects in listeners. When adding or
changing events, update `ScanEventsListener`, `ScanEventsHub`, affected
listeners, and tests for both discovery and side effects. Run the unit and
integration suites for major scan changes; see [Development](development.md).

## Known limitations

- The hub does not fan out image or video not-found callbacks, so listeners
  cannot count those events through the hub. Reconciliation deletes missing
  records directly; a retention policy is undecided.
- `ScanRequestsListener` catches and logs exceptions without rethrowing, so
  broker retry or dead-letter handling may not see processing failures.
  `ScanScheduler` instead rethrows AMQP publish failures for JobRunr retries.
- `ScanRequestsListenerTest` contains commented-out tests. Metadata extraction
  can launch ExifTool per file, which may affect large scan performance.
