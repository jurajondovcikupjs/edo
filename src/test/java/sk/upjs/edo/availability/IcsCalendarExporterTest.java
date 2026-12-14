package sk.upjs.edo.availability;

import net.fortuna.ical4j.data.CalendarBuilder;
import net.fortuna.ical4j.model.Calendar;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IcsCalendarExporterTest {

    @TempDir
    Path tempDir;

    @Test
    void exportsAvailabilityWindowsAsReadableCalendarEvents() throws Exception {
        Path file = tempDir.resolve("availability.ics");
        List<AvailabilityDraft> slots = List.of(
                new AvailabilityDraft(LocalDateTime.of(2026, 12, 14, 9, 0),
                        LocalDateTime.of(2026, 12, 14, 10, 0), 3),
                new AvailabilityDraft(LocalDateTime.of(2026, 12, 15, 13, 30),
                        LocalDateTime.of(2026, 12, 15, 15, 0), 4));

        IcsCalendarExporter.export(slots, file);

        String content = Files.readString(file);
        assertTrue(content.contains("BEGIN:VCALENDAR"));
        assertTrue(content.contains("SUMMARY:Availability"));
        try (var input = Files.newInputStream(file)) {
            Calendar calendar = new CalendarBuilder().build(input);
            assertEquals(2, calendar.getComponents().size());
        }
        List<IcsParser.BusyInterval> parsedSlots = IcsParser.parseBusyIntervals(file);
        assertEquals(2, parsedSlots.size());
        assertEquals(slots.getFirst().getStart(), parsedSlots.getFirst().start());
        assertEquals(slots.get(1).getEnd(), parsedSlots.get(1).end());
    }

    @Test
    void rejectsEmptyOrInvalidAvailability() {
        Path file = tempDir.resolve("invalid.ics");

        assertThrows(IllegalArgumentException.class, () -> IcsCalendarExporter.export(List.of(), file));
        assertThrows(IllegalArgumentException.class, () -> IcsCalendarExporter.export(List.of(
                new AvailabilityDraft(LocalDateTime.of(2026, 12, 14, 10, 0),
                        LocalDateTime.of(2026, 12, 14, 9, 0), 3)), file));
    }

    @Test
    void exportsLabeledHomeCalendarEvents() throws Exception {
        Path file = tempDir.resolve("home-calendar.ics");
        List<AvailabilityCalendarEvent> events = List.of(
                new AvailabilityCalendarEvent(LocalDateTime.of(2026, 12, 14, 9, 0),
                        LocalDateTime.of(2026, 12, 14, 10, 0), "Personal availability · priority 3"),
                new AvailabilityCalendarEvent(LocalDateTime.of(2026, 12, 15, 13, 30),
                        LocalDateTime.of(2026, 12, 15, 14, 30), "Group: Demo"),
                new AvailabilityCalendarEvent(LocalDateTime.of(2026, 12, 16, 15, 0),
                        LocalDateTime.of(2026, 12, 16, 16, 0), "Meeting with @alex"));

        IcsCalendarExporter.exportCalendarEvents(events, file);

        String content = Files.readString(file);
        assertTrue(content.contains("SUMMARY:Personal availability · priority 3"));
        assertTrue(content.contains("SUMMARY:Group: Demo"));
        assertTrue(content.contains("SUMMARY:Meeting with @alex"));
        List<IcsParser.BusyInterval> parsedEvents = IcsParser.parseBusyIntervals(file);
        assertEquals(3, parsedEvents.size());
        assertEquals(events.getFirst().start(), parsedEvents.getFirst().start());
        assertEquals(events.getLast().end(), parsedEvents.getLast().end());
    }
}