package com.feedboard.common.security;

import com.feedboard.common.exception.ApiErrorResponse;
import com.feedboard.common.exception.ApiException;
import com.feedboard.config.RateLimitProperties;
import tools.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.ByteArrayInputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class ApiAbuseControlFilter extends OncePerRequestFilter {
    private static final Pattern POST_CREATE = Pattern.compile("^/api/v1/boards/([A-Za-z0-9_-]{16})/posts$");
    private static final Pattern VOTE = Pattern.compile(
            "^/api/v1/boards/([A-Za-z0-9_-]{16})/posts/([1-9][0-9]*)/votes$"
    );
    private static final int MAX_BUCKETS = 20_000;
    private final VoterKeyService voterKeys;
    private final CredentialService credentials;
    private final ObjectMapper objectMapper;
    private final RateLimitProperties limits;
    private final int maxRequestBodyBytes;
    private final Map<String, Bucket> buckets = new HashMap<>();
    private long lastCleanupAt;

    public ApiAbuseControlFilter(
            VoterKeyService voterKeys,
            CredentialService credentials,
            ObjectMapper objectMapper,
            RateLimitProperties limits,
            @Value("${feedboard.request.max-body-bytes:16384}") int maxRequestBodyBytes
    ) {
        this.voterKeys = voterKeys;
        this.credentials = credentials;
        this.objectMapper = objectMapper;
        this.limits = limits;
        this.maxRequestBodyBytes = maxRequestBodyBytes;
        validateConfiguration();
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        HttpServletRequest effectiveRequest = request;
        if (apiPath(request).startsWith("/api/") && request.getContentLengthLong() != 0) {
            if (request.getContentLengthLong() > maxRequestBodyBytes) {
                writeError(response, request, HttpStatus.PAYLOAD_TOO_LARGE, "request_body_too_large",
                        "The request body exceeds the configured size limit.", 0);
                return;
            }
            byte[] body = request.getInputStream().readNBytes(maxRequestBodyBytes + 1);
            if (body.length > maxRequestBodyBytes) {
                writeError(response, request, HttpStatus.PAYLOAD_TOO_LARGE, "request_body_too_large",
                        "The request body exceeds the configured size limit.", 0);
                return;
            }
            effectiveRequest = new CachedBodyRequest(request, body);
        }

        LimitSelection selection = selectLimit(request);
        if (selection != null) {
            Decision decision = acquire(selection.key(), selection.limit());
            if (!decision.allowed()) {
                writeError(response, request, HttpStatus.TOO_MANY_REQUESTS, "rate_limit_exceeded",
                        "Too many requests. Try again in " + decision.retryAfterSeconds() + " seconds.",
                        decision.retryAfterSeconds());
                return;
            }
        }
        filterChain.doFilter(effectiveRequest, response);
    }

    private LimitSelection selectLimit(HttpServletRequest request) {
        String path = apiPath(request);
        String method = request.getMethod();
        RateLimitProperties.Limit limit;
        String identity = request.getRemoteAddr();
        String scope;

        if ("POST".equals(method) && "/api/v1/boards".equals(path)) {
            limit = limits.getBoardCreate();
            scope = "board-create";
        } else if ("POST".equals(method) && POST_CREATE.matcher(path).matches()) {
            limit = limits.getPostCreate();
            scope = "post-create";
        } else {
            Matcher vote = VOTE.matcher(path);
            if (!vote.matches() || !("POST".equals(method) || "DELETE".equals(method))) {
                return null;
            }
            limit = limits.getVote();
            scope = "vote";
            String voterKey = request.getHeader("X-Voter-Key");
            try {
                identity += ":" + voterKeys.hash(voterKey);
            } catch (ApiException ignored) {
                // Invalid keys are still bounded by the requester's IP and rejected by the controller.
            }
        }

        return new LimitSelection(credentials.hash(scope + ":" + identity), limit);
    }

    private String apiPath(HttpServletRequest request) {
        String requestUri = request.getRequestURI();
        String contextPath = request.getContextPath();
        return contextPath != null && !contextPath.isEmpty() && requestUri.startsWith(contextPath)
                ? requestUri.substring(contextPath.length())
                : requestUri;
    }

    private synchronized Decision acquire(String key, RateLimitProperties.Limit limit) {
        long now = System.currentTimeMillis();
        cleanupExpired(now, limit.getWindowSeconds() * 1000L);
        Bucket bucket = buckets.get(key);
        if (bucket == null) {
            if (buckets.size() >= MAX_BUCKETS) {
                return new Decision(false, 1);
            }
            bucket = new Bucket(now + limit.getWindowSeconds() * 1000L);
            buckets.put(key, bucket);
        }
        if (now >= bucket.expiresAt) {
            bucket.expiresAt = now + limit.getWindowSeconds() * 1000L;
            bucket.count = 0;
        }
        if (bucket.count >= limit.getCapacity()) {
            long seconds = Math.max(1, (bucket.expiresAt - now + 999) / 1000);
            return new Decision(false, (int) seconds);
        }
        bucket.count++;
        return new Decision(true, 0);
    }

    private void cleanupExpired(long now, long windowMillis) {
        if (now - lastCleanupAt < Math.min(windowMillis, 60_000L) && buckets.size() < MAX_BUCKETS) {
            return;
        }
        Iterator<Bucket> iterator = buckets.values().iterator();
        while (iterator.hasNext()) {
            if (iterator.next().expiresAt <= now) {
                iterator.remove();
            }
        }
        lastCleanupAt = now;
    }

    private void writeError(
            HttpServletResponse response,
            HttpServletRequest request,
            HttpStatus status,
            String code,
            String message,
            int retryAfter
    ) throws IOException {
        response.setStatus(status.value());
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        if (retryAfter > 0) {
            response.setHeader("Retry-After", Integer.toString(retryAfter));
        }
        objectMapper.writeValue(response.getOutputStream(), new ApiErrorResponse(
                Instant.now(),
                status.value(),
                code,
                message,
                request.getRequestURI(),
                Map.of()
        ));
    }

    private void validateConfiguration() {
        if (maxRequestBodyBytes < 1 || maxRequestBodyBytes == Integer.MAX_VALUE) {
            throw new IllegalStateException("feedboard.request.max-body-bytes must be between 1 and 2147483646.");
        }
        validateLimit(limits.getBoardCreate(), "board-create");
        validateLimit(limits.getPostCreate(), "post-create");
        validateLimit(limits.getVote(), "vote");
    }

    private void validateLimit(RateLimitProperties.Limit limit, String name) {
        if (limit.getCapacity() < 1 || limit.getWindowSeconds() < 1) {
            throw new IllegalStateException("Rate limit " + name + " capacity and window must be positive.");
        }
    }

    private record LimitSelection(String key, RateLimitProperties.Limit limit) {
    }

    private record Decision(boolean allowed, int retryAfterSeconds) {
    }

    private static final class Bucket {
        private long expiresAt;
        private int count;

        private Bucket(long expiresAt) {
            this.expiresAt = expiresAt;
        }
    }

    private static final class CachedBodyRequest extends HttpServletRequestWrapper {
        private final byte[] body;
        private ServletInputStream inputStream;

        private CachedBodyRequest(HttpServletRequest request, byte[] body) {
            super(request);
            this.body = body;
        }

        @Override
        public ServletInputStream getInputStream() {
            if (inputStream == null) {
                ByteArrayInputStream input = new ByteArrayInputStream(body);
                inputStream = new ServletInputStream() {
                    @Override
                    public int read() {
                        return input.read();
                    }

                    @Override
                    public boolean isFinished() {
                        return input.available() == 0;
                    }

                    @Override
                    public boolean isReady() {
                        return true;
                    }

                    @Override
                    public void setReadListener(ReadListener readListener) {
                        throw new UnsupportedOperationException();
                    }
                };
            }
            return inputStream;
        }

        @Override
        public BufferedReader getReader() throws IOException {
            String encoding = getCharacterEncoding();
            Charset charset = encoding == null ? StandardCharsets.ISO_8859_1 : Charset.forName(encoding);
            return new BufferedReader(new InputStreamReader(getInputStream(), charset));
        }

        @Override
        public int getContentLength() {
            return body.length;
        }

        @Override
        public long getContentLengthLong() {
            return body.length;
        }
    }
}
