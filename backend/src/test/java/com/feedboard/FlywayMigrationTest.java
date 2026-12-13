package com.feedboard;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

import java.sql.DriverManager;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FlywayMigrationTest {
    private static final String DATABASE_URL =
            "jdbc:h2:mem:feedboardmigrationtest;MODE=PostgreSQL;DB_CLOSE_DELAY=-1";

    @Test
    void appliesMigrationsAndCleansOnlyTheDisposableDatabase() throws Exception {
        Flyway flyway = Flyway.configure()
                .dataSource(DATABASE_URL, "sa", "")
                .locations("classpath:db/migration")
                .cleanDisabled(false)
                .load();
        try {
            assertEquals(2, flyway.migrate().migrationsExecuted);
            assertVoteUniquenessAndCategoryConstraint();

            flyway.clean();
            assertThrows(SQLException.class, () -> {
                try (var connection = DriverManager.getConnection(DATABASE_URL, "sa", "");
                     var statement = connection.createStatement()) {
                    statement.executeQuery("select count(*) from boards");
                }
            });

            assertEquals(2, flyway.migrate().migrationsExecuted);
        } finally {
            flyway.clean();
        }
    }

    private void assertVoteUniquenessAndCategoryConstraint() throws SQLException {
        try (var connection = DriverManager.getConnection(DATABASE_URL, "sa", "")) {
            long boardId;
            try (var insertBoard = connection.prepareStatement("""
                    insert into boards (title, share_code, owner_token_hash)
                    values ('Migration check', 'migration-code-01', 'owner-hash')
                    """, java.sql.Statement.RETURN_GENERATED_KEYS)) {
                insertBoard.executeUpdate();
                try (var keys = insertBoard.getGeneratedKeys()) {
                    keys.next();
                    boardId = keys.getLong(1);
                }
            }

            long postId;
            try (var insertPost = connection.prepareStatement("""
                    insert into posts (board_id, content, category)
                    values (?, 'valid post', 'IDEA')
                    """, java.sql.Statement.RETURN_GENERATED_KEYS)) {
                insertPost.setLong(1, boardId);
                insertPost.executeUpdate();
                try (var keys = insertPost.getGeneratedKeys()) {
                    keys.next();
                    postId = keys.getLong(1);
                }
            }

            try (var vote = connection.prepareStatement(
                    "insert into post_votes (post_id, voter_key_hash) values (?, ?)")) {
                vote.setLong(1, postId);
                vote.setString(2, "a".repeat(64));
                vote.executeUpdate();
                assertThrows(SQLException.class, vote::executeUpdate);
            }
            assertThrows(SQLException.class, () -> {
                try (var invalidPost = connection.prepareStatement("""
                        insert into posts (board_id, content, category)
                        values (?, 'invalid category', 'UNKNOWN')
                        """)) {
                    invalidPost.setLong(1, boardId);
                    invalidPost.executeUpdate();
                }
            });
        }
    }
}
