package me.giobyte8.galleries.scanner.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import me.giobyte8.galleries.models.MediaFormat;
import me.giobyte8.galleries.scanner.metadata.dto.CaptureDateTimeSource;

import java.math.BigDecimal;
import java.time.ZonedDateTime;

@Builder
@NoArgsConstructor
@AllArgsConstructor
@Data
public class MFMetadata {

    /**
     * Represents the datetime and timezone at which the media was captured
     */
    private ZonedDateTime captureDateTime;

    /**
     * Capture date-time value as returned by the metadata reader, or the
     * filename when a date-time was inferred from it. No additional
     * conversion nor parsing is applied.
     * <p>
     * This value usually represents date and time in the local timezone where
     * the photo/video was captured.
     */
    private String rawCaptureDateTime;

    private CaptureDateTimeSource captureDateTimeSource;


    private BigDecimal gpsLatitude;
    private BigDecimal gpsLongitude;

    private String camMaker;
    private String camModel;

    private MediaFormat format;
}
