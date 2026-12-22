package com.route.assistant.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Only lms-service knows the secret key. Everybody else gets 401. */
@Component
public class InternalKeyFilter extends OncePerRequestFilter {

    private final byte[] expectedKey;

    public InternalKeyFilter(@Value("${app.internal-key}") String internalKey) {
        Assert.hasText(internalKey, "ASSISTANT_INTERNAL_KEY is missing");
        this.expectedKey = internalKey.getBytes(StandardCharsets.UTF_8);
    }

    /** Every path needs the key, except the health check used by Docker. */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().equals("/actuator/health");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String key = request.getHeader("X-Internal-Key");
        // isEqual always takes the same time, so the key cannot be guessed by measuring the answer time
        if (key == null || !MessageDigest.isEqual(expectedKey, key.getBytes(StandardCharsets.UTF_8))) {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            return;
        }
        chain.doFilter(request, response);
    }
}
