package me.giobyte8.galleries.persistence.models;

import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import me.giobyte8.galleries.models.MediaFormat;
import me.giobyte8.galleries.models.CaptureDateTimeSource;
import me.giobyte8.galleries.scanner.dto.MFMetadata;
import org.springframework.data.annotation.Version;
import org.springframework.data.neo4j.core.schema.Id;
import org.springframework.data.neo4j.core.schema.Node;
import org.springframework.data.neo4j.core.schema.Relationship;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.Objects;

@Data
@Builder
@Node
@EqualsAndHashCode(exclude = "original")
@ToString(exclude = "original")
public class Image {

    @Id
    private String path;

    @Version
    private Long version;

    private Long fileSize;

    private Instant lastModified;

    /// Represents the date and time when this Image was captured
    /// at the timezone where it was captured.
    private ZonedDateTime captureDateTime;

    /// Represents the instant in time when this Image was captured
    /// Useful for querying and sorting
    private Instant captureInstant;

    /// The capture date-time value as read from metadata or the filename,
    /// without any parsing or timezone conversion.
    private String rawCaptureDateTime;

    /// Identifies whether the capture date-time came from metadata or the
    /// filename. May be null for older records or when no date was found.
    private CaptureDateTimeSource captureDateTimeSource;

    private Double gpsLatitude;
    private Double gpsLongitude;

    private String cameraMaker;
    private String cameraModel;

    @Builder.Default
    private MediaFileStatus status = MediaFileStatus.AVAILABLE;

    @Builder.Default
    private MediaFormat format = MediaFormat.Unknown;

    @Relationship(
            type = "EDITS",
            direction = Relationship.Direction.OUTGOING
    )
    private Image original;

    /** Returns metadata in the representation stored for an image. */
    public MFMetadata getMetadata() {
        return MFMetadata.builder()
                .captureDateTime(captureDateTime == null
                        ? null

                        // Persistence keeps the offset, but not the region-based zone ID.
                        : captureDateTime.withFixedOffsetZone()
                )
                .rawCaptureDateTime(rawCaptureDateTime)
                .captureDateTimeSource(captureDateTimeSource)
                .gpsLatitude(gpsLatitude == null ? null
                        : BigDecimal.valueOf(gpsLatitude))
                .gpsLongitude(gpsLongitude == null ? null
                        : BigDecimal.valueOf(gpsLongitude))
                .camMaker(cameraMaker)
                .camModel(cameraModel)
                .format(format)
                .build();
    }

    public void setMetadata(MFMetadata meta) {
        cameraMaker = meta.getCamMaker();
        cameraModel = meta.getCamModel();

        if (Objects.nonNull(meta.getGpsLatitude())) {
            gpsLatitude = meta.getGpsLatitude().doubleValue();
        }

        if (Objects.nonNull(meta.getGpsLongitude())) {
            gpsLongitude = meta.getGpsLongitude().doubleValue();
        }

        captureDateTime = meta.getCaptureDateTime();
        rawCaptureDateTime = meta.getRawCaptureDateTime();
        captureDateTimeSource = meta.getCaptureDateTimeSource();

        if (Objects.nonNull(captureDateTime)) {
            captureInstant = captureDateTime.toInstant();
        } else {
            captureInstant = null;
        }

        format = meta.getFormat();
    }
}
