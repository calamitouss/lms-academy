package com.route.lms.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Duration;

@Configuration
public class ClockConfig {

    @Bean
    Clock clock() {
        // Oracle stores microseconds
        return Clock.tick(Clock.systemUTC(), Duration.ofNanos(1000));
    }
}
