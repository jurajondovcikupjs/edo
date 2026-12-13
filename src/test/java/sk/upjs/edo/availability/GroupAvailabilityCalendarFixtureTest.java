package sk.upjs.edo.availability;

import org.junit.jupiter.api.Test;
import sk.upjs.edo.users.GroupDao;
import sk.upjs.edo.users.User;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GroupAvailabilityCalendarFixtureTest {

    private static final long GROUP_ID = 99L;
    private static final User ALEX = user(11, "edo_test_alex");
    private static final User BLAIR = user(12, "edo_test_blair");
    private static final User CASEY = user(13, "edo_test_casey");
    private static final User DREW = user(14, "edo_test_drew");
    private static final List<User> MEMBERS = List.of(ALEX, BLAIR, CASEY, DREW);

    @Test
    void calendarsProvideSharedWeekdayWindowsAndOmitCaseyDuringVacation() throws Exception {
        GroupDao groupDao = mock(GroupDao.class);
        UserAvailabilitySlotDao slotDao = mock(UserAvailabilitySlotDao.class);
        when(groupDao.findMembersByGroupId(GROUP_ID)).thenReturn(MEMBERS);
        GroupAvailabilityService service = new GroupAvailabilityService(groupDao, slotDao);

        LocalDate firstWeek = LocalDate.of(2026, 12, 14);
        setCalendarSlots(slotDao, firstWeek, firstWeek.plusDays(6));

        GroupAvailabilitySuggestions firstWeekSuggestions = service.findCommonAvailability(
                GROUP_ID, firstWeek.atStartOfDay(), firstWeek.plusDays(7).atStartOfDay(), 60);

        assertEquals(4, firstWeekSuggestions.contributingMemberCount());
        assertEquals(List.of(), firstWeekSuggestions.membersWithoutAvailability());
        assertWindows(firstWeekSuggestions.windows(), List.of(
                window(14, 10, 12),
                window(15, 10, 12),
                window(15, 15, 16),
                window(16, 11, 12),
                window(16, 14, 16),
                window(17, 10, 12),
                window(18, 14, 16)));

        LocalDate vacationWeek = LocalDate.of(2026, 12, 21);
        setCalendarSlots(slotDao, vacationWeek, vacationWeek.plusDays(6));

        GroupAvailabilitySuggestions vacationWeekSuggestions = service.findCommonAvailability(
                GROUP_ID, vacationWeek.atStartOfDay(), vacationWeek.plusDays(7).atStartOfDay(), 60);

        assertEquals(3, vacationWeekSuggestions.contributingMemberCount());
        assertEquals(List.of(CASEY), vacationWeekSuggestions.membersWithoutAvailability());
        assertEquals(10, vacationWeekSuggestions.windows().size());
    }

    private static void setCalendarSlots(UserAvailabilitySlotDao slotDao, LocalDate start, LocalDate end)
            throws Exception {
        LocalDateTime windowStart = start.atStartOfDay();
        LocalDateTime windowEnd = end.atTime(23, 59);
        for (User member : MEMBERS) {
            Path file = Path.of("test-data", "calendars", member.username().substring("edo_test_".length())
                    + "-test.ics");
            List<AvailabilityDraft> freeSlots = IcsParser.computeFreeSlots(
                    IcsParser.parseBusyIntervals(file, windowStart, windowEnd), windowStart, windowEnd);
            when(slotDao.findByUserId(member.user_id())).thenReturn(freeSlots.stream()
                    .map(slot -> new UserAvailabilitySlot(null, member.user_id(), null,
                            slot.getStart(), slot.getEnd(), slot.getPriority(), "ics_import"))
                    .toList());
        }
    }

    private static User user(long id, String username) {
        return new User(id, username, username, username + "@example.test", LocalDate.now(), true, false);
    }

    private static ExpectedWindow window(int day, int startHour, int endHour) {
        return new ExpectedWindow(
                LocalDateTime.of(2026, 12, day, startHour, 0),
                LocalDateTime.of(2026, 12, day, endHour, 0));
    }

    private static void assertWindows(List<AvailabilityDraft> actual, List<ExpectedWindow> expected) {
        assertEquals(expected.size(), actual.size());
        for (int i = 0; i < expected.size(); i++) {
            assertEquals(expected.get(i).start(), actual.get(i).getStart());
            assertEquals(expected.get(i).end(), actual.get(i).getEnd());
        }
    }

    private record ExpectedWindow(LocalDateTime start, LocalDateTime end) {
    }
}