package com.route.lms.assistant.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.route.lms.common.config.AppProperties;
import com.route.lms.common.exception.BusinessException;
import com.route.lms.common.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Slf4j
@Component
public class AssistantClient {

    private final HttpClient http;
    private final ObjectMapper objectMapper;
    private final URI uri;
    private final String internalKey;
    private final Duration timeout;

    public AssistantClient(AppProperties properties, ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.uri = URI.create(properties.assistant().baseUrl().replaceAll("/+$", "") + "/internal/assist");
        this.internalKey = properties.assistant().internalKey();
        this.timeout = properties.assistant().timeout();
        HttpClient.Builder builder = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(3));
        String caFile = properties.assistant().caFile();
        if ("https".equals(uri.getScheme()) && StringUtils.hasText(caFile)) {
            builder.sslContext(trustOnly(Path.of(caFile)));
        }
        this.http = builder.build();
    }

    // Java does not read this file by itself, and Vercel puts its private certificate in it
    private static SSLContext trustOnly(Path caFile) {
        try (InputStream in = Files.newInputStream(caFile)) {
            KeyStore trusted = KeyStore.getInstance(KeyStore.getDefaultType());
            trusted.load(null);
            for (Certificate certificate : CertificateFactory.getInstance("X.509").generateCertificates(in)) {
                trusted.setCertificateEntry("ca-" + trusted.size(), certificate);
            }
            TrustManagerFactory factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
            factory.init(trusted);
            SSLContext context = SSLContext.getInstance("TLS");
            context.init(null, factory.getTrustManagers(), null);
            return context;
        } catch (IOException | GeneralSecurityException e) {
            throw new IllegalStateException("Cannot read the certificates in " + caFile, e);
        }
    }

    public String answerQuestion(String lessonTitle, String lessonContent, String question) {
        return call(Map.of("type", "LESSON_QUESTION",
                "lessonTitle", lessonTitle, "lessonContent", lessonContent, "question", question));
    }

    public String draftFeedback(String assignmentDescription, int maxScore, String submission) {
        return call(Map.of("type", "FEEDBACK_DRAFT",
                "assignmentDescription", assignmentDescription, "maxScore", maxScore, "submission", submission));
    }

    private String call(Map<String, Object> body) {
        CompletableFuture<HttpResponse<String>> future = null;
        try {
            HttpRequest request = HttpRequest.newBuilder(uri)
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .header("X-Internal-Key", internalKey)
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();
            future = http.sendAsync(request, HttpResponse.BodyHandlers.ofString());
            // limits the whole call, also reading a slow answer
            HttpResponse<String> response = future.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
            if (response.statusCode() != 200) {
                throw unavailable("it answered with status " + response.statusCode());
            }
            String content = objectMapper.readTree(response.body()).path("content").asText();
            if (content.isBlank()) {
                throw unavailable("it sent an empty answer");
            }
            return content;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            future.cancel(true);
            throw unavailable("the call was interrupted");
        } catch (TimeoutException e) {
            future.cancel(true);
            throw unavailable("no answer within " + timeout.toSeconds() + " seconds");
        } catch (ExecutionException e) {
            throw unavailable(String.valueOf(e.getCause()));
        } catch (JsonProcessingException e) {
            throw unavailable("it sent an unreadable answer");
        }
    }

    private BusinessException unavailable(String reason) {
        log.warn("assistant-service is unavailable: {}", reason);
        return new BusinessException(ErrorCode.ASSISTANT_UNAVAILABLE,
                "The AI assistant is not available right now, please try again later");
    }
}
