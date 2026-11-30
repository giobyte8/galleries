package me.giobyte8.galleries.scanner.metadata.reader.datetime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FilenameDateTimeParserTest {

    private final FilenameDateTimeParser parser =
            new FilenameDateTimeParser();

    @Test
    void parsesIsoDateWithCompactTimeInsideFilename() {
        var result = parser.parse(
                "2025-12-24T220627_IMG_3523_edit.jpeg"
        );

        assertTrue(result.isPresent());
        assertEquals(2025, result.orElseThrow().getYear());
        assertEquals(12, result.orElseThrow().getMonthValue());
        assertEquals(24, result.orElseThrow().getDayOfMonth());
        assertEquals(22, result.orElseThrow().getHour());
        assertEquals(6, result.orElseThrow().getMinute());
        assertEquals(27, result.orElseThrow().getSecond());
        assertEquals(ZoneOffset.UTC, result.orElseThrow().getOffset());
    }

    @Test
    void parsesCompactDateAndTimeSeparatedByUnderscore() {
        var result = parser.parse("Screenshot_20241130_213529_sysui.png");

        assertTrue(result.isPresent());
        assertEquals(2024, result.orElseThrow().getYear());
        assertEquals(11, result.orElseThrow().getMonthValue());
        assertEquals(30, result.orElseThrow().getDayOfMonth());
        assertEquals(21, result.orElseThrow().getHour());
        assertEquals(35, result.orElseThrow().getMinute());
        assertEquals(29, result.orElseThrow().getSecond());
    }

    @Test
    void parsesCompactDateAndTimeWithoutSeparator() {
        var result = parser.parse("NA14-20211029155102a.jpg");

        assertTrue(result.isPresent());
        assertEquals(2021, result.orElseThrow().getYear());
        assertEquals(10, result.orElseThrow().getMonthValue());
        assertEquals(29, result.orElseThrow().getDayOfMonth());
        assertEquals(15, result.orElseThrow().getHour());
        assertEquals(51, result.orElseThrow().getMinute());
        assertEquals(2, result.orElseThrow().getSecond());
    }

    @ParameterizedTest
    @CsvSource({
            "PHOTO-2026-07-04-21-27-36.jpg, 2026-07-04T21:27:36Z",
            "PHOTO-2025-11-18-09-01-41-2.jpg, 2025-11-18T09:01:41Z",
            "PHOTO-2025-08-30-20-57-50-2.jpg, 2025-08-30T20:57:50Z",
            "PHOTO-2026-10-13-10-07-44.jpg, 2026-10-13T10:07:44Z",
            "PHOTO_2026_07_04_21_27_36.jpg, 2026-07-04T21:27:36Z",
            "PHOTO_2025_11_18_09_01_41_2.jpg, 2025-11-18T09:01:41Z",
            "PHOTO_2025_08_30_20_57_50_2.jpg, 2025-08-30T20:57:50Z",
            "PHOTO_2026_10_13_10_07_44.jpg, 2026-10-13T10:07:44Z"
    })
    void parsesSeparatedDateAndTime(String filename, String expected) {
        var result = parser.parse(filename);

        assertEquals(ZonedDateTime.parse(expected), result.orElseThrow());
    }

    @ParameterizedTest
    @CsvSource({
            "2010-12-23-191334.jpg, 2010-12-23T19:13:34Z",
            "Screenshot 2023-09-29 at 16.59.59.png, 2023-09-29T16:59:59Z",
            "Screenshot 2023-04-26 at 2.02.54.png, 2023-04-26T02:02:54Z",
            "Screenshot 2024-05-14 at 3.09.06 p.m..png, 2024-05-14T15:09:06Z",
            "Screenshot 2024-08-26 at 7.44.24 a.m..png, 2024-08-26T07:44:24Z",
            "Screenshot 2024-08-27 at 7.12.17 pm.png, 2024-08-27T19:12:17Z",
            "Screenshot 2024-08-27 AT 12.12.17 PM.png, 2024-08-27T12:12:17Z",
            "Screenshot 2024-08-27 at 12.12.17 am.png, 2024-08-27T00:12:17Z"
    })
    void parsesCompactClockAndScreenshotDateTimes(
            String filename,
            String expected
    ) {
        assertEquals(
                ZonedDateTime.parse(expected),
                parser.parse(filename).orElseThrow()
        );
    }

    @ParameterizedTest
    @CsvSource({
            "Snapshot_20130121_10, 2013-01-21T00:00:00Z",
            "Snapshot_20130114_2.jpg, 2013-01-14T00:00:00Z",
            "IMG-20141227-WA0008.jpg, 2014-12-27T00:00:00Z",
            "My linux desktop on 2013-05-03.png, 2013-05-03T00:00:00Z",
            "Linux mint 14  2013-05-17.png, 2013-05-17T00:00:00Z"
    })
    void parsesDateOnlyFilenamesAtMidnight(
            String filename,
            String expected
    ) {
        assertEquals(
                ZonedDateTime.parse(expected),
                parser.parse(filename).orElseThrow()
        );
    }

    @Test
    void prefersFullDateTimeOverEarlierDateOnlyMatch() {
        var result = parser.parse(
                "2013-05-03 copy Screenshot 2023-09-29 at 16.59.59.png"
        );

        assertEquals(
                ZonedDateTime.parse("2023-09-29T16:59:59Z"),
                result.orElseThrow()
        );
    }

    @Test
    void fallsBackToDateOnlyWhenFullTimeIsInvalid() {
        var result = parser.parse("Screenshot 2025-02-28 at 25.99.99.png");

        assertEquals(
                ZonedDateTime.parse("2025-02-28T00:00:00Z"),
                result.orElseThrow()
        );
    }

    @Test
    void rejectsInvalidDateWithSeparatedComponents() {
        assertFalse(
                parser.parse("PHOTO-2025-02-30-12-00-00.jpg").isPresent()
        );
    }

    @Test
    void rejectsInvalidDateWithDottedTime() {
        assertFalse(
                parser.parse("Screenshot 2025-02-30 at 12.00.00.png")
                        .isPresent()
        );
    }

    @Test
    void skipsInvalidCandidatesAndFindsLeftmostValidOverlappingMatch() {
        var result = parser.parse("x120240103030405y");

        assertTrue(result.isPresent());
        assertEquals(2024, result.orElseThrow().getYear());
        assertEquals(1, result.orElseThrow().getMonthValue());
        assertEquals(3, result.orElseThrow().getDayOfMonth());
        assertEquals(3, result.orElseThrow().getHour());
        assertEquals(4, result.orElseThrow().getMinute());
        assertEquals(5, result.orElseThrow().getSecond());
    }

    @Test
    void rejectsInvalidCalendarDate() {
        assertFalse(parser.parse("photo-2025-02-30T120000.png").isPresent());
    }

    @Test
    void choosesEarliestValidTimestampRegardlessOfPatternOrder() {
        var result = parser.parse(
                "2024-01-02T030405 then 20250103112233"
        );

        assertTrue(result.isPresent());
        assertEquals(2024, result.orElseThrow().getYear());
        assertEquals(1, result.orElseThrow().getMonthValue());
        assertEquals(2, result.orElseThrow().getDayOfMonth());
    }
}
