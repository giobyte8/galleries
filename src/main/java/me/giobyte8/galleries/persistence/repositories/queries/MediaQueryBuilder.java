package me.giobyte8.galleries.persistence.repositories.queries;

import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Slf4j
public class MediaQueryBuilder {
    private static final String CONTAINS =
            "-[:CONTAINS]->";

    private static final String CONTAINS_RECURSIVE =
            "-[:CONTAINS*..5000]->";

    private static final String DEFAULT_ORDER_BY =
            "captureInstant DESC, lastModified DESC, path ASC";

    private static final Set<String> SORTABLE_FIELDS = Set.of(
            "path", "captureInstant", "lastModified",
            "fileSize", "status", "mediaType"
    );


    private boolean directChildrenOnly = false;
    private boolean includeOriginalVersions = false;
    private Sort sort = Sort.unsorted();

    public MediaQuery build() {
        var mediaQuery = mediaQuery();
        log.debug("Media query: {}", mediaQuery);

        var mediaCountQuery = mediaCountQuery();
        log.debug("Media count query: {}", mediaCountQuery);

        return new MediaQuery(mediaQuery, mediaCountQuery);
    }

    public MediaQueryBuilder directChildrenOnly(boolean directChildrenOnly) {
        this.directChildrenOnly = directChildrenOnly;
        return this;
    }

    @SuppressWarnings("unused")
    public MediaQueryBuilder includeOriginalVersions() {
        this.includeOriginalVersions = true;
        return this;
    }

    public MediaQueryBuilder sort(Sort sort) {
        this.sort = sort;
        return this;
    }

    private String mediaQuery() {
        var qryTemplate = """
            MATCH (d:Directory { id: $parentId })
            %s
            RETURN %s
            ORDER BY %s
            SKIP $skip LIMIT $limit
            """;

        return qryTemplate.formatted(
                mediaMatch(),
                padLeft(4, mediaProjection()),
                orderBy()
        );
    }

    private String mediaCountQuery() {
        return """
            MATCH (d:Directory { id: $parentId })
            %s
            RETURN count(m) AS total
            """.formatted(mediaMatch());
    }

    private String mediaMatch() {
        var relationship = directChildrenOnly
                ? CONTAINS
                : CONTAINS_RECURSIVE;

        return """
            MATCH (d)%s(m)
            WHERE (m:Image OR m:Video)
            %s
            """.formatted(relationship, filterEdits());
    }

    private String filterEdits() {
        if (includeOriginalVersions) return "";

        return """
            AND (
                (m:Image AND NOT EXISTS {
                    MATCH (:Image)-[:EDITS]->(m)
                })
                OR (m:Video AND NOT EXISTS {
                    MATCH (:Video)-[:EDITS]->(m)
                })
            )
            """;
    }

    // Image wins if invalid data assigns both media labels.
    private String mediaProjection() {
        return """
            m.path                  AS path,
            m.version               AS version,
            m.fileSize              AS fileSize,
            m.captureDateTime       AS captureDateTime,
            m.captureInstant        AS captureInstant,
            m.rawCaptureDateTime    AS rawCaptureDateTime,
            m.captureDateTimeSource AS captureDateTimeSource,
            m.lastModified          AS lastModified,
            m.gpsLatitude           AS gpsLatitude,
            m.gpsLongitude          AS gpsLongitude,
            m.cameraMaker           AS cameraMaker,
            m.cameraModel           AS cameraModel,
            m.status                AS status,
            CASE WHEN m:Image THEN 'IMAGE' ELSE 'VIDEO' END AS mediaType,
            m.format                AS format
            """;
    }

    private String orderBy() {
        List<String> clauses = StreamSupport
                .stream(sort.spliterator(), false)
                .filter(o -> SORTABLE_FIELDS.contains(o.getProperty()))
                .map(o -> o.getProperty() + " " + o.getDirection().name())
                .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);

        if (clauses.isEmpty()) {
            return DEFAULT_ORDER_BY;
        }

        // Append tie-breakers for stable pagination across pages
        if (clauses.stream().noneMatch(c -> c.startsWith("path "))) {
            clauses.add("path ASC");
        }
        if (clauses.stream().noneMatch(c -> c.startsWith("mediaType "))) {
            clauses.add("mediaType ASC");
        }

        return String.join(", ", clauses);
    }

    /// Pads every line (except the first) in a given string by
    /// adding the required number of spaces at the beginning
    @SuppressWarnings("SameParameterValue")
    private String padLeft(int padLength, String str) {
        if (str.isBlank()) return str;

        // First line doesn't need padding
        var firstLine = str.lines().findFirst().orElse("");

        var paddedContent =  str.lines()
                .skip(1)
                .map(line -> "%s%s".formatted(" ".repeat(padLength), line))
                .collect(Collectors.joining("\n"));

        return firstLine + "\n" + paddedContent;
    }
}
