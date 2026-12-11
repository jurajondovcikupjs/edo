package sk.upjs.edo.availability;

import javafx.collections.ListChangeListener;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import sk.upjs.edo.Factory;
import sk.upjs.edo.meeting.Meeting;
import sk.upjs.edo.meeting.MeetingDao;
import sk.upjs.edo.settings.SettingsPresentation;
import sk.upjs.edo.users.User;

import java.io.File;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Consumer;

public class AvailabilitySlotsController {

    private static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @FXML
    private Label titleLabel;

    @FXML
    private Label hintLabel;

    @FXML
    private Button importButton;

    @FXML
    private DatePicker windowStartPicker;

    @FXML
    private DatePicker windowEndPicker;

    @FXML
    private Button addSlotButton;

    @FXML
    private Button editSlotButton;

    @FXML
    private Button removeSlotButton;

    @FXML
    private ScrollPane calendarScroll;

    @FXML
    private GridPane calendarGrid;

    @FXML
    private Button confirmButton;

    @FXML
    private Button cancelButton;

    @FXML
    private Label statusLabel;

    private final MeetingDao meetingDao = Factory.INSTANCE.getMeetingDao();
    private final UserAvailabilitySlotDao slotDao = Factory.INSTANCE.getUserAvailabilitySlotDao();

    private final ObservableList<AvailabilityDraft> slots = FXCollections.observableArrayList();
    private AvailabilityDraft selectedSlot;
    private User user;
    private User createdBy;
    private String languageCode = "sk";
    private Consumer<List<AvailabilityDraft>> onConfirmed;
    private Path importedIcsFile;

    @FXML
    public void initialize() {
        importButton.getStyleClass().add("primary");
        confirmButton.getStyleClass().add("primary");
        statusLabel.getStyleClass().add("status-label");
        addSlotButton.getStyleClass().add("secondary");
        editSlotButton.getStyleClass().add("secondary");
        removeSlotButton.getStyleClass().add("secondary");
        cancelButton.getStyleClass().add("secondary");
        slots.addListener((ListChangeListener<AvailabilityDraft>) change -> refreshCalendar());
        editSlotButton.setDisable(true);
        removeSlotButton.setDisable(true);

        LocalDate today = LocalDate.now();
        windowStartPicker.setValue(today);
        windowEndPicker.setValue(today.plusDays(7));
        windowStartPicker.valueProperty().addListener((observable, oldValue, newValue) -> handleWindowChanged());
        windowEndPicker.valueProperty().addListener((observable, oldValue, newValue) -> handleWindowChanged());
        refreshCalendar();
    }

    public void setUser(User user) {
        this.user = user;
        this.createdBy = user;
    }

    public void setUser(User user, User createdBy) {
        this.user = user;
        this.createdBy = createdBy;
    }

    public void setLanguageCode(String languageCode) {
        this.languageCode = languageCode == null ? "sk" : languageCode;
        applyTexts();
        refreshCalendar();
    }

    public void setOnConfirmed(Consumer<List<AvailabilityDraft>> onConfirmed) {
        this.onConfirmed = onConfirmed;
    }

    private void applyTexts() {
        titleLabel.setText(user != null && user.groupAccount()
                ? SettingsPresentation.text(languageCode, "availability.groupTitle").formatted(user.name())
                : SettingsPresentation.text(languageCode, "availability.title"));
        hintLabel.setText(SettingsPresentation.text(languageCode, "availability.hint"));
        importButton.setText(SettingsPresentation.text(languageCode, "availability.import"));
        addSlotButton.setText(SettingsPresentation.text(languageCode, "availability.add"));
        editSlotButton.setText(SettingsPresentation.text(languageCode, "availability.edit"));
        removeSlotButton.setText(SettingsPresentation.text(languageCode, "availability.remove"));
        confirmButton.setText(SettingsPresentation.text(languageCode, "availability.confirm"));
        cancelButton.setText(SettingsPresentation.text(languageCode, "availability.cancel"));
    }

    @FXML
    private void handleImportIcs() {
        if (windowStartPicker.getValue() == null || windowEndPicker.getValue() == null) {
            showStatus(SettingsPresentation.text(languageCode, "availability.windowRequired"), true);
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle(SettingsPresentation.text(languageCode, "availability.import"));
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("iCalendar (*.ics)", "*.ics"));
        File file = chooser.showOpenDialog(calendarScroll.getScene().getWindow());
        if (file == null) {
            return;
        }

        importedIcsFile = Path.of(file.getAbsolutePath());
        refreshImportedSlots();
    }

