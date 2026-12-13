package com.feedboard.vote;

import com.feedboard.common.exception.ApiException;
import com.feedboard.common.security.VoterKeyService;
import com.feedboard.common.security.IdentifierValidator;
import com.feedboard.post.Post;
import com.feedboard.post.PostRepository;
import com.feedboard.realtime.BoardEvent;
import com.feedboard.realtime.RealtimeEnvelope;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class VoteService {
    private final PostRepository posts;
    private final PostVoteRepository votes;
    private final VoterKeyService voterKeys;
    private final ApplicationEventPublisher events;

    public VoteService(
            PostRepository posts,
            PostVoteRepository votes,
            VoterKeyService voterKeys,
            ApplicationEventPublisher events
    ) {
        this.posts = posts;
        this.votes = votes;
        this.voterKeys = voterKeys;
        this.events = events;
    }

    @Transactional
    public VoteResponse add(String shareCode, long postId, String voterKey) {
        Post post = findPost(shareCode, postId);
        String voterKeyHash = voterKeys.hash(voterKey);
        int added = votes.addIfAbsent(postId, voterKeyHash);
        long voteCount = votes.countByPost_Id(postId);
        if (added > 0) {
            publishVoteUpdated(post, voteCount);
        }
        return new VoteResponse(postId, voteCount, true);
    }

    @Transactional
    public VoteResponse remove(String shareCode, long postId, String voterKey) {
        Post post = findPost(shareCode, postId);
        String voterKeyHash = voterKeys.hash(voterKey);
        int removed = votes.deleteByPost_IdAndVoterKeyHash(postId, voterKeyHash);
        long voteCount = votes.countByPost_Id(postId);
        if (removed > 0) {
            publishVoteUpdated(post, voteCount);
        }
        return new VoteResponse(postId, voteCount, false);
    }

    private Post findPost(String shareCode, long postId) {
        IdentifierValidator.requireShareCode(shareCode);
        IdentifierValidator.requirePostId(postId);
        return posts.findByIdAndBoard_ShareCode(postId, shareCode)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "post_not_found",
                        "Post not found."
                ));
    }

    private void publishVoteUpdated(Post post, long voteCount) {
        events.publishEvent(new BoardEvent(
                post.getBoard().getShareCode(),
                new RealtimeEnvelope(
                        "vote.updated",
                        Instant.now(),
                        new VoteUpdatedPayload(post.getId(), voteCount)
                )
        ));
    }
}
