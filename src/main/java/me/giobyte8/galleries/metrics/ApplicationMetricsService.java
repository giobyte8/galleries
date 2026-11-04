package me.giobyte8.galleries.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;

@RequiredArgsConstructor
@Service
public class ApplicationMetricsService {

    private final MeterRegistry meterRegistry;

    public void record(Metric metric, Duration duration, String... tags) {
        meterRegistry.timer(metric.getName(), tags).record(duration);
    }

    public void record(Metric metric, long sinceNs, String... tags) {
        record(metric, Duration.ofNanos(System.nanoTime() - sinceNs), tags);
    }

    public void recordValue(Metric metric, long value, String... tags) {
        meterRegistry.summary(metric.getName(), tags).record(value);
    }
}
