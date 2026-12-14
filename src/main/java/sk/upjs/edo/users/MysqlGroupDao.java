package sk.upjs.edo.users;

import org.springframework.dao.DuplicateKeyException;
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
                        INSERT INTO users (username, name, email, password_hash, created_at, active, is_group, group_creator_id)
                        VALUES (?, ?, NULL, NULL, CURRENT_TIMESTAMP, TRUE, TRUE, ?)
                        """, Statement.RETURN_GENERATED_KEYS);
                statement.setString(1, normalizedUsername);
                statement.setString(2, normalizedName);
                statement.setLong(3, creatorId);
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
                SELECT DISTINCT u.user_id, u.username, u.name, u.email, u.created_at, u.active, u.is_group
                 FROM users u
                 LEFT JOIN group_members gm ON gm.group_user_id = u.user_id
                 WHERE (gm.member_user_id = ? OR u.group_creator_id = ?)
                   AND u.active = TRUE AND u.is_group = TRUE
                 ORDER BY u.username
                """, rowMapper, memberId, memberId);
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

    @Override
    public Long findCreatorId(Long groupId) {
        if (groupId == null) {
            return null;
        }
        List<Long> creatorIds = jdbcOperations.query("""
                SELECT group_creator_id
                 FROM users
                 WHERE user_id = ? AND is_group = TRUE
                """, (rs, rowNum) -> {
            long creatorId = rs.getLong("group_creator_id");
            return rs.wasNull() ? null : creatorId;
        }, groupId);
        return creatorIds.isEmpty() ? null : creatorIds.get(0);
    }

    @Override
    public boolean addMember(Long groupId, Long actingMemberId, Long memberId)
            throws BadRequestException, NotFoundException {
        validateManagementIds(groupId, actingMemberId, memberId);
        return executeTransaction(() -> {
            Long creatorId = findGroupCreator(groupId);
            requireActivePerson(actingMemberId);
            requireManagementAccess(groupId, actingMemberId, creatorId);
            requireActivePerson(memberId);
            if (memberId.equals(groupId)) {
                throw new BadRequestException("A group cannot be its own member");
            }
            if (!memberId.equals(actingMemberId) && !areFriends(actingMemberId, memberId)) {
                throw new BadRequestException("Group members can only add their own friends");
            }
            try {
                jdbcOperations.update(
                        "INSERT INTO group_members (group_user_id, member_user_id) VALUES (?, ?)",
                        groupId, memberId);
                return true;
            } catch (DuplicateKeyException e) {
                return false;
            }
        });
    }

    @Override
    public boolean removeMember(Long groupId, Long actingMemberId, Long memberId)
            throws BadRequestException, NotFoundException {
        validateManagementIds(groupId, actingMemberId, memberId);
        if (!actingMemberId.equals(memberId)) {
            throw new BadRequestException("Group members can only remove themselves");
        }
        return executeTransaction(() -> {
            Long creatorId = findGroupCreator(groupId);
            requireActivePerson(actingMemberId);
            requireManagementAccess(groupId, actingMemberId, creatorId);
            int deleted = jdbcOperations.update(
                    "DELETE FROM group_members WHERE group_user_id = ? AND member_user_id = ?",
                    groupId, memberId);
            if (deleted == 0) {
                return false;
            }
            Integer memberCount = jdbcOperations.queryForObject(
                    "SELECT COUNT(*) FROM group_members WHERE group_user_id = ?", Integer.class, groupId);
            if (memberCount != null && memberCount == 0) {
                jdbcOperations.update("DELETE FROM users WHERE user_id = ? AND is_group = TRUE", groupId);
            }
            return true;
        });
    }

    @Override
    public void deleteGroup(Long groupId, Long actingMemberId) throws BadRequestException, NotFoundException {
        if (groupId == null || actingMemberId == null) {
            throw new BadRequestException("A group and acting member are required");
        }
        executeTransaction(() -> {
            Long creatorId = requireGroupCreator(groupId);
            requireActivePerson(actingMemberId);
            if (!actingMemberId.equals(creatorId)) {
                throw new BadRequestException("Only the group creator can delete the group");
            }
            jdbcOperations.update("DELETE FROM users WHERE user_id = ? AND is_group = TRUE", groupId);
            return Boolean.TRUE;
        });
    }

    private void validateManagementIds(Long groupId, Long actingMemberId, Long memberId)
            throws BadRequestException {
        if (groupId == null || actingMemberId == null || memberId == null) {
            throw new BadRequestException("A group, acting member, and member are required");
        }
    }

    private void requireManagementAccess(long groupId, long actingMemberId, Long creatorId)
            throws BadRequestException {
        Integer membershipCount = jdbcOperations.queryForObject("""
                SELECT COUNT(*) FROM group_members
                 WHERE group_user_id = ? AND member_user_id = ?
                """, Integer.class, groupId, actingMemberId);
        if (!Objects.equals(actingMemberId, creatorId) && (membershipCount == null || membershipCount == 0)) {
            throw new BadRequestException("Only a group member can manage group membership");
        }
    }

    private Long requireGroupCreator(long groupId) throws NotFoundException {
        Long creatorId = findGroupCreator(groupId);
        if (creatorId == null) {
            throw new NotFoundException("Group creator is not assigned");
        }
        return creatorId;
    }

    private Long findGroupCreator(long groupId) throws NotFoundException {
        List<Long> creatorIds = jdbcOperations.query("""
                SELECT group_creator_id
                 FROM users
                 WHERE user_id = ? AND is_group = TRUE
                """, (rs, rowNum) -> {
            long creatorId = rs.getLong("group_creator_id");
            return rs.wasNull() ? null : creatorId;
        }, groupId);
        if (creatorIds.isEmpty()) {
            throw new NotFoundException("Group with user_id %d not found".formatted(groupId));
        }
        return creatorIds.get(0);
    }

    private <T> T executeTransaction(GroupTransaction<T> operation)
            throws BadRequestException, NotFoundException {
        try {
            return Objects.requireNonNull(transactionTemplate.execute(status -> {
                try {
                    return operation.execute();
                } catch (BadRequestException | NotFoundException e) {
                    throw new TransactionOperationException(e);
                }
            }));
        } catch (TransactionOperationException e) {
            if (e.getCause() instanceof BadRequestException badRequestException) {
                throw badRequestException;
            }
            if (e.getCause() instanceof NotFoundException notFoundException) {
                throw notFoundException;
            }
            throw e;
        }
    }

    @FunctionalInterface
    private interface GroupTransaction<T> {
        T execute() throws BadRequestException, NotFoundException;
    }

    private static class TransactionOperationException extends RuntimeException {
        private TransactionOperationException(Exception cause) {
            super(cause);
        }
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