    private void refreshImportedSlots() {
        if (importedIcsFile == null) {
            return;
        }
        if (windowStartPicker.getValue() == null || windowEndPicker.getValue() == null) {
            slots.clear();
            showStatus(SettingsPresentation.text(languageCode, "availability.windowRequired"), true);
            return;
        }

        LocalDateTime windowStart = windowStartPicker.getValue().atStartOfDay();
        LocalDateTime windowEnd = windowEndPicker.getValue().atTime(LocalTime.of(23, 59));
        try {
            List<IcsParser.BusyInterval> busy = IcsParser.parseBusyIntervals(importedIcsFile, windowStart, windowEnd);
            List<AvailabilityDraft> free = IcsParser.computeFreeSlots(busy, windowStart, windowEnd);
            slots.setAll(free);
            if (free.isEmpty()) {
                showStatus(SettingsPresentation.text(languageCode, "availability.noFreeSlots"), true);
            } else {
                showStatus(SettingsPresentation.text(languageCode, "availability.parsed")
                        .formatted(busy.size(), free.size()), false);
            }
        } catch (Exception e) {
            slots.clear();
            showStatus(SettingsPresentation.text(languageCode, "availability.parseFailed") + ": " + safeMessage(e), true);
        }
    }

    private void handleWindowChanged() {
        refreshImportedSlots();
        refreshCalendar();
    }

    @FXML
    private void handleAddSlot() {
        showSlotDialog(null);
    }

    @FXML
    private void handleEditSlot() {
        if (selectedSlot != null) {
            showSlotDialog(selectedSlot);
        }
    }

