package com.studyflow.AI.ia;

import com.studyflow.AI.infra.exception.AiResponseException;
import com.studyflow.AI.service.OllamaService;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OllamaServiceTest {

    private HttpServer server;
    private OllamaService service;

    private final AtomicReference<String> requestPath = new AtomicReference<>();
    private final AtomicReference<String> requestBody = new AtomicReference<>();
    private final AtomicInteger responseStatus = new AtomicInteger(200);
    private final AtomicReference<String> responseBody =
            new AtomicReference<>("{\"response\":\"Resposta da IA\"}");

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            requestPath.set(exchange.getRequestURI().getPath());
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));

            byte[] bytes = responseBody.get().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(responseStatus.get(), bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();

        RestClient client = RestClient.builder()
                .baseUrl("http://localhost:" + server.getAddress().getPort())
                .build();

        service = new OllamaService(client, "llama3.1:8b", 8192);
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    @DisplayName("generate: faz POST em /api/generate e devolve o campo 'response'")
    void generate_returnsResponseField() {
        assertThat(service.generate("Explique recursão")).isEqualTo("Resposta da IA");
        assertThat(requestPath.get()).isEqualTo("/api/generate");
    }

    @Test
    @DisplayName("generate: envia model, prompt, stream=false e num_ctx")
    void generate_sendsExpectedBody() {
        service.generate("Explique recursão");

        assertThat(requestBody.get())
                .contains("\"model\":\"llama3.1:8b\"")
                .contains("\"prompt\":\"Explique recursão\"")
                .contains("\"stream\":false")
                .contains("\"num_ctx\":8192");
    }

    @Test
    @DisplayName("generate: lança RestClientException quando o Ollama responde 500")
    void generate_serverError() {
        responseStatus.set(500);
        responseBody.set("{\"error\":\"boom\"}");

        assertThatThrownBy(() -> service.generate("Oi"))
                .isInstanceOf(RestClientException.class);
    }

    @Test
    @DisplayName("generate: lança AiResponseException quando não há campo 'response'")
    void generate_missingResponseField() {
        responseBody.set("{}");

        assertThatThrownBy(() -> service.generate("Oi"))
                .isInstanceOf(AiResponseException.class);
    }

    @Test
    @DisplayName("generateSummary: monta o prompt de resumo")
    void generateSummary_buildsPrompt() {
        service.generateSummary("Conteudo do PDF");

        assertThat(requestBody.get())
                .contains("resumo objetivo do texto abaixo")
                .contains("Conteudo do PDF");
    }
}