package sk.upjs.edo.availability;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class IcsParser {

    private static final DateTimeFormatter LOCAL_DT = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss");
    private static final DateTimeFormatter LOCAL_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final Pattern TZID_PATTERN = Pattern.compile("TZID=([^:;]+)");

    private IcsParser() {
    }

    public static List<BusyInterval> parseBusyIntervals(Path file) throws IOException {
        return parseBusyIntervals(Files.readString(file), null, null);
    }

    public static List<BusyInterval> parseBusyIntervals(Path file, LocalDateTime windowStart,
                                                         LocalDateTime windowEnd) throws IOException {
        return parseBusyIntervals(Files.readString(file), windowStart, windowEnd);
    }

    private static List<BusyInterval> parseBusyIntervals(String content, LocalDateTime windowStart,
                                                          LocalDateTime windowEnd) {
        if (windowStart != null && windowEnd != null && windowEnd.isBefore(windowStart)) {
            return new ArrayList<>();
        }
        // unfold RFC5545 folded lines
        content = content.replace("\r\n ", "").replace("\r\n\t", "")
                .replace("\n ", "").replace("\n\t", "");
        String[] lines = content.split("\\R");

        List<EventSeries> events = new ArrayList<>();
        LocalDateTime dtStart = null;
        LocalDateTime dtEnd = null;
        String recurrenceRule = null;
        boolean inEvent = false;

        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.equalsIgnoreCase("BEGIN:VEVENT")) {
                inEvent = true;
                dtStart = null;
                dtEnd = null;
                recurrenceRule = null;
                continue;
            }
            if (line.equalsIgnoreCase("END:VEVENT")) {
                if (inEvent && dtStart != null && dtEnd != null && dtEnd.isAfter(dtStart)) {
                    events.add(new EventSeries(dtStart, dtEnd, recurrenceRule));
                }
                inEvent = false;
                continue;
            }
            if (!inEvent) {
                continue;
            }

            String upper = line.toUpperCase(Locale.ROOT);
            if (upper.startsWith("DTSTART")) {
                dtStart = parseDateTime(line);
            } else if (upper.startsWith("DTEND")) {
                dtEnd = parseDateTime(line);
            } else if (upper.startsWith("RRULE")) {
                int colon = line.indexOf(':');
                if (colon >= 0 && colon < line.length() - 1) {
                    recurrenceRule = line.substring(colon + 1).trim();
                }
            }
        }

        List<BusyInterval> result = new ArrayList<>();
        for (EventSeries event : events) {
            expandEvent(event, windowStart, windowEnd, result);
        }
        result.sort(Comparator.comparing(BusyInterval::start));
        return mergeOverlapping(result);
    }

    public static List<AvailabilityDraft> computeFreeSlots(List<BusyInterval> busyIntervals,
                                                           LocalDateTime windowStart,
                                                           LocalDateTime windowEnd) {
        List<AvailabilityDraft> free = new ArrayList<>();
        if (windowStart == null || windowEnd == null || !windowEnd.isAfter(windowStart)) {
            return free;
        }

        List<BusyInterval> merged = mergeOverlapping(new ArrayList<>(busyIntervals));
        LocalDate firstDay = windowStart.toLocalDate();
        LocalDate lastDay = windowEnd.toLocalDate();

        for (LocalDate day = firstDay; !day.isAfter(lastDay); day = day.plusDays(1)) {
            LocalDateTime dayStart = day.equals(firstDay) ? windowStart : day.atStartOfDay();
            LocalDateTime dayEnd = day.equals(lastDay) ? windowEnd : day.atTime(23, 59);
            LocalDateTime cursor = dayStart;

            for (BusyInterval busy : merged) {
                if (!busy.end().isAfter(dayStart)) {
                    continue;
                }
                if (!busy.start().isBefore(dayEnd)) {
                    break;
                }

                LocalDateTime busyStart = busy.start().isBefore(dayStart) ? dayStart : busy.start();
                LocalDateTime busyEnd = busy.end().isAfter(dayEnd) ? dayEnd : busy.end();
                if (busyStart.isAfter(cursor)) {
                    free.add(new AvailabilityDraft(cursor, busyStart, 3));
                }
                if (busyEnd.isAfter(cursor)) {
                    cursor = busyEnd;
                }
                if (!cursor.isBefore(dayEnd)) {
                    break;
                }
            }

            if (cursor.isBefore(dayEnd)) {
                free.add(new AvailabilityDraft(cursor, dayEnd, 3));
            }
        }

        return free;
    }

    private static void expandEvent(EventSeries event, LocalDateTime windowStart, LocalDateTime windowEnd,
                                    List<BusyInterval> result) {
        Map<String, String> rule = parseRecurrenceRule(event.recurrenceRule());
        String frequency = rule.getOrDefault("FREQ", "").toUpperCase(Locale.ROOT);
        if (!"WEEKLY".equals(frequency) && !"DAILY".equals(frequency)) {
            addIfInWindow(event.start(), event.end(), windowStart, windowEnd, result);
            return;
        }

        LocalDateTime until = parseRuleDateTime(rule.get("UNTIL"));
        Integer countLimit = parsePositiveInteger(rule.get("COUNT"));
        Integer recurrenceInterval = parsePositiveInteger(rule.get("INTERVAL"));
        int interval = recurrenceInterval == null ? 1 : recurrenceInterval;
        LocalDate maximumDate;
        if (windowEnd != null) {
            maximumDate = windowEnd.toLocalDate();
        } else if (until != null) {
            maximumDate = until.toLocalDate();
        } else if (countLimit != null) {
            long maximumDays = (long) countLimit * interval * 7;
            maximumDate = event.start().toLocalDate().plusDays(maximumDays);
        } else {
            maximumDate = event.start().toLocalDate();
        }
        if (until != null && until.toLocalDate().isBefore(maximumDate)) {
            maximumDate = until.toLocalDate();
        }
        if (maximumDate.isBefore(event.start().toLocalDate())) {
            return;
        }

        Set<DayOfWeek> byDay = parseByDay(rule.get("BYDAY"));
        if ("WEEKLY".equals(frequency) && byDay.isEmpty()) {
            byDay = Set.of(event.start().getDayOfWeek());
        }
        DayOfWeek weekStart = parseDayOfWeek(rule.get("WKST"));
        if (weekStart == null) {
            weekStart = DayOfWeek.MONDAY;
        }

        long durationSeconds = ChronoUnit.SECONDS.between(event.start(), event.end());
        LocalDate startDate = event.start().toLocalDate();
        LocalDate date = startDate;
        int occurrenceCount = 0;
        while (!date.isAfter(maximumDate)) {
            long dayOffset = ChronoUnit.DAYS.between(startDate, date);
            boolean occurs = date.equals(startDate);
            if ("DAILY".equals(frequency)) {
                occurs = dayOffset % interval == 0 && (byDay.isEmpty() || byDay.contains(date.getDayOfWeek()));
            } else if (!occurs && byDay.contains(date.getDayOfWeek())) {
                LocalDate startWeek = startOfWeek(startDate, weekStart);
                LocalDate occurrenceWeek = startOfWeek(date, weekStart);
                long weekOffset = ChronoUnit.WEEKS.between(startWeek, occurrenceWeek);
                occurs = weekOffset % interval == 0;
            }

            if (occurs) {
                LocalDateTime occurrenceStart = LocalDateTime.of(date, event.start().toLocalTime());
                if (until != null && occurrenceStart.isAfter(until)) {
                    break;
                }
                occurrenceCount++;
                if (countLimit != null && occurrenceCount > countLimit) {
                    break;
                }
                LocalDateTime occurrenceEnd = occurrenceStart.plusSeconds(durationSeconds);
                addIfInWindow(occurrenceStart, occurrenceEnd, windowStart, windowEnd, result);
            }
            date = date.plusDays(1);
        }
    }

    private static void addIfInWindow(LocalDateTime start, LocalDateTime end, LocalDateTime windowStart,
                                      LocalDateTime windowEnd, List<BusyInterval> result) {
        if (windowStart != null && !end.isAfter(windowStart)) {
            return;
        }
        if (windowEnd != null && !start.isBefore(windowEnd)) {
            return;
        }
        result.add(new BusyInterval(start, end));
    }

    private static Map<String, String> parseRecurrenceRule(String recurrenceRule) {
        Map<String, String> values = new HashMap<>();
        if (recurrenceRule == null || recurrenceRule.isBlank()) {
            return values;
        }
        for (String part : recurrenceRule.split(";")) {
            int equals = part.indexOf('=');
            if (equals > 0 && equals < part.length() - 1) {
                values.put(part.substring(0, equals).toUpperCase(Locale.ROOT), part.substring(equals + 1));
            }
        }
        return values;
    }

    private static Set<DayOfWeek> parseByDay(String byDay) {
        if (byDay == null || byDay.isBlank()) {
            return Set.of();
        }
        return java.util.Arrays.stream(byDay.split(","))
                .map(IcsParser::parseDayOfWeek)
                .filter(day -> day != null)
                .collect(java.util.stream.Collectors.toSet());
    }

    private static DayOfWeek parseDayOfWeek(String value) {
        if (value == null || value.length() < 2) {
            return null;
        }
        String day = value.substring(value.length() - 2).toUpperCase(Locale.ROOT);
        return switch (day) {
            case "MO" -> DayOfWeek.MONDAY;
            case "TU" -> DayOfWeek.TUESDAY;
            case "WE" -> DayOfWeek.WEDNESDAY;
            case "TH" -> DayOfWeek.THURSDAY;
            case "FR" -> DayOfWeek.FRIDAY;
            case "SA" -> DayOfWeek.SATURDAY;
            case "SU" -> DayOfWeek.SUNDAY;
            default -> null;
        };
    }

    private static LocalDate startOfWeek(LocalDate date, DayOfWeek weekStart) {
        int daysFromStart = (date.getDayOfWeek().getValue() - weekStart.getValue() + 7) % 7;
        return date.minusDays(daysFromStart);
    }

    private static LocalDateTime parseRuleDateTime(String value) {
        return value == null ? null : parseDateTime("UNTIL:" + value);
    }

    private static Integer parsePositiveInteger(String value) {
        if (value == null) {
            return null;
        }
        try {
            int parsed = Integer.parseInt(value);
            return parsed > 0 ? parsed : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    static LocalDateTime parseDateTime(String line) {
        int colon = line.indexOf(':');
        if (colon < 0 || colon == line.length() - 1) {
            return null;
        }
        String params = line.substring(0, colon);
        String value = line.substring(colon + 1).trim();
        String upperParams = params.toUpperCase(Locale.ROOT);

        // DATE-only value (all-day event)
        if (upperParams.contains("VALUE=DATE") || value.length() == 8) {
            try {
                LocalDate date = LocalDate.parse(value, LOCAL_DATE);
                return date.atStartOfDay();
            } catch (DateTimeParseException ignored) {
                return null;
            }
        }

        // UTC Zulu
        if (value.endsWith("Z")) {
            String base = value.substring(0, value.length() - 1);
            try {
                LocalDateTime local = LocalDateTime.parse(base, LOCAL_DT);
                return ZonedDateTime.of(local, ZoneId.of("UTC"))
                        .withZoneSameInstant(ZoneId.systemDefault())
                        .toLocalDateTime();
            } catch (Exception e) {
                try {
                    return OffsetDateTime.parse(value).atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
                } catch (Exception ignored) {
                    return null;
                }
            }
        }

        // With TZID
        Matcher m = TZID_PATTERN.matcher(params);
        if (m.find()) {
            String tzid = m.group(1);
            try {
                LocalDateTime local = LocalDateTime.parse(value, LOCAL_DT);
                ZoneId zone = resolveZoneId(tzid);
                return ZonedDateTime.of(local, zone).withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
            } catch (Exception ignored) {
                // fall through to local parse
            }
        }

        // Floating/local time
        try {
            return LocalDateTime.parse(value, LOCAL_DT);
        } catch (DateTimeParseException e) {
            try {
                return OffsetDateTime.parse(value).atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
            } catch (Exception ignored) {
                return null;
            }
        }
    }

    private static ZoneId resolveZoneId(String tzid) {
        if (tzid == null || tzid.isBlank()) {
            return ZoneId.systemDefault();
        }
        try {
            return ZoneId.of(tzid);
        } catch (Exception ignored) {
            // common Windows TZ names / quoted values
            String cleaned = tzid.replace("\"", "").trim();
            try {
                return ZoneId.of(cleaned);
            } catch (Exception ignored2) {
                return ZoneId.systemDefault();
            }
        }
    }

    private static List<BusyInterval> mergeOverlapping(List<BusyInterval> intervals) {
        if (intervals.isEmpty()) {
            return intervals;
        }
        intervals.sort(Comparator.comparing(BusyInterval::start));
        List<BusyInterval> merged = new ArrayList<>();
        BusyInterval current = intervals.get(0);
        for (int i = 1; i < intervals.size(); i++) {
            BusyInterval next = intervals.get(i);
            if (!next.start().isAfter(current.end())) {
                LocalDateTime end = next.end().isAfter(current.end()) ? next.end() : current.end();
                current = new BusyInterval(current.start(), end);
            } else {
                merged.add(current);
                current = next;
            }
        }
        merged.add(current);
        return merged;
    }

    private record EventSeries(LocalDateTime start, LocalDateTime end, String recurrenceRule) {
    }

    public record BusyInterval(LocalDateTime start, LocalDateTime end) {
    }
}
