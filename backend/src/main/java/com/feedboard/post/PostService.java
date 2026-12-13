package com.feedboard.post;

import com.feedboard.board.Board;
import com.feedboard.board.BoardRepository;
import com.feedboard.board.BoardService;
import com.feedboard.common.exception.ApiException;
import com.feedboard.common.security.VoterKeyService;
import com.feedboard.common.security.IdentifierValidator;
import com.feedboard.realtime.BoardEvent;
import com.feedboard.realtime.RealtimeEnvelope;
import com.feedboard.vote.PostVoteRepository;
import com.feedboard.vote.VoteCountView;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class PostService {
    private final BoardRepository boards;
    private final BoardService boardService;
    private final PostRepository posts;
    private final PostVoteRepository votes;
    private final VoterKeyService voterKeys;
    private final ApplicationEventPublisher events;

    public PostService(
            BoardRepository boards,
            BoardService boardService,
            PostRepository posts,
            PostVoteRepository votes,
            VoterKeyService voterKeys,
            ApplicationEventPublisher events
    ) {
        this.boards = boards;
        this.boardService = boardService;
        this.posts = posts;
        this.votes = votes;
        this.voterKeys = voterKeys;
        this.events = events;
    }

    @Transactional
    public PostResponse create(String shareCode, CreatePostRequest request) {
        IdentifierValidator.requireShareCode(shareCode);
        Board board = boards.findByShareCode(shareCode)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "board_not_found",
                        "Board not found."
                ));
        String content = requiredText(request.content(), "content");
        String authorName = optionalText(request.authorName());
        Post saved = posts.save(new Post(
                board,
                content,
                request.category(),
                authorName
        ));
        PostResponse response = new PostResponse(
                saved.getId(),
                saved.getContent(),
                saved.getCategory(),
                saved.getAuthorName(),
                saved.getCreatedAt(),
                0,
                false
        );
        events.publishEvent(new BoardEvent(
                shareCode,
                new RealtimeEnvelope("post.created", Instant.now(), response)
        ));
        return response;
    }

    @Transactional(readOnly = true)
    public List<PostResponse> list(
            String shareCode,
            PostSort sort,
            PostCategory category,
            String voterKey
    ) {
        IdentifierValidator.requireShareCode(shareCode);
        if (!boards.existsByShareCode(shareCode)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "board_not_found", "Board not found.");
        }
        String voterKeyHash = voterKeys.hash(voterKey);
        List<Post> found;
        if (sort == PostSort.POPULAR) {
            found = category == null
                    ? posts.findPopularByBoardShareCode(shareCode)
                    : posts.findPopularByBoardShareCodeAndCategory(shareCode, category.name());
        } else {
            found = category == null
                    ? posts.findByBoard_ShareCodeOrderByCreatedAtDesc(shareCode)
                    : posts.findByBoard_ShareCodeAndCategoryOrderByCreatedAtDesc(shareCode, category);
        }
        Collection<Long> postIds = found.stream().map(Post::getId).toList();
        Map<Long, Long> counts = postIds.isEmpty()
                ? Map.of()
                : votes.countByPostIds(postIds).stream().collect(Collectors.toMap(
                        VoteCountView::getPostId,
                        VoteCountView::getVoteCount,
                        (first, ignored) -> first
                ));
        Set<Long> votedPostIds = postIds.isEmpty()
                ? Set.of()
                : votes.findVotedPostIds(voterKeyHash, postIds);
        return found.stream()
                .map(post -> toResponse(
                        post,
                        counts.getOrDefault(post.getId(), 0L),
                        votedPostIds.contains(post.getId())
                ))
                .toList();
    }

    @Transactional
    public void delete(String shareCode, long postId, String ownerToken) {
        IdentifierValidator.requireShareCode(shareCode);
        IdentifierValidator.requirePostId(postId);
        Post post = posts.findByIdAndBoard_ShareCode(postId, shareCode)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "post_not_found",
                        "Post not found."
                ));
        boardService.verifyOwner(post.getBoard(), ownerToken);
        posts.delete(post);
        events.publishEvent(new BoardEvent(
                shareCode,
                new RealtimeEnvelope("post.deleted", Instant.now(), new PostDeletedPayload(postId))
        ));
    }

    private PostResponse toResponse(Post post, long voteCount, boolean voted) {
        return new PostResponse(
                post.getId(),
                post.getContent(),
                post.getCategory(),
                post.getAuthorName(),
                post.getCreatedAt(),
                voteCount,
                voted
        );
    }

    private String requiredText(String value, String field) {
        String normalized = optionalText(value);
        if (normalized == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "validation_failed", field + " must not be blank.");
        }
        return normalized;
    }

    private String optionalText(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.strip();
        return normalized.isBlank() ? null : normalized;
    }
}
