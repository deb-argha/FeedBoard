package com.feedboard.common.security;

import com.feedboard.common.exception.ApiException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class VoterKeyServiceTest {
    private final CredentialService credentials = new CredentialService();
    private final VoterKeyService voterKeys = new VoterKeyService(credentials);

    @Test
    void storesOnlyTheHashOfAValidClientVoterKey() {
        String voterKey = "voter-key-0123456789";

        String hash = voterKeys.hash(voterKey);

        assertEquals(credentials.hash(voterKey), hash);
        assertNotEquals(voterKey, hash);
    }

    @Test
    void rejectsMalformedVoterKeys() {
        assertThrows(ApiException.class, () -> voterKeys.hash("short"));
        assertThrows(ApiException.class, () -> voterKeys.hash("voter key with spaces"));
    }
}
