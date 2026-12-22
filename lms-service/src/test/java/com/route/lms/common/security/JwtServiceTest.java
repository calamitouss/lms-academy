package com.route.lms.common.security;

import com.route.lms.TestClock;
import com.route.lms.TestSettings;
import com.route.lms.user.entity.Role;
import io.jsonwebtoken.ExpiredJwtException;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private final TestClock clock = new TestClock();
    private final JwtService service = new JwtService(TestSettings.defaults(), clock);

    @Test
    void tokenWorksFor15MinutesOnly() {
        AuthUser user = new AuthUser(5L, "mona@test.com", Role.STUDENT);
        String token = service.createAccessToken(user);

        clock.advance(Duration.ofMinutes(14));
        assertThat(service.parse(token)).isEqualTo(user);

        clock.advance(Duration.ofMinutes(2));
        assertThatThrownBy(() -> service.parse(token)).isInstanceOf(ExpiredJwtException.class);
    }
}