    private void showSlotDialog(AvailabilityDraft existingSlot) {
        LocalDate base = windowStartPicker.getValue() != null ? windowStartPicker.getValue() : LocalDate.now();
        LocalDateTime initialStart = existingSlot == null ? base.atTime(9, 0) : existingSlot.getStart();
        LocalDateTime initialEnd = existingSlot == null ? base.atTime(10, 0) : existingSlot.getEnd();
        DatePicker startDate = new DatePicker(initialStart.toLocalDate());
        DatePicker endDate = new DatePicker(initialEnd.toLocalDate());
        TextField startTime = new TextField(initialStart.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm")));
        TextField endTime = new TextField(initialEnd.toLocalTime().format(DateTimeFormatter.ofPattern("HH:mm")));
        Spinner<Integer> priority = new Spinner<>(new SpinnerValueFactory.IntegerSpinnerValueFactory(
                1, 5, existingSlot == null ? 3 : clampPriority(existingSlot.getPriority())));
        Label validationLabel = new Label();
        validationLabel.getStyleClass().add("status-label");
        validationLabel.setWrapText(true);

        GridPane form = new GridPane();
        form.setHgap(10);
        form.setVgap(8);
        form.setPadding(new Insets(10));
        form.addRow(0, new Label(SettingsPresentation.text(languageCode, "availability.startDate")), startDate);
        form.addRow(1, new Label(SettingsPresentation.text(languageCode, "availability.startTime")), startTime);
        form.addRow(2, new Label(SettingsPresentation.text(languageCode, "availability.endDate")), endDate);
        form.addRow(3, new Label(SettingsPresentation.text(languageCode, "availability.endTime")), endTime);
        form.addRow(4, new Label(SettingsPresentation.text(languageCode, "availability.priority")), priority);
        GridPane.setColumnSpan(validationLabel, 2);
        form.add(validationLabel, 0, 5);

        Dialog<AvailabilityDraft> dialog = new Dialog<>();
        String titleKey = existingSlot == null ? "availability.addTitle" : "availability.editTitle";
        String actionKey = existingSlot == null ? "availability.add" : "availability.edit";
        dialog.setTitle(SettingsPresentation.text(languageCode, titleKey));
        dialog.setHeaderText(SettingsPresentation.text(languageCode, titleKey));
        dialog.initOwner(calendarScroll.getScene().getWindow());
        var ownerScene = calendarScroll.getScene();
        dialog.getDialogPane().getStyleClass().addAll(ownerScene.getRoot().getStyleClass());
        dialog.getDialogPane().getStylesheets().setAll(ownerScene.getStylesheets());
        ButtonType addButtonType = new ButtonType(
                SettingsPresentation.text(languageCode, actionKey), ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButtonType = new ButtonType(
                SettingsPresentation.text(languageCode, "availability.cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(addButtonType, cancelButtonType);
        dialog.getDialogPane().setContent(form);

        AvailabilityDraft[] result = new AvailabilityDraft[1];
        Button addButton = (Button) dialog.getDialogPane().lookupButton(addButtonType);
        addButton.getStyleClass().add("primary");
        ((Button) dialog.getDialogPane().lookupButton(cancelButtonType)).getStyleClass().add("secondary");
        addButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                LocalDate startDay = startDate.getValue();
                LocalDate endDay = endDate.getValue();
                if (startDay == null || endDay == null) {
                    throw new IllegalArgumentException();
                }
                LocalDateTime start = LocalDateTime.of(startDay, LocalTime.parse(startTime.getText().trim()));
                LocalDateTime end = LocalDateTime.of(endDay, LocalTime.parse(endTime.getText().trim()));
                if (!end.isAfter(start)) {
                    validationLabel.setText(SettingsPresentation.text(languageCode, "availability.invalidSlot"));
                    event.consume();
                    return;
                }
                LocalDate windowStart = windowStartPicker.getValue();
                LocalDate windowEnd = windowEndPicker.getValue();
                if (windowStart != null && windowEnd != null
                        && (startDay.isBefore(windowStart) || endDay.isAfter(windowEnd))) {
                    validationLabel.setText(SettingsPresentation.text(languageCode, "availability.customOutsideRange"));
                    event.consume();
                    return;
                }
                result[0] = new AvailabilityDraft(start, end, priority.getValue());
                validationLabel.setText("");
            } catch (DateTimeParseException | IllegalArgumentException e) {
                validationLabel.setText(SettingsPresentation.text(languageCode, "availability.invalidSlotTime"));
                event.consume();
            }
        });
        dialog.setResultConverter(button -> button == addButtonType ? result[0] : null);
        dialog.showAndWait().ifPresent(updated -> {
            if (existingSlot == null) {
                slots.add(updated);
            } else {
                existingSlot.setStart(updated.getStart());
                existingSlot.setEnd(updated.getEnd());
                existingSlot.setPriority(updated.getPriority());
                refreshCalendar();
            }
        });
    }

    private void refreshCalendar() {
        if (calendarGrid == null || windowStartPicker == null || windowEndPicker == null) {
            return;
        }
        calendarGrid.getChildren().clear();
        if (selectedSlot != null && !slots.contains(selectedSlot)) {
            selectedSlot = null;
        }
        editSlotButton.setDisable(selectedSlot == null);
        removeSlotButton.setDisable(selectedSlot == null);
        LocalDate windowStart = windowStartPicker.getValue();
        LocalDate windowEnd = windowEndPicker.getValue();
        if (windowStart == null || windowEnd == null || windowEnd.isBefore(windowStart)) {
            return;
        }

        Map<LocalDate, List<AvailabilityDraft>> slotsByDay = new LinkedHashMap<>();
        TreeSet<Integer> activeWeekdays = new TreeSet<>();
        for (LocalDate day = windowStart; !day.isAfter(windowEnd); day = day.plusDays(1)) {
            LocalDateTime dayStart = day.atStartOfDay();
            LocalDateTime nextDay = day.plusDays(1).atStartOfDay();
            List<AvailabilityDraft> daySlots = new ArrayList<>();
            for (AvailabilityDraft slot : slots) {
                if (slot.getStart() != null && slot.getEnd() != null
                        && slot.getStart().isBefore(nextDay) && slot.getEnd().isAfter(dayStart)) {
                    daySlots.add(slot);
                }
            }
            if (!daySlots.isEmpty()) {
                slotsByDay.put(day, daySlots);
                activeWeekdays.add(day.getDayOfWeek().getValue());
            }
        }
        calendarGrid.getColumnConstraints().clear();
        if (slotsByDay.isEmpty()) {
            return;
        }

        Locale locale = Locale.forLanguageTag(languageCode);
        LocalDate firstWeek = windowStart.minusDays(windowStart.getDayOfWeek().getValue() - 1L);
        DateTimeFormatter weekdayFormatter = DateTimeFormatter.ofPattern("EEE", locale);
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", locale);
        Map<Integer, Integer> weekdayColumns = new HashMap<>();
        int columnIndex = 0;
        for (int weekdayIndex : activeWeekdays) {
            weekdayColumns.put(weekdayIndex, columnIndex);
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(100.0 / activeWeekdays.size());
            column.setHgrow(Priority.ALWAYS);
            calendarGrid.getColumnConstraints().add(column);

            Label weekday = new Label(firstWeek.plusDays(weekdayIndex - 1L)
                    .format(weekdayFormatter).toUpperCase(locale));
            weekday.setMaxWidth(Double.MAX_VALUE);
            weekday.setWrapText(true);
            weekday.setStyle("-fx-font-weight: bold; -fx-padding: 5 4 5 4;");
            calendarGrid.add(weekday, columnIndex++, 0);
        }

        for (Map.Entry<LocalDate, List<AvailabilityDraft>> dayEntry : slotsByDay.entrySet()) {
            LocalDate day = dayEntry.getKey();
            int column = weekdayColumns.get(day.getDayOfWeek().getValue());
            int row = (int) (ChronoUnit.DAYS.between(firstWeek, day) / 7) + 1;
            VBox dayCell = new VBox(5);
            dayCell.getStyleClass().add("availability-calendar-day");
            dayCell.setPadding(new Insets(8));
            dayCell.setMinHeight(100);
            dayCell.setMaxWidth(Double.MAX_VALUE);
            Label dateLabel = new Label(day.format(dateFormatter));
            dateLabel.setStyle("-fx-font-weight: bold;");
            dateLabel.setWrapText(true);
            dayCell.getChildren().add(dateLabel);

            LocalDateTime dayStart = day.atStartOfDay();
            LocalDateTime nextDay = day.plusDays(1).atStartOfDay();
            for (AvailabilityDraft slot : dayEntry.getValue()) {
                LocalDateTime visibleStart = slot.getStart().isBefore(dayStart) ? dayStart : slot.getStart();
                LocalDateTime visibleEnd = slot.getEnd().isAfter(nextDay) ? nextDay : slot.getEnd();
                String endText = visibleEnd.equals(nextDay) ? "24:00" : DISPLAY.format(visibleEnd).substring(11);
                Label slotLabel = new Label(DISPLAY.format(visibleStart).substring(11) + " – " + endText
                        + " · " + slot.getPriority());
                slotLabel.getStyleClass().add("availability-calendar-slot");
                if (slot == selectedSlot) {
                    slotLabel.getStyleClass().add("availability-calendar-slot-selected");
                }
                slotLabel.setMaxWidth(Double.MAX_VALUE);
                slotLabel.setWrapText(true);
                slotLabel.setCursor(Cursor.HAND);
                slotLabel.setOnMouseClicked(event -> {
                    selectedSlot = slot;
                    refreshCalendar();
                });
                dayCell.getChildren().add(slotLabel);
            }
            calendarGrid.add(dayCell, column, row);
        }
    }

    @FXML
    private void handleRemoveSlot() {
        if (selectedSlot != null) {
            slots.remove(selectedSlot);
            selectedSlot = null;
        }
    }

    @FXML
    private void handleConfirm() {
        if (user == null || createdBy == null) {
            showStatus(SettingsPresentation.text(languageCode, "settings.noUser"), true);
            return;
        }
        if (windowStartPicker.getValue() == null || windowEndPicker.getValue() == null) {
            showStatus(SettingsPresentation.text(languageCode, "availability.windowRequired"), true);
            return;
        }
        if (slots.isEmpty()) {
            showStatus(SettingsPresentation.text(languageCode, "availability.noSlots"), true);
            return;
        }

        List<AvailabilityDraft> cleaned = new ArrayList<>();
        for (AvailabilityDraft draft : slots) {
            if (draft.getStart() == null || draft.getEnd() == null || !draft.getEnd().isAfter(draft.getStart())) {
                showStatus(SettingsPresentation.text(languageCode, "availability.invalidSlot"), true);
                return;
            }
            cleaned.add(new AvailabilityDraft(draft.getStart(), draft.getEnd(), clampPriority(draft.getPriority())));
        }

        try {
            LocalDate startDate = windowStartPicker.getValue();
            LocalDate endDate = windowEndPicker.getValue();
            Meeting meeting = new Meeting(null, "Availability " + startDate + " - " + endDate,
                    60, startDate, endDate, createdBy.user_id().intValue(), LocalDate.now());
            Meeting created = meetingDao.create(meeting);

            for (AvailabilityDraft draft : cleaned) {
                slotDao.create(new UserAvailabilitySlot(null, user.user_id(), created.meeting_id(),
                        draft.getStart(), draft.getEnd(), clampPriority(draft.getPriority()), "ics_import"));
            }

            if (onConfirmed != null) {
                onConfirmed.accept(cleaned);
            }
            close();
        } catch (Exception e) {
            showStatus(SettingsPresentation.text(languageCode, "availability.saveFailed") + ": " + safeMessage(e), true);
        }
    }

    @FXML
    private void handleCancel() {
        close();
    }

    private void close() {
        Stage stage = (Stage) cancelButton.getScene().getWindow();
        stage.close();
    }

    private void showStatus(String message, boolean error) {
        statusLabel.setText(message);
        statusLabel.getStyleClass().removeAll("status-label-error", "status-label-success");
        statusLabel.getStyleClass().add(error ? "status-label-error" : "status-label-success");
    }

    private static int clampPriority(int v) {
        if (v < 1) return 1;
        if (v > 5) return 5;
        return v;
    }

    private static String safeMessage(Throwable e) {
        return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    }

}
