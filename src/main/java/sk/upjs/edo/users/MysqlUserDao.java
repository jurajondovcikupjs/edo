package sk.upjs.edo.users;

import org.springframework.dao.IncorrectResultSizeDataAccessException;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import sk.upjs.edo.exceptions.BadRequestException;
import sk.upjs.edo.exceptions.NotFoundException;

import java.sql.Date;
import java.sql.Statement;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class MysqlUserDao implements UserDao {

    private final JdbcOperations jdbcOperations;
    private final RowMapper<User> rowMapper =
            (rs, rowNum) -> User.fromResultSet(rs, "");

    public MysqlUserDao(JdbcOperations jdbcOperations) {
        this.jdbcOperations = jdbcOperations;
    }

    @Override
    public User create(User user, String encodedPassword) throws NotFoundException, BadRequestException {
        if (user == null) {
            throw new BadRequestException("User cannot be null");
        }
        if (encodedPassword == null || encodedPassword.isBlank()) {
            throw new BadRequestException("Encoded password cannot be blank");
        }
        if (user.groupAccount()) {
            throw new BadRequestException("Group accounts must be created through the group service");
        }

        if (user.user_id() != null && !user.user_id().equals(0L)) {
            throw new BadRequestException("Created user cannot have user_id");
        }

        var query = """
                INSERT INTO users
                 (username, name, email, password_hash, created_at, active, is_group)
                 VALUES
                 (?,?,?,?,?,?,FALSE)
               """;

        var keyHolder = new GeneratedKeyHolder();

        this.jdbcOperations.update(conn -> {
            var ps = conn.prepareStatement(query, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, user.username());
            ps.setString(2, user.name());
            ps.setString(3, user.email());
            ps.setString(4, encodedPassword);
            ps.setDate(5, Date.valueOf(user.createdAt()));
            ps.setBoolean(6, user.active());
            return ps;
        }, keyHolder);

        Long newUserId = Objects.requireNonNull(keyHolder.getKey()).longValue();
        return this.findById(newUserId);
    }

    @Override
    public User update(User user) throws BadRequestException, NotFoundException {
        if (user == null) {
            throw new BadRequestException("Updated user cannot be null");
        }

        if (!user.active()) {
            throw new BadRequestException("Cannot update inactive user");
        }

        if (user.user_id() == null || user.user_id().equals(0L)) {
            throw new BadRequestException("Updated user must have an user_id");
        }
        if (findById(user.user_id()).groupAccount()) {
            throw new BadRequestException("Group accounts cannot be updated as personal accounts");
        }

        if (!findById(user.user_id()).active()) {
            throw new BadRequestException("Cannot update inactive user");
        }

        var query = """
                UPDATE users
                 SET username = ?,
                     name = ?,
                     email = ?,
                     created_at = ?,
                     active = ?
                 WHERE user_id = ?
                """;
        this.jdbcOperations.update(
                query,
                user.username(),
                user.name(),
                user.email(),
                Date.valueOf(user.createdAt()),
                true,
                user.user_id()
        );

        return this.findById(user.user_id());
    }

    @Override
    public User findById(Long user_id) throws NotFoundException {
        var query = """
                SELECT user_id, username, name, email, created_at, active, is_group
                 FROM users\s
                 WHERE user_id = ?\s
               \s""";
        try {
            return this.jdbcOperations
                    .queryForObject(query, rowMapper, user_id);
        } catch (IncorrectResultSizeDataAccessException e) {
            throw new NotFoundException(
                    "User with user_id %d not found"
                            .formatted(user_id)
            );
        }
    }

    @Override
    public User findByEmail(String email) throws NotFoundException {
        var query = """
                SELECT user_id, username, name, email, created_at, active, is_group
                 FROM users\s
                 WHERE email = ?\s
               \s""";
        try {
            return this.jdbcOperations
                    .queryForObject(query, rowMapper, email);
        } catch (IncorrectResultSizeDataAccessException e) {
            throw new NotFoundException(
                    "User with email %s not found"
                            .formatted(email)
            );
        }
    }

    @Override
    public List<User> searchByUsername(String username, Long excludedUserId) {
        if (username == null || username.isBlank() || excludedUserId == null) {
            return List.of();
        }

        String escapedUsername = username.trim().toLowerCase(java.util.Locale.ROOT)
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
        var query = """
                SELECT user_id, username, name, email, created_at, active, is_group
                 FROM users
                 WHERE active = TRUE
                   AND is_group = FALSE
                   AND user_id <> ?
                   AND LOWER(username) LIKE ? ESCAPE '!'
                 ORDER BY username
                 LIMIT 50
                """;
        return Collections.unmodifiableList(this.jdbcOperations.query(
                query, rowMapper, excludedUserId, "%" + escapedUsername + "%"));
    }

    @Override
    public UserCredentials findCredentialsByEmail(String email) throws NotFoundException {
        var query = """
                SELECT email, password_hash, active, is_group
                 FROM users
                 WHERE email = ?
                """;
        try {
            return this.jdbcOperations.queryForObject(query,
                    (rs, rowNum) -> new UserCredentials(
                            rs.getString("email"),
                            rs.getString("password_hash"),
                            rs.getBoolean("active"),
                            rs.getBoolean("is_group")
                    ), email);
        } catch (IncorrectResultSizeDataAccessException e) {
            throw new NotFoundException("User with email %s not found".formatted(email));
        }
    }

    @Override
    public void updatePasswordHash(String email, String encodedPassword) {
        this.jdbcOperations.update("UPDATE users SET password_hash = ? WHERE email = ?", encodedPassword, email);
    }

    @Override
    public List<User> findAll() {
        var query = """
                SELECT user_id, username, name, email, created_at, active, is_group
                 FROM users\s
               \s""";

        return Collections.unmodifiableList(this.jdbcOperations.query(query, rowMapper));
    }

    @Override
    public void deactivate(Long user_id) {
        jdbcOperations.update("UPDATE users SET active = false WHERE user_id = ?", user_id);
    }

    @Override
    public User reactivate(Long user_id) throws NotFoundException {
        jdbcOperations.update("UPDATE users SET active = true WHERE user_id = ?", user_id);
        return findById(user_id);
    }

}

