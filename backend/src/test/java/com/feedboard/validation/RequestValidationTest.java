package com.feedboard.validation;

import com.feedboard.board.CreateBoardRequest;
import com.feedboard.post.CreatePostRequest;
import com.feedboard.post.PostCategory;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RequestValidationTest {
    @Test
    void enforcesBoardAndPostContentLimits() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();

            assertTrue(validator.validate(new CreateBoardRequest("Product ideas", null)).isEmpty());
            assertTrue(validator.validate(new CreateBoardRequest("x".repeat(120), "d".repeat(500))).isEmpty());
            assertFalse(validator.validate(new CreateBoardRequest(" ", null)).isEmpty());
            assertFalse(validator.validate(new CreateBoardRequest("x".repeat(121), null)).isEmpty());
            assertFalse(validator.validate(new CreateBoardRequest("Title", "d".repeat(501))).isEmpty());

            assertTrue(validator.validate(new CreatePostRequest("A post", PostCategory.IDEA, null)).isEmpty());
            assertTrue(validator.validate(new CreatePostRequest(
                    "A post",
                    PostCategory.QUESTION,
                    "a".repeat(40)
            )).isEmpty());
            assertFalse(validator.validate(new CreatePostRequest(" ", PostCategory.IDEA, null)).isEmpty());
            assertFalse(validator.validate(new CreatePostRequest(
                    "x".repeat(1001),
                    PostCategory.IDEA,
                    null
            )).isEmpty());
            assertFalse(validator.validate(new CreatePostRequest("A post", null, null)).isEmpty());
            assertFalse(validator.validate(new CreatePostRequest(
                    "A post",
                    PostCategory.COMPLAINT,
                    "a".repeat(41)
            )).isEmpty());
        }
    }

    @Test
    void rejectsUnknownPostCategoriesDuringJsonDeserialization() {
        ObjectMapper objectMapper = new ObjectMapper();
        String request = """
                {"content":"A post","category":"SUGGESTION","authorName":"Alex"}
                """;

        assertThrows(
                JacksonException.class,
                () -> objectMapper.readValue(request, CreatePostRequest.class)
        );
    }
}
