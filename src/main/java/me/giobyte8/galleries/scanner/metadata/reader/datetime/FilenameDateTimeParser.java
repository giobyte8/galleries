package me.giobyte8.galleries.scanner.metadata.reader.datetime;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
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
///
/// Text, including digits, may appear before or after a date-time. When a name
/// contains multiple candidates, the first valid candidate from left to right
/// is returned. Invalid candidates are skipped. The result uses UTC, matching
/// the default timezone behavior of the datetime parser chain.
///
/// Examples:
/// ```
/// 2025-12-24T220627_IMG_3523_edit.jpeg
/// Screenshot_20241130_213529_sysui.png
/// 20230703_093306.png
/// NA14-20211029155102a.jpg
/// PHOTO-2026-07-04-21-27-36.jpg
/// PHOTO_2026_07_04_21_27_36.jpg
/// ```
@Component
@Order(6)
class FilenameDateTimeParser implements DateTimeParser {

    private static final List<PatternRule> RULES = List.of(
            new PatternRule(
                    Pattern.compile("(?=(\\d{4}-\\d{2}-\\d{2}T\\d{6}))"),
                    DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HHmmss")
            ),
            new PatternRule(
                    Pattern.compile("(?=(\\d{8}_\\d{6}))"),
                    DateTimeFormatter.ofPattern("uuuuMMdd_HHmmss")
            ),
            new PatternRule(
                    Pattern.compile("(?=(\\d{14}))"),
                    DateTimeFormatter.ofPattern("uuuuMMddHHmmss")
            ),
            new PatternRule(
                    Pattern.compile(
                            "(?=(\\d{4}-\\d{2}-\\d{2}-"
                                    + "\\d{2}-\\d{2}-\\d{2}))"
                    ),
                    DateTimeFormatter.ofPattern("uuuu-MM-dd-HH-mm-ss")
            ),
            new PatternRule(
                    Pattern.compile(
                            "(?=(\\d{4}_\\d{2}_\\d{2}_"
                                    + "\\d{2}_\\d{2}_\\d{2}))"
                    ),
                    DateTimeFormatter.ofPattern("uuuu_MM_dd_HH_mm_ss")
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
                        matcher.group(1),
                        rule.formatter()
                ));
            }
        }

        return candidates.stream()
                .sorted(Comparator.comparingInt(Candidate::start)
                        .thenComparingInt(Candidate::ruleIndex))
                .map(this::parseCandidate)
                .flatMap(Optional::stream)
                .findFirst();
    }

    private Optional<ZonedDateTime> parseCandidate(Candidate candidate) {
        try {
            var formatter = candidate.formatter()
                    .withResolverStyle(ResolverStyle.STRICT);
            var dateTime = LocalDateTime.parse(candidate.value(), formatter);

            if (dateTime.getYear() < 1 || dateTime.getYear() > 9999) {
                return Optional.empty();
            }

            return Optional.of(dateTime.atZone(ZoneOffset.UTC));
        } catch (DateTimeParseException e) {
            return Optional.empty();
        }
    }

    private record PatternRule(Pattern pattern, DateTimeFormatter formatter) {
    }

    private record Candidate(
            int start,
            int ruleIndex,
            String value,
            DateTimeFormatter formatter
    ) {
    }
}
