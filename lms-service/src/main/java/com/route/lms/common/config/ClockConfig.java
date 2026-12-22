package com.route.lms.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Duration;

/** Services ask this clock for the time, so tests can replace it with a fixed one. */
@Configuration
public class ClockConfig {

    @Bean
    Clock clock() {
        // Oracle keeps microseconds. Without this, a value changes slightly after it is saved.
        return Clock.tick(Clock.systemUTC(), Duration.ofNanos(1000));
    }
}
