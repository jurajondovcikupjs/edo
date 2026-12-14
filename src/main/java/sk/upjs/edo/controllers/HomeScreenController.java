package sk.upjs.edo.controllers;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.GridPane;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import javafx.util.Duration;
import org.kordamp.ikonli.javafx.FontIcon;
import org.springframework.dao.EmptyResultDataAccessException;
import sk.upjs.edo.EdoApp;
import sk.upjs.edo.Factory;
import sk.upjs.edo.availability.AvailabilityCalendar;
import sk.upjs.edo.availability.AvailabilityCalendarEvent;
import sk.upjs.edo.availability.AvailabilityDraft;
import sk.upjs.edo.availability.AvailabilitySlotEditorDialog;
import sk.upjs.edo.availability.AvailabilitySlotsController;
import sk.upjs.edo.availability.IcsCalendarExporter;
import sk.upjs.edo.availability.UserAvailabilitySlot;
import sk.upjs.edo.availability.UserAvailabilitySlotDao;
import sk.upjs.edo.meetup.ScheduledMeeting;
import sk.upjs.edo.meetup.ScheduledMeetingDao;
import sk.upjs.edo.settings.Settings;
import sk.upjs.edo.settings.SettingsDao;
import sk.upjs.edo.settings.SettingsPresentation;
import sk.upjs.edo.users.GroupDao;
import sk.upjs.edo.users.User;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

public class HomeScreenController {

    private static final Logger LOGGER = Logger.getLogger(HomeScreenController.class.getName());
    private static final DateTimeFormatter CLOCK_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final SettingsDao SETTINGS_DAO = Factory.INSTANCE.getSettingsDao();
    private static final UserAvailabilitySlotDao SLOT_DAO = Factory.INSTANCE.getUserAvailabilitySlotDao();
    private static final ScheduledMeetingDao MEETING_DAO = Factory.INSTANCE.getScheduledMeetingDao();
    private static final GroupDao GROUP_DAO = Factory.INSTANCE.getGroupDao();
    public Button settingsButton;

    @FXML
    private Label homeTitle;

    @FXML
    private Label welcomeLabel;

    @FXML
    private Label clockLabel;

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
    private Button meetingsButton;

    @FXML
    private Button logoutButton;

    @FXML
    private Button removeSlotButton;

    @FXML
    private Button exportCalendarButton;

    private User user;
    private Settings settings;
    private final ArrayList<UserAvailabilitySlot> currentSlots = new ArrayList<>();
    private List<ScheduledMeeting> currentMeetings = List.of();
    private List<AvailabilityCalendarEvent> currentGroupAvailabilityEvents = List.of();
    private UserAvailabilitySlot selectedSlot;
    private Timeline clockTimeline;

