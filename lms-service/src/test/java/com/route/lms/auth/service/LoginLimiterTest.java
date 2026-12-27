package com.route.lms.auth.service;

import com.route.lms.common.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginLimiterTest {

    private static final String MONA = "mona@test.com";

    private Instant now = Instant.parse("2027-01-01T10:00:00Z");
    private final LoginLimiter limiter = new LoginLimiter(new Clock() {
        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    });

    @Test
    void theEleventhPasswordIsRefusedOnThatComputerOnly() {
        attempt(10);
        assertThatThrownBy(() -> attempt(1)).isInstanceOf(BusinessException.class);
        assertThatCode(() -> limiter.attempt(MONA, "2.2.2.2")).doesNotThrowAnyException();
        assertThatCode(() -> limiter.attempt("ali@test.com", "1.1.1.1")).doesNotThrowAnyException();
    }

    @Test
    void afterFifteenMinutesItWorksAgain() {
        attempt(10);
        now = now.plus(LoginLimiter.WINDOW);
        assertThatCode(() -> attempt(1)).doesNotThrowAnyException();
    }

    @Test
    void theRightPasswordStartsAgainFromZero() {
        attempt(10);
        limiter.succeeded(MONA, "1.1.1.1");
        assertThatCode(() -> attempt(10)).doesNotThrowAnyException();
    }

    private void attempt(int times) {
        for (int i = 0; i < times; i++) {
            limiter.attempt(MONA, "1.1.1.1");
        }
    }
}
