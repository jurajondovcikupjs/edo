package sk.upjs.edo.availability;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IcsParserTest {

    @TempDir
    Path tempDir;

    @Test
    void expandsWeeklyEventsThroughUntilDate() throws Exception {
        Path file = tempDir.resolve("weekly.ics");
        Files.writeString(file, """
                BEGIN:VCALENDAR
                BEGIN:VEVENT
                DTSTART:20261207T090000
                DTEND:20261207T100000
                RRULE:FREQ=WEEKLY;BYDAY=MO;UNTIL=20261221T100000
                END:VEVENT
                END:VCALENDAR
                """);

        List<IcsParser.BusyInterval> intervals = IcsParser.parseBusyIntervals(file);

        assertEquals(3, intervals.size());
        assertEquals(LocalDateTime.of(2026, 12, 21, 9, 0), intervals.get(2).start());
    }

    @Test
    void expandsWeeklyEventsByCountWithoutUntil() throws Exception {
        Path file = tempDir.resolve("weekly-count.ics");
        Files.writeString(file, """
                BEGIN:VCALENDAR
                BEGIN:VEVENT
                DTSTART:20261207T090000
                DTEND:20261207T100000
                RRULE:FREQ=WEEKLY;BYDAY=MO;COUNT=3
                END:VEVENT
                END:VCALENDAR
                """);

        List<IcsParser.BusyInterval> intervals = IcsParser.parseBusyIntervals(file);

        assertEquals(3, intervals.size());
        assertEquals(LocalDateTime.of(2026, 12, 21, 9, 0), intervals.get(2).start());
    }

    @Test
    void generatesFreeSlotsSeparatelyForEachDayIncludingEmptyDays() {
        LocalDateTime windowStart = LocalDateTime.of(2026, 12, 7, 0, 0);
        LocalDateTime windowEnd = LocalDateTime.of(2026, 12, 9, 23, 59);
        List<IcsParser.BusyInterval> busy = List.of(
                new IcsParser.BusyInterval(
                        LocalDateTime.of(2026, 12, 7, 9, 0),
                        LocalDateTime.of(2026, 12, 7, 10, 0)));

        List<AvailabilityDraft> free = IcsParser.computeFreeSlots(busy, windowStart, windowEnd);

        assertEquals(4, free.size());
        assertEquals(LocalDateTime.of(2026, 12, 7, 10, 0), free.get(1).getStart());
        assertEquals(LocalDateTime.of(2026, 12, 7, 23, 59), free.get(1).getEnd());
        assertEquals(LocalDateTime.of(2026, 12, 8, 0, 0), free.get(2).getStart());
        assertEquals(LocalDateTime.of(2026, 12, 8, 23, 59), free.get(2).getEnd());
        assertEquals(LocalDateTime.of(2026, 12, 9, 0, 0), free.get(3).getStart());
        assertEquals(LocalDateTime.of(2026, 12, 9, 23, 59), free.get(3).getEnd());
    }

    @Test
    void parsesAllDayEventsAndMergesOverlappingOrAdjacentEvents() throws Exception {
        Path file = tempDir.resolve("all-day-and-overlap.ics");
        Files.writeString(file, """
                BEGIN:VCALENDAR
                BEGIN:VEVENT
                DTSTART;VALUE=DATE:20261208
                DTEND;VALUE=DATE:20261209
                END:VEVENT
                BEGIN:VEVENT
                DTSTART:20261208T090000
                DTEND:20261208T100000
                END:VEVENT
                BEGIN:VEVENT
                DTSTART:20261208T100000
                DTEND:20261208T110000
                END:VEVENT
                END:VCALENDAR
                """);

        List<IcsParser.BusyInterval> intervals = IcsParser.parseBusyIntervals(file);

        assertEquals(1, intervals.size());
        assertEquals(LocalDateTime.of(2026, 12, 8, 0, 0), intervals.getFirst().start());
        assertEquals(LocalDateTime.of(2026, 12, 9, 0, 0), intervals.getFirst().end());
    }

    @Test
    void parsesZonedEventsIntoTheSystemZone() throws Exception {
        Path file = tempDir.resolve("zoned.ics");
        Files.writeString(file, """
                BEGIN:VCALENDAR
                BEGIN:VEVENT
                DTSTART;TZID=Europe/Bratislava:20261208T090000
                DTEND;TZID=Europe/Bratislava:20261208T100000
                END:VEVENT
                END:VCALENDAR
                """);

        LocalDateTime localStart = LocalDateTime.of(2026, 12, 8, 9, 0);
        LocalDateTime expectedStart = ZonedDateTime.of(localStart, ZoneId.of("Europe/Bratislava"))
                .withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
        List<IcsParser.BusyInterval> intervals = IcsParser.parseBusyIntervals(file);

        assertEquals(1, intervals.size());
        assertEquals(expectedStart, intervals.getFirst().start());
        assertEquals(expectedStart.plusHours(1), intervals.getFirst().end());
    }

    @Test
    void expandsDailyRecurrenceAndIgnoresMalformedOrEmptyCalendars() throws Exception {
        Path recurring = tempDir.resolve("daily.ics");
        Files.writeString(recurring, """
                BEGIN:VCALENDAR
                BEGIN:VEVENT
                DTSTART:20261207T090000
                DTEND:20261207T093000
                RRULE:FREQ=DAILY;COUNT=3
                END:VEVENT
                END:VCALENDAR
                """);
        Path malformed = tempDir.resolve("malformed.ics");
        Files.writeString(malformed, "BEGIN:VCALENDAR\nBEGIN:VEVENT\nDTSTART:not-a-date\nDTEND:also-bad\nEND:VEVENT");
        Path empty = tempDir.resolve("empty.ics");
        Files.writeString(empty, "BEGIN:VCALENDAR\nEND:VCALENDAR");

        List<IcsParser.BusyInterval> intervals = IcsParser.parseBusyIntervals(recurring);

        assertEquals(3, intervals.size());
        assertEquals(LocalDateTime.of(2026, 12, 9, 9, 0), intervals.getLast().start());
        assertEquals(List.of(), IcsParser.parseBusyIntervals(malformed));
        assertEquals(List.of(), IcsParser.parseBusyIntervals(empty));
    }

    @Test
    void clipsBusyIntervalsAtWindowEdgesAndReturnsNoSlotsForInvalidWindows() {
        LocalDateTime start = LocalDateTime.of(2026, 12, 8, 10, 0);
        LocalDateTime end = LocalDateTime.of(2026, 12, 8, 15, 0);
        List<IcsParser.BusyInterval> busy = List.of(
                new IcsParser.BusyInterval(start.minusHours(1), start.plusHours(1)),
                new IcsParser.BusyInterval(end.minusHours(1), end.plusHours(2)));

        List<AvailabilityDraft> free = IcsParser.computeFreeSlots(busy, start, end);

        assertEquals(1, free.size());
        assertEquals(start.plusHours(1), free.getFirst().getStart());
        assertEquals(end.minusHours(1), free.getFirst().getEnd());
        assertEquals(List.of(), IcsParser.computeFreeSlots(busy, end, start));
    }
}