package sk.upjs.edo.support;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.containers.wait.strategy.WaitAllStrategy;
import org.testcontainers.utility.DockerImageName;

import javax.sql.DataSource;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Objects;

public abstract class MysqlDaoTestSupport {

    private static final String DATABASE = "edodb_test";
    private static final String USERNAME = "edo";
    private static final String PASSWORD = "edoproject";
    private static final String ROOT_PASSWORD = "root-password";
    private static final GenericContainer<?> MYSQL = new GenericContainer<>(DockerImageName.parse("mysql:9.7.2"))
            .withEnv("MYSQL_DATABASE", DATABASE)
            .withEnv("MYSQL_USER", USERNAME)
            .withEnv("MYSQL_PASSWORD", PASSWORD)
            .withEnv("MYSQL_ROOT_PASSWORD", ROOT_PASSWORD)
            .withEnv("MYSQL_ROOT_HOST", "%")
            .withExposedPorts(3306)
            .waitingFor(new WaitAllStrategy()
                    .withStrategy(Wait.forLogMessage(".*ready for connections.*\\n", 2))
                    .withStrategy(Wait.forListeningPort()));

    static {
        MYSQL.start();
        new ResourceDatabasePopulator(new ClassPathResource("db/init.sql")).execute(newDataSource());
    }

    protected DataSource dataSource;
    protected JdbcTemplate jdbcTemplate;

    @BeforeEach
    protected void resetDatabase() {
        dataSource = newDataSource();
        jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.update("DELETE FROM meetup_events");
        jdbcTemplate.update("DELETE FROM user_availability_slots");
        jdbcTemplate.update("DELETE FROM group_members");
        jdbcTemplate.update("DELETE FROM user_friends");
        jdbcTemplate.update("DELETE FROM app_settings");
        jdbcTemplate.update("DELETE FROM meetings");
        jdbcTemplate.update("DELETE FROM users");
    }

    protected TransactionTemplate transactionTemplate() {
        return new TransactionTemplate(new DataSourceTransactionManager(dataSource));
    }

    protected static String jdbcUrl() {
        return jdbcUrl(DATABASE);
    }

    protected static DriverManagerDataSource rootDataSource(String database) {
        return new DriverManagerDataSource(jdbcUrl(database), "root", ROOT_PASSWORD);
    }

    protected long insertPersonalUser(String username) {
        jdbcTemplate.update("""
                INSERT INTO users (username, name, email, password_hash, created_at, active, is_group)
                VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP, TRUE, FALSE)
                """, username, username, username + "@example.com", "not-used-in-this-test");
        return jdbcTemplate.queryForObject("SELECT user_id FROM users WHERE username = ?", Long.class, username);
    }

    protected long insertMeeting(long creatorId) {
        LocalDateTime now = LocalDateTime.now().withNano(0);
        var keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            var statement = connection.prepareStatement("""
                    INSERT INTO meetings (title, duration_minutes, search_window_start, search_window_end, created_by)
                    VALUES (?, ?, ?, ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, "Test availability");
            statement.setInt(2, 60);
            statement.setTimestamp(3, Timestamp.valueOf(now));
            statement.setTimestamp(4, Timestamp.valueOf(now.plusDays(7)));
            statement.setLong(5, creatorId);
            return statement;
        }, keyHolder);
        return Objects.requireNonNull(keyHolder.getKey()).longValue();
    }

    private static DriverManagerDataSource newDataSource() {
        return new DriverManagerDataSource(jdbcUrl(), USERNAME, PASSWORD);
    }

    private static String jdbcUrl(String database) {
        return "jdbc:mysql://%s:%d/%s".formatted(MYSQL.getHost(), MYSQL.getMappedPort(3306), database);
    }
}