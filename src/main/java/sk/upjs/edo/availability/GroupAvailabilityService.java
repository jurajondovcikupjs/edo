package sk.upjs.edo.availability;

import sk.upjs.edo.exceptions.BadRequestException;
import sk.upjs.edo.users.GroupDao;
import sk.upjs.edo.users.User;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class GroupAvailabilityService {

    private static final int SUGGESTION_PRIORITY = 3;

    private final GroupDao groupDao;
    private final UserAvailabilitySlotDao slotDao;

    public GroupAvailabilityService(GroupDao groupDao, UserAvailabilitySlotDao slotDao) {
        this.groupDao = groupDao;
        this.slotDao = slotDao;
    }

    public GroupAvailabilitySuggestions findCommonAvailability(
            Long groupId,
            LocalDateTime windowStart,
            LocalDateTime windowEnd,
            int minimumDurationMinutes
    ) throws BadRequestException {
        if (groupId == null || groupId <= 0) {
            throw new BadRequestException("A valid group is required");
        }
        if (windowStart == null || windowEnd == null || !windowEnd.isAfter(windowStart)) {
            throw new BadRequestException("The availability window must have a start before its end");
        }
        if (minimumDurationMinutes <= 0) {
            throw new BadRequestException("Minimum meeting duration must be positive");
        }

        List<User> members = groupDao.findMembersByGroupId(groupId);
        List<User> membersWithoutAvailability = new ArrayList<>();
        List<List<Interval>> contributingIntervals = new ArrayList<>();

        for (User member : members) {
            List<Interval> intervals = normalizeAndClip(slotDao.findByUserId(member.user_id()), windowStart, windowEnd);
            if (intervals.isEmpty()) {
                membersWithoutAvailability.add(member);
            } else {
                contributingIntervals.add(intervals);
            }
        }

        if (contributingIntervals.size() < 2) {
            return new GroupAvailabilitySuggestions(List.of(), contributingIntervals.size(), membersWithoutAvailability);
        }

        List<Interval> commonIntervals = contributingIntervals.getFirst();
        for (int i = 1; i < contributingIntervals.size() && !commonIntervals.isEmpty(); i++) {
            commonIntervals = intersect(commonIntervals, contributingIntervals.get(i));
        }

        List<AvailabilityDraft> suggestions = commonIntervals.stream()
                .filter(interval -> Duration.between(interval.start(), interval.end()).toMinutes()
                        >= minimumDurationMinutes)
                .map(interval -> new AvailabilityDraft(interval.start(), interval.end(), SUGGESTION_PRIORITY))
                .toList();
        return new GroupAvailabilitySuggestions(suggestions, contributingIntervals.size(), membersWithoutAvailability);
    }

    private List<Interval> normalizeAndClip(
            List<UserAvailabilitySlot> slots,
            LocalDateTime windowStart,
            LocalDateTime windowEnd
    ) {
        List<Interval> clipped = slots.stream()
                .filter(slot -> slot.start_time() != null && slot.end_time() != null
                        && slot.end_time().isAfter(slot.start_time()))
                .map(slot -> new Interval(
                        slot.start_time().isAfter(windowStart) ? slot.start_time() : windowStart,
                        slot.end_time().isBefore(windowEnd) ? slot.end_time() : windowEnd))
                .filter(interval -> interval.end().isAfter(interval.start()))
                .sorted(Comparator.comparing(Interval::start).thenComparing(Interval::end))
                .toList();

        List<Interval> merged = new ArrayList<>();
        for (Interval interval : clipped) {
            if (merged.isEmpty()) {
                merged.add(interval);
                continue;
            }
            Interval previous = merged.getLast();
            if (!interval.start().isAfter(previous.end())) {
                if (interval.end().isAfter(previous.end())) {
                    merged.set(merged.size() - 1, new Interval(previous.start(), interval.end()));
                }
            } else {
                merged.add(interval);
            }
        }
        return merged;
    }

    private List<Interval> intersect(List<Interval> first, List<Interval> second) {
        List<Interval> intersections = new ArrayList<>();
        int firstIndex = 0;
        int secondIndex = 0;
        while (firstIndex < first.size() && secondIndex < second.size()) {
            Interval firstInterval = first.get(firstIndex);
            Interval secondInterval = second.get(secondIndex);
            LocalDateTime start = firstInterval.start().isAfter(secondInterval.start())
                    ? firstInterval.start() : secondInterval.start();
            LocalDateTime end = firstInterval.end().isBefore(secondInterval.end())
                    ? firstInterval.end() : secondInterval.end();
            if (end.isAfter(start)) {
                intersections.add(new Interval(start, end));
            }

            if (!firstInterval.end().isAfter(secondInterval.end())) {
                firstIndex++;
            } else {
                secondIndex++;
            }
        }
        return intersections;
    }

    private record Interval(LocalDateTime start, LocalDateTime end) {
    }
}