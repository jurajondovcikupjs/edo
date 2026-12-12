package sk.upjs.edo.controllers;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import org.springframework.dao.EmptyResultDataAccessException;
import sk.upjs.edo.Factory;
import sk.upjs.edo.settings.Settings;
import sk.upjs.edo.settings.SettingsDao;
import sk.upjs.edo.settings.SettingsPresentation;
import sk.upjs.edo.users.User;

public class SettingsController {

    private static final String[] LANGUAGE_NAMES = {"Slovenčina", "English", "Deutsch", "Čeština"};

    @FXML
    private ChoiceBox<String> languageChoiceBox;

    @FXML
    private Label settingsTitle;

    @FXML
    private Label languageLabel;

    @FXML
    private ComboBox<String> themeComboBox;

    @FXML
    private Label themeLabel;

    @FXML
    private ChoiceBox<String> accentColorChoiceBox;

    @FXML
    private Label accentLabel;

    @FXML
    private Label accentHintLabel;

    @FXML
    private Label notificationsLabel;

    @FXML
    private CheckBox notificationsCheckBox;

    @FXML
    private Text statusText;

    @FXML
    private Button backButton;

    @FXML
    private Button saveButton;

    private final SettingsDao settingsDao = Factory.INSTANCE.getSettingsDao();
    private User user;
    private Runnable onBack;
    private String displayedLanguageCode = "sk";

    @FXML
    public void initialize() {
        accentHintLabel.getStyleClass().add("secondary-label");
        backButton.getStyleClass().add("secondary");
        saveButton.getStyleClass().add("primary");
        languageChoiceBox.setItems(FXCollections.observableArrayList(LANGUAGE_NAMES));
        languageChoiceBox.setValue(SettingsPresentation.languageName("sk"));
        themeComboBox.setItems(FXCollections.observableArrayList(
                SettingsPresentation.themeLabel("light", "sk"),
                SettingsPresentation.themeLabel("dark", "sk"),
                SettingsPresentation.themeLabel("system", "sk")
        ));
        themeComboBox.setValue(SettingsPresentation.themeLabel("light", "sk"));
        accentColorChoiceBox.setItems(FXCollections.observableArrayList(
                SettingsPresentation.accentLabel("blue", "sk"),
                SettingsPresentation.accentLabel("green", "sk"),
                SettingsPresentation.accentLabel("red", "sk"),
                SettingsPresentation.accentLabel("purple", "sk")
        ));
        accentColorChoiceBox.setValue(SettingsPresentation.accentLabel("blue", "sk"));
        languageChoiceBox.setOnAction(event -> refreshLocalizedContent());
        refreshLocalizedContent();
    }

    public void setUser(User user) {
        this.user = user;
        loadSettings();
    }

    public void setOnBack(Runnable onBack) {
        this.onBack = onBack;
    }

    @FXML
    private void handleSave() {
        if (user == null) {
            showError(SettingsPresentation.text(displayedLanguageCode, "settings.noUser"));
            return;
        }

        Settings settings = selectedSettings();
        try {
            boolean updated = settingsDao.updateSettings(user.user_id(), settings);
            if (!updated && !settings.equals(settingsDao.loadSettings(user.user_id()))) {
                showError(SettingsPresentation.text(displayedLanguageCode, "settings.saveFailed"));
                return;
            }
            applyPreferences();
            statusText.setText(SettingsPresentation.text(displayedLanguageCode, "settings.saved"));
            statusText.setFill(Color.GREEN);
        } catch (Exception e) {
            showError(SettingsPresentation.text(displayedLanguageCode, "settings.saveFailed"));
        }
    }

    @FXML
    private void handleCancel() {
        if (onBack != null) {
            onBack.run();
        } else {
            loadSettings();
        }
    }

    private void loadSettings() {
        if (user == null) {
            showError(SettingsPresentation.text(displayedLanguageCode, "settings.noUser"));
            return;
        }

        try {
            Settings settings = settingsDao.loadSettings(user.user_id());
            if (settings == null) {
                initializeDefaults();
            } else {
                showSettings(settings);
            }
        } catch (EmptyResultDataAccessException e) {
            initializeDefaults();
        } catch (Exception e) {
            showError(SettingsPresentation.text(displayedLanguageCode, "settings.loadFailed"));
        }
    }

