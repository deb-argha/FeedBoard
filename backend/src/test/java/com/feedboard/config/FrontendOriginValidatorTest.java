package com.feedboard.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FrontendOriginValidatorTest {
    @Test
    void acceptsOneExactHttpOrigin() {
        assertEquals(
                "https://feed.example:8443",
                FrontendOriginValidator.requireExactOrigin("https://feed.example:8443")
        );
    }

    @Test
    void rejectsWildcardsAndNonOriginUrls() {
        assertThrows(IllegalStateException.class, () -> FrontendOriginValidator.requireExactOrigin("*"));
        assertThrows(IllegalStateException.class,
                () -> FrontendOriginValidator.requireExactOrigin("https://feed.example/board"));
        assertThrows(IllegalStateException.class,
                () -> FrontendOriginValidator.requireExactOrigin("file://feed.example"));
    }
}
