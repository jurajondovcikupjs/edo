package sk.upjs.edo.controllers;

import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Cursor;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.fxml.FXMLLoader;
import javafx.stage.Stage;
import org.kordamp.ikonli.javafx.FontIcon;
import sk.upjs.edo.EdoApp;
import sk.upjs.edo.Factory;
import sk.upjs.edo.availability.AvailabilityCalendar;
import sk.upjs.edo.availability.AvailabilitySlotsController;
import sk.upjs.edo.availability.UserAvailabilitySlot;
import sk.upjs.edo.availability.UserAvailabilitySlotDao;
import sk.upjs.edo.meetup.ScheduledMeetingDao;
import sk.upjs.edo.settings.SettingsPresentation;
import sk.upjs.edo.users.FriendDao;
import sk.upjs.edo.users.GroupDao;
import sk.upjs.edo.users.User;
import sk.upjs.edo.users.UserDao;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

public class FriendsController {

    private static final Logger LOGGER = Logger.getLogger(FriendsController.class.getName());

    @FXML
    private Label titleLabel;

    @FXML
    private Label usernameLabel;

    @FXML
    private TextField usernameSearchField;

    @FXML
    private Button searchButton;

    @FXML
    private Label friendsHeadingLabel;

    @FXML
    private VBox friendsContainer;

    @FXML
    private Label resultsHeadingLabel;

    @FXML
    private Button createGroupButton;

    @FXML
    private Label groupsHeadingLabel;

    @FXML
    private VBox groupsContainer;

    @FXML
    private VBox searchResultsContainer;

    @FXML
    private Label statusLabel;

    @FXML
    private Label searchHintLabel;

    @FXML
    private VBox searchWorkspace;

    @FXML
    private VBox slotWorkspace;

    @FXML
    private Label availabilityHeadingLabel;

    @FXML
    private Button backToSearchButton;

    @FXML
    private Button meetButton;

    @FXML
    private GridPane slotsCalendarGrid;

    private final UserDao userDao = Factory.INSTANCE.getUserDao();
    private final FriendDao friendDao = Factory.INSTANCE.getFriendDao();
    private final GroupDao groupDao = Factory.INSTANCE.getGroupDao();
    private final UserAvailabilitySlotDao slotDao = Factory.INSTANCE.getUserAvailabilitySlotDao();
    private final ScheduledMeetingDao scheduledMeetingDao = Factory.INSTANCE.getScheduledMeetingDao();
    private User user;
    private User availabilityUser;
    private UserAvailabilitySlot selectedAvailabilitySlot;
    private String languageCode = "sk";
    private Runnable onLogout;

    @FXML
    private void initialize() {
        // logoutButton.getStyleClass().add("secondary");
        meetButton.getStyleClass().add("primary");
        meetButton.setDisable(true);
    }

    public void setUser(User user, String languageCode) {
        this.user = user;
        this.languageCode = languageCode == null ? "sk" : languageCode;
        updateText();
        loadFriends();
        loadGroups();
    }

    private void updateText() {
        titleLabel.setText(text("friends.title"));
        usernameLabel.setText(text("friends.yourUsername").formatted(user.username()));
        usernameSearchField.setPromptText(text("friends.searchPrompt"));
        searchButton.setText(text("friends.searchButton"));
        friendsHeadingLabel.setText(text("friends.listHeading"));
        resultsHeadingLabel.setText(text("friends.resultsHeading"));
        configureIconButton(createGroupButton, text("groups.createButton"));
        groupsHeadingLabel.setText(text("groups.heading"));
        searchHintLabel.setText(text("friends.searchHint"));
        backToSearchButton.setText(text("friends.backToSearch"));
        meetButton.setText(text("friends.meetButton"));
        // logoutButton.setText(text("auth.logout"));
    }