    private void initializeDefaults() {
        Settings defaults = new Settings(user.user_id(), SettingsPresentation.systemLanguageCode(),
                "system", "blue", true);
        try {
            settingsDao.initialize(user.user_id(), defaults);
            showSettings(defaults);
        } catch (Exception e) {
            showError(SettingsPresentation.text(displayedLanguageCode, "settings.defaultsFailed"));
        }
    }

    private void showSettings(Settings settings) {
        String languageCode = settings.language_id() == null ? "sk" : settings.language_id();
        languageChoiceBox.setValue(SettingsPresentation.languageName(languageCode));
        displayedLanguageCode = languageCode;
        refreshLocalizedContent();
        themeComboBox.setValue(SettingsPresentation.themeLabel(settings.theme_mode_id(), languageCode));
        accentColorChoiceBox.setValue(SettingsPresentation.accentLabel(settings.accent_color_id(), languageCode));
        notificationsCheckBox.setSelected(settings.notifications_enabled());
        statusText.setText("");
    }

    public void applyPreferences() {
        SettingsPresentation.apply(statusText.getScene(), selectedSettings());
        if (statusText.getScene() != null && statusText.getScene().getWindow() instanceof Stage stage) {
            stage.setTitle(SettingsPresentation.text(displayedLanguageCode, "settings.title"));
        }
    }

    private Settings selectedSettings() {
        return new Settings(
                user == null ? 0 : user.user_id(),
                SettingsPresentation.languageCode(languageChoiceBox.getValue()),
                SettingsPresentation.themeCode(themeComboBox.getValue(), displayedLanguageCode),
                SettingsPresentation.accentCode(accentColorChoiceBox.getValue(), displayedLanguageCode),
                notificationsCheckBox.isSelected()
        );
    }

    private void refreshLocalizedContent() {
        String themeCode = SettingsPresentation.themeCode(themeComboBox.getValue(), displayedLanguageCode);
        String accentCode = SettingsPresentation.accentCode(accentColorChoiceBox.getValue(), displayedLanguageCode);
        displayedLanguageCode = SettingsPresentation.languageCode(languageChoiceBox.getValue());

        settingsTitle.setText(SettingsPresentation.text(displayedLanguageCode, "settings.title"));
        languageLabel.setText(SettingsPresentation.text(displayedLanguageCode, "settings.language"));
        themeLabel.setText(SettingsPresentation.text(displayedLanguageCode, "settings.theme"));
        accentLabel.setText(SettingsPresentation.text(displayedLanguageCode, "settings.accent"));
        accentHintLabel.setText(SettingsPresentation.text(displayedLanguageCode, "settings.accentHint"));
        notificationsLabel.setText(SettingsPresentation.text(displayedLanguageCode, "settings.notifications"));
        notificationsCheckBox.setText(SettingsPresentation.text(displayedLanguageCode, "settings.notificationsEnabled"));
        backButton.setText(SettingsPresentation.text(displayedLanguageCode, "settings.back"));
        saveButton.setText(SettingsPresentation.text(displayedLanguageCode, "settings.save"));
        statusText.setText("");

        themeComboBox.setItems(FXCollections.observableArrayList(
                SettingsPresentation.themeLabel("light", displayedLanguageCode),
                SettingsPresentation.themeLabel("dark", displayedLanguageCode),
                SettingsPresentation.themeLabel("system", displayedLanguageCode)
        ));
        themeComboBox.setValue(SettingsPresentation.themeLabel(themeCode, displayedLanguageCode));
        accentColorChoiceBox.setItems(FXCollections.observableArrayList(
                SettingsPresentation.accentLabel("blue", displayedLanguageCode),
                SettingsPresentation.accentLabel("green", displayedLanguageCode),
                SettingsPresentation.accentLabel("red", displayedLanguageCode),
                SettingsPresentation.accentLabel("purple", displayedLanguageCode)
        ));
        accentColorChoiceBox.setValue(SettingsPresentation.accentLabel(accentCode, displayedLanguageCode));
    }

    private void showError(String message) {
        statusText.setText(message);
        statusText.setFill(Color.RED);
    }
}