package sk.upjs.edo.availability;

import java.time.LocalDateTime;

public record AvailabilityCalendarEvent(LocalDateTime start, LocalDateTime end, String label) {
}