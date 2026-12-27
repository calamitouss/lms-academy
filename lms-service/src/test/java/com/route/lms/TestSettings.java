package com.route.lms;

import com.route.lms.common.config.AppProperties;

import java.time.Duration;

/** The settings for unit tests that run without Spring. */
public final class TestSettings {

    private TestSettings() {
    }

    public static AppProperties withAssistant(String url, Duration timeout) {
        return withAssistant(url, timeout, "");
    }

    public static AppProperties withAssistant(String url, Duration timeout, String caFile) {
        return new AppProperties(
                new AppProperties.Jwt("dGVzdC1vbmx5LXNlY3JldC10ZXN0LW9ubHktc2VjcmV0LXRlc3Qtb25seQ==",
                        Duration.ofMinutes(15), Duration.ofDays(7)),
                new AppProperties.Cors("http://localhost:3000"),
                new AppProperties.Admin("", ""),
                new AppProperties.Instructor("", "", ""),
                new AppProperties.Assistant(url, "test-key", timeout, caFile, 5, 10),
                Duration.ofMinutes(10), Duration.ofMillis(500));
    }

    public static AppProperties defaults() {
        return withAssistant("http://localhost:1", Duration.ofSeconds(1));
    }
}
