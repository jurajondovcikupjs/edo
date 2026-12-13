package sk.upjs.edo.availability;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sk.upjs.edo.exceptions.BadRequestException;
import sk.upjs.edo.users.GroupDao;
import sk.upjs.edo.users.User;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GroupAvailabilityServiceTest {

    private final GroupDao groupDao = mock(GroupDao.class);
    private final UserAvailabilitySlotDao slotDao = mock(UserAvailabilitySlotDao.class);
    private final GroupAvailabilityService service = new GroupAvailabilityService(groupDao, slotDao);

    private final User firstMember = user(11, "first");
    private final User secondMember = user(12, "second");
    private final User thirdMember = user(13, "third");
    private final LocalDateTime windowStart = LocalDateTime.of(2026, 12, 8, 10, 0);
    private final LocalDateTime windowEnd = LocalDateTime.of(2026, 12, 8, 17, 0);

    @BeforeEach
    void setUpGroup() {
        when(groupDao.findMembersByGroupId(1L)).thenReturn(List.of(firstMember, secondMember, thirdMember));
    }

    @Test
    void clipsMergesAndIntersectsMemberAvailabilityInChronologicalOrder() throws Exception {
        when(slotDao.findByUserId(firstMember.user_id())).thenReturn(List.of(
                slot(firstMember, 9, 0, 11, 0),
                slot(firstMember, 11, 0, 12, 0),
                slot(firstMember, 14, 0, 16, 0)));
        when(slotDao.findByUserId(secondMember.user_id())).thenReturn(List.of(
                slot(secondMember, 10, 30, 12, 30),
                slot(secondMember, 15, 0, 16, 0)));
        when(slotDao.findByUserId(thirdMember.user_id())).thenReturn(List.of());

        GroupAvailabilitySuggestions result = service.findCommonAvailability(
                1L, windowStart, windowEnd, 60);

        assertEquals(2, result.contributingMemberCount());
        assertEquals(List.of(thirdMember), result.membersWithoutAvailability());
        assertEquals(2, result.windows().size());
        assertWindow(result.windows().get(0), 10, 30, 12, 0);
        assertWindow(result.windows().get(1), 15, 0, 16, 0);
    }

    @Test
    void excludesMembersWithoutOverlappingSlotsAndRequiresTwoContributors() throws Exception {
        when(slotDao.findByUserId(firstMember.user_id())).thenReturn(List.of(slot(firstMember, 10, 0, 11, 0)));
        when(slotDao.findByUserId(secondMember.user_id())).thenReturn(List.of(slot(secondMember, 17, 0, 18, 0)));
        when(slotDao.findByUserId(thirdMember.user_id())).thenReturn(List.of());

        GroupAvailabilitySuggestions result = service.findCommonAvailability(
                1L, windowStart, windowEnd, 30);

        assertEquals(1, result.contributingMemberCount());
        assertEquals(List.of(secondMember, thirdMember), result.membersWithoutAvailability());
        assertEquals(List.of(), result.windows());
    }

    @Test
    void filtersCommonWindowsShorterThanMinimumDuration() throws Exception {
        when(slotDao.findByUserId(firstMember.user_id())).thenReturn(List.of(slot(firstMember, 10, 0, 10, 45)));
        when(slotDao.findByUserId(secondMember.user_id())).thenReturn(List.of(slot(secondMember, 10, 15, 11, 0)));
        when(slotDao.findByUserId(thirdMember.user_id())).thenReturn(List.of());

        GroupAvailabilitySuggestions result = service.findCommonAvailability(
                1L, windowStart, windowEnd, 45);

        assertEquals(List.of(), result.windows());
    }

    @Test
    void validatesGroupWindowAndMinimumDuration() {
        assertThrows(BadRequestException.class,
                () -> service.findCommonAvailability(null, windowStart, windowEnd, 30));
        assertThrows(BadRequestException.class,
                () -> service.findCommonAvailability(1L, windowEnd, windowStart, 30));
        assertThrows(BadRequestException.class,
                () -> service.findCommonAvailability(1L, windowStart, windowEnd, 0));
    }

    private static User user(long id, String username) {
        return new User(id, username, username, username + "@example.com", LocalDate.now(), true, false);
    }

    private static UserAvailabilitySlot slot(User user, int startHour, int startMinute, int endHour, int endMinute) {
        return new UserAvailabilitySlot(null, user.user_id(), null,
                windowTime(startHour, startMinute), windowTime(endHour, endMinute), 3, "manual");
    }

    private static LocalDateTime windowTime(int hour, int minute) {
        return LocalDateTime.of(2026, 12, 8, hour, minute);
    }

    private static void assertWindow(AvailabilityDraft draft, int startHour, int startMinute, int endHour, int endMinute) {
        assertEquals(windowTime(startHour, startMinute), draft.getStart());
        assertEquals(windowTime(endHour, endMinute), draft.getEnd());
    }
}