    @FXML
    private void initialize() {
        clockTimeline = new Timeline(new KeyFrame(Duration.seconds(1), event -> updateClock()));
        clockTimeline.setCycleCount(Animation.INDEFINITE);
        clockLabel.sceneProperty().addListener((observable, oldScene, scene) -> {
            if (scene == null) {
                clockTimeline.stop();
                return;
            }
            scene.windowProperty().addListener((windowObservable, oldWindow, window) -> {
                if (window != null) {
                    window.addEventHandler(WindowEvent.WINDOW_HIDDEN, event -> clockTimeline.stop());
                }
            });
        });
        updateClock();
        clockTimeline.play();
        statusLabel.getStyleClass().add("status-label");
        if (availabilityButton != null) {
            availabilityButton.getStyleClass().add("primary");
        }
        if (removeSlotButton != null) {
            removeSlotButton.getStyleClass().add("secondary");
            removeSlotButton.setDisable(true);
        }
        if (exportCalendarButton != null) {
            exportCalendarButton.getStyleClass().add("secondary");
        }
        if (logoutButton != null) {
            logoutButton.getStyleClass().add("secondary");
        }
        if (meetingsButton != null) {
            meetingsButton.getStyleClass().add("secondary");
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
        SettingsPresentation.apply(settingsButton.getScene(), settings);
        if (settingsButton.getScene() != null
                && settingsButton.getScene().getWindow() instanceof Stage stage) {
            stage.setTitle(SettingsPresentation.text(settings.language_id(), "home.title"));
            stage.setMinWidth(900);
            stage.setMinHeight(600);
            stage.setWidth(1100);
            stage.setHeight(700);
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
        return new Settings(user.user_id(), SettingsPresentation.systemLanguageCode(), "system", "blue", true);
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
        if (exportCalendarButton != null) {
            exportCalendarButton.setText(SettingsPresentation.text(language, "home.exportCalendar"));
        }
        if (friendsButton != null) {
            friendsButton.setText(SettingsPresentation.text(language, "home.friends"));
        }
        if (meetingsButton != null) {
            meetingsButton.setText(SettingsPresentation.text(language, "home.meetingsButton"));
        }
        if (settingsButton != null) {
            settingsButton.setText(SettingsPresentation.text(language, "home.settings"));
        }
        if (logoutButton != null) {
            logoutButton.setText(SettingsPresentation.text(language, "auth.logout"));
        }
        if (slotsHeaderLabel != null) {
            slotsHeaderLabel.setText(SettingsPresentation.text(language, "home.slotsHeader"));
        }
    }

    private void updateClock() {
        clockLabel.setText(LocalTime.now().format(CLOCK_FORMAT));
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
            dialog.initOwner(settingsButton.getScene().getWindow());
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
            dialog.setMinWidth(900);
            dialog.setMinHeight(600);
            dialog.setWidth(1100);
            dialog.setHeight(700);
            SettingsPresentation.apply(dialog.getScene(), settings);
            EdoApp.applyWindowIcon(dialog);
            dialog.showAndWait();
            refreshSlots();
        } catch (IOException | RuntimeException e) {
            LOGGER.log(Level.WARNING, "Could not open friends window", e);
            statusLabel.setText(SettingsPresentation.text(settings.language_id(), "friends.openFailed"));
        }
    }

    @FXML
    private void handleOpenMeetings() {
        if (user == null) {
            statusLabel.setText(SettingsPresentation.text("sk", "home.notLoggedIn"));
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/sk/upjs/edo/ScheduledMeetings.fxml"));
            Parent root = loader.load();
            ScheduledMeetingsController controller = loader.getController();
            controller.setUser(user, settings.language_id(), this::refreshSlots);

            Stage dialog = new Stage();
            dialog.initOwner(meetingsButton.getScene().getWindow());
            dialog.setTitle(SettingsPresentation.text(settings.language_id(), "meetups.title"));
            dialog.setScene(new Scene(root));
            SettingsPresentation.apply(dialog.getScene(), settings);
            EdoApp.applyWindowIcon(dialog);
            dialog.showAndWait();
            refreshSlots();
        } catch (IOException | RuntimeException e) {
            LOGGER.log(Level.WARNING, "Could not open scheduled meetings", e);
            statusLabel.setText(SettingsPresentation.text(settings.language_id(), "meetups.loadFailed"));
        }
    }

    @FXML
    private void handleLogout() {
        if (user == null || logoutButton.getScene() == null) {
            return;
        }
        try {
            EdoApp.showLoginScreen((Stage) logoutButton.getScene().getWindow(), settings.language_id());
            user = null;
            settings = null;
            currentSlots.clear();
            currentMeetings = List.of();
            currentGroupAvailabilityEvents = List.of();
            selectedSlot = null;
        } catch (IOException | RuntimeException e) {
            LOGGER.log(Level.WARNING, "Could not return to login screen", e);
            statusLabel.setText(SettingsPresentation.text(settings.language_id(), "auth.logoutFailed"));
        }
    }

    private void onSlotsConfirmed(List<AvailabilityDraft> drafts) {
        refreshSlots();
    }

    private void refreshSlots() {
        if (user == null || slotsCalendarGrid == null) {
            return;
        }
        boolean slotsLoadFailed = false;
        boolean meetingsLoadFailed = false;
        boolean groupSlotsLoadFailed = false;
        try {
            List<UserAvailabilitySlot> slotList = SLOT_DAO.findByUserId(user.user_id());
            currentSlots.clear();
            currentSlots.addAll(slotList);
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Could not load slots", e);
            currentSlots.clear();
            slotsLoadFailed = true;
        }
        try {
            List<AvailabilityCalendarEvent> groupEvents = new ArrayList<>();
            for (User group : GROUP_DAO.findGroupsForMember(user.user_id())) {
                String label = SettingsPresentation.text(settings.language_id(), "home.groupAvailability")
                        .formatted(group.name());
                for (UserAvailabilitySlot slot : SLOT_DAO.findByUserId(group.user_id())) {
                    groupEvents.add(new AvailabilityCalendarEvent(slot.start_time(), slot.end_time(), label));
                }
            }
            currentGroupAvailabilityEvents = List.copyOf(groupEvents);
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Could not load group availability", e);
            currentGroupAvailabilityEvents = List.of();
            groupSlotsLoadFailed = true;
        }
        try {
            currentMeetings = MEETING_DAO.findForUser(user.user_id());
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Could not load calendar meetups", e);
            currentMeetings = List.of();
            meetingsLoadFailed = true;
        }
        refreshSlotsCalendar();
        if (slotsLoadFailed) {
            statusLabel.setText(SettingsPresentation.text(settings.language_id(), "home.slotsLoadFailed"));
        } else if (meetingsLoadFailed) {
            statusLabel.setText(SettingsPresentation.text(settings.language_id(), "home.calendarMeetingsLoadFailed"));
        } else if (groupSlotsLoadFailed) {
            statusLabel.setText(SettingsPresentation.text(settings.language_id(), "home.groupSlotsLoadFailed"));
        }
    }

    private void refreshSlotsCalendar() {
        if (selectedSlot != null && !currentSlots.contains(selectedSlot)) {
            selectedSlot = null;
        }
        removeSlotButton.setDisable(selectedSlot == null);
        List<AvailabilityCalendarEvent> events = new ArrayList<>(currentGroupAvailabilityEvents);
        events.addAll(currentMeetings.stream()
                .filter(meeting -> meeting.status().equals("CONFIRMED")
                        && meeting.end_time().isAfter(java.time.LocalDateTime.now()))
                .map(meeting -> new AvailabilityCalendarEvent(meeting.start_time(), meeting.end_time(),
                        SettingsPresentation.text(settings.language_id(), "meetups.calendarLabel")
                                .formatted(meeting.requester_id().equals(user.user_id())
                                        ? meeting.invitee_username() : meeting.requester_username())))
                .toList());
        AvailabilityCalendar.render(slotsCalendarGrid, currentSlots, settings.language_id(),
                SettingsPresentation.text(settings.language_id(), "home.noSlots"), selectedSlot,
                this::handleAvailabilitySlotClick, events);
    }

    @FXML
    private void handleExportCalendar() {
        if (user == null || slotsCalendarGrid == null) {
            return;
        }

        List<AvailabilityCalendarEvent> events = new ArrayList<>();
        currentSlots.stream()
                .filter(slot -> slot.start_time() != null && slot.end_time() != null
                        && slot.end_time().isAfter(slot.start_time()))
                .map(slot -> new AvailabilityCalendarEvent(slot.start_time(), slot.end_time(),
                        SettingsPresentation.text(settings.language_id(), "home.personalAvailability")
                                .formatted(slot.priority())))
                .forEach(events::add);
        events.addAll(currentGroupAvailabilityEvents);
        events.addAll(currentMeetings.stream()
                .filter(meeting -> meeting.status().equals("CONFIRMED")
                        && meeting.end_time().isAfter(java.time.LocalDateTime.now()))
                .map(meeting -> new AvailabilityCalendarEvent(meeting.start_time(), meeting.end_time(),
                        SettingsPresentation.text(settings.language_id(), "meetups.calendarLabel")
                                .formatted(meeting.requester_id().equals(user.user_id())
                                        ? meeting.invitee_username() : meeting.requester_username())))
                .toList());

        if (events.isEmpty()) {
            statusLabel.setText(SettingsPresentation.text(settings.language_id(), "home.exportCalendarEmpty"));
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle(SettingsPresentation.text(settings.language_id(), "home.exportCalendar"));
        chooser.setInitialFileName("calendar.ics");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("iCalendar (*.ics)", "*.ics"));
        File file = chooser.showSaveDialog(slotsCalendarGrid.getScene().getWindow());
        if (file == null) {
            return;
        }

        Path destination = Path.of(file.getAbsolutePath());
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".ics")) {
            destination = Path.of(file.getAbsolutePath() + ".ics");
        }

