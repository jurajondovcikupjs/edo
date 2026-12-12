package sk.upjs.edo.controllers;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import sk.upjs.edo.Factory;
import sk.upjs.edo.meetup.ScheduledMeeting;
import sk.upjs.edo.meetup.ScheduledMeetingDao;
import sk.upjs.edo.settings.SettingsPresentation;
import sk.upjs.edo.users.User;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ScheduledMeetingsController {

    private static final Logger LOGGER = Logger.getLogger(ScheduledMeetingsController.class.getName());

    @FXML
    private Label titleLabel;

    @FXML
    private VBox meetingsContainer;

    @FXML
    private Label statusLabel;

    private final ScheduledMeetingDao scheduledMeetingDao = Factory.INSTANCE.getScheduledMeetingDao();
    private User user;
    private String languageCode = "sk";
    private Runnable onChanged;

    @FXML
    private void initialize() {
        statusLabel.getStyleClass().add("status-label");
    }

    public void setUser(User user, String languageCode, Runnable onChanged) {
        this.user = user;
        this.languageCode = languageCode == null ? "sk" : languageCode;
        this.onChanged = onChanged;
        titleLabel.setText(text("meetups.title"));
        loadMeetings();
    }

    private void loadMeetings() {
        meetingsContainer.getChildren().clear();
        try {
            List<ScheduledMeeting> meetings = scheduledMeetingDao.findForUser(user.user_id());
            if (meetings.isEmpty()) {
                meetingsContainer.getChildren().add(new Label(text("meetups.noMeetings")));
                statusLabel.setText("");
                return;
            }
            meetings.forEach(this::addMeeting);
            statusLabel.setText("");
        } catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "Could not load scheduled meetings", e);
            meetingsContainer.getChildren().add(new Label(text("meetups.loadFailed")));
        }
    }

    private void addMeeting(ScheduledMeeting meeting) {
        boolean outgoing = meeting.requester_id().equals(user.user_id());
        String otherUsername = outgoing ? meeting.invitee_username() : meeting.requester_username();
        String dateTime = meeting.start_time().format(DateTimeFormatter.ofPattern("d MMM yyyy HH:mm",
                Locale.forLanguageTag(languageCode)));
        String messageKey = switch (meeting.status()) {
            case "PENDING" -> outgoing ? "meetups.outgoing" : "meetups.incoming";
            case "CONFIRMED" -> "meetups.confirmed";
            default -> "meetups.confirmed";
        };
        Label description = new Label(text(messageKey).formatted(otherUsername, dateTime,
                meeting.duration_minutes()));
        description.setWrapText(true);
        HBox.setHgrow(description, Priority.ALWAYS);
        HBox row = new HBox(10);
        row.setStyle("-fx-alignment: center-left; -fx-padding: 8 0 8 0;");
        row.getChildren().add(description);

        if (meeting.status().equals("PENDING") && !outgoing) {
            if (meeting.start_time().isAfter(LocalDateTime.now())) {
                row.getChildren().add(actionButton("meetups.accept", () -> accept(meeting)));
            }
            row.getChildren().add(actionButton("meetups.decline", () -> decline(meeting)));
        }
        if (meeting.status().equals("PENDING") || meeting.status().equals("CONFIRMED")) {
            row.getChildren().add(actionButton("meetups.cancel", () -> cancel(meeting)));
        }
        meetingsContainer.getChildren().add(row);
    }

    private Button actionButton(String key, Runnable action) {
        Button button = new Button(text(key));
        button.getStyleClass().add("secondary");
        button.setOnAction(event -> action.run());
        return button;
    }

    private void accept(ScheduledMeeting meeting) {
        updateMeeting(() -> scheduledMeetingDao.accept(meeting.meetup_id(), user.user_id()));
    }

    private void decline(ScheduledMeeting meeting) {
        updateMeeting(() -> scheduledMeetingDao.decline(meeting.meetup_id(), user.user_id()));
    }

    private void cancel(ScheduledMeeting meeting) {
        updateMeeting(() -> scheduledMeetingDao.cancel(meeting.meetup_id(), user.user_id()));
    }

    private void updateMeeting(MeetingAction action) {
        try {
            action.run();
            if (onChanged != null) {
                onChanged.run();
            }
            loadMeetings();
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Could not update scheduled meeting", e);
            statusLabel.setText(text("meetups.actionFailed"));
        }
    }

    private String text(String key) {
        return SettingsPresentation.text(languageCode, key);
    }

    @FunctionalInterface
    private interface MeetingAction {
        ScheduledMeeting run() throws Exception;
    }
}