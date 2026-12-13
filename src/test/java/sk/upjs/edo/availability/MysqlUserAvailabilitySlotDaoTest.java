package sk.upjs.edo.availability;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import sk.upjs.edo.exceptions.BadRequestException;
import sk.upjs.edo.exceptions.NotFoundException;
import sk.upjs.edo.meeting.Meeting;
import sk.upjs.edo.meeting.MysqlMeetingDao;
import sk.upjs.edo.support.MysqlDaoTestSupport;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MysqlUserAvailabilitySlotDaoTest extends MysqlDaoTestSupport {

    private UserAvailabilitySlotDao slotDao;
    private long ownerId;
    private long secondUserId;
    private long meetingId;
    private long secondMeetingId;

    @BeforeEach
    void setUp() {
        slotDao = new MysqlUserAvailabilitySlotDao(jdbcTemplate);
        ownerId = insertPersonalUser("slot_owner");
        secondUserId = insertPersonalUser("slot_second_user");
        meetingId = insertMeeting(ownerId);
        secondMeetingId = insertMeeting(secondUserId);
    }

    @Test
    void createsListsUpdatesAndDeletesSlots() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(2).withSecond(0).withNano(0);
        UserAvailabilitySlot later = slotDao.create(new UserAvailabilitySlot(
                null, ownerId, meetingId, start.plusHours(2), start.plusHours(3), 2, "ics_import"));
        UserAvailabilitySlot earlier = slotDao.create(new UserAvailabilitySlot(
                null, ownerId, meetingId, start, start.plusHours(1), 4, "manual"));

        assertNotNull(earlier.slot_id());
        assertEquals(List.of(earlier, later), slotDao.findByUserId(ownerId));
        assertEquals(2, slotDao.findAll().size());
        assertEquals(earlier, slotDao.findById(earlier.slot_id()));

        UserAvailabilitySlot edited = new UserAvailabilitySlot(
                later.slot_id(), secondUserId, secondMeetingId, start.plusDays(1), start.plusDays(1).plusHours(2),
                5, "manual");
        assertEquals(edited, slotDao.update(edited));
        assertEquals(List.of(earlier), slotDao.findByUserId(ownerId));
        assertEquals(List.of(edited), slotDao.findByUserId(secondUserId));

        assertEquals(1, slotDao.deleteById(earlier.slot_id()));
        assertEquals(1, slotDao.findAll().size());
        assertThrows(NotFoundException.class, () -> slotDao.findById(earlier.slot_id()));
        assertThrows(NotFoundException.class, () -> slotDao.deleteById(earlier.slot_id()));
    }

    @Test
    void rejectsInvalidReferencesAndMissingOrInvalidUpdateIds() {
        LocalDateTime start = LocalDateTime.now().plusDays(2).withSecond(0).withNano(0);
        UserAvailabilitySlot invalidMeeting = new UserAvailabilitySlot(
                null, ownerId, 999_999L, start, start.plusHours(1), 3, "manual");
        UserAvailabilitySlot missing = new UserAvailabilitySlot(
                999_999L, ownerId, meetingId, start, start.plusHours(1), 3, "manual");
        UserAvailabilitySlot withoutId = new UserAvailabilitySlot(
                null, ownerId, meetingId, start, start.plusHours(1), 3, "manual");

        assertThrows(DataIntegrityViolationException.class, () -> slotDao.create(invalidMeeting));
        assertThrows(NotFoundException.class, () -> slotDao.update(missing));
        assertThrows(BadRequestException.class, () -> slotDao.update(withoutId));
        assertEquals(List.of(), slotDao.findAll());
    }

    @Test
    void persistsSelectedGroupWindowForTheGroupAndAttributesItsMeetingToTheActingMember() throws Exception {
        jdbcTemplate.update("""
                INSERT INTO users (username, name, email, password_hash, created_at, active, is_group, group_creator_id)
                VALUES ('group_availability', 'Group Availability', NULL, NULL, CURRENT_TIMESTAMP, TRUE, TRUE, ?)
                """, ownerId);
        long groupId = jdbcTemplate.queryForObject(
                "SELECT user_id FROM users WHERE username = ?", Long.class, "group_availability");
        jdbcTemplate.update("INSERT INTO group_members (group_user_id, member_user_id) VALUES (?, ?)",
                groupId, ownerId);
        jdbcTemplate.update("INSERT INTO group_members (group_user_id, member_user_id) VALUES (?, ?)",
                groupId, secondUserId);

        LocalDate selectedDate = LocalDate.now().plusDays(10);
        Meeting groupAvailability = new MysqlMeetingDao(jdbcTemplate).create(new Meeting(
                null, "Availability " + selectedDate + " - " + selectedDate,
                60, selectedDate, selectedDate, Math.toIntExact(ownerId), LocalDate.now()));
        LocalDateTime selectedStart = selectedDate.atTime(13, 30);
        UserAvailabilitySlot selectedWindow = slotDao.create(new UserAvailabilitySlot(
                null, groupId, groupAvailability.meeting_id(), selectedStart, selectedStart.plusHours(1),
                3, "ics_import"));

        assertEquals(Math.toIntExact(ownerId), groupAvailability.created_by());
        assertEquals(List.of(selectedWindow), slotDao.findByUserId(groupId));
        assertEquals(List.of(), slotDao.findByUserId(ownerId));

        UserAvailabilitySlot personalSlot = slotDao.create(new UserAvailabilitySlot(
                null, ownerId, meetingId, selectedStart, selectedStart.plusHours(1), 2, "manual"));
        UserAvailabilitySlot updatedGroupSlot = slotDao.update(new UserAvailabilitySlot(
                selectedWindow.slot_id(), groupId, selectedWindow.meeting_id(), selectedWindow.start_time(),
                selectedWindow.end_time(), 5, selectedWindow.source()));
        assertEquals(5, updatedGroupSlot.priority());
        assertEquals(selectedWindow.start_time(), updatedGroupSlot.start_time());
        assertEquals(List.of(personalSlot), slotDao.findByUserId(ownerId));

        assertEquals(1, slotDao.deleteById(updatedGroupSlot.slot_id()));
        assertEquals(List.of(), slotDao.findByUserId(groupId));
        assertEquals(List.of(personalSlot), slotDao.findByUserId(ownerId));
        assertEquals(0, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM meetup_events", Integer.class));
    }
}