        try {
            IcsCalendarExporter.exportCalendarEvents(events, destination);
            statusLabel.setText(SettingsPresentation.text(settings.language_id(), "home.exportCalendarSuccess")
                    .formatted(events.size()));
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Could not export home calendar", e);
            statusLabel.setText(SettingsPresentation.text(settings.language_id(), "home.exportCalendarFailed"));
        }
    }

    private void handleAvailabilitySlotClick(UserAvailabilitySlot slot, MouseEvent event) {
        selectedSlot = slot;
        slotsCalendarGrid.lookupAll(".availability-calendar-slot-selected")
                .forEach(node -> node.getStyleClass().remove("availability-calendar-slot-selected"));
        if (event.getSource() instanceof Label slotLabel) {
            slotLabel.getStyleClass().add("availability-calendar-slot-selected");
        }
        removeSlotButton.setDisable(false);
        if (event.getClickCount() == 2) {
            showEditSlotDialog(slot);
        }
    }

    private void showEditSlotDialog(UserAvailabilitySlot slot) {
        AvailabilityDraft existing = new AvailabilityDraft(slot.start_time(), slot.end_time(), slot.priority());
        AvailabilitySlotEditorDialog.show(slotsCalendarGrid, settings.language_id(), existing,
                slot.start_time().toLocalDate(), null, null).ifPresent(updated -> {
            UserAvailabilitySlot changed = new UserAvailabilitySlot(slot.slot_id(), slot.user_id(),
                    slot.meeting_id(), updated.getStart(), updated.getEnd(), updated.getPriority(), slot.source());
            try {
                selectedSlot = SLOT_DAO.update(changed);
                statusLabel.setText("");
                refreshSlots();
            } catch (Exception e) {
                LOGGER.log(Level.WARNING, "Could not update slot", e);
                statusLabel.setText(SettingsPresentation.text(settings.language_id(), "home.updateSlotFailed"));
            }
        });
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

        Stage stage = (Stage) settingsButton.getScene().getWindow();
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