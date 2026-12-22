package com.route.assistant;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The whole service with a fake OpenAI server, so the tests need no API key and no internet. */
@SpringBootTest(properties = {"app.internal-key=test-key", "spring.ai.openai.api-key=fake"})
@AutoConfigureMockMvc
class AssistantApplicationTest {

    private static final String QUESTION = """
            {"type": "LESSON_QUESTION", "lessonTitle": "Loops", "lessonContent": "for (int i = 0; i < 3; i++) { }",
             "question": "What is a loop?"}""";
    private static final String FEEDBACK = """
            {"type": "FEEDBACK_DRAFT", "assignmentDescription": "Build an API", "maxScore": 100,
             "submission": "my work"}""";

    private static final HttpServer OPEN_AI = startFakeOpenAi();
    private static volatile int providerStatus = 200;
    private static volatile String prompt;

    @Autowired MockMvc mvc;

    @DynamicPropertySource
    static void provider(DynamicPropertyRegistry registry) {
        registry.add("spring.ai.openai.base-url", () -> "http://localhost:" + OPEN_AI.getAddress().getPort());
        registry.add("spring.ai.openai.chat.completions-path", () -> "/v1/chat/completions");
    }

    @BeforeEach
    void reset() {
        providerStatus = 200;
        prompt = null;
    }

    @AfterAll
    static void stop() {
        OPEN_AI.stop(0);
    }

    @Test
    void lessonQuestion_sendsTheLessonAndTheRules() throws Exception {
        assist("test-key", QUESTION).andExpect(status().isOk()).andExpect(jsonPath("$.content").value("The answer"));
        assertThat(prompt).contains("for (int i = 0; i < 3; i++) { }", "What is a loop?",
                "This lesson does not cover that question");
    }

    @Test
    void feedbackDraft_asksForNoScore() throws Exception {
        assist("test-key", FEEDBACK).andExpect(status().isOk()).andExpect(jsonPath("$.content").value("The answer"));
        assertThat(prompt).contains("Build an API", "my work", "Strengths, Problems, Suggestion", "Do NOT give a score");
    }

    @Test
    void missingOrWrongKey_returns401() throws Exception {
        assist("wrong", QUESTION).andExpect(status().isUnauthorized());
        mvc.perform(post("/internal/assist").contentType(MediaType.APPLICATION_JSON).content(QUESTION))
                .andExpect(status().isUnauthorized());
        assertThat(prompt).as("the AI was not called").isNull();
    }

    @Test
    void unknownTypeOrMissingField_returns400() throws Exception {
        assist("test-key", "{\"type\": \"JOKE\"}").andExpect(status().isBadRequest());
        assist("test-key", QUESTION.replace("What is a loop?", "")).andExpect(status().isBadRequest());
    }

    @Test
    void providerError_returns502() throws Exception {
        providerStatus = 500;
        assist("test-key", QUESTION).andExpect(status().isBadGateway());
    }

    private ResultActions assist(String key, String body) throws Exception {
        return mvc.perform(post("/internal/assist").header("X-Internal-Key", key)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static HttpServer startFakeOpenAi() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
            server.createContext("/v1/chat/completions", exchange -> {
                prompt = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                byte[] answer = """
                        {"id": "1", "object": "chat.completion", "created": 1, "model": "fake", "choices": [{"index": 0,
                         "message": {"role": "assistant", "content": "The answer"}, "finish_reason": "stop"}]}"""
                        .getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(providerStatus, answer.length);
                exchange.getResponseBody().write(answer);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
