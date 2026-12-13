package com.feedboard.board;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateBoardRequest(
        @NotBlank @Size(max = 120) String title,
        @Size(max = 500) String description
) {
}
