package sk.upjs.edo.controllers;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import org.springframework.dao.EmptyResultDataAccessException;
import sk.upjs.edo.EdoApp;
import sk.upjs.edo.Factory;
import sk.upjs.edo.settings.Settings;
import sk.upjs.edo.settings.SettingsDao;
import sk.upjs.edo.settings.SettingsPresentation;
import sk.upjs.edo.users.User;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class HomeScreenController {

    private static final Logger LOGGER = Logger.getLogger(HomeScreenController.class.getName());
    private static final SettingsDao SETTINGS_DAO = Factory.INSTANCE.getSettingsDao();

    @FXML
    private Label homeTitle;

    @FXML
    private Button settingsButton;

    @FXML
    private Label welcomeLabel;

    @FXML
    private Label statusLabel;

    private User user;
    private Settings settings;

    @FXML
    private void initialize() {
        settingsButton.getStyleClass().add("primary");
        statusLabel.getStyleClass().add("status-label");
    }

    public void setUser(User user) {
        this.user = user;
        loadSettings();
        updateText();
        applyPreferences();
    }

    public void applyPreferences() {
        SettingsPresentation.apply(settingsButton.getScene(), settings);
        if (settingsButton.getScene() != null
                && settingsButton.getScene().getWindow() instanceof Stage stage) {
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
        return new Settings(user.user_id(), "sk", "light", "blue", true);
    }

    private void updateText() {
        String language = settings.language_id();
        homeTitle.setText(SettingsPresentation.text(language, "home.title"));
        welcomeLabel.setText(SettingsPresentation.text(language, "home.welcome").formatted(user.name()));
        settingsButton.setText(SettingsPresentation.text(language, "home.settings"));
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