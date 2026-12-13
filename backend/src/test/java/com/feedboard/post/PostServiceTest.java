package com.feedboard.post;

import com.feedboard.board.Board;
import com.feedboard.board.BoardRepository;
import com.feedboard.board.BoardService;
import com.feedboard.common.exception.ApiException;
import com.feedboard.common.security.VoterKeyService;
import com.feedboard.realtime.BoardEvent;
import com.feedboard.vote.PostVoteRepository;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class PostServiceTest {
    private static final String SHARE_CODE = "share-code-12345";

    @Mock
    private BoardRepository boards;
    @Mock
    private BoardService boardService;
    @Mock
    private PostRepository posts;
    @Mock
    private PostVoteRepository votes;
    @Mock
    private VoterKeyService voterKeys;
    @Mock
    private ApplicationEventPublisher events;

    @Test
    void postResponseAndCreatedEventIncludeCategoryAndAuthorAlias() {
        Board board = new Board("Team", "Description", SHARE_CODE, "owner-hash");
        when(boards.findByShareCode(SHARE_CODE)).thenReturn(Optional.of(board));
        when(posts.save(any(Post.class))).thenAnswer(invocation -> {
            Post post = invocation.getArgument(0);
            ReflectionTestUtils.setField(post, "id", 22L);
            return post;
        });

        PostService service = new PostService(boards, boardService, posts, votes, voterKeys, events);
        PostResponse response = service.create(
                SHARE_CODE,
                new CreatePostRequest("  New idea  ", PostCategory.IDEA, "  Alex  ")
        );

        assertEquals(PostCategory.IDEA, response.category());
        assertEquals("Alex", response.authorName());
        assertEquals(false, response.voted());
        ArgumentCaptor<BoardEvent> event = ArgumentCaptor.forClass(BoardEvent.class);
        verify(events).publishEvent(event.capture());
        assertEquals(response, event.getValue().envelope().data());
    }

    @Test
    void postListUsesBatchQueriesToReturnViewerSpecificVoteState() {
        Post post = new Post(
                new Board("Team", null, SHARE_CODE, "owner-hash"),
                "Existing post",
                PostCategory.QUESTION,
                null
        );
        ReflectionTestUtils.setField(post, "id", 31L);
        when(boards.existsByShareCode(SHARE_CODE)).thenReturn(true);
        when(voterKeys.hash("voter-key-0123456789")).thenReturn("hashed-key");
        when(posts.findByBoard_ShareCodeOrderByCreatedAtDesc(SHARE_CODE)).thenReturn(java.util.List.of(post));
        when(votes.countByPostIds(java.util.List.of(31L))).thenReturn(java.util.List.of());
        when(votes.findVotedPostIds(eq("hashed-key"), eq(java.util.List.of(31L))))
                .thenReturn(java.util.Set.of(31L));

        PostService service = new PostService(boards, boardService, posts, votes, voterKeys, events);
        java.util.List<PostResponse> result = service.list(
                SHARE_CODE,
                PostSort.NEWEST,
                null,
                "voter-key-0123456789"
        );

        assertEquals(1, result.size());
        assertEquals(true, result.get(0).voted());
        assertEquals(0L, result.get(0).voteCount());
        verify(votes).findVotedPostIds("hashed-key", java.util.List.of(31L));

        when(voterKeys.hash("another-profile-key")).thenReturn("another-hash");
        when(votes.findVotedPostIds("another-hash", java.util.List.of(31L)))
                .thenReturn(java.util.Set.of());
        java.util.List<PostResponse> anotherViewer = service.list(
                SHARE_CODE,
                PostSort.NEWEST,
                null,
                "another-profile-key"
        );
        assertEquals(false, anotherViewer.get(0).voted());
    }

    @Test
    void emptyPostListSkipsBatchVoteQueries() {
        when(boards.existsByShareCode(SHARE_CODE)).thenReturn(true);
        when(voterKeys.hash("voter-key-0123456789")).thenReturn("hashed-key");
        when(posts.findByBoard_ShareCodeOrderByCreatedAtDesc(SHARE_CODE)).thenReturn(java.util.List.of());

        PostService service = new PostService(boards, boardService, posts, votes, voterKeys, events);

        assertEquals(
                java.util.List.of(),
                service.list(SHARE_CODE, PostSort.NEWEST, null, "voter-key-0123456789")
        );
        verify(votes, never()).findVotedPostIds(eq("hashed-key"), org.mockito.ArgumentMatchers.any());
        verify(votes, never()).countByPostIds(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void categoryFiltersUseCategoryPredicatesForNewestAndPopularLists() {
        when(boards.existsByShareCode(SHARE_CODE)).thenReturn(true);
        when(voterKeys.hash("voter-key-0123456789")).thenReturn("hashed-key");
        when(posts.findByBoard_ShareCodeAndCategoryOrderByCreatedAtDesc(
                SHARE_CODE,
                PostCategory.QUESTION
        )).thenReturn(java.util.List.of());
        when(posts.findPopularByBoardShareCodeAndCategory(SHARE_CODE, "COMPLAINT"))
                .thenReturn(java.util.List.of());

        PostService service = new PostService(boards, boardService, posts, votes, voterKeys, events);

        assertEquals(
                java.util.List.of(),
                service.list(SHARE_CODE, PostSort.NEWEST, PostCategory.QUESTION, "voter-key-0123456789")
        );
        assertEquals(
                java.util.List.of(),
                service.list(SHARE_CODE, PostSort.POPULAR, PostCategory.COMPLAINT, "voter-key-0123456789")
        );

        verify(posts).findByBoard_ShareCodeAndCategoryOrderByCreatedAtDesc(
                SHARE_CODE,
                PostCategory.QUESTION
        );
        verify(posts).findPopularByBoardShareCodeAndCategory(SHARE_CODE, "COMPLAINT");
    }

    @Test
    void postDeletionRequiresOwnerVerificationBeforeRemovingPost() {
        Board board = new Board("Team", null, SHARE_CODE, "owner-hash");
        Post post = new Post(board, "Existing post", PostCategory.IDEA, null);
        ReflectionTestUtils.setField(post, "id", 31L);
        when(posts.findByIdAndBoard_ShareCode(31L, SHARE_CODE)).thenReturn(Optional.of(post));

        PostService service = new PostService(boards, boardService, posts, votes, voterKeys, events);
        service.delete(SHARE_CODE, 31L, "owner-secret");

        verify(boardService).verifyOwner(board, "owner-secret");
        verify(posts).delete(post);
    }

    @Test
    void postResponseContractDoesNotContainVoterCredentials() {
        assertEquals(
                false,
                java.util.Arrays.stream(PostResponse.class.getRecordComponents())
                        .anyMatch(component -> component.getName().toLowerCase().contains("voter")
                                || component.getName().toLowerCase().contains("hash"))
        );
    }

    @Test
    void rejectsMalformedShareCodeBeforePostLookup() {
        PostService service = new PostService(boards, boardService, posts, votes, voterKeys, events);

        ApiException exception = assertThrows(
                ApiException.class,
                () -> service.delete("bad-code", 31L, "owner-secret")
        );

        assertEquals("invalid_share_code", exception.getCode());
        org.mockito.Mockito.verify(posts, never()).findByIdAndBoard_ShareCode(
                org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.anyString()
        );
    }
}
