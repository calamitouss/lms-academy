package com.route.lms.common.aop;

import com.route.lms.common.config.AppProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import java.time.Duration;

/** Logs every service method slower than the limit, without touching the services themselves. */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class SlowMethodAspect {

    private final AppProperties properties;

    @Around("within(com.route.lms..service..*)")
    public Object measure(ProceedingJoinPoint call) throws Throwable {
        long start = System.nanoTime();
        try {
            return call.proceed();
        } finally {
            Duration took = Duration.ofNanos(System.nanoTime() - start);
            if (took.compareTo(properties.slowMethodThreshold()) > 0) {
                log.warn("Slow method {} took {} ms", call.getSignature().toShortString(), took.toMillis());
            }
        }
    }
}
