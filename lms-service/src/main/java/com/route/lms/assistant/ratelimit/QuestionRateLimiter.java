package com.route.lms.assistant.ratelimit;

import com.route.lms.common.config.AppProperties;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * At most N questions per student in the last hour.
 * The counters are in memory: they restart with the application and are not shared between two copies of it.
 */
@Component
public class QuestionRateLimiter {

    private static final Duration WINDOW = Duration.ofHours(1);

    private final ConcurrentHashMap<Long, Deque<Instant>> questions = new ConcurrentHashMap<>();
    private final int limit;
    private final Clock clock;

    public QuestionRateLimiter(AppProperties properties, Clock clock) {
        this.limit = properties.assistant().questionsPerHour();
        this.clock = clock;
    }

    /** True if the student may ask now. compute() lets only one thread at a time change a student's counter. */
    public boolean tryAcquire(Long studentId) {
        AtomicBoolean allowed = new AtomicBoolean();
        questions.compute(studentId, (id, times) -> {
            Deque<Instant> recent = times == null ? new ArrayDeque<>() : times;
            Instant now = clock.instant();
            while (!recent.isEmpty() && !recent.peekFirst().isAfter(now.minus(WINDOW))) {
                recent.removeFirst();
            }
            if (recent.size() < limit) {
                recent.addLast(now);
                allowed.set(true);
            }
            return recent;
        });
        return allowed.get();
    }
}
