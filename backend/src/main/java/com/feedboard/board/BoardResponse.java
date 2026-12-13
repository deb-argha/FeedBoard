package com.feedboard.board;

import java.time.Instant;

public record BoardResponse(
        Long id,
        String title,
        String description,
        String shareCode,
        Instant createdAt
) {
}
