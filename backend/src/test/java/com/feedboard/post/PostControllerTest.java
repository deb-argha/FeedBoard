package com.feedboard.post;

import com.feedboard.common.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PostControllerTest {
    @Mock
    private PostService posts;

    @Test
    void acceptsAnExactCategoryQueryValue() {
        when(posts.list("share", PostSort.NEWEST, PostCategory.IDEA, "voter-key"))
                .thenReturn(List.of());
        PostController controller = new PostController(posts);

        assertEquals(List.of(), controller.list("share", "newest", "IDEA", "voter-key"));
        verify(posts).list("share", PostSort.NEWEST, PostCategory.IDEA, "voter-key");
    }

    @Test
    void rejectsUnsupportedOrIncorrectlyCasedCategoryValues() {
        PostController controller = new PostController(posts);

        ApiException unsupported = assertThrows(
                ApiException.class,
                () -> controller.list("share", "newest", "STORY", "voter-key")
        );
        ApiException lowerCase = assertThrows(
                ApiException.class,
                () -> controller.list("share", "newest", "idea", "voter-key")
        );

        assertEquals(400, unsupported.getStatus().value());
        assertEquals(400, lowerCase.getStatus().value());
        verifyNoInteractions(posts);
    }
}
