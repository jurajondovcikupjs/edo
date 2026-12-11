package sk.upjs.edo.controllers;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Cursor;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import org.kordamp.ikonli.javafx.FontIcon;
import org.springframework.dao.EmptyResultDataAccessException;
import sk.upjs.edo.EdoApp;
import sk.upjs.edo.Factory;
import sk.upjs.edo.availability.AvailabilityDraft;
import sk.upjs.edo.availability.AvailabilitySlotsController;
import sk.upjs.edo.availability.UserAvailabilitySlot;
import sk.upjs.edo.availability.UserAvailabilitySlotDao;
import sk.upjs.edo.settings.Settings;
import sk.upjs.edo.settings.SettingsDao;
import sk.upjs.edo.settings.SettingsPresentation;
import sk.upjs.edo.users.User;

import java.io.IOException;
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
import java.util.logging.Level;
import java.util.logging.Logger;

public class HomeScreenController {

    private static final Logger LOGGER = Logger.getLogger(HomeScreenController.class.getName());
    private static final SettingsDao SETTINGS_DAO = Factory.INSTANCE.getSettingsDao();
    private static final UserAvailabilitySlotDao SLOT_DAO = Factory.INSTANCE.getUserAvailabilitySlotDao();
    private static final DateTimeFormatter SLOT_TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    @FXML
    private Label homeTitle;

    @FXML
    private FontIcon settingsIcon;

    @FXML
    private Label welcomeLabel;

    @FXML
    private Label statusLabel;

    @FXML
    private Label slotsHeaderLabel;

    @FXML
    private ScrollPane slotsCalendarScroll;

    @FXML
    private GridPane slotsCalendarGrid;

    @FXML
    private Button availabilityButton;

    @FXML
    private Button friendsButton;

    @FXML
    private Button removeSlotButton;

    private User user;
    private Settings settings;
    private final ArrayList<UserAvailabilitySlot> currentSlots = new ArrayList<>();
    private UserAvailabilitySlot selectedSlot;

    @FXML
    private void initialize() {
        statusLabel.getStyleClass().add("status-label");
        if (availabilityButton != null) {
            availabilityButton.getStyleClass().add("primary");
        }
        if (removeSlotButton != null) {
            removeSlotButton.getStyleClass().add("secondary");
            removeSlotButton.setDisable(true);
        }
    }

    public void setUser(User user) {
        this.user = user;
        loadSettings();
        updateText();
        applyPreferences();
        refreshSlots();
    }

    public void applyPreferences() {
        SettingsPresentation.apply(settingsIcon.getScene(), settings);
        if (settingsIcon.getScene() != null
                && settingsIcon.getScene().getWindow() instanceof Stage stage) {
            stage.setTitle(SettingsPresentation.text(settings.language_id(), "home.title"));
        }
    }

    private void loadSettings() {
        try {
            settings = SETTINGS_DAO.loadSettings(user.user_id());
            if (settings == null) {
                settings = defaults();
            }
        } catch (EmptyResultDataAccessException e) {
            settings = defaults();
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Could not load user settings", e);
            settings = defaults();
        }
    }

    private Settings defaults() {
        return new Settings(user.user_id(), "sk", "system", "blue", true);
    }

    private void updateText() {
        String language = settings.language_id();
        homeTitle.setText(SettingsPresentation.text(language, "home.title"));
        welcomeLabel.setText(SettingsPresentation.text(language, "home.welcome").formatted(user.name()));
        if (availabilityButton != null) {
            availabilityButton.setText(SettingsPresentation.text(language, "home.availability"));
        }
        if (removeSlotButton != null) {
            removeSlotButton.setText(SettingsPresentation.text(language, "home.removeSlot"));
        }
        if (friendsButton != null) {
            friendsButton.setText(SettingsPresentation.text(language, "home.friends"));
        }
        if (slotsHeaderLabel != null) {
            slotsHeaderLabel.setText(SettingsPresentation.text(language, "home.slotsHeader"));
        }
    }

