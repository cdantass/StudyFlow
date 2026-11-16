package com.studyflow.AI.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final long WINDOW_MS = 60_000L;

    private static final int AUTH_LIMIT = 10;

    private static final int AI_LIMIT = 20;

    private static final int MAX_TRACKED_KEYS = 10_000;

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

        if (group == null) {
            chain.doFilter(request, response);
            return;
        }

        int limit = "auth".equals(group) ? AUTH_LIMIT : AI_LIMIT;

        String key = group + ":" + resolveClientIp(request);

        if (!allow(key, limit)) {

            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", "60");
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");

            response.getWriter().write(
                    """
                    {
                      "timestamp": "%s",
                      "status": 429,
                      "error": "Too Many Requests",
                      "message": "Muitas tentativas. Aguarde um minuto."
                    }
                    """.formatted(LocalDateTime.now())
            );

            return;
        }

        chain.doFilter(request, response);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return HttpMethod.OPTIONS.matches(request.getMethod());
    }

    private String groupOf(HttpServletRequest request) {

        if (!HttpMethod.POST.matches(request.getMethod())) {
            return null;
        }

        String path = request.getRequestURI();

        // Login e cadastro público
        if (path.equals("/auth/login") || path.equals("/users")) {
            return "auth";
        }

        if (path.matches("^/materials/\\d+/ask$")
                || path.matches("^/materials/\\d+/summaries$")
                || path.matches("^/subjects/\\d+/flashcards$")
                || path.matches("^/subjects/\\d+/adaptive-quiz$")
                || path.matches("^/chat/\\d+/messages$")
                || path.matches("^/quiz/follow-up/\\d+$")) {
            return "ai";
        }

        return null;
    }

    private boolean allow(String key, int limit) {

        long now = System.currentTimeMillis();

        cleanupExpiredWindows(now);

        Window updated = windows.compute(key, (ignored, current) -> {

            if (current == null || now - current.start() >= WINDOW_MS) {
                return new Window(now, 1);
            }

            return new Window(current.start(), current.count() + 1);
        });

        return updated.count() <= limit;
    }

    private void cleanupExpiredWindows(long now) {

        if (windows.size() < MAX_TRACKED_KEYS) {
            return;
        }

        windows.entrySet().removeIf(entry -> now - entry.getValue().start() >= WINDOW_MS);
    }

    private String resolveClientIp(HttpServletRequest request) {

        String forwardedFor = request.getHeader("X-Forwarded-For");

        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }

        return request.getRemoteAddr();
    }
}