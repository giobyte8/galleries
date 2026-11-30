package me.giobyte8.galleries.scanner.metadata.reader;

import com.drew.lang.GeoLocation;
import com.drew.metadata.Metadata;
import com.drew.metadata.exif.ExifIFD0Directory;
import com.drew.metadata.exif.ExifSubIFDDirectory;
import com.drew.metadata.exif.GpsDirectory;
import me.giobyte8.galleries.models.CaptureDateTimeSource;
import me.giobyte8.galleries.models.MediaFormat;
import me.giobyte8.galleries.scanner.metadata.dto.MediaDateTime;
import me.giobyte8.galleries.scanner.metadata.reader.accessor.ImgDrewAccessor;
import me.giobyte8.galleries.scanner.metadata.reader.datetime.DateTimeParsersChain;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;

import static com.drew.metadata.exif.ExifDirectoryBase.TAG_DATETIME_ORIGINAL;
import static com.drew.metadata.exif.ExifDirectoryBase
        .TAG_DATETIME_DIGITIZED;
import static com.drew.metadata.exif.ExifDirectoryBase.TAG_TIME_ZONE_ORIGINAL;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ImageMetaReaderTest {

    private static final DateTimeParsersChain PARSERS =
            DateTimeParsersChain.defaultChain();

    @Test
    void captureDateTimeSupportsMeridiemWithEmbeddedTimezone() {
        var rawCaptureDate = "2025:11:08 12:15:12p.m.+07:00";

        var captureDate = assertCaptureDateTime(rawCaptureDate, null);

        assertEquals(2025, captureDate.getYear());
        assertEquals(11, captureDate.getMonthValue());
        assertEquals(8, captureDate.getDayOfMonth());
        assertEquals(12, captureDate.getHour());
        assertEquals(15, captureDate.getMinute());
        assertEquals(12, captureDate.getSecond());
        assertEquals(ZoneOffset.ofHours(7), captureDate.getOffset());
    }

    @Test
    void captureDateTimeSupportsMeridiemWithoutTimezone() {
        var rawCaptureDate = "2025:11:08 12:15:12p.m.";

        var captureDate = assertCaptureDateTime(rawCaptureDate, null);

        assertEquals(2025, captureDate.getYear());
        assertEquals(11, captureDate.getMonthValue());
        assertEquals(8, captureDate.getDayOfMonth());
        assertEquals(12, captureDate.getHour());
        assertEquals(15, captureDate.getMinute());
        assertEquals(12, captureDate.getSecond());
        assertEquals(ZoneOffset.UTC, captureDate.getOffset());
    }

    @Test
    void captureDateTimeSupports24HourValuesWithMeridiemAndTimezone() {
        var rawCaptureDate = "2025:11:14 15:53:36p.m.+07:00";

        var captureDate = assertCaptureDateTime(rawCaptureDate, null);

        assertEquals(2025, captureDate.getYear());
        assertEquals(11, captureDate.getMonthValue());
        assertEquals(14, captureDate.getDayOfMonth());
        assertEquals(15, captureDate.getHour());
        assertEquals(53, captureDate.getMinute());
        assertEquals(36, captureDate.getSecond());
        assertEquals(ZoneOffset.ofHours(7), captureDate.getOffset());
    }

    @Test
    void captureDateTimeSupports24HourValuesWithMeridiemWithoutTimezone() {
        var rawCaptureDate = "2025:11:14 15:53:36p.m.";

        var captureDate = assertCaptureDateTime(rawCaptureDate, null);

        assertEquals(2025, captureDate.getYear());
        assertEquals(11, captureDate.getMonthValue());
        assertEquals(14, captureDate.getDayOfMonth());
        assertEquals(15, captureDate.getHour());
        assertEquals(53, captureDate.getMinute());
        assertEquals(36, captureDate.getSecond());
        assertEquals(ZoneOffset.UTC, captureDate.getOffset());
    }

    @Test
    void captureDateTimeSupportsMeridiemWithSeparateTimezoneTag() {
        var rawCaptureDate = "2025:11:08 12:15:12p.m.";

        var captureDate = assertCaptureDateTime(rawCaptureDate, "+07:00");

        assertEquals(2025, captureDate.getYear());
        assertEquals(11, captureDate.getMonthValue());
        assertEquals(8, captureDate.getDayOfMonth());
        assertEquals(12, captureDate.getHour());
        assertEquals(15, captureDate.getMinute());
        assertEquals(12, captureDate.getSecond());
        assertEquals(ZoneOffset.ofHours(7), captureDate.getOffset());
    }

    @Test
    void captureDateTimeDottedDateFormat() {
        var raw = "2020.11.22 17:09:03";
        var captureDate = assertCaptureDateTime(raw, null);

        assertEquals(2020, captureDate.getYear());
        assertEquals(11, captureDate.getMonthValue());
        assertEquals(22, captureDate.getDayOfMonth());
        assertEquals(17, captureDate.getHour());
        assertEquals(9, captureDate.getMinute());
        assertEquals(3, captureDate.getSecond());
        assertEquals(ZoneOffset.UTC, captureDate.getOffset());
    }

    @Test
    void captureDateTimeIsoFormatWithTimezone() {
        var raw = "2023-03-31T15:31:27+01:00";
        var captureDate = assertCaptureDateTime(raw, null);

        assertEquals(2023, captureDate.getYear());
        assertEquals(3, captureDate.getMonthValue());
        assertEquals(31, captureDate.getDayOfMonth());
        assertEquals(15, captureDate.getHour());
        assertEquals(31, captureDate.getMinute());
        assertEquals(27, captureDate.getSecond());
        assertEquals(ZoneOffset.ofHours(1), captureDate.getOffset());
    }

    @Test
    void captureDateTimeIsoFormatWithoutTimezone() {
        var raw = "2014-03-16T10:57:25";
        var captureDate = assertCaptureDateTime(raw, null);

        assertEquals(2014, captureDate.getYear());
        assertEquals(3, captureDate.getMonthValue());
        assertEquals(16, captureDate.getDayOfMonth());
        assertEquals(10, captureDate.getHour());
        assertEquals(57, captureDate.getMinute());
        assertEquals(25, captureDate.getSecond());
        assertEquals(ZoneOffset.UTC, captureDate.getOffset());
    }

    @Test
    void captureDateTimeExifWithFractionalSeconds() {
        var raw = "2018:06:10 11:30:33.000000";
        var captureDate = assertCaptureDateTime(raw, null);

        assertEquals(2018, captureDate.getYear());
        assertEquals(6, captureDate.getMonthValue());
        assertEquals(10, captureDate.getDayOfMonth());
        assertEquals(11, captureDate.getHour());
        assertEquals(30, captureDate.getMinute());
        assertEquals(33, captureDate.getSecond());
        assertEquals(ZoneOffset.UTC, captureDate.getOffset());
    }

    @Test
    void captureDateTimeExifWithShortFractional() {
        var raw = "2017:03:03 13:06:20.47";
        var captureDate = assertCaptureDateTime(raw, null);

        assertEquals(2017, captureDate.getYear());
        assertEquals(3, captureDate.getMonthValue());
        assertEquals(3, captureDate.getDayOfMonth());
        assertEquals(13, captureDate.getHour());
        assertEquals(6, captureDate.getMinute());
        assertEquals(20, captureDate.getSecond());
        assertEquals(ZoneOffset.UTC, captureDate.getOffset());
    }

    @Test
    void captureDateTimeExifWithSingleDigitSeconds() {
        var raw = "2015:02:25 13:44:2.000000";
        var captureDate = assertCaptureDateTime(raw, null);

        assertEquals(2015, captureDate.getYear());
        assertEquals(2, captureDate.getMonthValue());
        assertEquals(25, captureDate.getDayOfMonth());
        assertEquals(13, captureDate.getHour());
        assertEquals(44, captureDate.getMinute());
        assertEquals(2, captureDate.getSecond());
        assertEquals(ZoneOffset.UTC, captureDate.getOffset());
    }

    @Test
    void captureDateTimeReturnsEmptyForSentinel() {
        var rawCaptureDate = "0000:00:00 00:00:00";
        var captureDate = assertCaptureDateTime(
                rawCaptureDate,
                null,
                "20230703_093306.png"
        );

        assertEquals(0, captureDate.getYear());
        assertEquals(1, captureDate.getMonthValue());
        assertEquals(1, captureDate.getDayOfMonth());
        assertEquals(0, captureDate.getHour());
        assertEquals(0, captureDate.getMinute());
        assertEquals(0, captureDate.getSecond());
        assertEquals(ZoneOffset.UTC, captureDate.getOffset());
    }

    @Test
    void captureDateTimeContinuesToNextExifCandidateWhenOriginalIsInvalid() {
        var meta = mock(Metadata.class);
        var exifDir = mockDatetimeOriginal("not a datetime", null);
        when(exifDir.containsTag(TAG_DATETIME_DIGITIZED)).thenReturn(true);
        when(exifDir.getString(TAG_DATETIME_DIGITIZED))
                .thenReturn("2024:03:15 10:30:00");
        when(meta.getDirectoriesOfType(ExifSubIFDDirectory.class))
                .thenReturn(List.of(exifDir));
        when(meta.getDirectoriesOfType(GpsDirectory.class))
                .thenReturn(List.of());

        var result = new ImgDrewAccessor(
                MediaFormat.Jpeg,
                meta,
                "20230703_093306.png",
                PARSERS
        ).captureDateTime().orElseThrow();

        assertEquals("2024:03:15 10:30:00", result.raw());
        assertEquals(CaptureDateTimeSource.EXIF, result.source());
        assertEquals(2024, result.datetime().getYear());
        assertEquals(3, result.datetime().getMonthValue());
        assertEquals(15, result.datetime().getDayOfMonth());
    }

    @Test
    void captureDateTimeFallsBackToFilenameWhenExifCannotBeParsed() {
        var meta = mock(Metadata.class);
        var exifDir = mockDatetimeOriginal("not a datetime", null);
        when(meta.getDirectoriesOfType(ExifSubIFDDirectory.class))
                .thenReturn(List.of(exifDir));
        when(meta.getDirectoriesOfType(ExifIFD0Directory.class))
                .thenReturn(List.of());
        when(meta.getDirectoriesOfType(GpsDirectory.class))
                .thenReturn(List.of());

        var filename = "Screenshot 2024-05-14 at 3.09.06 p.m..png";
        var result = new ImgDrewAccessor(
                MediaFormat.Png,
                meta,
                filename,
                PARSERS
        ).mfMetadata();

        assertEquals(filename, result.getRawCaptureDateTime());
        assertEquals(
                CaptureDateTimeSource.FILENAME,
                result.getCaptureDateTimeSource()
        );
        assertEquals(2024, result.getCaptureDateTime().getYear());
        assertEquals(5, result.getCaptureDateTime().getMonthValue());
        assertEquals(14, result.getCaptureDateTime().getDayOfMonth());
        assertEquals(15, result.getCaptureDateTime().getHour());
        assertEquals(9, result.getCaptureDateTime().getMinute());
        assertEquals(6, result.getCaptureDateTime().getSecond());
    }

    @Test
    void captureDateTimeDoesNotReturnRawValueWhenNothingCanBeParsed() {
        var meta = mock(Metadata.class);
        var exifDir = mockDatetimeOriginal("not a datetime", null);
        when(meta.getDirectoriesOfType(ExifSubIFDDirectory.class))
                .thenReturn(List.of(exifDir));
        when(meta.getDirectoriesOfType(GpsDirectory.class))
                .thenReturn(List.of());

        var result = new ImgDrewAccessor(
                MediaFormat.Png,
                meta,
                "Hiking group 1.jpeg",
                PARSERS
        ).captureDateTime();

        assertTrue(result.isEmpty());
    }

    @ParameterizedTest
    @CsvSource({
            "20241130_213529-photo-0600.jpg, Jpeg",
            "20241130_213529-photo+0700.png, Png"
    })
    void filenameFallbackResolvesTimezoneFromGps(
            String filename,
            MediaFormat format
    ) {
        var meta = mock(Metadata.class);
        var exifDir = mockDatetimeOriginal("not a datetime", "+07:00");
        var gpsDir = mock(GpsDirectory.class);
        when(gpsDir.getGeoLocation())
                .thenReturn(new GeoLocation(40.7128, -74.0060));
        when(meta.getDirectoriesOfType(ExifSubIFDDirectory.class))
                .thenReturn(List.of(exifDir));
        when(meta.getDirectoriesOfType(ExifIFD0Directory.class))
                .thenReturn(List.of());
        when(meta.getDirectoriesOfType(GpsDirectory.class))
                .thenReturn(List.of(gpsDir));

        var result = new ImgDrewAccessor(
                format,
                meta,
                filename,
                PARSERS
        ).captureDateTime().orElseThrow();

        assertEquals(filename, result.raw());
        assertEquals(CaptureDateTimeSource.FILENAME, result.source());
        assertEquals(
                ZoneId.of("America/New_York"),
                result.datetime().getZone()
        );
        assertEquals(
                ZonedDateTime.parse("2024-11-30T16:35:29-05:00")
                        .toOffsetDateTime(),
                result.datetime().toOffsetDateTime()
        );
    }

    @Test
    void captureDateTimeSupportsNoSecondsWithEmbeddedTimezone() {
        var rawCaptureDate = "2024:09:27 02:17+05:30";
        var captureDate = assertCaptureDateTime(rawCaptureDate, null);

        assertEquals(2024, captureDate.getYear());
        assertEquals(9, captureDate.getMonthValue());
        assertEquals(27, captureDate.getDayOfMonth());
        assertEquals(2, captureDate.getHour());
        assertEquals(17, captureDate.getMinute());
        assertEquals(0, captureDate.getSecond());

        assertEquals(ZoneOffset.ofHoursMinutes(5, 30), captureDate.getOffset());
    }

    private ZonedDateTime assertCaptureDateTime(
            String rawCaptureDate,
            String timeZoneOriginal
    ) {
        return assertCaptureDateTime(
                rawCaptureDate,
                timeZoneOriginal,
                "image.jpg"
        );
    }

    private ZonedDateTime assertCaptureDateTime(
            String rawCaptureDate,
            String timeZoneOriginal,
            String fileName
    ) {
        var meta = mock(Metadata.class);
        var exifDir = mockDatetimeOriginal(rawCaptureDate, timeZoneOriginal);
        when(meta.getDirectoriesOfType(ExifSubIFDDirectory.class))
                .thenReturn(List.of(exifDir));
        when(meta.getDirectoriesOfType(GpsDirectory.class))
                .thenReturn(List.of());

        var datetimeOpt = new ImgDrewAccessor(
                MediaFormat.Jpeg,
                meta,
                fileName,
                PARSERS
        ).captureDateTime();
        assertTrue(datetimeOpt.isPresent());

        MediaDateTime mediaDateTime = datetimeOpt.get();
        assertEquals(rawCaptureDate, mediaDateTime.raw());
        assertEquals(CaptureDateTimeSource.EXIF, mediaDateTime.source());

        return mediaDateTime.datetime();
    }

    private ExifSubIFDDirectory mockDatetimeOriginal(
            String rawTime,
            String timeZoneOriginal
    ) {
        var mExifDir = mock(ExifSubIFDDirectory.class);

        when(mExifDir.containsTag(TAG_DATETIME_ORIGINAL)).thenReturn(true);
        when(mExifDir.getString(TAG_DATETIME_ORIGINAL)).thenReturn(rawTime);
        when(mExifDir.getString(TAG_TIME_ZONE_ORIGINAL))
                .thenReturn(timeZoneOriginal);

        return mExifDir;
    }
}