    @FXML
    private void handleOpenAvailability() {
        if (user == null) {
            statusLabel.setText(SettingsPresentation.text("sk", "home.notLoggedIn"));
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/sk/upjs/edo/AvailabilitySlots.fxml"));
            Parent root = loader.load();
            AvailabilitySlotsController controller = loader.getController();
            controller.setUser(user);
            controller.setLanguageCode(settings == null ? "sk" : settings.language_id());
            controller.setOnConfirmed(this::onSlotsConfirmed);

            Stage dialog = new Stage();
            dialog.initOwner(settingsIcon.getScene().getWindow());
            dialog.setTitle(SettingsPresentation.text(settings.language_id(), "availability.title"));
            dialog.setScene(new Scene(root));
            SettingsPresentation.apply(dialog.getScene(), settings);
            EdoApp.applyWindowIcon(dialog);
            dialog.showAndWait();
            refreshSlots();
        } catch (IOException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Nepodarilo sa otvoriť okno dostupnosti", e);
            statusLabel.setText(SettingsPresentation.text(settings.language_id(), "home.settingsOpenFailed"));
        }
    }

    @FXML
    private void handleOpenFriends() {
        if (user == null) {
            statusLabel.setText(SettingsPresentation.text("sk", "home.notLoggedIn"));
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/sk/upjs/edo/Friends.fxml"));
            Parent root = loader.load();
            FriendsController controller = loader.getController();
            controller.setUser(user, settings.language_id());

            Stage dialog = new Stage();
            dialog.initOwner(friendsButton.getScene().getWindow());
            dialog.setTitle(SettingsPresentation.text(settings.language_id(), "friends.title"));
            dialog.setScene(new Scene(root));
            SettingsPresentation.apply(dialog.getScene(), settings);
            EdoApp.applyWindowIcon(dialog);
            dialog.showAndWait();
        } catch (IOException | RuntimeException e) {
            LOGGER.log(Level.WARNING, "Could not open friends window", e);
            statusLabel.setText(SettingsPresentation.text(settings.language_id(), "friends.openFailed"));
        }
    }

    private void onSlotsConfirmed(List<AvailabilityDraft> drafts) {
        refreshSlots();
    }

    private void refreshSlots() {
        if (user == null || slotsCalendarGrid == null) {
            return;
        }
        try {
            List<UserAvailabilitySlot> slotList = SLOT_DAO.findByUserId(user.user_id());
            currentSlots.clear();
            currentSlots.addAll(slotList);
            refreshSlotsCalendar();
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Could not load slots", e);
            currentSlots.clear();
            refreshSlotsCalendar();
            statusLabel.setText(SettingsPresentation.text(settings.language_id(), "home.slotsLoadFailed"));
        }
    }

    private void refreshSlotsCalendar() {
        slotsCalendarGrid.getChildren().clear();
        slotsCalendarGrid.getColumnConstraints().clear();
        if (selectedSlot != null && !currentSlots.contains(selectedSlot)) {
            selectedSlot = null;
        }
        removeSlotButton.setDisable(selectedSlot == null);
        if (currentSlots.isEmpty()) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(100);
            slotsCalendarGrid.getColumnConstraints().add(column);
            Label emptyLabel = new Label(SettingsPresentation.text(settings.language_id(), "home.noSlots"));
            emptyLabel.getStyleClass().add("availability-calendar-empty");
            emptyLabel.setWrapText(true);
            emptyLabel.setMaxWidth(Double.MAX_VALUE);
            slotsCalendarGrid.add(emptyLabel, 0, 0);
            return;
        }

