package com.route.lms.course.controller;

import com.route.lms.common.config.AppProperties;
import com.route.lms.common.config.ClockConfig;
import com.route.lms.common.security.AuthUser;
import com.route.lms.common.security.JwtService;
import com.route.lms.common.security.SecurityConfig;
import com.route.lms.course.service.CourseService;
import com.route.lms.user.entity.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Only the web layer: real security and real tokens, but a fake service and no database. */
@WebMvcTest(CourseController.class)
@Import({SecurityConfig.class, JwtService.class, ClockConfig.class})
@EnableConfigurationProperties(AppProperties.class)
@ActiveProfiles("test")
class CourseControllerTest {

    private static final String VALID = """
            {"title": "Spring Boot", "description": "REST APIs", "level": "BEGINNER", "tags": ["java"]}""";

    @Autowired MockMvc mvc;
    @Autowired JwtService jwtService;
    @MockitoBean CourseService courseService;

    @Test
    void validRequest_returns201() throws Exception {
        mvc.perform(post("/api/v1/courses").header("Authorization", token(Role.INSTRUCTOR))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isCreated());
        verify(courseService).create(any(), any());
    }

    @Test
    void invalidBody_returns400WithTheFields() throws Exception {
        mvc.perform(post("/api/v1/courses").header("Authorization", token(Role.INSTRUCTOR))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\": \"ab\", \"level\": \"BEGINNER\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.path").value("/api/v1/courses"))
                .andExpect(jsonPath("$.fieldErrors[*].field", containsInAnyOrder("title", "description")));
        verifyNoInteractions(courseService);
    }

    @Test
    void noToken_returns401() throws Exception {
        mvc.perform(post("/api/v1/courses").contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        verifyNoInteractions(courseService);
    }

    @Test
    void changedToken_returns401() throws Exception {
        mvc.perform(get("/api/v1/courses").header("Authorization", token(Role.STUDENT) + "x"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void wrongRole_returns403() throws Exception {
        mvc.perform(post("/api/v1/courses").header("Authorization", token(Role.STUDENT))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        verifyNoInteractions(courseService);
    }

    @Test
    void pageSizeAbove50_returns400() throws Exception {
        mvc.perform(get("/api/v1/courses?size=51").header("Authorization", token(Role.STUDENT)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("size"));
    }

    @Test
    void unexpectedError_returns500WithoutDetails() throws Exception {
        org.mockito.Mockito.when(courseService.getDetails(any(), any()))
                .thenThrow(new IllegalStateException("secret detail"));
        mvc.perform(get("/api/v1/courses/1").header("Authorization", token(Role.STUDENT)))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value("Something went wrong, please try again later"));
    }

    @Test
    void corsAllowsOnlyTheConfiguredOrigin() throws Exception {
        mvc.perform(options("/api/v1/courses").header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"));
        mvc.perform(options("/api/v1/courses").header("Origin", "http://evil.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }

    private String token(Role role) {
        return "Bearer " + jwtService.createAccessToken(new AuthUser(1L, "user@test.com", role));
    }
}
