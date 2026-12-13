package com.feedboard.config;

import java.net.URI;

public final class FrontendOriginValidator {
    private FrontendOriginValidator() {
    }

    public static String requireExactOrigin(String value) {
        if (value == null || value.isBlank() || value.contains("*")) {
            throw new IllegalStateException("feedboard.frontend-origin must be one exact HTTP(S) origin.");
        }
        try {
            URI origin = URI.create(value);
            String scheme = origin.getScheme();
            if (scheme == null
                    || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))
                    || origin.getHost() == null
                    || origin.getPort() > 65_535
                    || origin.getRawUserInfo() != null
                    || (origin.getRawPath() != null && !origin.getRawPath().isEmpty())
                    || origin.getRawQuery() != null
                    || origin.getRawFragment() != null) {
                throw new IllegalStateException("feedboard.frontend-origin must be one exact HTTP(S) origin.");
            }
            return value;
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("feedboard.frontend-origin must be one exact HTTP(S) origin.", exception);
        }
    }
}
