package com.feedboard.common.security;

import com.feedboard.common.exception.ApiException;
import org.springframework.http.HttpStatus;

import java.util.regex.Pattern;

public final class IdentifierValidator {
    private static final Pattern SHARE_CODE = Pattern.compile("[A-Za-z0-9_-]{16}");

    private IdentifierValidator() {
    }

    public static void requireShareCode(String shareCode) {
        if (shareCode == null || !SHARE_CODE.matcher(shareCode).matches()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "invalid_share_code",
                    "shareCode must be a 16-character URL-safe code."
            );
        }
    }

    public static void requirePostId(long postId) {
        if (postId <= 0) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "invalid_post_id",
                    "postId must be a positive integer."
            );
        }
    }
}
