package sk.upjs.edo.controllers;

import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.fxml.FXMLLoader;
import javafx.stage.Stage;
import sk.upjs.edo.EdoApp;
import sk.upjs.edo.Factory;
import sk.upjs.edo.availability.AvailabilitySlotsController;
import sk.upjs.edo.settings.SettingsPresentation;
import sk.upjs.edo.users.FriendDao;
import sk.upjs.edo.users.GroupDao;
import sk.upjs.edo.users.User;
import sk.upjs.edo.users.UserDao;

import java.io.IOException;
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

    private final UserDao userDao = Factory.INSTANCE.getUserDao();
    private final FriendDao friendDao = Factory.INSTANCE.getFriendDao();
    private final GroupDao groupDao = Factory.INSTANCE.getGroupDao();
    private User user;
    private String languageCode = "sk";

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
        createGroupButton.setText(text("groups.createButton"));
        groupsHeadingLabel.setText(text("groups.heading"));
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
        Button addButton = new Button(text("friends.addButton"));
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
            friends.forEach(friend -> {
                String groupTag = friend.groupAccount() ? " · " + text("groups.tag") : "";
                friendsContainer.getChildren().add(new Label("@" + friend.username()
                        + " · " + friend.name() + groupTag));
            });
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
            dialog.initOwner(statusLabel.getScene().getWindow());
        }
        ButtonType createType = new ButtonType(text("groups.createButton"), ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(createType, ButtonType.CANCEL);
        dialog.getDialogPane().setContent(content);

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
                Button scheduleButton = new Button(text("groups.scheduleButton"));
                scheduleButton.setOnAction(event -> scheduleForGroup(group));
                row.getChildren().addAll(identity, scheduleButton);
                groupsContainer.getChildren().add(row);
            });
        } catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "Could not load groups", e);
            statusLabel.setText(text("groups.loadFailed"));
        }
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
}