package me.giobyte8.galleries.persistence.repositories;

import me.giobyte8.galleries.dto.MediaItemDto;
import me.giobyte8.galleries.metrics.ApplicationMetricsService;
import me.giobyte8.galleries.metrics.Metric;
import me.giobyte8.galleries.persistence.mappers.MediaRowMapper;
import me.giobyte8.galleries.persistence.repositories.queries.MediaQuery;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.neo4j.core.Neo4jClient;
import org.springframework.stereotype.Repository;

import java.util.*;

@Repository
public class MediaRepositoryImpl implements MediaRepository {
    private final Neo4jClient neo4jClient;
    private final MediaRowMapper rowMapper;
    private final ApplicationMetricsService metricsService;

    public MediaRepositoryImpl(
            Neo4jClient neo4jClient,
            MediaRowMapper rowMapper,
            ApplicationMetricsService metricsService
    ) {
        this.neo4jClient = neo4jClient;
        this.rowMapper = rowMapper;
        this.metricsService = metricsService;
    }

    @Override
    public Page<MediaItemDto> findAllMediaByParentId(
            UUID parentId,
            Pageable pageable
    ) {
        return query(parentId, pageable, false);
    }

    @Override
    public Page<MediaItemDto> findAllMediaByParentIdRecursively(
            UUID parentId,
            Pageable pageable
    ) {
        return query(parentId, pageable, true);
    }

    private Page<MediaItemDto> query(
            UUID parentId,
            Pageable pageable,
            boolean recursive
    ) {
        var cypherQueries = MediaQuery.builder()
//                .includeOriginalVersions()
                .directChildrenOnly(!recursive)
                .sort(pageable.getSort())
                .build();

        Map<String, Object> params = Map.of(
                "parentId", parentId.toString(),
                "skip", pageable.getOffset(),
                "limit", pageable.getPageSize()
        );

        var pageTags = new String[] {
                "query", "page",
                "recursive", Boolean.toString(recursive)
        };
        var countTags = new String[] {
                "query", "count",
                "recursive", Boolean.toString(recursive)
        };
        var pageStartedAt = System.nanoTime();
        List<MediaItemDto> content;
        try {
            content = new ArrayList<>(neo4jClient
                    .query(cypherQueries.getQuery())
                    .bindAll(params)
                    .fetchAs(MediaItemDto.class)
                    .mappedBy((_, r) -> rowMapper.from(r))
                    .all()
            );
        } finally {
            metricsService.record(
                    Metric.MEDIA_QUERY,
                    pageStartedAt,
                    pageTags
            );
        }

        var countStartedAt = System.nanoTime();
        long total;
        try {
            total = neo4jClient
                    .query(cypherQueries.getCountQuery())
                    .bindAll(Map.of("parentId", parentId.toString()))
                    .fetchAs(Long.class)
                    .mappedBy((_, r) -> r.get("total").asLong())
                    .one()
                    .orElse(0L);
        } finally {
            metricsService.record(
                    Metric.MEDIA_QUERY,
                    countStartedAt,
                    countTags
            );
        }
        metricsService.recordValue(
                Metric.MEDIA_QUERY_COUNT,
                total,
                "recursive", Boolean.toString(recursive)
        );

        return new PageImpl<>(content, pageable, total);
    }
}
