package sk.upjs.edo.availability;

import javafx.geometry.Insets;
import javafx.scene.Cursor;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.BiConsumer;

public final class AvailabilityCalendar {

    private static final DateTimeFormatter SLOT_TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private AvailabilityCalendar() {
    }

    public static void render(GridPane grid, List<UserAvailabilitySlot> slots, String languageCode,
                              String emptyMessage, UserAvailabilitySlot selectedSlot,
                              BiConsumer<UserAvailabilitySlot, MouseEvent> onSlotSelected) {
        render(grid, slots, languageCode, emptyMessage, selectedSlot, onSlotSelected, List.of());
    }

    public static void render(GridPane grid, List<UserAvailabilitySlot> slots, String languageCode,
                              String emptyMessage, UserAvailabilitySlot selectedSlot,
                              BiConsumer<UserAvailabilitySlot, MouseEvent> onSlotSelected,
                              List<AvailabilityCalendarEvent> events) {
        grid.getChildren().clear();
        grid.getColumnConstraints().clear();
        if ((slots == null || slots.isEmpty()) && (events == null || events.isEmpty())) {
            addEmptyMessage(grid, emptyMessage);
            return;
        }

        Map<LocalDate, List<UserAvailabilitySlot>> slotsByDay = new HashMap<>();
        Map<LocalDate, List<AvailabilityCalendarEvent>> eventsByDay = new HashMap<>();
        TreeSet<Integer> activeWeekdays = new TreeSet<>();
        if (slots != null) {
            for (UserAvailabilitySlot slot : slots) {
                if (slot.start_time() == null || slot.end_time() == null
                        || !slot.end_time().isAfter(slot.start_time())) {
                    continue;
                }
                LocalDate firstDay = slot.start_time().toLocalDate();
                LocalDate lastDay = slot.end_time().toLocalTime().equals(LocalTime.MIDNIGHT)
                        ? slot.end_time().toLocalDate().minusDays(1)
                        : slot.end_time().toLocalDate();
                for (LocalDate day = firstDay; !day.isAfter(lastDay); day = day.plusDays(1)) {
                    slotsByDay.computeIfAbsent(day, ignored -> new ArrayList<>()).add(slot);
                    activeWeekdays.add(day.getDayOfWeek().getValue());
                }
            }
        }
        if (events != null) {
            for (AvailabilityCalendarEvent event : events) {
                if (event.start() == null || event.end() == null || !event.end().isAfter(event.start())) {
                    continue;
                }
                LocalDate firstDay = event.start().toLocalDate();
                LocalDate lastDay = event.end().toLocalTime().equals(LocalTime.MIDNIGHT)
                        ? event.end().toLocalDate().minusDays(1)
                        : event.end().toLocalDate();
                for (LocalDate day = firstDay; !day.isAfter(lastDay); day = day.plusDays(1)) {
                    eventsByDay.computeIfAbsent(day, ignored -> new ArrayList<>()).add(event);
                    activeWeekdays.add(day.getDayOfWeek().getValue());
                }
            }
        }
        if (slotsByDay.isEmpty() && eventsByDay.isEmpty()) {
            addEmptyMessage(grid, emptyMessage);
            return;
        }
        TreeSet<LocalDate> activeDates = new TreeSet<>(slotsByDay.keySet());
        activeDates.addAll(eventsByDay.keySet());

        Locale locale = Locale.forLanguageTag(languageCode == null ? "sk" : languageCode);
        LocalDate firstDay = activeDates.first();
        LocalDate firstWeek = firstDay.minusDays(firstDay.getDayOfWeek().getValue() - 1L);
        DateTimeFormatter weekdayFormatter = DateTimeFormatter.ofPattern("EEE", locale);
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", locale);
        Map<Integer, Integer> weekdayColumns = new HashMap<>();
        int columnIndex = 0;
        for (int weekday : activeWeekdays) {
            weekdayColumns.put(weekday, columnIndex);
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(100.0 / activeWeekdays.size());
            column.setHgrow(Priority.ALWAYS);
            grid.getColumnConstraints().add(column);

            Label weekdayLabel = new Label(firstWeek.plusDays(weekday - 1L)
                    .format(weekdayFormatter).toUpperCase(locale));
            weekdayLabel.setMaxWidth(Double.MAX_VALUE);
            weekdayLabel.setWrapText(true);
            weekdayLabel.setStyle("-fx-font-weight: bold; -fx-padding: 5 4 5 4;");
            grid.add(weekdayLabel, columnIndex++, 0);
        }

        for (LocalDate day : activeDates) {
            int column = weekdayColumns.get(day.getDayOfWeek().getValue());
            int row = (int) (ChronoUnit.DAYS.between(firstWeek, day) / 7) + 1;
            VBox dayCell = new VBox(5);
            dayCell.getStyleClass().add("availability-calendar-day");
            dayCell.setPadding(new Insets(8));
            dayCell.setMinHeight(88);
            dayCell.setMaxWidth(Double.MAX_VALUE);
            Label dateLabel = new Label(day.format(dateFormatter));
            dateLabel.setWrapText(true);
            dateLabel.setStyle("-fx-font-weight: bold;");
            dayCell.getChildren().add(dateLabel);

            LocalDateTime dayStart = day.atStartOfDay();
            LocalDateTime nextDay = day.plusDays(1).atStartOfDay();
            for (UserAvailabilitySlot slot : slotsByDay.getOrDefault(day, List.of())) {
                LocalDateTime visibleStart = slot.start_time().isBefore(dayStart) ? dayStart : slot.start_time();
                LocalDateTime visibleEnd = slot.end_time().isAfter(nextDay) ? nextDay : slot.end_time();
                String endText = visibleEnd.equals(nextDay) ? "24:00" : SLOT_TIME_FMT.format(visibleEnd);
                Label slotLabel = new Label(SLOT_TIME_FMT.format(visibleStart) + " – " + endText
                        + " · " + slot.priority());
                slotLabel.getStyleClass().add("availability-calendar-slot");
                if (slot.equals(selectedSlot)) {
                    slotLabel.getStyleClass().add("availability-calendar-slot-selected");
                }
                slotLabel.setMaxWidth(Double.MAX_VALUE);
                slotLabel.setWrapText(true);
                if (onSlotSelected != null) {
                    slotLabel.setCursor(Cursor.HAND);
                    slotLabel.setOnMouseClicked(event -> onSlotSelected.accept(slot, event));
                }
                dayCell.getChildren().add(slotLabel);
            }
            for (AvailabilityCalendarEvent calendarEvent : eventsByDay.getOrDefault(day, List.of())) {
                LocalDateTime visibleStart = calendarEvent.start().isBefore(dayStart)
                        ? dayStart : calendarEvent.start();
                LocalDateTime visibleEnd = calendarEvent.end().isAfter(nextDay)
                        ? nextDay : calendarEvent.end();
                String endText = visibleEnd.equals(nextDay) ? "24:00" : SLOT_TIME_FMT.format(visibleEnd);
                Label eventLabel = new Label(calendarEvent.label() + " · " + SLOT_TIME_FMT.format(visibleStart)
                        + " – " + endText);
                eventLabel.getStyleClass().add("availability-calendar-event");
                eventLabel.setMaxWidth(Double.MAX_VALUE);
                eventLabel.setWrapText(true);
                dayCell.getChildren().add(eventLabel);
            }
            grid.add(dayCell, column, row);
        }
    }

    private static void addEmptyMessage(GridPane grid, String emptyMessage) {
        ColumnConstraints column = new ColumnConstraints();
        column.setPercentWidth(100);
        grid.getColumnConstraints().add(column);
        Label emptyLabel = new Label(emptyMessage);
        emptyLabel.getStyleClass().add("availability-calendar-empty");
        emptyLabel.setWrapText(true);
        emptyLabel.setMaxWidth(Double.MAX_VALUE);
        grid.add(emptyLabel, 0, 0);
    }
}