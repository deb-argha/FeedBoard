package com.feedboard.vote;

public record VoteUpdatedPayload(Long postId, long voteCount) {
}
