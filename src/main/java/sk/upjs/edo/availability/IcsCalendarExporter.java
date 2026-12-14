package sk.upjs.edo.availability;

import net.fortuna.ical4j.data.CalendarOutputter;
import net.fortuna.ical4j.model.Calendar;
import net.fortuna.ical4j.model.component.VEvent;
import net.fortuna.ical4j.model.property.Uid;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

public final class IcsCalendarExporter {

    private IcsCalendarExporter() {
    }

    public static void export(List<AvailabilityDraft> slots, Path destination) throws IOException {
        if (slots == null || slots.isEmpty()) {
            throw new IllegalArgumentException("At least one availability slot is required.");
        }

        List<AvailabilityCalendarEvent> events = slots.stream()
                .map(slot -> slot == null ? null : new AvailabilityCalendarEvent(
                        slot.getStart(), slot.getEnd(), "Availability"))
                .toList();
        exportCalendarEvents(events, destination);
    }

    public static void exportCalendarEvents(List<AvailabilityCalendarEvent> events, Path destination) throws IOException {
        if (events == null || events.isEmpty()) {
            throw new IllegalArgumentException("At least one calendar event is required.");
        }

        Calendar calendar = new Calendar();
        calendar.withProdId("-//EDO//Availability//EN").withDefaults();

        for (AvailabilityCalendarEvent event : events) {
            if (event == null || event.start() == null || event.end() == null || event.label() == null
                    || !event.end().isAfter(event.start())) {
                throw new IllegalArgumentException("Each calendar event must have a label and valid start and end.");
            }
            VEvent calendarEvent = new VEvent(event.start(), event.end(), event.label());
            calendarEvent.add(new Uid(UUID.randomUUID() + "@edo"));
            calendar.add(calendarEvent);
        }

        try (var output = Files.newOutputStream(destination)) {
            new CalendarOutputter().output(calendar, output);
        }
    }
}