package me.giobyte8.galleries.scanner.metadata.reader.datetime;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/// Parses capture date-times embedded anywhere in a media filename.
///
/// Supported date-time formats:
/// * `yyyy-MM-dd'T'HHmmss`
/// * `yyyyMMdd_HHmmss`
/// * `yyyyMMddHHmmss`
/// * `yyyy-MM-dd-HH-mm-ss`
/// * `yyyy_MM_dd_HH_mm_ss`
/// * `yyyy-MM-dd-HHmmss`
/// * `yyyy-MM-dd at H.mm.ss`, with optional AM/PM marker
/// * `yyyyMMdd` or `yyyy-MM-dd` (date-only, interpreted as midnight)
///
/// Text, including digits, may appear before or after a date-time. When a name
/// contains multiple candidates, the leftmost valid full date-time takes
/// precedence over any date-only candidate. Invalid candidates are skipped.
/// The result uses UTC, matching the default timezone behavior of the datetime
/// parser chain.
///
/// Examples:
/// ```
/// 2025-12-24T220627_IMG_3523_edit.jpeg
/// Screenshot_20241130_213529_sysui.png
/// 20230703_093306.png
/// NA14-20211029155102a.jpg
/// PHOTO-2026-07-04-21-27-36.jpg
/// PHOTO_2026_07_04_21_27_36.jpg
/// Screenshot 2024-05-14 at 3.09.06 p.m..png
/// Snapshot_20130121_10
/// My linux desktop on 2013-05-03.png
/// ```
@Component
@Order(6)
class FilenameDateTimeParser implements DateTimeParser {

    private static final List<PatternRule> RULES = List.of(
            // ISO-like date with compact time: 2025-12-24T220627.jpg
            new PatternRule(
                    Pattern.compile("(?=(\\d{4}-\\d{2}-\\d{2}T\\d{6}))"),
                    DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HHmmss")
            ),
            // Compact date/time with underscore: Screenshot_20241130_213529.png
            new PatternRule(
                    Pattern.compile("(?=(\\d{8}_\\d{6}))"),
                    DateTimeFormatter.ofPattern("uuuuMMdd_HHmmss")
            ),
            // Contiguous compact date/time: NA14-20211029155102a.jpg
            new PatternRule(
                    Pattern.compile("(?=(\\d{14}))"),
                    DateTimeFormatter.ofPattern("uuuuMMddHHmmss")
            ),
            // Hyphen-separated components:
            // PHOTO-2026-07-04-21-27-36.jpg
            new PatternRule(
                    Pattern.compile(
                            "(?=(\\d{4}-\\d{2}-\\d{2}-"
                                    + "\\d{2}-\\d{2}-\\d{2}))"
                    ),
                    DateTimeFormatter.ofPattern("uuuu-MM-dd-HH-mm-ss")
            ),
            // Underscore-separated components:
            // PHOTO_2026_07_04_21_27_36.jpg
            new PatternRule(
                    Pattern.compile(
                            "(?=(\\d{4}_\\d{2}_\\d{2}_"
                                    + "\\d{2}_\\d{2}_\\d{2}))"
                    ),
                    DateTimeFormatter.ofPattern("uuuu_MM_dd_HH_mm_ss")
            ),
            // Hyphenated date followed by compact time: 2010-12-23-191334.jpg
            new PatternRule(
                    Pattern.compile("(?=(\\d{4}-\\d{2}-\\d{2}-\\d{6}))"),
                    DateTimeFormatter.ofPattern("uuuu-MM-dd-HHmmss")
            ),
            // Screenshot time with optional AM/PM marker:
            // Screenshot 2024-05-14 at 3.09.06 p.m..png
            // Group 2 captures a marker when present.
            new PatternRule(
                    Pattern.compile(
                            "(?=(\\d{4}-\\d{2}-\\d{2} at "
                                    + "\\d{1,2}\\.\\d{2}\\.\\d{2})"
                                    + "(?:[ \\u202F]+"
                                    + "(a\\.m\\.|p\\.m\\.|am|pm))?)",
                            Pattern.CASE_INSENSITIVE
                    ),
                    new DateTimeFormatterBuilder()
                            .parseCaseInsensitive()
                            .appendPattern("uuuu-MM-dd 'at' H.mm.ss")
                            .toFormatter(),
                    false
            ),
            // Compact date without time: Snapshot_20130121_10
            new PatternRule(
                    Pattern.compile("(?=(\\d{8}))"),
                    DateTimeFormatter.ofPattern("uuuuMMdd"),
                    true
            ),
            // Hyphenated date without time: My linux desktop on 2013-05-03.png
            new PatternRule(
                    Pattern.compile("(?=(\\d{4}-\\d{2}-\\d{2}))"),
                    DateTimeFormatter.ofPattern("uuuu-MM-dd"),
                    true
            )
    );

    @Override
    public Optional<ZonedDateTime> parse(String raw) {
        List<Candidate> candidates = new ArrayList<>();

        for (int ruleIndex = 0; ruleIndex < RULES.size(); ruleIndex++) {
            var rule = RULES.get(ruleIndex);
            var matcher = rule.pattern().matcher(raw);

            while (matcher.find()) {
                candidates.add(new Candidate(
                        matcher.start(),
                        ruleIndex,
                        rule.dateOnly(),
                        matcher.group(1),
                        matcher.groupCount() > 1
                                ? matcher.group(2)
                                : null,
                        rule.formatter()
                ));
            }
        }

        return candidates.stream()
                .sorted(Comparator.comparing(Candidate::dateOnly)
                        .thenComparingInt(Candidate::start)
                        .thenComparingInt(Candidate::ruleIndex))
                .map(this::parseCandidate)
                .flatMap(Optional::stream)
                .findFirst();
    }

    private Optional<ZonedDateTime> parseCandidate(Candidate candidate) {
        try {
            var formatter = candidate.formatter()
                    .withResolverStyle(ResolverStyle.STRICT);
            var dateTime = candidate.dateOnly()
                    ? LocalDate.parse(candidate.value(), formatter)
                            .atStartOfDay()
                    : LocalDateTime.parse(candidate.value(), formatter);

            if (candidate.meridiem() != null) {
                int hour = dateTime.getHour();
                if (hour < 1 || hour > 12) return Optional.empty();

                boolean pm = candidate.meridiem().equalsIgnoreCase("pm")
                        || candidate.meridiem().equalsIgnoreCase("p.m.");
                dateTime = dateTime.withHour(
                        (hour % 12) + (pm ? 12 : 0)
                );
            }

            if (dateTime.getYear() < 1 || dateTime.getYear() > 9999) {
                return Optional.empty();
            }

            return Optional.of(dateTime.atZone(ZoneOffset.UTC));
        } catch (DateTimeParseException e) {
            return Optional.empty();
        }
    }

    private record PatternRule(
            Pattern pattern,
            DateTimeFormatter formatter,
            boolean dateOnly
    ) {
        private PatternRule(Pattern pattern, DateTimeFormatter formatter) {
            this(pattern, formatter, false);
        }
    }

    private record Candidate(
            int start,
            int ruleIndex,
            boolean dateOnly,
            String value,
            String meridiem,
            DateTimeFormatter formatter
    ) {
    }
}
