package com.route.lms.assistant.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.route.lms.TestSettings;
import com.route.lms.common.exception.BusinessException;
import com.route.lms.common.exception.ErrorCode;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.KeyStore;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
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

    @Test
    void privateCertificate_isTrustedOnlyWithItsFile(@TempDir Path folder) throws Exception {
        Path store = folder.resolve("server.p12");
        Path caFile = folder.resolve("ca.crt");
        keytool("-genkeypair", "-alias", "server", "-keyalg", "RSA", "-dname", "CN=localhost",
                "-ext", "san=dns:localhost", "-storetype", "PKCS12", "-keystore", store.toString());
        keytool("-exportcert", "-rfc", "-alias", "server", "-file", caFile.toString(), "-keystore", store.toString());

        server.stop(0);
        HttpsServer https = HttpsServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        https.setHttpsConfigurator(new HttpsConfigurator(serverContext(store)));
        https.createContext("/internal/assist", exchange -> {
            byte[] body = "{\"content\": \"Safe\"}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        https.start();
        server = https;

        String url = "https://localhost:" + https.getAddress().getPort() + "/";
        Duration timeout = Duration.ofSeconds(5);
        assertThat(new AssistantClient(TestSettings.withAssistant(url, timeout, caFile.toString()), new ObjectMapper())
                .answerQuestion("Variables", "A variable is a box", "What is it?")).isEqualTo("Safe");
        assertUnavailable(new AssistantClient(TestSettings.withAssistant(url, timeout), new ObjectMapper()));
    }

    private static void keytool(String... args) throws Exception {
        List<String> command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "keytool").toString()));
        command.addAll(List.of(args));
        command.addAll(List.of("-storepass", "changeit"));
        assertThat(new ProcessBuilder(command).inheritIO().start().waitFor()).isZero();
    }

    private static SSLContext serverContext(Path store) throws Exception {
        KeyStore keys = KeyStore.getInstance(store.toFile(), "changeit".toCharArray());
        KeyManagerFactory factory = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
        factory.init(keys, "changeit".toCharArray());
        SSLContext context = SSLContext.getInstance("TLS");
        context.init(factory.getKeyManagers(), null, null);
        return context;
    }

    private void assertUnavailable() {
        assertUnavailable(client());
    }

    private void assertUnavailable(AssistantClient client) {
        BusinessException ex = catchThrowableOfType(BusinessException.class,
                () -> client.draftFeedback("Build an API", 100, "my work"));
        assertThat(ex.getCode()).isEqualTo(ErrorCode.ASSISTANT_UNAVAILABLE);
    }

    private AssistantClient client() {
        return new AssistantClient(TestSettings.withAssistant(
                "http://localhost:" + server.getAddress().getPort(), Duration.ofSeconds(1)), new ObjectMapper());
    }
}
