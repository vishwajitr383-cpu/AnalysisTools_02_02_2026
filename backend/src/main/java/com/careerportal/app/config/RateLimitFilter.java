package com.careerportal.app.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

public class RateLimitFilter extends OncePerRequestFilter {
    private static final long WINDOW_MILLIS = 60_000;
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private final AtomicLong lastCleanup = new AtomicLong();

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        int limit = limitFor(request);
        if (limit == 0) {
            filterChain.doFilter(request, response);
            return;
        }

        long now = System.currentTimeMillis();
        String key = request.getRemoteAddr() + ":" + request.getRequestURI();
        Window window = windows.compute(key, (ignored, current) ->
                current == null || now - current.startedAt >= WINDOW_MILLIS
                        ? new Window(now)
                        : current
        );
        if (window.requests.incrementAndGet() > limit) {
            response.setStatus(429);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.setHeader("Retry-After", "60");
            response.getWriter().write("{\"message\":\"Too many requests. Try again shortly.\"}");
            return;
        }
        cleanup(now);
        filterChain.doFilter(request, response);
    }

    private int limitFor(HttpServletRequest request) {
        if (!"POST".equals(request.getMethod())) return 0;
        return switch (request.getRequestURI()) {
            case "/auth/login" -> 10;
            case "/auth/register", "/auth/register/recruiter" -> 20;
            case "/auth/verification/request", "/auth/password/forgot" -> 5;
            default -> 0;
        };
    }

    private void cleanup(long now) {
        long previous = lastCleanup.get();
        if (now - previous < WINDOW_MILLIS || !lastCleanup.compareAndSet(previous, now)) return;
        windows.entrySet().removeIf(entry -> now - entry.getValue().startedAt >= WINDOW_MILLIS * 2);
    }

    private static final class Window {
        private final long startedAt;
        private final AtomicInteger requests = new AtomicInteger();

        private Window(long startedAt) {
            this.startedAt = startedAt;
        }
    }
}