        Map<LocalDate, List<UserAvailabilitySlot>> slotsByDay = new HashMap<>();
        TreeSet<Integer> activeWeekdays = new TreeSet<>();
        for (UserAvailabilitySlot slot : currentSlots) {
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
        if (slotsByDay.isEmpty()) {
            return;
        }

        Locale locale = Locale.forLanguageTag(settings.language_id());
        LocalDate firstDay = slotsByDay.keySet().stream().min(LocalDate::compareTo).orElseThrow();
        LocalDate firstWeek = firstDay.minusDays(firstDay.getDayOfWeek().getValue() - 1L);
        DateTimeFormatter weekdayFormatter = DateTimeFormatter.ofPattern("EEE", locale);
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", locale);
        Map<Integer, Integer> weekdayColumns = new HashMap<>();
        slotsCalendarGrid.getColumnConstraints().clear();
        int columnIndex = 0;
        for (int weekday : activeWeekdays) {
            weekdayColumns.put(weekday, columnIndex);
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(100.0 / activeWeekdays.size());
            column.setHgrow(Priority.ALWAYS);
            slotsCalendarGrid.getColumnConstraints().add(column);

            Label weekdayLabel = new Label(firstWeek.plusDays(weekday - 1L)
                    .format(weekdayFormatter).toUpperCase(locale));
            weekdayLabel.setMaxWidth(Double.MAX_VALUE);
            weekdayLabel.setWrapText(true);
            weekdayLabel.setStyle("-fx-font-weight: bold; -fx-padding: 5 4 5 4;");
            slotsCalendarGrid.add(weekdayLabel, columnIndex++, 0);
        }

        for (Map.Entry<LocalDate, List<UserAvailabilitySlot>> dayEntry : slotsByDay.entrySet()) {
            LocalDate day = dayEntry.getKey();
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
            for (UserAvailabilitySlot slot : dayEntry.getValue()) {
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
                slotLabel.setCursor(Cursor.HAND);
                slotLabel.setOnMouseClicked(event -> {
                    selectedSlot = slot;
                    refreshSlotsCalendar();
                });
                dayCell.getChildren().add(slotLabel);
            }
            slotsCalendarGrid.add(dayCell, column, row);
        }
    }

    @FXML
    private void handleRemoveSelectedSlot() {
        if (user == null || slotsCalendarGrid == null) {
            return;
        }
        if (selectedSlot == null) {
            statusLabel.setText(SettingsPresentation.text(settings.language_id(), "home.selectSlotToRemove"));
            return;
        }
        UserAvailabilitySlot slot = selectedSlot;
        try {
            SLOT_DAO.deleteById(slot.slot_id());
            statusLabel.setText("");
            selectedSlot = null;
            refreshSlots();
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Could not delete slot", e);
            statusLabel.setText(SettingsPresentation.text(settings.language_id(), "home.removeSlotFailed"));
        }
    }

    @FXML
    private void handleOpenSettings() {
        if (user == null) {
            statusLabel.setText(SettingsPresentation.text("sk", "home.notLoggedIn"));
            return;
        }

        Stage stage = (Stage) settingsIcon.getScene().getWindow();
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/sk/upjs/edo/Settings.fxml"));
            Parent settingsRoot = loader.load();
            SettingsController controller = loader.getController();
            controller.setUser(user);
            controller.setOnBack(() -> openHome(stage));
            stage.setScene(new Scene(settingsRoot));
            controller.applyPreferences();
            statusLabel.setText("");
        } catch (IOException | RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Nepodarilo sa otvoriť nastavenia", e);
            Throwable cause = e;
            while (cause.getCause() != null) {
                cause = cause.getCause();
            }
            String causeMessage = cause.getMessage();
            statusLabel.setText(SettingsPresentation.text(settings.language_id(), "home.settingsOpenFailed")
                    + (causeMessage == null ? "." : ": " + causeMessage));
        }
    }

    private void openHome(Stage stage) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/sk/upjs/edo/HomeScreen.fxml"));
            Parent homeRoot = loader.load();
            HomeScreenController controller = loader.getController();
            controller.setUser(user);
            stage.setScene(new Scene(homeRoot));
            EdoApp.applyWindowIcon(stage);
            controller.applyPreferences();
        } catch (IOException e) {
            statusLabel.setText(SettingsPresentation.text(settings.language_id(), "home.backFailed"));
        }
    }
}