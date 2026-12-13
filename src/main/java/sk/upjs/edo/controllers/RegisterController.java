package sk.upjs.edo.controllers;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import sk.upjs.edo.Factory;
import sk.upjs.edo.settings.Settings;
import sk.upjs.edo.settings.SettingsDao;
import sk.upjs.edo.settings.SettingsPresentation;
import sk.upjs.edo.users.UserAuthenticationService;

public class RegisterController {

    @FXML
    private TextField nameField;

    @FXML
    private TextField usernameField;

    @FXML
    private TextField emailField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private PasswordField confirmPasswordField;

    @FXML
    private Button registerButton;

    @FXML
    private Text infoText;

    @FXML
    private Label headingLabel;

    @FXML
    private Label nameLabel;

    @FXML
    private Label usernameLabel;

    @FXML
    private Label emailLabel;

    @FXML
    private Label passwordLabel;

    @FXML
    private Label confirmPasswordLabel;

    private final UserAuthenticationService authenticationService =
            Factory.INSTANCE.getUserAuthenticationService();
    private final SettingsDao settingsDao = Factory.INSTANCE.getSettingsDao();

    private String languageCode = SettingsPresentation.systemLanguageCode();

    @FXML
    public void initialize() {
        applyTexts();
    }

    public void setLanguageCode(String languageCode) {
        this.languageCode = languageCode;
        applyTexts();
    }

    private void applyTexts() {
        headingLabel.setText(SettingsPresentation.text(languageCode, "register.heading"));
        nameLabel.setText(SettingsPresentation.text(languageCode, "register.nameLabel"));
        nameField.setPromptText(SettingsPresentation.text(languageCode, "register.namePrompt"));
        usernameLabel.setText(SettingsPresentation.text(languageCode, "register.usernameLabel"));
        usernameField.setPromptText(SettingsPresentation.text(languageCode, "register.usernamePrompt"));
        emailLabel.setText(SettingsPresentation.text(languageCode, "register.emailLabel"));
        emailField.setPromptText(SettingsPresentation.text(languageCode, "register.emailPrompt"));
        passwordLabel.setText(SettingsPresentation.text(languageCode, "register.passwordLabel"));
        passwordField.setPromptText(SettingsPresentation.text(languageCode, "register.passwordPrompt"));
        confirmPasswordLabel.setText(SettingsPresentation.text(languageCode, "register.confirmPasswordLabel"));
        confirmPasswordField.setPromptText(SettingsPresentation.text(languageCode, "register.confirmPasswordPrompt"));
        registerButton.setText(SettingsPresentation.text(languageCode, "register.submit"));
    }

    @FXML
    private void handleRegisterAction() {
        String name = nameField.getText();
        String username = usernameField.getText();
        String email = emailField.getText();
        String password = passwordField.getText();
        String confirmPassword = confirmPasswordField.getText();

        if (name == null || name.isBlank() || username == null || username.isBlank()
                || email == null || email.isBlank() || password == null || password.isEmpty()) {
            infoText.setText(SettingsPresentation.text(languageCode, "register.requiredFields"));
            infoText.setFill(Color.RED);
            return;
        }

        if (!password.equals(confirmPassword)) {
            infoText.setText(SettingsPresentation.text(languageCode, "register.passwordMismatch"));
            infoText.setFill(Color.RED);
            return;
        }

        try {
            var createdUser = authenticationService.register(name, username, email, password);
            settingsDao.initialize(createdUser.user_id(),
                    new Settings(createdUser.user_id(), SettingsPresentation.systemLanguageCode(),
                            "system", "blue", true));

            infoText.setText(SettingsPresentation.text(languageCode, "register.success"));
            infoText.setFill(Color.GREEN);
        } catch (Exception e) {
            infoText.setText(SettingsPresentation.text(languageCode, "register.failed"));
            infoText.setFill(Color.RED);
        }
    }

    @FXML
    private void handleBackToLogin() {
        // Logika pre návrat na prihlasovacie okno (zmena scény)
        System.out.println("Prechod na prihlásenie");
    }

}
