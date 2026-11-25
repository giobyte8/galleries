package me.giobyte8.galleries.scanner.metadata.reader.accessor;

import me.giobyte8.galleries.models.MediaFormat;
import me.giobyte8.galleries.scanner.dto.MFMetadata;
import me.giobyte8.galleries.scanner.metadata.dto.GpsCoordinates;
import me.giobyte8.galleries.scanner.metadata.dto.MediaDateTime;

import java.math.BigDecimal;
import java.util.Optional;

interface AccessorAdapter {

    Optional<String> cameraMaker();

    Optional<String> cameraModel();

    Optional<GpsCoordinates> coordinates();

    Optional<MediaDateTime> captureDateTime();

    MediaFormat mediaFormat();

    /// Leverages accessing logic provided by each implementation
    /// to build a container with media file metadata.
    default MFMetadata mfMetadata() {
        var mfMetaBuilder = MFMetadata.builder();

        this.coordinates().ifPresent(coordinates -> {
            BigDecimal lat = BigDecimal.valueOf(coordinates.latitude());
            BigDecimal lon = BigDecimal.valueOf(coordinates.longitude());

            mfMetaBuilder
                    .gpsLatitude(lat)
                    .gpsLongitude(lon);
        });

        this.cameraMaker().ifPresent(mfMetaBuilder::camMaker);
        this.cameraModel().ifPresent(mfMetaBuilder::camModel);

        this.captureDateTime().ifPresent(mDateTime -> {
            mfMetaBuilder.rawCaptureDateTime(mDateTime.raw());
            mfMetaBuilder.captureDateTime(mDateTime.datetime());
            mfMetaBuilder.captureDateTimeSource(mDateTime.source());
        });

        mfMetaBuilder.format(mediaFormat());

        return mfMetaBuilder.build();
    }
}
