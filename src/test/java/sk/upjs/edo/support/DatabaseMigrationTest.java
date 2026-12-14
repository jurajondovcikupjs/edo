package sk.upjs.edo.support;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseMigrationTest extends MysqlDaoTestSupport {

    private static final String MIGRATION_DATABASE = "edodb_migration_test";

    private JdbcTemplate adminJdbcTemplate;
    private JdbcTemplate migrationJdbcTemplate;
    private javax.sql.DataSource migrationDataSource;
    private long firstUserId;
    private long secondUserId;

    @BeforeEach
    void createLegacySchema() {
        adminJdbcTemplate = new JdbcTemplate(rootDataSource("mysql"));
        adminJdbcTemplate.execute("DROP DATABASE IF EXISTS " + MIGRATION_DATABASE);
        adminJdbcTemplate.execute("CREATE DATABASE " + MIGRATION_DATABASE);
        migrationDataSource = rootDataSource(MIGRATION_DATABASE);
        migrationJdbcTemplate = new JdbcTemplate(migrationDataSource);
        migrationJdbcTemplate.execute("""
                CREATE TABLE users (
                    user_id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    name VARCHAR(100) NOT NULL,
                    email VARCHAR(255) NOT NULL UNIQUE,
                    password_hash VARCHAR(128) NOT NULL,
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    active BOOLEAN NOT NULL DEFAULT TRUE
                )
                """);
        migrationJdbcTemplate.update("""
                INSERT INTO users (name, email, password_hash) VALUES
                    ('Legacy User One', 'one@example.com', 'legacy-hash-one'),
                    ('Legacy User Two', 'two@example.com', 'legacy-hash-two')
                """);
        firstUserId = migrationJdbcTemplate.queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, "one@example.com");
        secondUserId = migrationJdbcTemplate.queryForObject(
                "SELECT user_id FROM users WHERE email = ?", Long.class, "two@example.com");
    }

    @AfterEach
    void dropMigrationSchema() {
        if (adminJdbcTemplate != null) {
            adminJdbcTemplate.execute("DROP DATABASE IF EXISTS " + MIGRATION_DATABASE);
        }
    }

    @Test
    void upgradesLegacyUsersThroughFriendGroupsAndMeetupsWithoutLosingData() {
        applyMigration("upgrade_usernames_and_friends.sql");

        assertEquals("user" + firstUserId, migrationJdbcTemplate.queryForObject(
                "SELECT username FROM users WHERE user_id = ?", String.class, firstUserId));
        assertEquals("legacy-hash-one", migrationJdbcTemplate.queryForObject(
                "SELECT password_hash FROM users WHERE user_id = ?", String.class, firstUserId));
        migrationJdbcTemplate.update("INSERT INTO user_friends (user_id, friend_user_id) VALUES (?, ?)",
                Math.min(firstUserId, secondUserId), Math.max(firstUserId, secondUserId));

        applyMigration("upgrade_group_scheduling.sql");
        applyMigration("upgrade_group_creator.sql");

        assertFalse(migrationJdbcTemplate.queryForObject(
                "SELECT is_group FROM users WHERE user_id = ?", Boolean.class, firstUserId));
        migrationJdbcTemplate.update("""
                INSERT INTO users (username, name, email, password_hash, active, is_group, group_creator_id)
                VALUES ('legacy_group', 'Legacy Group', NULL, NULL, TRUE, TRUE, ?)
                """, firstUserId);
        long groupId = migrationJdbcTemplate.queryForObject(
                "SELECT user_id FROM users WHERE username = 'legacy_group'", Long.class);
        migrationJdbcTemplate.update("INSERT INTO group_members (group_user_id, member_user_id) VALUES (?, ?)",
                groupId, secondUserId);
        assertEquals(firstUserId, migrationJdbcTemplate.queryForObject(
                "SELECT group_creator_id FROM users WHERE user_id = ?", Long.class, groupId));
        assertEquals(1, migrationJdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM users u
                 LEFT JOIN group_members gm ON gm.group_user_id = u.user_id
                 WHERE (gm.member_user_id = ? OR u.group_creator_id = ?)
                   AND u.active = TRUE AND u.is_group = TRUE
                """, Integer.class, firstUserId, firstUserId));
        assertEquals(1, migrationJdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM users u
                 LEFT JOIN group_members gm ON gm.group_user_id = u.user_id
                 WHERE (gm.member_user_id = ? OR u.group_creator_id = ?)
                   AND u.active = TRUE AND u.is_group = TRUE
                """, Integer.class, secondUserId, secondUserId));

        applyMigration("upgrade_scheduled_meetups.sql");

        migrationJdbcTemplate.update("""
                INSERT INTO meetup_events (requester_id, invitee_id, start_time, duration_minutes, status)
                VALUES (?, ?, '2030-01-01 09:00:00', 60, 'PENDING')
                """, firstUserId, secondUserId);
        assertEquals(1, migrationJdbcTemplate.queryForObject("SELECT COUNT(*) FROM user_friends", Integer.class));
        assertEquals(1, migrationJdbcTemplate.queryForObject("SELECT COUNT(*) FROM group_members", Integer.class));
        assertEquals(1, migrationJdbcTemplate.queryForObject("SELECT COUNT(*) FROM meetup_events", Integer.class));
        assertTrue(migrationJdbcTemplate.queryForObject(
                "SELECT requester_availability_slot_id IS NULL FROM meetup_events", Boolean.class));
        assertEquals("Legacy User Two", migrationJdbcTemplate.queryForObject(
                "SELECT name FROM users WHERE user_id = ?", String.class, secondUserId));
    }

    private void applyMigration(String filename) {
        new ResourceDatabasePopulator(new ClassPathResource("db/migrations/" + filename))
                .execute(migrationDataSource);
    }
}