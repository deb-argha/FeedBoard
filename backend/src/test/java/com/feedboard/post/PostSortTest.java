package com.feedboard.post;

import com.feedboard.common.exception.ApiException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PostSortTest {
    @Test
    void parsesSupportedSortValuesCaseInsensitively() {
        assertEquals(PostSort.NEWEST, PostSort.parse("newest"));
        assertEquals(PostSort.POPULAR, PostSort.parse("POPULAR"));
    }

    @Test
    void rejectsUnsupportedSortValues() {
        assertThrows(ApiException.class, () -> PostSort.parse("oldest"));
    }
}
