package com.feedboard.post;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreatePostRequest(
        @NotBlank @Size(max = 1000) String content,
        @NotNull PostCategory category,
        @Size(max = 40) String authorName
) {
}
