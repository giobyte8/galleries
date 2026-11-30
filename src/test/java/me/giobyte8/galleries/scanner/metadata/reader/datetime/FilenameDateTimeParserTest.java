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

    @Test
    void rejectsInvalidDateWithSeparatedComponents() {
        assertFalse(
                parser.parse("PHOTO-2025-02-30-12-00-00.jpg").isPresent()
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
