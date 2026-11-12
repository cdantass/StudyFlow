package com.studyflow.AI.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Janela fixa por IP e por grupo de rotas, em memória (uma instância do backend).
 * Se for rodar mais de uma instância, troque por Bucket4j + Redis.
 * Atrás de proxy reverso, defina server.forward-headers-strategy=native para o IP ser o real.
 */
public class RateLimitFilter extends OncePerRequestFilter {

    private static final long WINDOW_MS = 60_000;
    private static final int AUTH_LIMIT = 10;   // login e cadastro por minuto
    private static final int AI_LIMIT = 20;     // chamadas que acionam o Ollama por minuto

    private record Window(long start, int count) {
    }

    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain
    ) throws ServletException, IOException {

        String group = groupOf(request);

        if (group != null) {
            int limit = group.equals("auth") ? AUTH_LIMIT : AI_LIMIT;
            String key = group + ":" + request.getRemoteAddr();

            if (!allow(key, limit)) {
                response.setStatus(429);
                response.setHeader("Retry-After", "60");
                response.setContentType("application/json");
                response.setCharacterEncoding("UTF-8");
                response.getWriter().write(
                        "{\"status\":429,\"error\":\"Too Many Requests\","
                                + "\"message\":\"Muitas tentativas. Aguarde um minuto.\"}");
                return;
            }
        }

        chain.doFilter(request, response);
    }

    private String groupOf(HttpServletRequest request) {
        if (!"POST".equals(request.getMethod())) {
            return null;
        }
        String path = request.getRequestURI();

        if (path.equals("/auth/login") || path.equals("/users")) {
            return "auth";
        }
        if (path.contains("/materials") || path.contains("/ask") || path.contains("/summaries")
                || path.startsWith("/chat/") || path.contains("/adaptive-quiz")
                || path.contains("/flashcards") || path.contains("/follow-up")
                || path.startsWith("/quiz/questions/")) {
            return "ai";
        }
        return null;
    }

    private boolean allow(String key, int limit) {
        long now = System.currentTimeMillis();

        if (windows.size() > 10_000) {
            windows.entrySet().removeIf(e -> now - e.getValue().start() > WINDOW_MS);
        }

        Window updated = windows.compute(key, (k, w) ->
                (w == null || now - w.start() > WINDOW_MS)
                        ? new Window(now, 1)
                        : new Window(w.start(), w.count() + 1));

        return updated.count() <= limit;
    }
}