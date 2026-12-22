package com.route.lms.assistant.ratelimit;

import com.route.lms.TestClock;
import com.route.lms.TestSettings;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class QuestionRateLimiterTest {

    private final TestClock clock = new TestClock();
    private final QuestionRateLimiter limiter = new QuestionRateLimiter(TestSettings.defaults(), clock);

    @Test
    void tenQuestionsPerHourForEachStudent() {
        for (int i = 0; i < 10; i++) {
            assertThat(limiter.tryAcquire(1L)).isTrue();
        }
        assertThat(limiter.tryAcquire(1L)).isFalse();
        assertThat(limiter.tryAcquire(2L)).as("another student has another counter").isTrue();

        clock.advance(Duration.ofMinutes(60));
        assertThat(limiter.tryAcquire(1L)).isTrue();
    }

    @Test
    void stillTenWhen100RequestsArriveTogether() {
        AtomicInteger allowed = new AtomicInteger();
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 100; i++) {
                executor.submit(() -> {
                    if (limiter.tryAcquire(1L)) {
                        allowed.incrementAndGet();
                    }
                });
            }
        }
        assertThat(allowed).hasValue(10);
    }
}
