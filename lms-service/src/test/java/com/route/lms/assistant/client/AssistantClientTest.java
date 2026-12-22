package com.route.lms.assistant.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.route.lms.TestSettings;
import com.route.lms.common.exception.BusinessException;
import com.route.lms.common.exception.ErrorCode;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

/** A small real HTTP server plays the role of assistant-service. */
class AssistantClientTest {

    private HttpServer server;
    private volatile int status = 200;
    private volatile long delayMillis = 0;
    private final AtomicReference<String> receivedKey = new AtomicReference<>();
    private final AtomicReference<String> receivedBody = new AtomicReference<>();

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/internal/assist", exchange -> {
            receivedKey.set(exchange.getRequestHeaders().getFirst("X-Internal-Key"));
            receivedBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            // The headers are sent at once and the body late: a slow answer must be stopped too
            byte[] body = "{\"content\": \"A box for a value\"}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, body.length);
            try {
                Thread.sleep(delayMillis);
                exchange.getResponseBody().write(body);
            } catch (InterruptedException | IOException ignored) {
                // the client gave up
            }
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void sendsTheKeyAndReturnsTheAnswer() {
        assertThat(client().answerQuestion("Variables", "A variable is a box", "What is it?"))
                .isEqualTo("A box for a value");
        assertThat(receivedKey).hasValue("test-key");
        assertThat(receivedBody.get()).contains("\"type\":\"LESSON_QUESTION\"", "\"question\":\"What is it?\"");
    }

    @Test
    void errorStatus_isUnavailable() {
        status = 502;
        assertUnavailable();
    }

    @Test
    void slowAnswer_isUnavailable() {
        delayMillis = 5000;
        long start = System.nanoTime();
        assertUnavailable();
        assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(3));
    }

    @Test
    void stoppedService_isUnavailable() {
        server.stop(0);
        assertUnavailable();
    }

    private void assertUnavailable() {
        BusinessException ex = catchThrowableOfType(BusinessException.class,
                () -> client().draftFeedback("Build an API", 100, "my work"));
        assertThat(ex.getCode()).isEqualTo(ErrorCode.ASSISTANT_UNAVAILABLE);
    }

    private AssistantClient client() {
        return new AssistantClient(TestSettings.withAssistant(
                "http://localhost:" + server.getAddress().getPort(), Duration.ofSeconds(1)), new ObjectMapper());
    }
}
