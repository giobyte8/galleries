# Scanner

## Scan behavior

1. `ScanRequestsListener` receives a RabbitMQ request. `ScanService` rejects
   unregistered directories and those already marked `SCAN_IN_PROGRESS`.
2. `LocalMediaScanner` discovers files and classifies images and videos as new,
   updated, or unchanged. It compares file size and last modified time from
   `FingerprintService` with stored values, rather than hashing file contents.
   A request with `refreshMetadata: true` also extracts metadata for images with
   matching fingerprints, including in recursively scanned directories. Videos
   retain their normal scan behavior.
3. `ScanEventsHub` dispatches discovery and lifecycle events. Listeners update
   storage, metrics, and scan statistics, run directory post-processors, and
   request thumbnail work asynchronously.
4. `GalleriesScanEventsListener` marks existing children `VERIFYING` at the
   start of each directory scan. On completion, it removes missing records and
   requests thumbnail deletion. Directory failures are marked `SCAN_FAILED`.

Preserve these behaviors and the `DirStatus` and `MediaFileStatus` transitions
unless a change is requested. `ScanContext` holds the request and its `Stats`;
`StatsScanEventsListener` persists the statistics on scan completion.

When a refresh changes an image's effective metadata, the scanner emits
`onImgRefreshedMetadata`. The image is still counted as unchanged by
fingerprint, and `imgRefreshedMetadata` counts metadata-refresh events. The
gallery listener
saves the image without requesting thumbnail work. The counter follows the same
event handling as other statistics; it is not a separate save confirmation.
The existing metadata setter behavior is retained, including preserving a GPS
coordinate if extraction returns no value for it. If refresh extraction fails,
the scanner logs the error and marks the existing image found with its previous
metadata. A later refresh request is needed to retry it.

The admin's **Scan now** dropdown offers **Scan & refresh metadata**. The manual
`scripts/request_scan.sh --refresh-metadata` option requests the same behavior.
Requests that omit the flag default to `false`; deploy consumers before
producers that send the new field. Forced extraction can be expensive on large
galleries.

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
