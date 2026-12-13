package com.feedboard.post;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PostRepository extends JpaRepository<Post, Long> {
    List<Post> findByBoard_ShareCodeOrderByCreatedAtDesc(String shareCode);

    List<Post> findByBoard_ShareCodeAndCategoryOrderByCreatedAtDesc(
            String shareCode,
            PostCategory category
    );

    @Query(value = """
            SELECT p.*
            FROM posts p
            JOIN boards b ON b.id = p.board_id
            LEFT JOIN post_votes v ON v.post_id = p.id
            WHERE b.share_code = :shareCode
            GROUP BY p.id
            ORDER BY COUNT(v.id) DESC, p.created_at DESC
            """, nativeQuery = true)
    List<Post> findPopularByBoardShareCode(@Param("shareCode") String shareCode);

    @Query(value = """
            SELECT p.*
            FROM posts p
            JOIN boards b ON b.id = p.board_id
            LEFT JOIN post_votes v ON v.post_id = p.id
            WHERE b.share_code = :shareCode
              AND p.category = :category
            GROUP BY p.id
            ORDER BY COUNT(v.id) DESC, p.created_at DESC
            """, nativeQuery = true)
    List<Post> findPopularByBoardShareCodeAndCategory(
            @Param("shareCode") String shareCode,
            @Param("category") String category
    );

    Optional<Post> findByIdAndBoard_ShareCode(Long id, String shareCode);
}
