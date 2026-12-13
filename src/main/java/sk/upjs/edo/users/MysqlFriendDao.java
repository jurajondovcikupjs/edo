package sk.upjs.edo.users;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.RowMapper;
import sk.upjs.edo.exceptions.BadRequestException;
import sk.upjs.edo.exceptions.NotFoundException;

import java.util.Collections;
import java.util.List;

public class MysqlFriendDao implements FriendDao {

    private final JdbcOperations jdbcOperations;
    private final RowMapper<User> rowMapper = (rs, rowNum) -> User.fromResultSet(rs, "");

    public MysqlFriendDao(JdbcOperations jdbcOperations) {
        this.jdbcOperations = jdbcOperations;
    }

    @Override
    public List<User> findFriends(Long userId) {
        if (userId == null) {
            return List.of();
        }

        var query = """
                SELECT u.user_id, u.username, u.name, u.email, u.created_at, u.active, u.is_group
                 FROM user_friends f
                 JOIN users u ON u.user_id = CASE
                     WHEN f.user_id = ? THEN f.friend_user_id
                     ELSE f.user_id
                 END
                 WHERE (f.user_id = ? OR f.friend_user_id = ?)
                   AND u.active = TRUE
                 ORDER BY u.username
                """;
        return Collections.unmodifiableList(jdbcOperations.query(query, rowMapper, userId, userId, userId));
    }

    @Override
    public boolean addFriend(Long userId, Long friendId) throws BadRequestException, NotFoundException {
        if (userId == null || friendId == null) {
            throw new BadRequestException("Both user IDs are required");
        }
        if (userId.equals(friendId)) {
            throw new BadRequestException("A user cannot add themselves as a friend");
        }
        if (!isActiveUser(userId)) {
            throw new NotFoundException("Active user with user_id %d not found".formatted(userId));
        }
        if (!isActiveUser(friendId)) {
            throw new NotFoundException("Active user with user_id %d not found".formatted(friendId));
        }

        long firstUserId = Math.min(userId, friendId);
        long secondUserId = Math.max(userId, friendId);
        try {
            jdbcOperations.update(
                    "INSERT INTO user_friends (user_id, friend_user_id) VALUES (?, ?)",
                    firstUserId, secondUserId);
            return true;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    @Override
    public boolean removeFriend(Long userId, Long friendId) throws BadRequestException, NotFoundException {
        if (userId == null || friendId == null) {
            throw new BadRequestException("Both user IDs are required");
        }
        if (userId.equals(friendId)) {
            throw new BadRequestException("A user cannot remove themselves as a friend");
        }
        if (!isActiveUser(userId)) {
            throw new NotFoundException("Active user with user_id %d not found".formatted(userId));
        }
        if (!isActiveUser(friendId)) {
            throw new NotFoundException("Active user with user_id %d not found".formatted(friendId));
        }

        long firstUserId = Math.min(userId, friendId);
        long secondUserId = Math.max(userId, friendId);
        return jdbcOperations.update(
                "DELETE FROM user_friends WHERE user_id = ? AND friend_user_id = ?",
                firstUserId, secondUserId) > 0;
    }

    private boolean isActiveUser(Long userId) {
        Integer count = jdbcOperations.queryForObject(
                "SELECT COUNT(*) FROM users WHERE user_id = ? AND active = TRUE", Integer.class, userId);
        return count != null && count > 0;
    }
}