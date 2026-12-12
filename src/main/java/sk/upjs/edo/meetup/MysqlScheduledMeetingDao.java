package sk.upjs.edo.meetup;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.transaction.support.TransactionTemplate;
import sk.upjs.edo.availability.UserAvailabilitySlot;
import sk.upjs.edo.exceptions.BadRequestException;
import sk.upjs.edo.exceptions.NotFoundException;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class MysqlScheduledMeetingDao implements ScheduledMeetingDao {

    private static final String MEETING_COLUMNS = """
            sm.meetup_id, sm.requester_id, sm.invitee_id,
            sm.requester_availability_slot_id, sm.invitee_availability_slot_id,
            sm.requester_availability_meeting_id, sm.invitee_availability_meeting_id,
            sm.requester_priority, sm.invitee_priority, sm.requester_source, sm.invitee_source,
            sm.start_time, sm.duration_minutes, sm.status, sm.created_at,
            requester.username AS requester_username, invitee.username AS invitee_username
            """;

    private final JdbcOperations jdbcOperations;
    private final TransactionTemplate transactionTemplate;
    private final RowMapper<ScheduledMeeting> rowMapper =
            (rs, rowNum) -> ScheduledMeeting.fromResultSet(rs);
    private final RowMapper<UserAvailabilitySlot> slotRowMapper =
            (rs, rowNum) -> UserAvailabilitySlot.fromResultSet(rs, "");

    public MysqlScheduledMeetingDao(JdbcOperations jdbcOperations, TransactionTemplate transactionTemplate) {
        this.jdbcOperations = jdbcOperations;
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    public ScheduledMeeting request(long requesterId, long inviteeId, Long requesterSlotId, Long inviteeSlotId,
                                    LocalDateTime startTime, int durationMinutes)
            throws BadRequestException, NotFoundException {
        validateTime(startTime, durationMinutes);
        return inTransaction(() -> {
            if (requesterId == inviteeId) {
                throw new BadRequestException("A user cannot request a meeting with themselves");
            }
            requireActivePerson(requesterId);
            requireActivePerson(inviteeId);
            requireFriends(requesterId, inviteeId);

            List<UserAvailabilitySlot> slots = lockCoveringSlots(requesterId, inviteeId, startTime,
                    startTime.plusMinutes(durationMinutes));
            UserAvailabilitySlot requesterSlot = selectSlot(slots, requesterSlotId, requesterId);
            UserAvailabilitySlot inviteeSlot = selectSlot(slots, inviteeSlotId, inviteeId);

            var keyHolder = new GeneratedKeyHolder();
            jdbcOperations.update(connection -> {
                var statement = connection.prepareStatement("""
                        INSERT INTO meetup_events (
                            requester_id, invitee_id,
                            requester_availability_slot_id, invitee_availability_slot_id,
                            requester_availability_meeting_id, invitee_availability_meeting_id,
                            requester_priority, invitee_priority, requester_source, invitee_source,
                            start_time, duration_minutes, status
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'PENDING')
                        """, Statement.RETURN_GENERATED_KEYS);
                statement.setLong(1, requesterId);
                statement.setLong(2, inviteeId);
                setSlotMetadata(statement, 3, 5, 7, 9, requesterSlot);
                setSlotMetadata(statement, 4, 6, 8, 10, inviteeSlot);
                statement.setTimestamp(11, Timestamp.valueOf(startTime));
                statement.setInt(12, durationMinutes);
                return statement;
            }, keyHolder);
            return findById(Objects.requireNonNull(keyHolder.getKey()).longValue(), false);
        });
    }

    @Override
    public ScheduledMeeting request(long requesterId, long inviteeId, LocalDateTime startTime, int durationMinutes)
            throws BadRequestException, NotFoundException {
        return request(requesterId, inviteeId, null, null, startTime, durationMinutes);
    }

    @Override
    public List<ScheduledMeeting> findForUser(long userId) {
        return jdbcOperations.query("""
                SELECT %s
                 FROM meetup_events sm
                 JOIN users requester ON requester.user_id = sm.requester_id
                 JOIN users invitee ON invitee.user_id = sm.invitee_id
                 WHERE (sm.requester_id = ? OR sm.invitee_id = ?)
                   AND sm.status IN ('PENDING', 'CONFIRMED')
                 ORDER BY sm.start_time
                """.formatted(MEETING_COLUMNS), rowMapper, userId, userId).stream()
                .filter(meeting -> !meeting.status().equals("CONFIRMED")
                        || meeting.end_time().isAfter(LocalDateTime.now()))
                .toList();
    }

    @Override
    public ScheduledMeeting accept(long meetupId, long userId) throws BadRequestException, NotFoundException {
        return inTransaction(() -> {
            ScheduledMeeting meeting = findById(meetupId, true);
            if (meeting.invitee_id() != userId) {
                throw new BadRequestException("Only the invited user can accept a meeting");
            }
            requirePending(meeting);
            LocalDateTime endTime = meeting.end_time();
            validateTime(meeting.start_time(), meeting.duration_minutes());
            ensureNoConfirmedOverlap(meeting.requester_id(), meeting.start_time(), endTime);
            ensureNoConfirmedOverlap(meeting.invitee_id(), meeting.start_time(), endTime);

            List<UserAvailabilitySlot> requesterSlots = lockOverlappingSlots(meeting.requester_id(),
                    meeting.start_time(), endTime);
            List<UserAvailabilitySlot> inviteeSlots = lockOverlappingSlots(meeting.invitee_id(),
                    meeting.start_time(), endTime);
            if (meeting.requester_availability_slot_id() != null) {
                requireSelectedSlot(requesterSlots, meeting.requester_availability_slot_id(), meeting.requester_id(),
                        meeting.start_time(), endTime);
                requesterSlots.forEach(slot -> reserveSlot(slot, meeting.start_time(), endTime));
            }
            if (meeting.invitee_availability_slot_id() != null) {
                requireSelectedSlot(inviteeSlots, meeting.invitee_availability_slot_id(), meeting.invitee_id(),
                        meeting.start_time(), endTime);
                inviteeSlots.forEach(slot -> reserveSlot(slot, meeting.start_time(), endTime));
            }
            updateStatus(meetupId, "CONFIRMED");
            return findById(meetupId, false);
        });
    }

    @Override
    public ScheduledMeeting decline(long meetupId, long userId) throws BadRequestException, NotFoundException {
        return inTransaction(() -> {
            ScheduledMeeting meeting = findById(meetupId, true);
            if (meeting.invitee_id() != userId) {
                throw new BadRequestException("Only the invited user can decline a meeting");
            }
            requirePending(meeting);
            updateStatus(meetupId, "DECLINED");
            return findById(meetupId, false);
        });
    }

    @Override
    public ScheduledMeeting cancel(long meetupId, long userId) throws BadRequestException, NotFoundException {
        return inTransaction(() -> {
            ScheduledMeeting meeting = findById(meetupId, true);
            if (meeting.requester_id() != userId && meeting.invitee_id() != userId) {
                throw new BadRequestException("Only a meeting participant can cancel it");
            }
            if (!meeting.status().equals("PENDING") && !meeting.status().equals("CONFIRMED")) {
                throw new BadRequestException("This meeting can no longer be cancelled");
            }
            if (meeting.status().equals("CONFIRMED")) {
                restoreAvailability(meeting.requester_id(), meeting.requester_availability_meeting_id(),
                        meeting.requester_priority(), meeting.requester_source(), meeting.start_time(),
                        meeting.end_time());
                restoreAvailability(meeting.invitee_id(), meeting.invitee_availability_meeting_id(),
                        meeting.invitee_priority(), meeting.invitee_source(), meeting.start_time(),
                        meeting.end_time());
            }
            updateStatus(meetupId, "CANCELLED");
            return findById(meetupId, false);
        });
    }

    private void reserveSlot(UserAvailabilitySlot slot, LocalDateTime startTime, LocalDateTime endTime) {
        int deleted = jdbcOperations.update("DELETE FROM user_availability_slots WHERE slot_id = ?", slot.slot_id());
        if (deleted != 1) {
            throw new IllegalStateException("Availability slot changed while confirming a meeting");
        }
        if (slot.start_time().isBefore(startTime)) {
            insertSlot(slot, slot.start_time(), startTime);
        }
        if (slot.end_time().isAfter(endTime)) {
            insertSlot(slot, endTime, slot.end_time());
        }
    }

    private void restoreAvailability(long userId, Long parentMeetingId, Integer priority, String source,
                                     LocalDateTime startTime, LocalDateTime endTime) {
        if (parentMeetingId == null || priority == null || source == null) {
            return;
        }
        jdbcOperations.update("""
                INSERT INTO user_availability_slots
                    (user_id, meeting_id, start_time, end_time, priority, source)
                VALUES (?, ?, ?, ?, ?, ?)
                """, userId, parentMeetingId, Timestamp.valueOf(startTime), Timestamp.valueOf(endTime),
                priority, source);
    }

    private void insertSlot(UserAvailabilitySlot source, LocalDateTime startTime, LocalDateTime endTime) {
        jdbcOperations.update("""
                INSERT INTO user_availability_slots
                    (user_id, meeting_id, start_time, end_time, priority, source)
                VALUES (?, ?, ?, ?, ?, ?)
                """, source.user_id(), source.meeting_id(), Timestamp.valueOf(startTime),
                Timestamp.valueOf(endTime), source.priority(), source.source());
    }

    private List<UserAvailabilitySlot> lockCoveringSlots(long firstUserId, long secondUserId,
                                                         LocalDateTime startTime, LocalDateTime endTime) {
        List<UserAvailabilitySlot> slots = jdbcOperations.query("""
                SELECT slot_id, user_id, meeting_id, start_time, end_time, priority, source
                 FROM user_availability_slots
                 WHERE user_id IN (?, ?) AND start_time <= ? AND end_time >= ?
                 ORDER BY user_id, slot_id
                 FOR UPDATE
                """, slotRowMapper, firstUserId, secondUserId,
                Timestamp.valueOf(startTime), Timestamp.valueOf(endTime));
        return slots;
    }

    private UserAvailabilitySlot selectSlot(List<UserAvailabilitySlot> slots, Long slotId, long userId)
            throws BadRequestException {
        if (slotId == null) {
            return slots.stream()
                    .filter(slot -> slot.user_id().equals(userId))
                    .findFirst()
                    .orElse(null);
        }
        return slots.stream()
                .filter(slot -> slot.slot_id().equals(slotId) && slot.user_id().equals(userId))
                .findFirst()
                .orElseThrow(() -> new BadRequestException(
                        "Both participants must still be free for the selected time"));
    }

    private void setSlotMetadata(PreparedStatement statement, int slotIdIndex, int meetingIdIndex,
                                 int priorityIndex, int sourceIndex, UserAvailabilitySlot slot) throws SQLException {
        if (slot == null) {
            statement.setNull(slotIdIndex, Types.BIGINT);
            statement.setNull(meetingIdIndex, Types.BIGINT);
            statement.setNull(priorityIndex, Types.TINYINT);
            statement.setNull(sourceIndex, Types.VARCHAR);
            return;
        }
        statement.setLong(slotIdIndex, slot.slot_id());
        statement.setLong(meetingIdIndex, slot.meeting_id());
        statement.setInt(priorityIndex, slot.priority());
        statement.setString(sourceIndex, slot.source());
    }

    private List<UserAvailabilitySlot> lockOverlappingSlots(long userId, LocalDateTime startTime,
                                                            LocalDateTime endTime) {
        return jdbcOperations.query("""
                SELECT slot_id, user_id, meeting_id, start_time, end_time, priority, source
                 FROM user_availability_slots
                 WHERE user_id = ? AND start_time < ? AND end_time > ?
                 ORDER BY slot_id
                 FOR UPDATE
                """, slotRowMapper, userId, Timestamp.valueOf(endTime), Timestamp.valueOf(startTime));
    }

    private void requireSelectedSlot(List<UserAvailabilitySlot> slots, long slotId, long userId,
                                     LocalDateTime startTime, LocalDateTime endTime) throws BadRequestException {
        Map<Long, UserAvailabilitySlot> slotsById = slots.stream()
                .collect(java.util.stream.Collectors.toMap(UserAvailabilitySlot::slot_id, slot -> slot));
        requireSlot(slotsById, slotId, userId, startTime, endTime);
    }

    private UserAvailabilitySlot requireSlot(Map<Long, UserAvailabilitySlot> slots, long slotId, long userId,
                                             LocalDateTime startTime, LocalDateTime endTime)
            throws BadRequestException {
        UserAvailabilitySlot slot = slots.get(slotId);
        if (slot == null || !slot.user_id().equals(userId)
                || slot.start_time().isAfter(startTime) || slot.end_time().isBefore(endTime)) {
            throw new BadRequestException("Both participants must still be free for the selected time");
        }
        return slot;
    }

    private void ensureNoConfirmedOverlap(long userId, LocalDateTime startTime, LocalDateTime endTime)
            throws BadRequestException {
        List<LocalDateTime[]> confirmed = jdbcOperations.query("""
                SELECT start_time, duration_minutes
                 FROM meetup_events
                 WHERE status = 'CONFIRMED'
                   AND (requester_id = ? OR invitee_id = ?)
                   AND start_time < ?
                """, (rs, rowNum) -> new LocalDateTime[]{
                rs.getTimestamp("start_time").toLocalDateTime(),
                rs.getTimestamp("start_time").toLocalDateTime().plusMinutes(rs.getInt("duration_minutes"))
        }, userId, userId, Timestamp.valueOf(endTime));
        if (confirmed.stream().anyMatch(interval -> interval[1].isAfter(startTime))) {
            throw new BadRequestException("A participant already has a meeting at that time");
        }
    }

    private void requireActivePerson(long userId) throws NotFoundException {
        Integer count = jdbcOperations.queryForObject("""
                SELECT COUNT(*) FROM users
                 WHERE user_id = ? AND active = TRUE AND is_group = FALSE
                """, Integer.class, userId);
        if (count == null || count == 0) {
            throw new NotFoundException("Active user with user_id %d not found".formatted(userId));
        }
    }

    private void requireFriends(long firstUserId, long secondUserId) throws BadRequestException {
        Integer count = jdbcOperations.queryForObject("""
                SELECT COUNT(*) FROM user_friends
                 WHERE user_id = ? AND friend_user_id = ?
                """, Integer.class, Math.min(firstUserId, secondUserId), Math.max(firstUserId, secondUserId));
        if (count == null || count == 0) {
            throw new BadRequestException("Meetings can only be requested with friends");
        }
    }

    private void requirePending(ScheduledMeeting meeting) throws BadRequestException {
        if (!meeting.status().equals("PENDING")) {
            throw new BadRequestException("Only pending meetings can be accepted or declined");
        }
    }

    private void validateTime(LocalDateTime startTime, int durationMinutes) throws BadRequestException {
        if (startTime == null || !startTime.isAfter(LocalDateTime.now())) {
            throw new BadRequestException("A meeting must have a future start time");
        }
        if (durationMinutes < 1 || durationMinutes > 1440) {
            throw new BadRequestException("Meeting duration must be between 1 and 1440 minutes");
        }
    }

    private ScheduledMeeting findById(long meetupId, boolean lock) throws NotFoundException {
        String query = """
                SELECT %s
                 FROM meetup_events sm
                 JOIN users requester ON requester.user_id = sm.requester_id
                 JOIN users invitee ON invitee.user_id = sm.invitee_id
                 WHERE sm.meetup_id = ?
                """.formatted(MEETING_COLUMNS) + (lock ? " FOR UPDATE" : "");
        try {
            return jdbcOperations.queryForObject(query, rowMapper, meetupId);
        } catch (EmptyResultDataAccessException e) {
            throw new NotFoundException("Meeting with id " + meetupId + " not found");
        }
    }

    private void updateStatus(long meetupId, String status) {
        jdbcOperations.update("UPDATE meetup_events SET status = ? WHERE meetup_id = ?", status, meetupId);
    }

    private <T> T inTransaction(CheckedOperation<T> operation) throws BadRequestException, NotFoundException {
        try {
            return Objects.requireNonNull(transactionTemplate.execute(status -> {
                try {
                    return operation.run();
                } catch (BadRequestException | NotFoundException e) {
                    throw new TransactionFailure(e);
                }
            }));
        } catch (TransactionFailure e) {
            if (e.getCause() instanceof BadRequestException badRequest) {
                throw badRequest;
            }
            if (e.getCause() instanceof NotFoundException notFound) {
                throw notFound;
            }
            throw e;
        }
    }

    @FunctionalInterface
    private interface CheckedOperation<T> {
        T run() throws BadRequestException, NotFoundException;
    }

    private static final class TransactionFailure extends RuntimeException {
        private TransactionFailure(Exception cause) {
            super(cause);
        }
    }
}