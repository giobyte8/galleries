package me.giobyte8.galleries.scanner.dto;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Represents a request to scan a specific path at a given time.
 *
 * @param id          Unique identifier for the scan request.
 * @param path        The base path to be scanned.
 * @param requestedAt The timestamp when the scan was requested.
 * @param refreshMetadata Whether to refresh unchanged images' metadata.
 */
public record ScanRequest(
        UUID id,
        String path,
        LocalDateTime requestedAt,
        Boolean refreshMetadata
) {
    public ScanRequest {
        // Old queued messages have no refreshMetadata property.
        refreshMetadata = Boolean.TRUE.equals(refreshMetadata);
    }

    public ScanRequest(UUID id, String path, LocalDateTime requestedAt) {
        this(id, path, requestedAt, false);
    }
}
