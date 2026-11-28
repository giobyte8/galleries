package me.giobyte8.galleries.persistence.models;

import me.giobyte8.galleries.models.MediaFormat;
import me.giobyte8.galleries.scanner.dto.MFMetadata;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.ZonedDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class ImageMetadataTests {

    @Test
    void snapshotReflectsEffectiveMetadataInPersistedRepresentation() {
        var image = Image.builder()
                .gpsLatitude(1.0)
                .gpsLongitude(2.0)
                .cameraMaker("Camera")
                .captureDateTime(ZonedDateTime.parse(
                        "2024-01-01T10:00:00+01:00"))
                .format(MediaFormat.Jpeg)
                .build();
        var before = image.getMetadata();

        image.setMetadata(MFMetadata.builder()
                .gpsLatitude(new BigDecimal("1.00"))
                .camMaker("Camera")
                .captureDateTime(ZonedDateTime.parse(
                        "2024-01-01T10:00:00+01:00[Europe/Paris]"))
                .format(MediaFormat.Jpeg)
                .build());

        assertThat(image.getMetadata()).isEqualTo(before);
        assertThat(image.getGpsLongitude()).isEqualTo(2.0);
    }
}
