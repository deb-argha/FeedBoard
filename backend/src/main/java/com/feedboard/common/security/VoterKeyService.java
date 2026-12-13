package com.feedboard.common.security;

import com.feedboard.common.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.regex.Pattern;

@Service
public class VoterKeyService {
    private static final Pattern VALID_KEY = Pattern.compile("[A-Za-z0-9._~-]{16,128}");

    private final CredentialService credentialService;

    public VoterKeyService(CredentialService credentialService) {
        this.credentialService = credentialService;
    }

    public String hash(String voterKey) {
        if (voterKey == null || !VALID_KEY.matcher(voterKey).matches()) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "invalid_voter_key",
                    "X-Voter-Key must contain 16 to 128 URL-safe characters."
            );
        }
        return credentialService.hash(voterKey);
    }
}
