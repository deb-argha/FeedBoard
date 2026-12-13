package com.feedboard.vote;

public record VoteResponse(
        Long postId,
        long voteCount,
        boolean voted
) {
}
