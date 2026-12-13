package com.feedboard.post;

import java.time.Instant;

public record PostResponse(
        Long id,
        String content,
        PostCategory category,
        String authorName,
        Instant createdAt,
        long voteCount,
        boolean voted
) {
}
