package com.feedboard.vote;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Set;

public interface PostVoteRepository extends JpaRepository<PostVote, Long> {
    @Modifying
    @Query(
            value = """
                    INSERT INTO post_votes (post_id, voter_key_hash, created_at)
                    VALUES (:postId, :voterKeyHash, CURRENT_TIMESTAMP)
                    ON CONFLICT (post_id, voter_key_hash) DO NOTHING
                    """,
            nativeQuery = true
    )
    int addIfAbsent(@Param("postId") long postId, @Param("voterKeyHash") String voterKeyHash);

    int deleteByPost_IdAndVoterKeyHash(long postId, String voterKeyHash);

    long countByPost_Id(long postId);

    @Query("""
            select v.post.id
            from PostVote v
            where v.voterKeyHash = :voterKeyHash
              and v.post.id in :postIds
            """)
    Set<Long> findVotedPostIds(
            @Param("voterKeyHash") String voterKeyHash,
            @Param("postIds") Collection<Long> postIds
    );

    @Query("""
            select v.post.id as postId, count(v.id) as voteCount
            from PostVote v
            where v.post.id in :postIds
            group by v.post.id
            """)
    List<VoteCountView> countByPostIds(@Param("postIds") Collection<Long> postIds);
}
