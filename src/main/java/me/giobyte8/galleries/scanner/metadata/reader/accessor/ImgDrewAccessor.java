package me.giobyte8.galleries.scanner.metadata.reader.accessor;

import com.drew.metadata.Metadata;
import com.drew.metadata.exif.ExifIFD0Directory;
import com.drew.metadata.exif.ExifSubIFDDirectory;
import com.drew.metadata.exif.GpsDirectory;
import lombok.RequiredArgsConstructor;
import me.giobyte8.galleries.models.CaptureDateTimeSource;
import me.giobyte8.galleries.models.MediaFormat;
import me.giobyte8.galleries.scanner.metadata.dto.GpsCoordinates;
import me.giobyte8.galleries.scanner.metadata.dto.MediaDateTime;
import me.giobyte8.galleries.scanner.metadata.reader.datetime.DateTimeParsersChain;
import org.springframework.util.StringUtils;

import java.util.Objects;
import java.util.Optional;

import static com.drew.metadata.exif.ExifDirectoryBase.*;

@RequiredArgsConstructor
public class ImgDrewAccessor implements AccessorAdapter {
    private final MediaFormat format;
    private final Metadata drewMetadata;
    private final String fileName;

    private final DateTimeParsersChain dateTimeParsingSvc;

    @Override
    public Optional<String> cameraMaker() {
        return drewMetadata.getDirectoriesOfType(ExifIFD0Directory.class)
                .stream()
                .map(dir -> dir.getString(TAG_MAKE))
                .filter(StringUtils::hasText)
                .findFirst();
    }

    @Override
    public Optional<String> cameraModel() {
        return drewMetadata.getDirectoriesOfType(ExifIFD0Directory.class)
                .stream()
                .map(dir -> dir.getString(TAG_MODEL))
                .filter(StringUtils::hasText)
                .findFirst();
    }

    @Override
    public Optional<GpsCoordinates> coordinates() {
        return drewMetadata.getDirectoriesOfType(GpsDirectory.class)
                .stream()
                .map(GpsDirectory::getGeoLocation)
                .filter(Objects::nonNull)
                .map(geo -> new GpsCoordinates(
                        geo.getLatitude(),
                        geo.getLongitude()
                ))
                .findFirst();
    }

    @Override
    public Optional<MediaDateTime> captureDateTime() {
        return captureDateTimeFromExifOriginal()
                .or(this::captureDateTimeFromExifDigitized)
                .or(this::captureDateTimeFromExifDateTime)
                .or(this::captureDateTimeFromFilename);
    }

    @Override
    public MediaFormat mediaFormat() {
        return format;
    }

    private Optional<MediaDateTime> captureDateTimeFromExifOriginal() {
        return drewMetadata.getDirectoriesOfType(ExifSubIFDDirectory.class)
                .stream()
                .filter(dir -> dir.containsTag(TAG_DATETIME_ORIGINAL))
                .map(dir -> parseCaptureDateTime(
                        dir.getString(TAG_DATETIME_ORIGINAL),
                        dir.getString(TAG_TIME_ZONE_ORIGINAL),
                        CaptureDateTimeSource.EXIF
                ))
                .flatMap(Optional::stream)
                .findFirst();
    }

    private Optional<MediaDateTime> captureDateTimeFromExifDigitized() {
        return drewMetadata.getDirectoriesOfType(ExifSubIFDDirectory.class)
                .stream()
                .filter(dir -> dir.containsTag(TAG_DATETIME_DIGITIZED))
                .map(dir -> parseCaptureDateTime(
                        dir.getString(TAG_DATETIME_DIGITIZED),
                        dir.getString(TAG_TIME_ZONE_ORIGINAL),
                        CaptureDateTimeSource.EXIF
                ))
                .flatMap(Optional::stream)
                .findFirst();
    }

    private Optional<MediaDateTime> captureDateTimeFromExifDateTime() {
        return drewMetadata.getDirectoriesOfType(ExifIFD0Directory.class)
                .stream()
                .filter(dir -> dir.containsTag(TAG_DATETIME))
                .map(dir -> parseCaptureDateTime(
                        dir.getString(TAG_DATETIME),
                        dir.getString(TAG_TIME_ZONE_ORIGINAL),
                        CaptureDateTimeSource.EXIF
                ))
                .flatMap(Optional::stream)
                .findFirst();
    }

    private Optional<MediaDateTime> captureDateTimeFromFilename() {
        return parseCaptureDateTime(
                fileName,
                null,
                CaptureDateTimeSource.FILENAME
        );
    }

    private Optional<MediaDateTime> parseCaptureDateTime(
            String rawCaptureDate,
            String tzOffset,
            CaptureDateTimeSource source
    ) {
        if (!StringUtils.hasText(rawCaptureDate)) return Optional.empty();

        var dateTimeOpt = source == CaptureDateTimeSource.FILENAME
                ? dateTimeParsingSvc.parseFilename(
                        rawCaptureDate,
                        coordinates().orElse(null)
                )
                : dateTimeParsingSvc.parse(
                        rawCaptureDate,
                        tzOffset,
                        coordinates().orElse(null)
                );
        var dateTime = dateTimeOpt.orElse(null);

        if (dateTime == null) return Optional.empty();

        return Optional.of(MediaDateTime.builder()
                .raw(rawCaptureDate)
                .datetime(dateTime)
                .source(source)
                .build());
    }
}
