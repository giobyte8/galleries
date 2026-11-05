package me.giobyte8.galleries.metrics;

import lombok.Getter;

@Getter
public enum Metric {
    /// Time spent fetching and mapping media pages and counting media.
    /// Tags: query=page|count, recursive=true|false
    MEDIA_QUERY("gl.media.query"),

    /// Distribution of media counts returned by media queries.
    /// Tag: recursive=true|false
    MEDIA_QUERY_COUNT("gl.media.query.count");

    private final String name;

    Metric(String name) {
        this.name = name;
    }

    @Override
    public String toString() {
        return name;
    }
}
