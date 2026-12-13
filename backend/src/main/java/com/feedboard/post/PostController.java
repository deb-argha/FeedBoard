package com.feedboard.post;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/boards/{shareCode}/posts")
public class PostController {
    private final PostService posts;

    public PostController(PostService posts) {
        this.posts = posts;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PostResponse create(
            @PathVariable String shareCode,
            @Valid @RequestBody CreatePostRequest request
    ) {
        return posts.create(shareCode, request);
    }

    @GetMapping
    public List<PostResponse> list(
            @PathVariable String shareCode,
            @RequestParam(defaultValue = "newest") String sort,
            @RequestParam(required = false) String category,
            @RequestHeader("X-Voter-Key") String voterKey
    ) {
        return posts.list(
                shareCode,
                PostSort.parse(sort),
                PostCategory.parseQueryParameter(category),
                voterKey
        );
    }

    @DeleteMapping("/{postId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable String shareCode,
            @PathVariable long postId,
            @RequestHeader(name = "X-Owner-Token", required = false) String ownerToken
    ) {
        posts.delete(shareCode, postId, ownerToken);
    }
}
