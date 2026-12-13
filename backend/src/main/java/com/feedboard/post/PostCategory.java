package com.feedboard.post;

import com.feedboard.common.exception.ApiException;
import org.springframework.http.HttpStatus;

public enum PostCategory {
    IDEA,
    QUESTION,
    COMPLAINT;

    public static PostCategory parseQueryParameter(String value) {
        if (value == null) {
            return null;
        }
        try {
            return valueOf(value);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "invalid_category",
                    "category must be IDEA, QUESTION, or COMPLAINT."
            );
        }
    }
}
