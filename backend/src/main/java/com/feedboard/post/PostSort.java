package com.feedboard.post;

import com.feedboard.common.exception.ApiException;
import org.springframework.http.HttpStatus;

import java.util.Locale;

public enum PostSort {
    NEWEST,
    POPULAR;

    public static PostSort parse(String value) {
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "invalid_sort",
                    "sort must be either newest or popular."
            );
        }
    }
}
