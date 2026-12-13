package com.feedboard.board;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(
        name = "boards",
        uniqueConstraints = @UniqueConstraint(name = "uk_boards_share_code", columnNames = "share_code")
)
public class Board {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(length = 500)
    private String description;

    @Column(name = "share_code", nullable = false, length = 32)
    private String shareCode;

    @Column(name = "owner_token_hash", nullable = false, length = 64)
    private String ownerTokenHash;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Board() {
    }

    public Board(String title, String description, String shareCode, String ownerTokenHash) {
        this.title = title;
        this.description = description;
        this.shareCode = shareCode;
        this.ownerTokenHash = ownerTokenHash;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getShareCode() {
        return shareCode;
    }

    public String getOwnerTokenHash() {
        return ownerTokenHash;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
