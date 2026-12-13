package com.feedboard.common.security;

import tools.jackson.databind.json.JsonMapper;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import com.feedboard.config.RateLimitProperties;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApiAbuseControlFilterTest {
    private final CredentialService credentials = new CredentialService();
    private final VoterKeyService voterKeys = new VoterKeyService(credentials);

    @Test
    void rateLimitsBoardCreationAndReturnsRetryAfter() throws Exception {
        RateLimitProperties limits = new RateLimitProperties();
        limits.getBoardCreate().setCapacity(1);
        ApiAbuseControlFilter filter = new ApiAbuseControlFilter(
                voterKeys, credentials, JsonMapper.builder().build(), limits, 64
        );
        AtomicInteger handled = new AtomicInteger();

        MockHttpServletResponse accepted = new MockHttpServletResponse();
        filter.doFilter(request("POST", "/api/v1/boards", "{}"), accepted, countingChain(handled));
        assertEquals(200, accepted.getStatus(), accepted.getContentAsString());
        MockHttpServletResponse limited = new MockHttpServletResponse();
        filter.doFilter(request("POST", "/api/v1/boards", "{}"), limited, countingChain(handled));

        assertEquals(1, handled.get());
        assertEquals(429, limited.getStatus());
        assertEquals("rate_limit_exceeded", JsonMapper.builder().build().readTree(limited.getContentAsString())
                .get("code").asText());
        assertEquals("3600", limited.getHeader("Retry-After"));
    }

    @Test
    void rejectsOversizedBodiesBeforeControllerProcessing() throws Exception {
        ApiAbuseControlFilter filter = new ApiAbuseControlFilter(
                voterKeys, credentials, JsonMapper.builder().build(), new RateLimitProperties(), 4
        );
        AtomicInteger handled = new AtomicInteger();
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request("POST", "/api/v1/boards", "{\"title\":\"too long\"}"),
                response, countingChain(handled));

        assertEquals(0, handled.get());
        assertEquals(413, response.getStatus());
        assertEquals("request_body_too_large", JsonMapper.builder().build()
                .readTree(response.getContentAsString()).get("code").asText());
    }

    @Test
    void appliesVoteLimitAcrossPostIdsForTheSameVoter() throws Exception {
        RateLimitProperties limits = new RateLimitProperties();
        limits.getVote().setCapacity(1);
        ApiAbuseControlFilter filter = new ApiAbuseControlFilter(
                voterKeys, credentials, JsonMapper.builder().build(), limits, 64
        );
        AtomicInteger handled = new AtomicInteger();
        String voterKey = "voter-key-0123456789";

        MockHttpServletRequest first = request("POST", "/api/v1/boards/share-code-12345/posts/1/votes", "");
        first.addHeader("X-Voter-Key", voterKey);
        filter.doFilter(first, new MockHttpServletResponse(), countingChain(handled));
        MockHttpServletRequest second = request("POST", "/api/v1/boards/share-code-12345/posts/2/votes", "");
        second.addHeader("X-Voter-Key", voterKey);
        MockHttpServletResponse limited = new MockHttpServletResponse();
        filter.doFilter(second, limited, countingChain(handled));

        assertEquals(1, handled.get());
        assertEquals(429, limited.getStatus());
    }

    private MockHttpServletRequest request(String method, String path, String content) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        request.setRemoteAddr("192.0.2.10");
        request.setContentType("application/json");
        request.setContent(content.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return request;
    }

    private FilterChain countingChain(AtomicInteger handled) {
        return (request, response) -> handled.incrementAndGet();
    }
}
