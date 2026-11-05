package me.giobyte8.galleries.metrics;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MetricsServiceTest {

    @Test
    void recordsTimerWithTags() {
        var registry = new SimpleMeterRegistry();
        var metricsService = new ApplicationMetricsService(registry);

        metricsService.record(
                Metric.MEDIA_QUERY,
                Duration.ofMillis(120),
                "query", "page",
                "recursive", "true"
        );

        var timer = registry.get("gl.media.query")
                .tag("query", "page")
                .tag("recursive", "true")
                .timer();
        assertEquals(1, timer.count());
        assertEquals(120, timer.totalTime(TimeUnit.MILLISECONDS));
    }

    @Test
    void recordsMediaQueryCountWithTags() {
        var registry = new SimpleMeterRegistry();
        var metricsService = new ApplicationMetricsService(registry);

        metricsService.recordValue(
                Metric.MEDIA_QUERY_COUNT,
                75,
                "recursive", "false"
        );

        var summary = registry.get("gl.media.query.count")
                .tag("recursive", "false")
                .summary();
        assertEquals(1, summary.count());
        assertEquals(75, summary.totalAmount());
    }
}
