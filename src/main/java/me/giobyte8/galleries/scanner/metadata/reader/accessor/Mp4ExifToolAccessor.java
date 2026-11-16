package me.giobyte8.galleries.scanner.metadata.reader.accessor;

import lombok.RequiredArgsConstructor;
import me.giobyte8.galleries.models.MediaFormat;
import me.giobyte8.galleries.scanner.metadata.dto.ExifToolMetadata;
import me.giobyte8.galleries.scanner.metadata.dto.GpsCoordinates;
import me.giobyte8.galleries.scanner.metadata.dto.MediaDateTime;
import me.giobyte8.galleries.scanner.metadata.reader.datetime.DateTimeParsersChain;

import java.util.Objects;
import java.util.Optional;

@RequiredArgsConstructor
public class Mp4ExifToolAccessor implements AccessorAdapter {
    private final MediaFormat format;
    private final ExifToolMetadata etMetadata;

    private final DateTimeParsersChain dateTimeParsingSvc;

    @Override
    public Optional<String> cameraMaker() {
        return etMetadata.cameraMaker();
    }

    @Override
    public Optional<String> cameraModel() {
        return etMetadata.cameraModel();
    }

    @Override
    public Optional<GpsCoordinates> coordinates() {
        if (Objects.nonNull(etMetadata.getLatitude())) {
            var coordinates = new GpsCoordinates(
                    etMetadata.getLatitude(),
                    etMetadata.getLongitude()
            );

            return Optional.of(coordinates);
        }

        return Optional.empty();
    }

    @Override
    public Optional<MediaDateTime> captureDateTime() {
        return etMetadata.rawCaptureDateTime().map(raw -> {
            var dtBuilder = MediaDateTime.builder().raw(raw);

            var dateTime = dateTimeParsingSvc
                    .parse(
                            raw,
                            null,
                            coordinates().orElse(null)
                    )
                    .orElse(null);
            dtBuilder.datetime(dateTime);

            return dtBuilder.build();
        });
    }

    @Override
    public MediaFormat mediaFormat() {
        return format;
    }
}
