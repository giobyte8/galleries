package me.giobyte8.galleries.dto;

import me.giobyte8.galleries.models.MediaFormat;
import me.giobyte8.galleries.persistence.models.MediaFileStatus;
import me.giobyte8.galleries.scanner.metadata.dto.CaptureDateTimeSource;

import java.time.Instant;
import java.time.ZonedDateTime;

public record MediaItemDto(
        String path,
        Long version,
        Long fileSize,
        ZonedDateTime captureDateTime,
        Instant captureInstant,
        String rawCaptureDateTime,
        CaptureDateTimeSource captureDateTimeSource,
        Instant lastModified,
        Double gpsLatitude,
        Double gpsLongitude,
        String cameraMaker,
        String cameraModel,
        MediaFileStatus status,
        String mediaType,
        MediaFormat format
) {
}
