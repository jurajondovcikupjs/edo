package sk.upjs.edo.meetup;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;
import sk.upjs.edo.exceptions.BadRequestException;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MysqlScheduledMeetingDaoTest {

    private JdbcTemplate jdbcTemplate;
    private ScheduledMeetingDao scheduledMeetingDao;
    private LocalDateTime startTime;
    private long requesterSlotId;
    private long inviteeSlotId;

    @BeforeEach
    void setUp() {
        var dataSource = new DriverManagerDataSource("jdbc:h2:mem:meetups;DB_CLOSE_DELAY=-1;MODE=MySQL", "sa", "");
        jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute("DROP TABLE IF EXISTS meetup_events");
        jdbcTemplate.execute("DROP TABLE IF EXISTS user_availability_slots");
        jdbcTemplate.execute("DROP TABLE IF EXISTS user_friends");
        jdbcTemplate.execute("DROP TABLE IF EXISTS users");
        jdbcTemplate.execute("""
                CREATE TABLE users (
                    user_id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    username VARCHAR(30) NOT NULL UNIQUE,
                    active BOOLEAN NOT NULL DEFAULT TRUE,
                    is_group BOOLEAN NOT NULL DEFAULT FALSE
                )
                """);
        jdbcTemplate.execute("""
                CREATE TABLE user_friends (
                    user_id BIGINT NOT NULL,
                    friend_user_id BIGINT NOT NULL,
                    PRIMARY KEY (user_id, friend_user_id),
                    CHECK (user_id < friend_user_id)
                )
                """);
        jdbcTemplate.execute("""
                CREATE TABLE user_availability_slots (
                    slot_id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    user_id BIGINT NOT NULL,
                    meeting_id BIGINT NOT NULL,
                    start_time TIMESTAMP NOT NULL,
                    end_time TIMESTAMP NOT NULL,
                    priority TINYINT NOT NULL,
                    source VARCHAR(20) NOT NULL
                )
                """);
        jdbcTemplate.execute("""
                CREATE TABLE meetup_events (
                    meetup_id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    requester_id BIGINT NOT NULL,
                    invitee_id BIGINT NOT NULL,
                    requester_availability_slot_id BIGINT,
                    invitee_availability_slot_id BIGINT,
                    requester_availability_meeting_id BIGINT,
                    invitee_availability_meeting_id BIGINT,
                    requester_priority TINYINT,
                    invitee_priority TINYINT,
                    requester_source VARCHAR(20),
                    invitee_source VARCHAR(20),
                    start_time TIMESTAMP NOT NULL,
                    duration_minutes INTEGER NOT NULL,
                    status VARCHAR(12) NOT NULL,
                    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                )
                """);
        jdbcTemplate.update("INSERT INTO users (username) VALUES ('alice'), ('bob'), ('eve')");
        jdbcTemplate.update("INSERT INTO user_friends (user_id, friend_user_id) VALUES (1, 2)");
        startTime = LocalDateTime.now().plusDays(2).withSecond(0).withNano(0);
        requesterSlotId = addSlot(1, 71, startTime.minusHours(2), startTime.plusHours(2), 4, "manual");
        inviteeSlotId = addSlot(2, 72, startTime.minusHours(1), startTime.plusHours(3), 2, "ics_import");

        scheduledMeetingDao = new MysqlScheduledMeetingDao(jdbcTemplate,
                new TransactionTemplate(new DataSourceTransactionManager(dataSource)));
    }

    @Test
    void acceptingConsumesOnlyBookedTimeAndEitherParticipantCanCancelToRestoreIt() throws Exception {
        addSlot(1, 73, startTime.plusMinutes(10), startTime.plusMinutes(30), 5, "manual");
        addSlot(2, 74, startTime.plusMinutes(20), startTime.plusMinutes(40), 1, "ics_import");
        ScheduledMeeting requested = scheduledMeetingDao.request(1, 2, requesterSlotId, inviteeSlotId,
                startTime, 90);

        assertEquals("PENDING", requested.status());
        assertEquals(2, countSlots(1));
        assertEquals(2, countSlots(2));

        ScheduledMeeting confirmed = scheduledMeetingDao.accept(requested.meetup_id(), 2);

        assertEquals("CONFIRMED", confirmed.status());
        assertSlots(1, List.of(startTime.minusHours(2), startTime.plusMinutes(90)),
                List.of(startTime, startTime.plusHours(2)));
        assertSlots(2, List.of(startTime.minusHours(1), startTime.plusMinutes(90)),
                List.of(startTime, startTime.plusHours(3)));
        assertEquals(0, jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM user_availability_slots
                 WHERE user_id IN (1, 2) AND start_time < ? AND end_time > ?
                """, Integer.class, startTime.plusMinutes(90), startTime));

        ScheduledMeeting cancelled = scheduledMeetingDao.cancel(requested.meetup_id(), 1);

        assertEquals("CANCELLED", cancelled.status());
        assertEquals(3, countSlots(1));
        assertEquals(3, countSlots(2));
        assertEquals(0, scheduledMeetingDao.findForUser(1).size());
        assertEquals(1, jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM user_availability_slots
                 WHERE user_id = 1 AND start_time = ? AND end_time = ?
                """, Integer.class, startTime, startTime.plusMinutes(90)));
        assertEquals(1, jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM user_availability_slots
                 WHERE user_id = 2 AND start_time = ? AND end_time = ?
                """, Integer.class, startTime, startTime.plusMinutes(90)));
    }

    @Test
    void inviteeCanDeclineWithoutChangingEitherAvailability() throws Exception {
        ScheduledMeeting requested = scheduledMeetingDao.request(1, 2, requesterSlotId, inviteeSlotId,
                startTime, 60);

        assertThrows(BadRequestException.class, () -> scheduledMeetingDao.accept(requested.meetup_id(), 1));
        assertEquals("DECLINED", scheduledMeetingDao.decline(requested.meetup_id(), 2).status());
        assertEquals(1, countSlots(1));
        assertEquals(1, countSlots(2));
    }

    @Test
    void eitherParticipantCanCancelAnUnconfirmedRequest() throws Exception {
        ScheduledMeeting requested = scheduledMeetingDao.request(1, 2, requesterSlotId, inviteeSlotId,
                startTime, 60);

        assertEquals("CANCELLED", scheduledMeetingDao.cancel(requested.meetup_id(), 2).status());
        assertEquals(1, countSlots(1));
        assertEquals(1, countSlots(2));
        assertEquals(0, scheduledMeetingDao.findForUser(2).size());
    }

    @Test
    void requestsRequireFriendshipAndValidateExplicitSlots() {
        assertThrows(BadRequestException.class,
                () -> scheduledMeetingDao.request(1, 3, requesterSlotId, inviteeSlotId, startTime, 60));
        assertThrows(BadRequestException.class,
                () -> scheduledMeetingDao.request(1, 2, requesterSlotId, inviteeSlotId,
                        startTime.minusHours(3), 60));
        assertEquals(0, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM meetup_events", Integer.class));
    }

    @Test
    void requestAutomaticallyAssociatesSlotsWhenNoneWereSelected() throws Exception {
        ScheduledMeeting requested = scheduledMeetingDao.request(1, 2, startTime, 60);

        assertEquals(Long.valueOf(requesterSlotId), requested.requester_availability_slot_id());
        assertEquals(Long.valueOf(inviteeSlotId), requested.invitee_availability_slot_id());
    }

    @Test
    void meetingCanBeRequestedConfirmedAndCancelledWithoutAvailabilitySlots() throws Exception {
        jdbcTemplate.update("DELETE FROM user_availability_slots");

        ScheduledMeeting requested = scheduledMeetingDao.request(1, 2, startTime, 60);

        assertEquals("PENDING", requested.status());
        assertNull(requested.requester_availability_slot_id());
        assertNull(requested.invitee_availability_slot_id());
        assertEquals("CONFIRMED", scheduledMeetingDao.accept(requested.meetup_id(), 2).status());
        assertEquals("CANCELLED", scheduledMeetingDao.cancel(requested.meetup_id(), 1).status());
        assertEquals(0, countSlots(1));
        assertEquals(0, countSlots(2));
    }

    private long addSlot(long userId, long meetingId, LocalDateTime start, LocalDateTime end,
                         int priority, String source) {
        jdbcTemplate.update("""
                INSERT INTO user_availability_slots
                    (user_id, meeting_id, start_time, end_time, priority, source)
                VALUES (?, ?, ?, ?, ?, ?)
                """, userId, meetingId, start, end, priority, source);
        return jdbcTemplate.queryForObject("SELECT MAX(slot_id) FROM user_availability_slots", Long.class);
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