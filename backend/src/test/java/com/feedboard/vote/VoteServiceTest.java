package com.feedboard.vote;

import com.feedboard.board.Board;
import com.feedboard.common.exception.ApiException;
import com.feedboard.common.security.VoterKeyService;
import com.feedboard.post.Post;
import com.feedboard.post.PostCategory;
import com.feedboard.post.PostRepository;
import com.feedboard.realtime.BoardEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VoteServiceTest {
    private static final long POST_ID = 41L;
    private static final String SHARE_CODE = "board-share-code";
    private static final String VOTER_KEY = "voter-key-0123456789";

    @Mock
    private PostRepository posts;
    @Mock
    private PostVoteRepository votes;
    @Mock
    private VoterKeyService voterKeys;
    @Mock
    private ApplicationEventPublisher events;

    private VoteService voteService;
    private Post post;

    @BeforeEach
    void setUp() {
        voteService = new VoteService(posts, votes, voterKeys, events);
        post = new Post(new Board("Team", null, SHARE_CODE, "hash"), "Hello", PostCategory.IDEA, null);
        ReflectionTestUtils.setField(post, "id", POST_ID);
        lenient().when(posts.findByIdAndBoard_ShareCode(POST_ID, SHARE_CODE)).thenReturn(Optional.of(post));
        lenient().when(voterKeys.hash(VOTER_KEY)).thenReturn("voter-hash");
    }

    @Test
    void addsOneVoteAndPublishesTheCommittedCountEvent() {
        when(votes.addIfAbsent(POST_ID, "voter-hash")).thenReturn(1);
        when(votes.countByPost_Id(POST_ID)).thenReturn(1L);

        VoteResponse response = voteService.add(SHARE_CODE, POST_ID, VOTER_KEY);

        assertEquals(1L, response.voteCount());
        assertEquals(true, response.voted());
        ArgumentCaptor<BoardEvent> event = ArgumentCaptor.forClass(BoardEvent.class);
        verify(events).publishEvent(event.capture());
        assertEquals(SHARE_CODE, event.getValue().shareCode());
        assertEquals("vote.updated", event.getValue().envelope().type());
    }

    @Test
    void duplicateVoteIsIdempotentAndDoesNotPublishAChange() {
        when(votes.addIfAbsent(POST_ID, "voter-hash")).thenReturn(0);
        when(votes.countByPost_Id(POST_ID)).thenReturn(1L);

        VoteResponse response = voteService.add(SHARE_CODE, POST_ID, VOTER_KEY);

        assertEquals(1L, response.voteCount());
        assertEquals(true, response.voted());
        verify(events, never()).publishEvent(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void removesVoteAndReturnsTheUpdatedCount() {
        when(votes.deleteByPost_IdAndVoterKeyHash(POST_ID, "voter-hash")).thenReturn(1);
        when(votes.countByPost_Id(POST_ID)).thenReturn(0L);

        VoteResponse response = voteService.remove(SHARE_CODE, POST_ID, VOTER_KEY);

        assertEquals(0L, response.voteCount());
        assertEquals(false, response.voted());
        verify(events).publishEvent(org.mockito.ArgumentMatchers.any(BoardEvent.class));
    }

    @Test
    void removingAnExistinglyAbsentVoteIsIdempotentAndDoesNotPublish() {
        when(votes.deleteByPost_IdAndVoterKeyHash(POST_ID, "voter-hash")).thenReturn(0);
        when(votes.countByPost_Id(POST_ID)).thenReturn(0L);

        VoteResponse response = voteService.remove(SHARE_CODE, POST_ID, VOTER_KEY);

        assertEquals(0L, response.voteCount());
        assertEquals(false, response.voted());
        verify(events, never()).publishEvent(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void rejectsNonpositivePostIdsBeforeRepositoryLookup() {
        ApiException exception = assertThrows(
                ApiException.class,
                () -> voteService.add(SHARE_CODE, 0, VOTER_KEY)
        );

        assertEquals("invalid_post_id", exception.getCode());
        verify(posts, never()).findByIdAndBoard_ShareCode(0L, SHARE_CODE);
    }
}
