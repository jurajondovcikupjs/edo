package sk.upjs.edo.users;

import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.transaction.support.TransactionTemplate;
import sk.upjs.edo.exceptions.BadRequestException;
import sk.upjs.edo.exceptions.NotFoundException;

import java.sql.Statement;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class MysqlGroupDao implements GroupDao {

    private final JdbcOperations jdbcOperations;
    private final TransactionTemplate transactionTemplate;
    private final RowMapper<User> rowMapper = (rs, rowNum) -> User.fromResultSet(rs, "");

    public MysqlGroupDao(JdbcOperations jdbcOperations, TransactionTemplate transactionTemplate) {
        this.jdbcOperations = jdbcOperations;
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    public User createGroup(String name, String username, Long creatorId, List<Long> memberIds)
            throws BadRequestException, NotFoundException {
        String normalizedName = name == null ? "" : name.trim();
        String normalizedUsername = username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
        if (normalizedName.isBlank() || normalizedName.length() > 100) {
            throw new BadRequestException("Group name must contain between 1 and 100 characters");
        }
        if (!normalizedUsername.matches("^[a-z0-9_]{3,30}$")) {
            throw new BadRequestException("Group username must contain 3 to 30 letters, numbers, or underscores");
        }
        if (creatorId == null) {
            throw new BadRequestException("A group creator is required");
        }

        LinkedHashSet<Long> members = new LinkedHashSet<>();
        members.add(creatorId);
        if (memberIds != null) {
            for (Long memberId : memberIds) {
                if (memberId == null) {
                    throw new BadRequestException("Group member IDs cannot be null");
                }
                members.add(memberId);
            }
        }
        if (members.size() < 2) {
            throw new BadRequestException("A group must contain at least two people");
        }

        requireActivePerson(creatorId);
        for (Long memberId : members) {
            requireActivePerson(memberId);
            if (!memberId.equals(creatorId) && !areFriends(creatorId, memberId)) {
                throw new BadRequestException("Groups can only include the creator's friends");
            }
        }

        return Objects.requireNonNull(transactionTemplate.execute(status -> {
            var keyHolder = new GeneratedKeyHolder();
            jdbcOperations.update(connection -> {
                var statement = connection.prepareStatement("""
                        INSERT INTO users (username, name, email, password_hash, created_at, active, is_group)
                        VALUES (?, ?, NULL, NULL, CURRENT_TIMESTAMP, TRUE, TRUE)
                        """, Statement.RETURN_GENERATED_KEYS);
                statement.setString(1, normalizedUsername);
                statement.setString(2, normalizedName);
                return statement;
            }, keyHolder);
            long groupId = Objects.requireNonNull(keyHolder.getKey()).longValue();
            for (Long memberId : members) {
                jdbcOperations.update(
                        "INSERT INTO group_members (group_user_id, member_user_id) VALUES (?, ?)",
                        groupId, memberId);
            }
            return findGroupById(groupId);
        }));
    }

    @Override
    public List<User> findGroupsForMember(Long memberId) {
        if (memberId == null) {
            return List.of();
        }
        var groups = jdbcOperations.query("""
                SELECT u.user_id, u.username, u.name, u.email, u.created_at, u.active, u.is_group
                 FROM group_members gm
                 JOIN users u ON u.user_id = gm.group_user_id
                 WHERE gm.member_user_id = ? AND u.active = TRUE AND u.is_group = TRUE
                 ORDER BY u.username
                """, rowMapper, memberId);
        return Collections.unmodifiableList(groups);
    }

    @Override
    public List<User> findMembersByGroupId(Long groupId) {
        if (groupId == null) {
            return List.of();
        }
        var members = jdbcOperations.query("""
                SELECT u.user_id, u.username, u.name, u.email, u.created_at, u.active, u.is_group
                 FROM group_members gm
                 JOIN users u ON u.user_id = gm.member_user_id
                 WHERE gm.group_user_id = ? AND u.is_group = FALSE
                 ORDER BY u.username
                """, rowMapper, groupId);
        return Collections.unmodifiableList(members);
    }

    private User findGroupById(long groupId) {
        return jdbcOperations.queryForObject("""
                SELECT user_id, username, name, email, created_at, active, is_group
                 FROM users
                 WHERE user_id = ? AND is_group = TRUE
                """, rowMapper, groupId);
    }

    private void requireActivePerson(long userId) throws NotFoundException {
        Integer count = jdbcOperations.queryForObject("""
                SELECT COUNT(*) FROM users
                 WHERE user_id = ? AND active = TRUE AND is_group = FALSE
                """, Integer.class, userId);
        if (count == null || count == 0) {
            throw new NotFoundException("Active person with user_id %d not found".formatted(userId));
        }
    }

    private boolean areFriends(long firstUserId, long secondUserId) {
        long first = Math.min(firstUserId, secondUserId);
        long second = Math.max(firstUserId, secondUserId);
        Integer count = jdbcOperations.queryForObject("""
                SELECT COUNT(*) FROM user_friends
                 WHERE user_id = ? AND friend_user_id = ?
                """, Integer.class, first, second);
        return count != null && count > 0;
    }
}