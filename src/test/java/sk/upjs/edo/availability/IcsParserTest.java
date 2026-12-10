package sk.upjs.edo.availability;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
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
}