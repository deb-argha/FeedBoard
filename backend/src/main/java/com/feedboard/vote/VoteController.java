package com.feedboard.vote;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/boards/{shareCode}/posts/{postId}/votes")
public class VoteController {
    private final VoteService votes;

    public VoteController(VoteService votes) {
        this.votes = votes;
    }

    @PostMapping
    public VoteResponse add(
            @PathVariable String shareCode,
            @PathVariable long postId,
            @RequestHeader("X-Voter-Key") String voterKey
    ) {
        return votes.add(shareCode, postId, voterKey);
    }

    @DeleteMapping
    public VoteResponse remove(
            @PathVariable String shareCode,
            @PathVariable long postId,
            @RequestHeader("X-Voter-Key") String voterKey
    ) {
        return votes.remove(shareCode, postId, voterKey);
    }
}