    @FXML
    private void handleSearch() {
        if (user == null) {
            statusLabel.setText(text("friends.invalidUser"));
            return;
        }
        String query = usernameSearchField.getText();
        if (query == null || query.isBlank()) {
            searchResultsContainer.getChildren().clear();
            searchResultsContainer.getChildren().add(searchHintLabel);
            statusLabel.setText(text("friends.searchRequired"));
            return;
        }

        try {
            Set<Long> friendIds = new HashSet<>();
            friendDao.findFriends(user.user_id()).forEach(friend -> friendIds.add(friend.user_id()));
            List<User> matches = userDao.searchByUsername(query, user.user_id()).stream()
                    .filter(match -> !friendIds.contains(match.user_id()))
                    .toList();

            searchResultsContainer.getChildren().clear();
            if (matches.isEmpty()) {
                searchResultsContainer.getChildren().add(new Label(text("friends.noResults")));
            } else {
                matches.forEach(this::addSearchResult);
            }
            statusLabel.setText("");
        } catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "Could not search users", e);
            statusLabel.setText(text("friends.searchFailed"));
        }
    }

    private void addSearchResult(User match) {
        HBox row = new HBox(10);
        row.setStyle("-fx-alignment: center-left; -fx-padding: 6 0 6 0;");
        String groupTag = match.groupAccount() ? " · " + text("groups.tag") : "";
        Label identity = new Label("@" + match.username() + " · " + match.name() + groupTag);
        identity.setWrapText(true);
        HBox.setHgrow(identity, Priority.ALWAYS);
        Button addButton = createIconButton("fas-user-plus", text("friends.addButton"));
        addButton.setOnAction(event -> addFriend(match));
        row.getChildren().addAll(identity, addButton);
        searchResultsContainer.getChildren().add(row);
    }

    private void addFriend(User match) {
        try {
            boolean added = friendDao.addFriend(user.user_id(), match.user_id());
            loadFriends();
            handleSearch();
            statusLabel.setText(text(added ? "friends.added" : "friends.alreadyAdded"));
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Could not add friend", e);
            statusLabel.setText(text("friends.addFailed"));
        }
    }

    private void loadFriends() {
        friendsContainer.getChildren().clear();
        try {
            List<User> friends = friendDao.findFriends(user.user_id());
            if (friends.isEmpty()) {
                friendsContainer.getChildren().add(new Label(text("friends.noFriends")));
                return;
            }
            friends.forEach(friend -> friendsContainer.getChildren().add(createSelectableRow(friend)));
        } catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "Could not load friends", e);
            statusLabel.setText(text("friends.loadFailed"));
        }
    }

    @FXML
    private void handleCreateGroup() {
        if (user == null) {
            statusLabel.setText(text("friends.invalidUser"));
            return;
        }

        TextField nameField = new TextField();
        nameField.setPromptText(text("groups.namePrompt"));
        TextField usernameField = new TextField();
        usernameField.setPromptText(text("groups.usernamePrompt"));
        VBox memberChoices = new VBox(6);
        List<User> eligibleFriends;
        try {
            eligibleFriends = friendDao.findFriends(user.user_id()).stream()
                    .filter(friend -> !friend.groupAccount())
                    .toList();
        } catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "Could not load group member choices", e);
            statusLabel.setText(text("groups.createFailed"));
            return;
        }

        Map<CheckBox, User> memberOptions = new java.util.LinkedHashMap<>();
        if (eligibleFriends.isEmpty()) {
            memberChoices.getChildren().add(new Label(text("groups.noFriendsToAdd")));
        } else {
            eligibleFriends.forEach(friend -> {
                CheckBox member = new CheckBox("@" + friend.username() + " · " + friend.name());
                memberOptions.put(member, friend);
                memberChoices.getChildren().add(member);
            });
        }

        VBox content = new VBox(10, new Label(text("groups.nameLabel")), nameField,
                new Label(text("groups.usernameLabel")), usernameField,
                new Label(text("groups.membersLabel")), memberChoices);
        content.setPadding(new Insets(12));
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(text("groups.createTitle"));
        if (statusLabel.getScene() != null) {
            var ownerScene = statusLabel.getScene();
            dialog.initOwner(ownerScene.getWindow());
            dialog.getDialogPane().getStyleClass().addAll(ownerScene.getRoot().getStyleClass());
            dialog.getDialogPane().getStylesheets().setAll(ownerScene.getStylesheets());
        }
        ButtonType createType = new ButtonType(text("groups.createButton"), ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(createType, ButtonType.CANCEL);
        dialog.getDialogPane().setContent(content);
        ((Button) dialog.getDialogPane().lookupButton(createType)).getStyleClass().add("primary");
        ((Button) dialog.getDialogPane().lookupButton(ButtonType.CANCEL)).getStyleClass().add("secondary");

        if (dialog.showAndWait().filter(createType::equals).isEmpty()) {
            return;
        }

        List<Long> selectedMembers = memberOptions.entrySet().stream()
                .filter(entry -> entry.getKey().isSelected())
                .map(entry -> entry.getValue().user_id())
                .toList();
        try {
            groupDao.createGroup(nameField.getText(), usernameField.getText(), user.user_id(), selectedMembers);
            loadGroups();
            statusLabel.setText(text("groups.created"));
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Could not create group", e);
            statusLabel.setText(text("groups.createFailed"));
        }
    }

    private void loadGroups() {
        groupsContainer.getChildren().clear();
        try {
            List<User> groups = groupDao.findGroupsForMember(user.user_id());
            if (groups.isEmpty()) {
                groupsContainer.getChildren().add(new Label(text("groups.none")));
                return;
            }
            groups.forEach(group -> {
                HBox row = new HBox(10);
                row.setStyle("-fx-alignment: center-left; -fx-padding: 6 0 6 0;");
                Label identity = new Label("@" + group.username() + " · " + group.name());
                identity.setWrapText(true);
                HBox.setHgrow(identity, Priority.ALWAYS);
                row.getChildren().add(identity);
                makeSelectable(row, group);
                Button scheduleButton = createIconButton("fas-calendar-plus", text("groups.scheduleButton"));
                scheduleButton.setOnAction(event -> scheduleForGroup(group));
                Button manageMembersButton = createIconButton("fas-users", text("groups.manageMembers"));
                manageMembersButton.setOnAction(event -> manageGroupMembers(group));
                row.getChildren().addAll(scheduleButton, manageMembersButton);
                if (user.user_id().equals(groupDao.findCreatorId(group.user_id()))) {
                    Button deleteGroupButton = createIconButton("fas-trash", text("groups.deleteButton"));
                    deleteGroupButton.setOnAction(event -> deleteGroup(group));
                    row.getChildren().add(deleteGroupButton);
                }
                groupsContainer.getChildren().add(row);
            });
        } catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "Could not load groups", e);
            statusLabel.setText(text("groups.loadFailed"));
        }
    }

    private HBox createSelectableRow(User selectableUser) {
        String groupTag = selectableUser.groupAccount() ? " · " + text("groups.tag") : "";
        Label identity = new Label("@" + selectableUser.username()
                + " · " + selectableUser.name() + groupTag);
        identity.setWrapText(true);
        HBox row = new HBox(10, identity);
        row.setStyle("-fx-alignment: center-left; -fx-padding: 6 0 6 0;");
        HBox.setHgrow(identity, Priority.ALWAYS);
        makeSelectable(row, selectableUser);
        Button removeButton = createIconButton("fas-user-minus", text("friends.removeButton"));
        removeButton.setOnAction(event -> removeFriend(selectableUser));
        row.getChildren().add(removeButton);
        return row;
    }

    private void removeFriend(User friend) {
        String username = friend.username();
        if (!confirmAction(text("friends.removeTitle"),
                text("friends.removeConfirm").formatted(username), text("friends.removeButton"))) {
            return;
        }
        try {
            boolean removed = friendDao.removeFriend(user.user_id(), friend.user_id());
            loadFriends();
            if (usernameSearchField.getText() != null && !usernameSearchField.getText().isBlank()) {
                handleSearch();
            }
            statusLabel.setText(text(removed ? "friends.removed" : "friends.removeFailed"));
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Could not remove friend", e);
            statusLabel.setText(text("friends.removeFailed"));
        }
    }

    private void manageGroupMembers(User group) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(text("groups.manageMembersTitle").formatted(group.name()));
        prepareDialog(dialog);
        ButtonType closeButton = new ButtonType(text("groups.close"), ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().add(closeButton);

        VBox membersList = new VBox(6);
        VBox friendsList = new VBox(6);
        VBox content = new VBox(10,
                new Label(text("groups.membersHeading")), membersList,
                new Label(text("groups.addMembersHeading")), friendsList);
        content.setPadding(new Insets(12));
        dialog.getDialogPane().setContent(content);
        refreshGroupMemberDialog(group, membersList, friendsList, dialog);
        dialog.showAndWait();
        loadGroups();
    }

    private void refreshGroupMemberDialog(User group, VBox membersList, VBox friendsList,
                                          Dialog<ButtonType> dialog) {
        membersList.getChildren().clear();
        friendsList.getChildren().clear();
        try {
            List<User> members = groupDao.findMembersByGroupId(group.user_id());
            if (members.isEmpty()) {
                membersList.getChildren().add(new Label(text("groups.noMembers")));
            }
            Set<Long> memberIds = new HashSet<>();
            members.forEach(member -> memberIds.add(member.user_id()));
            members.forEach(member -> {
                HBox row = new HBox(8);
                Label identity = new Label("@" + member.username() + " · " + member.name());
                identity.setWrapText(true);
                HBox.setHgrow(identity, Priority.ALWAYS);
                row.getChildren().add(identity);
                if (member.user_id().equals(user.user_id())) {
                    Button removeButton = createIconButton("fas-user-minus", text("groups.removeMember"));
                    removeButton.setOnAction(event -> removeGroupMember(group, member, membersList, friendsList, dialog));
                    row.getChildren().add(removeButton);
                }
                membersList.getChildren().add(row);
            });

            List<User> eligibleFriends = new ArrayList<>(friendDao.findFriends(user.user_id()).stream()
                    .filter(friend -> !friend.groupAccount() && !memberIds.contains(friend.user_id()))
                    .toList());
            Long creatorId = groupDao.findCreatorId(group.user_id());
            if (user.user_id().equals(creatorId) && !memberIds.contains(user.user_id())) {
                eligibleFriends.add(user);
            }
            if (eligibleFriends.isEmpty()) {
                friendsList.getChildren().add(new Label(text("groups.noFriendsAvailable")));
            } else {
                eligibleFriends.forEach(friend -> {
                    HBox row = new HBox(8);
                    Label identity = new Label("@" + friend.username() + " · " + friend.name());
                    identity.setWrapText(true);
                    HBox.setHgrow(identity, Priority.ALWAYS);
                    Button addButton = createIconButton("fas-user-plus", text("groups.addMember"));
                    addButton.setOnAction(event -> addGroupMember(group, friend, membersList, friendsList, dialog));
                    row.getChildren().addAll(identity, addButton);
                    friendsList.getChildren().add(row);
                });
            }
        } catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "Could not load group members", e);
            membersList.getChildren().setAll(new Label(text("groups.memberActionFailed")));
        }
    }

    private void addGroupMember(User group, User member, VBox membersList, VBox friendsList,
                                Dialog<ButtonType> dialog) {
        try {
            boolean added = groupDao.addMember(group.user_id(), user.user_id(), member.user_id());
            statusLabel.setText(text(added ? "groups.memberAdded" : "groups.memberActionFailed"));
            loadGroups();
            refreshGroupMemberDialog(group, membersList, friendsList, dialog);
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Could not add group member", e);
            statusLabel.setText(text("groups.memberActionFailed"));
        }
    }

    private void removeGroupMember(User group, User member, VBox membersList, VBox friendsList,
                                   Dialog<ButtonType> dialog) {
        String username = member.username();
        if (!confirmAction(text("groups.manageMembers"),
                text("groups.removeMemberConfirm").formatted(username), text("groups.removeMember"))) {
            return;
        }
        try {
            boolean removed = groupDao.removeMember(group.user_id(), user.user_id(), member.user_id());
            if (!removed) {
                statusLabel.setText(text("groups.memberActionFailed"));
                return;
            }
            loadGroups();
            if (groupDao.findMembersByGroupId(group.user_id()).isEmpty()) {
                statusLabel.setText(text("groups.deleted"));
                dialog.close();
                return;
            }
            statusLabel.setText(text("groups.memberRemoved"));
            refreshGroupMemberDialog(group, membersList, friendsList, dialog);
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Could not remove group member", e);
            statusLabel.setText(text("groups.memberActionFailed"));
        }
    }

    private void deleteGroup(User group) {
        if (!confirmAction(text("groups.deleteTitle"),
                text("groups.deleteConfirm").formatted(group.name()), text("groups.deleteButton"))) {
            return;
        }
        try {
            groupDao.deleteGroup(group.user_id(), user.user_id());
            loadGroups();
            statusLabel.setText(text("groups.deleted"));
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Could not delete group", e);
            statusLabel.setText(text("groups.deleteFailed"));
        }
    }

    private boolean confirmAction(String title, String message, String actionLabel) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(title);
        prepareDialog(dialog);
        ButtonType actionButton = new ButtonType(actionLabel, ButtonBar.ButtonData.OK_DONE);
        ButtonType cancelButton = new ButtonType(text("groups.close"), ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().addAll(actionButton, cancelButton);
        Label messageLabel = new Label(message);
        messageLabel.setWrapText(true);
        dialog.getDialogPane().setContent(messageLabel);
        return dialog.showAndWait().filter(actionButton::equals).isPresent();
    }

    private void prepareDialog(Dialog<?> dialog) {
        if (statusLabel.getScene() != null) {
            Scene ownerScene = statusLabel.getScene();
            dialog.initOwner(ownerScene.getWindow());
            dialog.getDialogPane().getStyleClass().addAll(ownerScene.getRoot().getStyleClass());
            dialog.getDialogPane().getStylesheets().setAll(ownerScene.getStylesheets());
        }
    }

    private void makeSelectable(HBox row, User selectableUser) {
        row.setStyle("-fx-alignment: center-left; -fx-padding: 6 0 6 0;");
        row.setCursor(Cursor.HAND);
        row.setOnMouseClicked(event -> handleUserDoubleClick(event, selectableUser));
        row.setOnMouseEntered(event -> row.setStyle(
                "-fx-alignment: center-left; -fx-padding: 6 0 6 0; -fx-background-color: -fx-control-inner-background-alt;"));
        row.setOnMouseExited(event -> row.setStyle("-fx-alignment: center-left; -fx-padding: 6 0 6 0;"));
    }

    private void handleUserDoubleClick(MouseEvent event, User selectableUser) {
        if (event.getClickCount() == 2) {
            showAvailability(selectableUser);
        }
    }

    private void showAvailability(User selectableUser) {
        availabilityUser = selectableUser;
        selectedAvailabilitySlot = null;
        meetButton.setDisable(selectableUser.groupAccount());
        searchWorkspace.setVisible(false);
        searchWorkspace.setManaged(false);
        slotWorkspace.setVisible(true);
        slotWorkspace.setManaged(true);
        availabilityHeadingLabel.setText(text("friends.availabilityTitle")
                .formatted("@" + selectableUser.username()));
        statusLabel.setText("");
        try {
            List<UserAvailabilitySlot> slots = slotDao.findByUserId(selectableUser.user_id());
            AvailabilityCalendar.render(slotsCalendarGrid, slots, languageCode,
                    text("friends.noAvailableSlots"), selectedAvailabilitySlot, this::selectAvailabilitySlot);
        } catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "Could not load availability for " + selectableUser.username(), e);
            AvailabilityCalendar.render(slotsCalendarGrid, List.of(), languageCode,
                    text("friends.noAvailableSlots"), null, null);
            statusLabel.setText(text("friends.slotsLoadFailed"));
        }
    }

    private void selectAvailabilitySlot(UserAvailabilitySlot slot, MouseEvent event) {
        selectedAvailabilitySlot = slot;
        meetButton.setDisable(availabilityUser == null || availabilityUser.groupAccount());
        try {
            List<UserAvailabilitySlot> slots = slotDao.findByUserId(availabilityUser.user_id());
            AvailabilityCalendar.render(slotsCalendarGrid, slots, languageCode,
                    text("friends.noAvailableSlots"), selectedAvailabilitySlot, this::selectAvailabilitySlot);
        } catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "Could not refresh availability selection", e);
            statusLabel.setText(text("friends.slotsLoadFailed"));
        }
    }

    @FXML
    private void handleMeet() {
        if (user == null || availabilityUser == null || availabilityUser.groupAccount()) {
            return;
        }
        LocalDateTime defaultStart = selectedAvailabilitySlot == null
                ? LocalDateTime.now().withSecond(0).withNano(0).plusHours(1)
                : selectedAvailabilitySlot.start_time();
        int defaultDurationMinutes = selectedAvailabilitySlot == null
                ? 60
                : (int) Duration.between(selectedAvailabilitySlot.start_time(),
                selectedAvailabilitySlot.end_time()).toMinutes();
        DatePicker datePicker = new DatePicker(defaultStart.toLocalDate());
        TextField startTimeField = new TextField(defaultStart.toLocalTime()
                .format(DateTimeFormatter.ofPattern("HH:mm")));
        TextField durationField = new TextField(Integer.toString(defaultDurationMinutes));
        VBox content = new VBox(10,
                new Label(text("meetups.requestHint")),
                new Label(text("meetups.startDate")), datePicker,
                new Label(text("meetups.startTime")), startTimeField,
                new Label(text("meetups.duration")), durationField);
        content.setPadding(new Insets(12));

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(text("meetups.requestTitle"));
        if (statusLabel.getScene() != null) {
            Scene ownerScene = statusLabel.getScene();
            dialog.initOwner(ownerScene.getWindow());
            dialog.getDialogPane().getStyleClass().addAll(ownerScene.getRoot().getStyleClass());
            dialog.getDialogPane().getStylesheets().setAll(ownerScene.getStylesheets());
        }
        ButtonType sendType = new ButtonType(text("meetups.send"), ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(sendType, ButtonType.CANCEL);
        dialog.getDialogPane().setContent(content);
        ((Button) dialog.getDialogPane().lookupButton(sendType)).getStyleClass().add("primary");
        ((Button) dialog.getDialogPane().lookupButton(ButtonType.CANCEL)).getStyleClass().add("secondary");
        if (dialog.showAndWait().filter(sendType::equals).isEmpty()) {
            return;
        }

        try {
            if (datePicker.getValue() == null) {
                statusLabel.setText(text("meetups.invalidTime"));
                return;
            }
            LocalDateTime start = LocalDateTime.of(datePicker.getValue(),
                    LocalTime.parse(startTimeField.getText().trim()));
            int durationMinutes = Integer.parseInt(durationField.getText().trim());
            if (!start.isAfter(LocalDateTime.now()) || durationMinutes < 1 || durationMinutes > 1440) {
                statusLabel.setText(text("meetups.invalidTime"));
                return;
            }
            scheduledMeetingDao.request(user.user_id(), availabilityUser.user_id(), start, durationMinutes);
            statusLabel.setText(text("meetups.sent"));
        } catch (java.time.DateTimeException | NumberFormatException e) {
            statusLabel.setText(text("meetups.invalidTime"));
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Could not send meeting request", e);
            statusLabel.setText(text("meetups.actionFailed"));
        }
    }

    @FXML
    private void handleBackToSearch() {
        slotWorkspace.setVisible(false);
        slotWorkspace.setManaged(false);
        searchWorkspace.setVisible(true);
        searchWorkspace.setManaged(true);
        statusLabel.setText("");
    }

    private void scheduleForGroup(User group) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/sk/upjs/edo/AvailabilitySlots.fxml"));
            Parent root = loader.load();
            AvailabilitySlotsController controller = loader.getController();
            controller.setUser(group, user);
            controller.setLanguageCode(languageCode);

            Stage dialog = new Stage();
            dialog.initOwner(statusLabel.getScene().getWindow());
            dialog.setTitle(text("groups.scheduleTitle").formatted(group.name()));
            dialog.setScene(new Scene(root));
            SettingsPresentation.apply(dialog.getScene(), Factory.INSTANCE.getSettingsDao()
                    .loadSettings(user.user_id()));
            EdoApp.applyWindowIcon(dialog);
            dialog.showAndWait();
        } catch (IOException | RuntimeException | java.sql.SQLException e) {
            LOGGER.log(Level.WARNING, "Could not open group availability", e);
            statusLabel.setText(text("groups.scheduleFailed"));
        }
    }

    private String text(String key) {
        return SettingsPresentation.text(languageCode, key);
    }

    private Button createIconButton(String iconLiteral, String label) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/sk/upjs/edo/FriendsActionButton.fxml"));
            Button button = loader.load();
            FontIcon icon = (FontIcon) loader.getNamespace().get("icon");
            icon.setIconLiteral(iconLiteral);
            configureIconButton(button, label);
            return button;
        } catch (IOException e) {
            throw new IllegalStateException("Could not load friend action button", e);
        }
    }

    private void configureIconButton(Button button, String label) {
        button.setText("");
        button.setAccessibleText(label);
        button.setTooltip(new Tooltip(label));
    }
}