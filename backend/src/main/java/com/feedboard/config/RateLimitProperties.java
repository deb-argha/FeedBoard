package com.feedboard.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "feedboard.rate-limit")
public class RateLimitProperties {
    private final Limit boardCreate = new Limit(5, 3600);
    private final Limit postCreate = new Limit(10, 60);
    private final Limit vote = new Limit(30, 60);

    public Limit getBoardCreate() {
        return boardCreate;
    }

    public Limit getPostCreate() {
        return postCreate;
    }

    public Limit getVote() {
        return vote;
    }

    public static class Limit {
        private int capacity;
        private int windowSeconds;

        public Limit(int capacity, int windowSeconds) {
            this.capacity = capacity;
            this.windowSeconds = windowSeconds;
        }

        public int getCapacity() {
            return capacity;
        }

        public void setCapacity(int capacity) {
            this.capacity = capacity;
        }

        public int getWindowSeconds() {
            return windowSeconds;
        }

        public void setWindowSeconds(int windowSeconds) {
            this.windowSeconds = windowSeconds;
        }
    }
}
