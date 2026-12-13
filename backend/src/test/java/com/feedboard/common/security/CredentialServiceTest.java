package com.feedboard.common.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CredentialServiceTest {
    private final CredentialService credentials = new CredentialService();

    @Test
    void createsOpaqueShareCodesAndOwnerTokens() {
        String shareCode = credentials.newShareCode();
        String ownerToken = credentials.newOwnerToken();

        assertTrue(shareCode.matches("[A-Za-z0-9_-]{16}"));
        assertTrue(ownerToken.matches("[A-Za-z0-9_-]{43}"));
        assertNotEquals(shareCode, ownerToken);
    }

    @Test
    void hashesCredentialsAndComparesOwnerTokenWithoutStoringRawValue() {
        String token = credentials.newOwnerToken();
        String hash = credentials.hash(token);

        assertTrue(hash.matches("[0-9a-f]{64}"));
        assertNotEquals(token, hash);
        assertTrue(credentials.matches(token, hash));
        assertFalse(credentials.matches("different-token", hash));
    }

    @Test
    void acceptsOnlyGeneratedOwnerTokenFormat() {
        assertTrue(credentials.isValidOwnerToken(credentials.newOwnerToken()));
        assertFalse(credentials.isValidOwnerToken("malformed"));
        assertFalse(credentials.isValidOwnerToken(null));
    }
}
