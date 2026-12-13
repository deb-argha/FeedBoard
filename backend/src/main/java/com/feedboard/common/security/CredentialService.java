package com.feedboard.common.security;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.regex.Pattern;

@Service
public class CredentialService {
    private static final Pattern OWNER_TOKEN = Pattern.compile("[A-Za-z0-9_-]{43}");
    private final SecureRandom secureRandom = new SecureRandom();

    public String newShareCode() {
        return randomToken(12);
    }

    public String newOwnerToken() {
        return randomToken(32);
    }

    public String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable.", exception);
        }
    }

    public boolean matches(String rawToken, String expectedHash) {
        if (!isValidOwnerToken(rawToken) || expectedHash == null) {
            return false;
        }
        byte[] actual = hash(rawToken).getBytes(StandardCharsets.US_ASCII);
        byte[] expected = expectedHash.getBytes(StandardCharsets.US_ASCII);
        return MessageDigest.isEqual(actual, expected);
    }

    public boolean isValidOwnerToken(String rawToken) {
        return rawToken != null && OWNER_TOKEN.matcher(rawToken).matches();
    }

    private String randomToken(int byteCount) {
        byte[] bytes = new byte[byteCount];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
