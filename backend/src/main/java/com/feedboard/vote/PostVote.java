package com.feedboard.vote;

import com.feedboard.post.Post;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(
        name = "post_votes",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_post_votes_post_voter",
                columnNames = {"post_id", "voter_key_hash"}
        )
)
public class PostVote {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "post_id", nullable = false, foreignKey = @ForeignKey(name = "fk_post_votes_post"))
    private Post post;

    @Column(name = "voter_key_hash", nullable = false, length = 64)
    private String voterKeyHash;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected PostVote() {
    }

    public PostVote(Post post, String voterKeyHash) {
        this.post = post;
        this.voterKeyHash = voterKeyHash;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public Post getPost() {
        return post;
    }

    public String getVoterKeyHash() {
        return voterKeyHash;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
