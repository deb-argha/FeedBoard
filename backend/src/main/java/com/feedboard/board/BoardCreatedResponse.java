package com.feedboard.board;

import java.time.Instant;

public record BoardCreatedResponse(
        Long id,
        String title,
        String description,
        String shareCode,
        String ownerToken,
        Instant createdAt
) {
}
