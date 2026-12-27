package com.route.lms.auth.service;

import com.route.lms.common.exception.BusinessException;
import com.route.lms.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// 10 wrong passwords in 15 minutes, per email and address
@Component
@RequiredArgsConstructor
public class LoginLimiter {

    static final int LIMIT = 10;
    static final Duration WINDOW = Duration.ofMinutes(15);

    private final Clock clock;
    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();

    // call this before checking the password, or many requests at once get past the limit
    public void attempt(String email, String address) {
        Instant now = clock.instant();
        if (attempts.size() >= 10_000) {
            attempts.values().removeIf(a -> a.isOver(now));
        }
        Attempts current = attempts.compute(key(email, address), (key, old) -> old == null || old.isOver(now)
                ? new Attempts(1, now)
                : new Attempts(old.count() + 1, old.since()));
        if (current.count() > LIMIT) {
            throw new BusinessException(ErrorCode.TOO_MANY_LOGINS, "Too many wrong passwords. Try again in 15 minutes.");
        }
    }

    public void succeeded(String email, String address) {
        attempts.remove(key(email, address));
    }

    private static String key(String email, String address) {
        return address + " " + email;
    }

    private record Attempts(int count, Instant since) {
        boolean isOver(Instant now) {
            return !since.plus(WINDOW).isAfter(now);
        }
    }
}
