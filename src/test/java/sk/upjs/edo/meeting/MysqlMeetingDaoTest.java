package sk.upjs.edo.meeting;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import sk.upjs.edo.exceptions.BadRequestException;
import sk.upjs.edo.exceptions.NotFoundException;
import sk.upjs.edo.support.MysqlDaoTestSupport;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MysqlMeetingDaoTest extends MysqlDaoTestSupport {

    private MeetingDao meetingDao;
    private long ownerId;

    @BeforeEach
    void setUp() {
        meetingDao = new MysqlMeetingDao(jdbcTemplate);
        ownerId = insertPersonalUser("meeting_owner");
    }

    @Test
    void createsFindsUpdatesAndDeletesMeeting() throws Exception {
        LocalDate starts = LocalDate.now().plusDays(1);
        Meeting created = meetingDao.create(new Meeting(
                null, "Team planning", 45, starts, starts.plusDays(3), Math.toIntExact(ownerId), LocalDate.now()));

        assertNotNull(created.meeting_id());
        assertEquals("Team planning", meetingDao.findById(created.meeting_id()).title());
        assertEquals(List.of(created), meetingDao.findAll());

        Meeting edited = new Meeting(created.meeting_id(), "Updated planning", 90,
                starts.plusDays(1), starts.plusDays(4), Math.toIntExact(ownerId), LocalDate.now().plusDays(1));
        assertEquals(edited, meetingDao.update(edited));
        assertEquals(edited, meetingDao.findById(created.meeting_id()));

        assertEquals(1, meetingDao.deleteById(created.meeting_id()));
        assertEquals(List.of(), meetingDao.findAll());
        assertThrows(NotFoundException.class, () -> meetingDao.findById(created.meeting_id()));
        assertThrows(NotFoundException.class, () -> meetingDao.deleteById(created.meeting_id()));
    }

    @Test
    void rejectsInvalidCreateRequest() {
        LocalDate starts = LocalDate.now().plusDays(1);
        Meeting withId = new Meeting(1L, "Invalid", 60, starts, starts.plusDays(1),
                Math.toIntExact(ownerId), LocalDate.now());

        assertThrows(BadRequestException.class, () -> meetingDao.create(null));
        assertThrows(BadRequestException.class, () -> meetingDao.create(withId));
    }

    @Test
    void rejectsMissingCreatorAndReportsMissingMeetingOnUpdate() {
        LocalDate starts = LocalDate.now().plusDays(1);
        Meeting invalidOwner = new Meeting(null, "Invalid owner", 60, starts, starts.plusDays(1),
                Integer.MAX_VALUE, LocalDate.now());
        Meeting missing = new Meeting(999_999L, "Missing", 60, starts, starts.plusDays(1),
                Math.toIntExact(ownerId), LocalDate.now());

        assertThrows(DataIntegrityViolationException.class, () -> meetingDao.create(invalidOwner));
        assertThrows(NotFoundException.class, () -> meetingDao.update(missing));
        assertEquals(List.of(), meetingDao.findAll());
    }
}