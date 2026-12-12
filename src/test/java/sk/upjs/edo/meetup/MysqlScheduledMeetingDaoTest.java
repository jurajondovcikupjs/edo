package sk.upjs.edo.meetup;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sk.upjs.edo.availability.MysqlUserAvailabilitySlotDao;
import sk.upjs.edo.availability.UserAvailabilitySlot;
import sk.upjs.edo.exceptions.BadRequestException;
import sk.upjs.edo.support.MysqlDaoTestSupport;
import sk.upjs.edo.users.MysqlFriendDao;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MysqlScheduledMeetingDaoTest extends MysqlDaoTestSupport {

    private ScheduledMeetingDao scheduledMeetingDao;
    private LocalDateTime startTime;
    private long requesterId;
    private long inviteeId;
    private long strangerId;
    private long requesterSlotId;
    private long inviteeSlotId;

    @BeforeEach
    void setUp() throws Exception {
        requesterId = insertPersonalUser("alice");
        inviteeId = insertPersonalUser("bob");
        strangerId = insertPersonalUser("eve");
        new MysqlFriendDao(jdbcTemplate).addFriend(requesterId, inviteeId);
        startTime = LocalDateTime.now().plusDays(2).withSecond(0).withNano(0);
        requesterSlotId = addSlot(requesterId, insertMeeting(requesterId),
                startTime.minusHours(2), startTime.plusHours(2), 4, "manual");
        inviteeSlotId = addSlot(inviteeId, insertMeeting(inviteeId),
                startTime.minusHours(1), startTime.plusHours(3), 2, "ics_import");

        scheduledMeetingDao = new MysqlScheduledMeetingDao(jdbcTemplate,
                transactionTemplate());
    }

    @Test
    void acceptingConsumesOnlyBookedTimeAndEitherParticipantCanCancelToRestoreIt() throws Exception {
        addSlot(requesterId, insertMeeting(requesterId), startTime.plusMinutes(10), startTime.plusMinutes(30),
                5, "manual");
        addSlot(inviteeId, insertMeeting(inviteeId), startTime.plusMinutes(20), startTime.plusMinutes(40),
                1, "ics_import");
        ScheduledMeeting requested = scheduledMeetingDao.request(requesterId, inviteeId,
                requesterSlotId, inviteeSlotId,
                startTime, 90);

        assertEquals("PENDING", requested.status());
        assertEquals(2, countSlots(requesterId));
        assertEquals(2, countSlots(inviteeId));

        ScheduledMeeting confirmed = scheduledMeetingDao.accept(requested.meetup_id(), inviteeId);

        assertEquals("CONFIRMED", confirmed.status());
        assertSlots(requesterId, List.of(startTime.minusHours(2), startTime.plusMinutes(90)),
                List.of(startTime, startTime.plusHours(2)));
        assertSlots(inviteeId, List.of(startTime.minusHours(1), startTime.plusMinutes(90)),
                List.of(startTime, startTime.plusHours(3)));
        assertEquals(0, jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM user_availability_slots
                 WHERE user_id IN (?, ?) AND start_time < ? AND end_time > ?
                """, Integer.class, requesterId, inviteeId, startTime.plusMinutes(90), startTime));

        ScheduledMeeting cancelled = scheduledMeetingDao.cancel(requested.meetup_id(), requesterId);

        assertEquals("CANCELLED", cancelled.status());
        assertEquals(3, countSlots(requesterId));
        assertEquals(3, countSlots(inviteeId));
        assertEquals(0, scheduledMeetingDao.findForUser(requesterId).size());
        assertEquals(1, jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM user_availability_slots
                 WHERE user_id = ? AND start_time = ? AND end_time = ?
                """, Integer.class, requesterId, startTime, startTime.plusMinutes(90)));
        assertEquals(1, jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM user_availability_slots
                 WHERE user_id = ? AND start_time = ? AND end_time = ?
                """, Integer.class, inviteeId, startTime, startTime.plusMinutes(90)));
    }

    @Test
    void inviteeCanDeclineWithoutChangingEitherAvailability() throws Exception {
        ScheduledMeeting requested = scheduledMeetingDao.request(requesterId, inviteeId,
                requesterSlotId, inviteeSlotId,
                startTime, 60);

        assertThrows(BadRequestException.class,
                () -> scheduledMeetingDao.accept(requested.meetup_id(), requesterId));
        assertEquals("DECLINED", scheduledMeetingDao.decline(requested.meetup_id(), inviteeId).status());
        assertEquals(1, countSlots(requesterId));
        assertEquals(1, countSlots(inviteeId));
    }

    @Test
    void rejectsStateTransitionsAfterARequestWasDeclined() throws Exception {
        ScheduledMeeting requested = scheduledMeetingDao.request(
                requesterId, inviteeId, requesterSlotId, inviteeSlotId, startTime, 60);

        assertEquals("DECLINED", scheduledMeetingDao.decline(requested.meetup_id(), inviteeId).status());
        assertThrows(BadRequestException.class,
                () -> scheduledMeetingDao.accept(requested.meetup_id(), inviteeId));
        assertThrows(BadRequestException.class,
                () -> scheduledMeetingDao.decline(requested.meetup_id(), inviteeId));
        assertThrows(BadRequestException.class,
                () -> scheduledMeetingDao.cancel(requested.meetup_id(), requesterId));
        assertEquals("DECLINED", jdbcTemplate.queryForObject(
                "SELECT status FROM meetup_events WHERE meetup_id = ?", String.class, requested.meetup_id()));
    }

    @Test
    void eitherParticipantCanCancelAnUnconfirmedRequest() throws Exception {
        ScheduledMeeting requested = scheduledMeetingDao.request(requesterId, inviteeId,
                requesterSlotId, inviteeSlotId,
                startTime, 60);

        assertEquals("CANCELLED", scheduledMeetingDao.cancel(requested.meetup_id(), inviteeId).status());
        assertEquals(1, countSlots(requesterId));
        assertEquals(1, countSlots(inviteeId));
        assertEquals(0, scheduledMeetingDao.findForUser(inviteeId).size());
    }

    @Test
    void requestsRequireFriendshipAndValidateExplicitSlots() {
        assertThrows(BadRequestException.class,
                () -> scheduledMeetingDao.request(requesterId, strangerId,
                        requesterSlotId, inviteeSlotId, startTime, 60));
        assertThrows(BadRequestException.class,
                () -> scheduledMeetingDao.request(requesterId, inviteeId, requesterSlotId, inviteeSlotId,
                        startTime.minusHours(3), 60));
        assertEquals(0, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM meetup_events", Integer.class));
    }

    @Test
    void requestAutomaticallyAssociatesSlotsWhenNoneWereSelected() throws Exception {
        ScheduledMeeting requested = scheduledMeetingDao.request(requesterId, inviteeId, startTime, 60);

        assertEquals(Long.valueOf(requesterSlotId), requested.requester_availability_slot_id());
        assertEquals(Long.valueOf(inviteeSlotId), requested.invitee_availability_slot_id());
        assertEquals(List.of(requested), scheduledMeetingDao.findForUser(requesterId));
        assertEquals(List.of(requested), scheduledMeetingDao.findForUser(inviteeId));
    }

    @Test
    void doesNotAllowAcceptingAnOverlappingConfirmedMeetup() throws Exception {
        ScheduledMeeting confirmedRequest = scheduledMeetingDao.request(
                requesterId, inviteeId, startTime, 90);
        scheduledMeetingDao.accept(confirmedRequest.meetup_id(), inviteeId);

        ScheduledMeeting overlappingRequest = scheduledMeetingDao.request(
                inviteeId, requesterId, startTime.plusMinutes(30), 30);

        assertThrows(BadRequestException.class,
                () -> scheduledMeetingDao.accept(overlappingRequest.meetup_id(), requesterId));
        assertEquals("PENDING", scheduledMeetingDao.findForUser(requesterId).stream()
                .filter(meeting -> meeting.meetup_id().equals(overlappingRequest.meetup_id()))
                .findFirst().orElseThrow().status());
    }

    @Test
    void meetingCanBeRequestedConfirmedAndCancelledWithoutAvailabilitySlots() throws Exception {
        jdbcTemplate.update("DELETE FROM user_availability_slots");

        ScheduledMeeting requested = scheduledMeetingDao.request(requesterId, inviteeId, startTime, 60);

        assertEquals("PENDING", requested.status());
        assertNull(requested.requester_availability_slot_id());
        assertNull(requested.invitee_availability_slot_id());
        assertEquals("CONFIRMED", scheduledMeetingDao.accept(requested.meetup_id(), inviteeId).status());
        assertEquals("CANCELLED", scheduledMeetingDao.cancel(requested.meetup_id(), requesterId).status());
        assertEquals(0, countSlots(requesterId));
        assertEquals(0, countSlots(inviteeId));
    }

    private long addSlot(long userId, long meetingId, LocalDateTime start, LocalDateTime end,
                         int priority, String source) throws Exception {
        UserAvailabilitySlot slot = new MysqlUserAvailabilitySlotDao(jdbcTemplate).create(
                new UserAvailabilitySlot(null, userId, meetingId, start, end, priority, source));
        return slot.slot_id();
    }

    private int countSlots(long userId) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_availability_slots WHERE user_id = ?", Integer.class, userId);
    }

    private void assertSlots(long userId, List<LocalDateTime> expectedStarts, List<LocalDateTime> expectedEnds) {
        List<LocalDateTime[]> slots = jdbcTemplate.query("""
                SELECT start_time, end_time FROM user_availability_slots WHERE user_id = ? ORDER BY start_time
                """, (rs, rowNum) -> new LocalDateTime[]{
                rs.getTimestamp("start_time").toLocalDateTime(), rs.getTimestamp("end_time").toLocalDateTime()
        }, userId);
        assertEquals(expectedStarts.size(), slots.size());
        for (int i = 0; i < slots.size(); i++) {
            assertEquals(expectedStarts.get(i), slots.get(i)[0]);
            assertEquals(expectedEnds.get(i), slots.get(i)[1]);
        }
    }
}