package com.route.lms.it;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.fppt.jedismock.RedisServer;
import com.route.lms.assistant.client.AssistantClient;
import com.route.lms.certificate.service.CertificateService;
import com.route.lms.user.entity.Role;
import com.route.lms.user.entity.User;
import com.route.lms.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/**
 * Starts the whole application against a real Oracle schema (TEST_DB_*) and a small in-memory Redis.
 * Only assistant-service is fake. Every test starts with empty tables and one admin.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
abstract class IntegrationTest {

    static final String PASSWORD = "Password123";
    private static final List<String> TABLES = List.of("certificates", "submissions", "assignments", "lesson_progress",
            "enrollments", "cohorts", "lessons", "course_tags", "courses", "tags", "refresh_tokens", "users");
    private static final RedisServer REDIS = startRedis();

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired CacheManager cacheManager;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder passwordEncoder;
    @MockitoBean AssistantClient assistantClient;
    @MockitoSpyBean CertificateService certificateService;

    @DynamicPropertySource
    static void redis(DynamicPropertyRegistry registry) {
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", REDIS::getBindPort);
    }

    @BeforeEach
    void emptyDatabase() {
        String schema = jdbc.queryForObject("SELECT user FROM dual", String.class);
        assertThat(schema).as("these tests delete all rows, so they only run in a schema named ...TEST...")
                .containsIgnoringCase("test");
        TABLES.forEach(table -> jdbc.update("DELETE FROM " + table));
        cacheManager.getCache("courses").clear();
        users.save(User.builder().fullName("Admin").email("admin@test.com").password(passwordEncoder.encode(PASSWORD))
                .role(Role.ADMIN).createdAt(LocalDateTime.now()).build());
    }

    // ---- small helpers that make the tests read like a story ----

    record Result(int status, JsonNode body) {
        long id() {
            return body.path("id").asLong();
        }

        String code() {
            return body.path("code").asText();
        }
    }

    Result call(HttpMethod method, String path, String token, String body) {
        try {
            MockHttpServletRequestBuilder request = request(method, URI.create("/api/v1" + path));
            if (token != null) {
                request.header("Authorization", "Bearer " + token);
            }
            if (body != null) {
                request.contentType(MediaType.APPLICATION_JSON).content(body);
            }
            MockHttpServletResponse response = mvc.perform(request).andReturn().getResponse();
            return new Result(response.getStatus(),
                    json.readTree(response.getContentAsString(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    Result get(String path, String token) {
        return call(HttpMethod.GET, path, token, null);
    }

    Result post(String path, String token, String body) {
        return call(HttpMethod.POST, path, token, body);
    }

    /** Fails the test immediately if the status is not the expected one. */
    static Result expect(int status, Result result) {
        assertThat(result.status()).as("%s", result.body()).isEqualTo(status);
        return result;
    }

    static void expectError(int status, String code, Result result) {
        expect(status, result);
        assertThat(result.code()).isEqualTo(code);
    }

    String login(String email) {
        return expect(200, post("/auth/login", null,
                "{\"email\": \"%s\", \"password\": \"%s\"}".formatted(email, PASSWORD))).body().get("accessToken").asText();
    }

    static String userJson(String name, String email) {
        return "{\"fullName\": \"%s\", \"email\": \"%s\", \"password\": \"%s\", \"phone\": \"01012345678\"}"
                .formatted(name, email, PASSWORD);
    }

    String newInstructor(String email) {
        expect(201, post("/admin/users", login("admin@test.com"), userJson("Omar Hany", email)));
        return login(email);
    }

    String newStudent(String name, String email) {
        expect(201, post("/auth/register", null, userJson(name, email)));
        return login(email);
    }

    long newPublishedCourse(String instructor, String title, int lessons, Long prerequisiteId) {
        long id = expect(201, post("/courses", instructor, """
                {"title": "%s", "description": "About it", "level": "BEGINNER", "tags": ["Java", "spring"],
                 "prerequisiteId": %s}""".formatted(title, prerequisiteId))).id();
        for (int i = lessons; i >= 1; i--) {
            addLesson(instructor, id, i);
        }
        expect(200, call(HttpMethod.PATCH, "/courses/" + id + "/publish", instructor, null));
        return id;
    }

    Result addLesson(String instructor, long courseId, int order) {
        return post("/courses/" + courseId + "/lessons", instructor, """
                {"title": "Lesson %d", "content": "Text %d", "orderIndex": %d, "durationMinutes": 20}"""
                .formatted(order, order, order));
    }

    long newCohort(long courseId, int capacity) {
        return expect(201, post("/admin/cohorts", login("admin@test.com"), """
                {"courseId": %d, "name": "Feb 2027", "startDate": "2027-02-01", "endDate": "2027-04-01",
                 "capacity": %d}""".formatted(courseId, capacity))).id();
    }

    Result changeStatus(long cohortId, String status) {
        return call(HttpMethod.PATCH, "/admin/cohorts/" + cohortId + "/status", login("admin@test.com"),
                "{\"status\": \"" + status + "\"}");
    }

    private static RedisServer startRedis() {
        try {
            return RedisServer.newRedisServer().start();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
