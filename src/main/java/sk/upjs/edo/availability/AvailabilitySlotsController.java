package sk.upjs.edo.availability;

import javafx.collections.ListChangeListener;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import sk.upjs.edo.Factory;
import sk.upjs.edo.exceptions.BadRequestException;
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
    private Button exportButton;

    @FXML
    private DatePicker windowStartPicker;

    @FXML
    private DatePicker windowEndPicker;

    @FXML
    private VBox groupAvailabilityPanel;

    @FXML
    private Label matchingHeadingLabel;

    @FXML
    private Label minimumDurationLabel;

    @FXML
    private TextField minimumDurationField;

    @FXML
    private Button findCommonAvailabilityButton;

    @FXML
    private ComboBox<AvailabilityDraft> commonWindowsComboBox;

    @FXML
    private Button addSuggestionButton;

    @FXML
    private Label contributingMembersLabel;

    @FXML
    private Label omittedMembersLabel;

    @FXML
    private Label savedGroupSlotsHeadingLabel;

    @FXML
    private ListView<UserAvailabilitySlot> savedGroupSlotsList;

    @FXML
    private Label savedGroupSlotPriorityLabel;

    @FXML
    private ComboBox<Integer> savedGroupSlotPriorityPicker;

    @FXML
    private Button updateSavedGroupSlotPriorityButton;

    @FXML
    private Button removeSavedGroupSlotButton;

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
    private final AvailabilitySuggestionPicker suggestionPicker = new AvailabilitySuggestionPicker();
    private AvailabilityDraft selectedSlot;
    private UserAvailabilitySlot selectedSavedGroupSlot;
    private User user;
    private User createdBy;
    private String languageCode = "sk";
    private Consumer<List<AvailabilityDraft>> onConfirmed;
    private Path importedIcsFile;

    @FXML
    public void initialize() {
        importButton.getStyleClass().add("primary");
        exportButton.getStyleClass().add("secondary");
        confirmButton.getStyleClass().add("primary");
        statusLabel.getStyleClass().add("status-label");
        addSlotButton.getStyleClass().add("secondary");
        editSlotButton.getStyleClass().add("secondary");
        removeSlotButton.getStyleClass().add("secondary");
        cancelButton.getStyleClass().add("secondary");
        findCommonAvailabilityButton.getStyleClass().add("secondary");
        addSuggestionButton.getStyleClass().add("secondary");
        updateSavedGroupSlotPriorityButton.getStyleClass().add("secondary");
        removeSavedGroupSlotButton.getStyleClass().add("secondary");
        slots.addListener((ListChangeListener<AvailabilityDraft>) change -> {
            refreshCalendar();
            refreshSuggestionPicker();
        });
        editSlotButton.setDisable(true);
        removeSlotButton.setDisable(true);
        addSuggestionButton.setDisable(true);
        savedGroupSlotPriorityPicker.setItems(FXCollections.observableArrayList(List.of(1, 2, 3, 4, 5)));
        savedGroupSlotPriorityPicker.setValue(3);
        savedGroupSlotsList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(UserAvailabilitySlot item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : SettingsPresentation.text(languageCode,
                        "availability.savedGroupSlotFormat").formatted(DISPLAY.format(item.start_time()),
                        DISPLAY.format(item.end_time()), item.priority()));
            }
        });
        savedGroupSlotsList.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldValue, newValue) -> updateSavedGroupSlotSelection(newValue));
        updateSavedGroupSlotPriorityButton.setDisable(true);
        removeSavedGroupSlotButton.setDisable(true);
        commonWindowsComboBox.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(AvailabilityDraft item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : formatWindow(item));
            }
        });
        commonWindowsComboBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(AvailabilityDraft item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : formatWindow(item));
            }
        });
        commonWindowsComboBox.valueProperty().addListener((observable, oldValue, newValue) ->
                addSuggestionButton.setDisable(newValue == null));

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
        updateGroupAvailabilityVisibility();
    }

    public void setUser(User user, User createdBy) {
        this.user = user;
        this.createdBy = createdBy;
        updateGroupAvailabilityVisibility();
    }

    public void setLanguageCode(String languageCode) {
        this.languageCode = languageCode == null ? "sk" : languageCode;
        applyTexts();
        savedGroupSlotsList.refresh();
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
        exportButton.setText(SettingsPresentation.text(languageCode, "availability.export"));
        addSlotButton.setText(SettingsPresentation.text(languageCode, "availability.add"));
        editSlotButton.setText(SettingsPresentation.text(languageCode, "availability.edit"));
        removeSlotButton.setText(SettingsPresentation.text(languageCode, "availability.remove"));
        confirmButton.setText(SettingsPresentation.text(languageCode, "availability.confirm"));
        cancelButton.setText(SettingsPresentation.text(languageCode, "availability.cancel"));
        matchingHeadingLabel.setText(SettingsPresentation.text(languageCode, "availability.matchingHeading"));
        minimumDurationLabel.setText(SettingsPresentation.text(languageCode, "availability.minimumDuration"));
        findCommonAvailabilityButton.setText(SettingsPresentation.text(languageCode, "availability.findCommon"));
        commonWindowsComboBox.setPromptText(SettingsPresentation.text(languageCode, "availability.suggestionPrompt"));
        addSuggestionButton.setText(SettingsPresentation.text(languageCode, "availability.addSuggestion"));
        savedGroupSlotsHeadingLabel.setText(SettingsPresentation.text(languageCode,
                "availability.savedGroupSlotsHeading"));
        savedGroupSlotsList.setPlaceholder(new Label(SettingsPresentation.text(languageCode,
                "availability.savedGroupSlotsEmpty")));
        savedGroupSlotPriorityLabel.setText(SettingsPresentation.text(languageCode,
                "availability.priority"));
        updateSavedGroupSlotPriorityButton.setText(SettingsPresentation.text(languageCode,
                "availability.savedGroupSlotUpdatePriority"));
        removeSavedGroupSlotButton.setText(SettingsPresentation.text(languageCode,
                "availability.savedGroupSlotRemove"));
    }

    private void updateGroupAvailabilityVisibility() {
        boolean groupScheduling = user != null && user.groupAccount();
        groupAvailabilityPanel.setVisible(groupScheduling);
        groupAvailabilityPanel.setManaged(groupScheduling);
        savedGroupSlotsList.setVisible(groupScheduling);
        savedGroupSlotsList.setManaged(groupScheduling);
        if (!groupScheduling) {
            clearCommonAvailabilityResults();
            savedGroupSlotsList.getItems().clear();
            updateSavedGroupSlotSelection(null);
        } else {
            refreshSavedGroupSlots();
        }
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

    @FXML
    private void handleExportIcs() {
        if (slots.isEmpty()) {
            showStatus(SettingsPresentation.text(languageCode, "availability.noSlots"), true);
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle(SettingsPresentation.text(languageCode, "availability.export"));
        chooser.setInitialFileName("availability.ics");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("iCalendar (*.ics)", "*.ics"));
        File file = chooser.showSaveDialog(calendarScroll.getScene().getWindow());
        if (file == null) {
            return;
        }

        Path destination = Path.of(file.getAbsolutePath());
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".ics")) {
            destination = Path.of(file.getAbsolutePath() + ".ics");
        }

        try {
            IcsCalendarExporter.export(new ArrayList<>(slots), destination);
            showStatus(SettingsPresentation.text(languageCode, "availability.exported").formatted(slots.size()), false);
        } catch (Exception e) {
            showStatus(SettingsPresentation.text(languageCode, "availability.exportFailed") + ": " + safeMessage(e), true);
        }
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
        clearCommonAvailabilityResults();
        refreshCalendar();
    }

    @FXML
    private void handleFindCommonAvailability() {
        if (user == null || !user.groupAccount()) {
            return;
        }
        LocalDate windowStart = windowStartPicker.getValue();
        LocalDate windowEnd = windowEndPicker.getValue();
        if (windowStart == null || windowEnd == null || windowEnd.isBefore(windowStart)) {
            clearCommonAvailabilityResults();
            showStatus(SettingsPresentation.text(languageCode, "availability.invalidWindow"), true);
            return;
        }

        int minimumDurationMinutes;
        try {
            minimumDurationMinutes = Integer.parseInt(minimumDurationField.getText().trim());
        } catch (NumberFormatException e) {
            clearCommonAvailabilityResults();
            showStatus(SettingsPresentation.text(languageCode, "availability.invalidDuration"), true);
            return;
        }
        if (minimumDurationMinutes <= 0) {
            clearCommonAvailabilityResults();
            showStatus(SettingsPresentation.text(languageCode, "availability.invalidDuration"), true);
            return;
        }

        try {
            GroupAvailabilitySuggestions suggestions = Factory.INSTANCE.getGroupAvailabilityService()
                    .findCommonAvailability(user.user_id(), windowStart.atStartOfDay(),
                            windowEnd.plusDays(1).atStartOfDay(), minimumDurationMinutes);
            suggestionPicker.setSuggestions(suggestions.windows());
            refreshSuggestionPicker();
            contributingMembersLabel.setText(SettingsPresentation.text(languageCode,
                    "availability.contributingMembers").formatted(suggestions.contributingMemberCount(),
                    suggestions.contributingMemberCount() + suggestions.membersWithoutAvailability().size()));
            if (suggestions.membersWithoutAvailability().isEmpty()) {
                omittedMembersLabel.setText("");
            } else {
                String omittedMembers = suggestions.membersWithoutAvailability().stream()
                        .map(member -> "@" + member.username())
                        .collect(java.util.stream.Collectors.joining(", "));
                omittedMembersLabel.setText(SettingsPresentation.text(languageCode,
                        "availability.omittedMembers").formatted(omittedMembers));
            }

            if (suggestions.contributingMemberCount() < 2) {
                showStatus(SettingsPresentation.text(languageCode, "availability.notEnoughContributors"), true);
            } else if (suggestions.windows().isEmpty()) {
                showStatus(SettingsPresentation.text(languageCode, "availability.noCommonWindows"), false);
            } else {
                showStatus(SettingsPresentation.text(languageCode, "availability.commonWindowsFound")
                        .formatted(suggestions.windows().size()), false);
            }
        } catch (BadRequestException | RuntimeException e) {
            clearCommonAvailabilityResults();
            showStatus(SettingsPresentation.text(languageCode, "availability.commonSearchFailed"), true);
        }
    }

    @FXML
    private void handleAddSuggestion() {
        AvailabilityDraft suggestion = commonWindowsComboBox.getValue();
        if (suggestion == null) {
            showStatus(SettingsPresentation.text(languageCode, "availability.chooseSuggestion"), true);
            return;
        }
        AvailabilityDraft selected = new AvailabilityDraft(
                suggestion.getStart(), suggestion.getEnd(), suggestion.getPriority());
        suggestionPicker.markAdded(selected, suggestion);
        slots.add(selected);
        selectedSlot = selected;
        refreshCalendar();
        showStatus(SettingsPresentation.text(languageCode, "availability.suggestionAdded"), false);
    }

    private void clearCommonAvailabilityResults() {
        if (commonWindowsComboBox == null) {
            return;
        }
        suggestionPicker.setSuggestions(List.of());
        commonWindowsComboBox.getItems().clear();
        commonWindowsComboBox.setValue(null);
        contributingMembersLabel.setText("");
        omittedMembersLabel.setText("");
        addSuggestionButton.setDisable(true);
    }

    private static String formatWindow(AvailabilityDraft draft) {
        return DISPLAY.format(draft.getStart()) + " – " + DISPLAY.format(draft.getEnd());
    }

    private void refreshSuggestionPicker() {
        if (commonWindowsComboBox == null) {
            return;
        }
        commonWindowsComboBox.getItems().setAll(suggestionPicker.availableFor(slots));
        commonWindowsComboBox.getSelectionModel().clearSelection();
        addSuggestionButton.setDisable(true);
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
        AvailabilitySlotEditorDialog.show(calendarScroll, languageCode, existingSlot, base,
                windowStartPicker.getValue(), windowEndPicker.getValue()).ifPresent(updated -> {
            if (existingSlot == null) {
                slots.add(updated);
            } else {
                existingSlot.setStart(updated.getStart());
                existingSlot.setEnd(updated.getEnd());
                existingSlot.setPriority(updated.getPriority());
                refreshCalendar();
                refreshSuggestionPicker();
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
            suggestionPicker.removeDraft(selectedSlot);
            slots.remove(selectedSlot);
            selectedSlot = null;
        }
    }

    @FXML
    private void handleUpdateSavedGroupSlotPriority() {
        if (!isSavedGroupSlotSelected()) {
            showStatus(SettingsPresentation.text(languageCode, "availability.savedGroupSlotSelect"), true);
            return;
        }
        Integer priority = savedGroupSlotPriorityPicker.getValue();
        if (priority == null || priority < 1 || priority > 5) {
            showStatus(SettingsPresentation.text(languageCode, "availability.savedGroupSlotFailed"), true);
            return;
        }
        try {
            slotDao.update(new UserAvailabilitySlot(selectedSavedGroupSlot.slot_id(), user.user_id(),
                    selectedSavedGroupSlot.meeting_id(), selectedSavedGroupSlot.start_time(),
                    selectedSavedGroupSlot.end_time(), priority, selectedSavedGroupSlot.source()));
            refreshSavedGroupSlots(selectedSavedGroupSlot.slot_id());
            showStatus(SettingsPresentation.text(languageCode, "availability.savedGroupSlotUpdated"), false);
        } catch (Exception e) {
            showStatus(SettingsPresentation.text(languageCode, "availability.savedGroupSlotFailed")
                    + ": " + safeMessage(e), true);
        }
    }

    @FXML
    private void handleRemoveSavedGroupSlot() {
        if (!isSavedGroupSlotSelected()) {
            showStatus(SettingsPresentation.text(languageCode, "availability.savedGroupSlotSelect"), true);
            return;
        }
        if (!confirmSavedGroupSlotRemoval()) {
            return;
        }
        try {
            slotDao.deleteById(selectedSavedGroupSlot.slot_id());
            refreshSavedGroupSlots();
            showStatus(SettingsPresentation.text(languageCode, "availability.savedGroupSlotRemoved"), false);
        } catch (Exception e) {
            showStatus(SettingsPresentation.text(languageCode, "availability.savedGroupSlotFailed")
                    + ": " + safeMessage(e), true);
        }
    }

    private boolean isSavedGroupSlotSelected() {
        return user != null && user.groupAccount() && selectedSavedGroupSlot != null
                && selectedSavedGroupSlot.user_id().equals(user.user_id());
    }

    private void updateSavedGroupSlotSelection(UserAvailabilitySlot selectedSlot) {
        selectedSavedGroupSlot = selectedSlot;
        boolean enabled = isSavedGroupSlotSelected();
        savedGroupSlotPriorityPicker.setDisable(!enabled);
        updateSavedGroupSlotPriorityButton.setDisable(!enabled);
        removeSavedGroupSlotButton.setDisable(!enabled);
        if (enabled) {
            savedGroupSlotPriorityPicker.setValue(clampPriority(selectedSlot.priority()));
        }
    }

    private void refreshSavedGroupSlots() {
        refreshSavedGroupSlots(null);
    }

    private void refreshSavedGroupSlots(Long selectedSlotId) {
        if (user == null || !user.groupAccount()) {
            return;
        }
        try {
            List<UserAvailabilitySlot> savedSlots = slotDao.findByUserId(user.user_id());
            savedGroupSlotsList.getItems().setAll(savedSlots);
            if (selectedSlotId != null) {
                savedSlots.stream().filter(slot -> selectedSlotId.equals(slot.slot_id())).findFirst()
                        .ifPresent(slot -> savedGroupSlotsList.getSelectionModel().select(slot));
            } else {
                savedGroupSlotsList.getSelectionModel().clearSelection();
            }
        } catch (RuntimeException e) {
            showStatus(SettingsPresentation.text(languageCode, "availability.savedGroupSlotFailed")
                    + ": " + safeMessage(e), true);
        }
    }

    private boolean confirmSavedGroupSlotRemoval() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(SettingsPresentation.text(languageCode, "availability.savedGroupSlotRemove"));
        if (calendarScroll.getScene() != null) {
            dialog.initOwner(calendarScroll.getScene().getWindow());
            dialog.getDialogPane().getStyleClass().addAll(calendarScroll.getScene().getRoot().getStyleClass());
            dialog.getDialogPane().getStylesheets().setAll(calendarScroll.getScene().getStylesheets());
        }
        ButtonType removeButton = new ButtonType(
                SettingsPresentation.text(languageCode, "availability.savedGroupSlotRemove"),
                ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButton = new ButtonType(
                SettingsPresentation.text(languageCode, "availability.cancel"),
                ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(removeButton, cancelButton);
        Label message = new Label(SettingsPresentation.text(languageCode,
                "availability.savedGroupSlotRemoveConfirm"));
        message.setWrapText(true);
        dialog.getDialogPane().setContent(message);
        return dialog.showAndWait().filter(removeButton::equals).isPresent();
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
