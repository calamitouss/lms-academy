package com.route.lms.common.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.route.lms.course.dto.CourseDetailsResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.Cache;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.LoggingCacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;

/**
 * The "courses" cache in Redis.
 * The order puts the cache around the transaction: an old value is removed only after the change is committed.
 */
@Configuration
@EnableCaching(order = Ordered.LOWEST_PRECEDENCE - 1)
public class CacheConfig implements CachingConfigurer {

    public static final String COURSES = "courses";

    @Bean
    RedisCacheManagerBuilderCustomizer coursesCache(AppProperties properties, ObjectMapper objectMapper) {
        // The serializer knows the exact type, so the JSON is turned back into the right record
        var json = new Jackson2JsonRedisSerializer<>(objectMapper, CourseDetailsResponse.class);
        return builder -> builder.withCacheConfiguration(COURSES, RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(properties.courseCacheTtl())
                .disableCachingNullValues()
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(json)));
    }

    /** If Redis is down, write a warning and use the database instead of failing the request. */
    @Override
    public CacheErrorHandler errorHandler() {
        return new LoggingCacheErrorHandler();
    }
}
