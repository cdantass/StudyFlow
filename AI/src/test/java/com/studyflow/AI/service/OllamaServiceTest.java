package com.studyflow.AI.ia;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * O OllamaService cria o RestClient internamente, então em vez de mockar a API fluente
 * subimos um servidor HTTP local (JDK) que faz o papel do Ollama.
 */
class OllamaServiceTest {

    private HttpServer server;
    private OllamaService service;

    private final AtomicReference<String> requestPath = new AtomicReference<>();
    private final AtomicReference<String> requestMethod = new AtomicReference<>();
    private final AtomicReference<String> requestBody = new AtomicReference<>();
    private final AtomicInteger responseStatus = new AtomicInteger(200);
    private final AtomicReference<String> responseBody = new AtomicReference<>("{\"response\":\"Resposta da IA\"}");

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/", exchange -> {
            requestPath.set(exchange.getRequestURI().getPath());
            requestMethod.set(exchange.getRequestMethod());
            requestBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));

            byte[] bytes = responseBody.get().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(responseStatus.get(), bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();

        service = new OllamaService();
        ReflectionTestUtils.setField(service, "ollamaUrl", "http://localhost:" + server.getAddress().getPort());
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    @DisplayName("generate: faz POST em /api/generate e devolve o campo 'response'")
    void generate_returnsResponseField() {
        String result = service.generate("Explique recursão");

        assertThat(result).isEqualTo("Resposta da IA");
        assertThat(requestMethod.get()).isEqualTo("POST");
        assertThat(requestPath.get()).isEqualTo("/api/generate");
    }

    @Test
    @DisplayName("generate: envia model, prompt e stream=false no corpo")
    void generate_sendsExpectedBody() {
        service.generate("Explique recursão");

        assertThat(requestBody.get())
                .contains("\"model\":\"llama3.2\"")
                .contains("\"prompt\":\"Explique recursão\"")
                .contains("\"stream\":false");
    }

    @Test
    @DisplayName("generate: lança RestClientException quando o Ollama responde erro 500")
    void generate_serverError() {
        responseStatus.set(500);
        responseBody.set("{\"error\":\"boom\"}");

        assertThatThrownBy(() -> service.generate("Oi"))
                .isInstanceOf(RestClientException.class);
    }

    @Test
    @DisplayName("generateSummary: monta o prompt de resumo com o texto informado")
    void generateSummary_buildsPrompt() {
        String result = service.generateSummary("Conteudo do PDF");

        assertThat(result).isEqualTo("Resposta da IA");
        assertThat(requestBody.get())
                .contains("resumo objetivo do texto abaixo")
                .contains("Conteudo do PDF");
    }
}