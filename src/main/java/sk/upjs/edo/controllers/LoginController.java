package sk.upjs.edo.controllers;

import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Tab;
import javafx.scene.control.TextField;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import sk.upjs.edo.EdoApp;
import sk.upjs.edo.Factory;
import sk.upjs.edo.exceptions.NotFoundException;
import sk.upjs.edo.settings.SettingsPresentation;
import sk.upjs.edo.users.User;
import sk.upjs.edo.users.UserAuthenticationService;

import java.util.logging.Level;
import java.util.logging.Logger;

public class LoginController {
    private static final Logger LOGGER = Logger.getLogger(LoginController.class.getName());

    @FXML
    private Tab loginTab;

    @FXML
    private Tab registerTab;

    @FXML
    private Label loginHeading;

    @FXML
    private Label emailLabel;

    @FXML
    private Label passwordLabel;

    @FXML
    private Hyperlink forgotPasswordLink;

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Button loginButton;

    @FXML
    private Text infoText;

    @FXML
    private RegisterController registerFormController;

    private String languageCode = SettingsPresentation.systemLanguageCode();

    private final UserAuthenticationService authenticationService =
            Factory.INSTANCE.getUserAuthenticationService();

    @FXML
    public void initialize() {
        applyTexts();
    }

    public void setLanguageCode(String languageCode) {
        this.languageCode = languageCode;
        applyTexts();
    }

    private void applyTexts() {
        loginTab.setText(SettingsPresentation.text(languageCode, "login.tab"));
        registerTab.setText(SettingsPresentation.text(languageCode, "register.tab"));
        loginHeading.setText(SettingsPresentation.text(languageCode, "login.heading"));
        emailLabel.setText(SettingsPresentation.text(languageCode, "login.emailLabel"));
        usernameField.setPromptText(SettingsPresentation.text(languageCode, "login.emailPrompt"));
        passwordLabel.setText(SettingsPresentation.text(languageCode, "login.passwordLabel"));
        passwordField.setPromptText(SettingsPresentation.text(languageCode, "login.passwordPrompt"));
        forgotPasswordLink.setText(SettingsPresentation.text(languageCode, "login.forgotPassword"));
        loginButton.setText(SettingsPresentation.text(languageCode, "login.submit"));
        if (registerFormController != null) {
            registerFormController.setLanguageCode(languageCode);
        }
    }

    @FXML
    private void handleLoginAction() {
        String username = usernameField.getText();
        String password = passwordField.getText();
        User user;

        try {
            if (!authenticationService.authenticate(username, password)) {
                infoText.setText(SettingsPresentation.text(languageCode, "login.invalidCredentials"));
                infoText.setFill(Color.RED);
                return;
            }
            user = Factory.INSTANCE.getUserDao().findByEmail(username);
        } catch (RuntimeException | NotFoundException e) {
            LOGGER.log(Level.WARNING, "Login failed while accessing user data", e);
            infoText.setText(SettingsPresentation.text(languageCode, "login.databaseFailed"));
            infoText.setFill(Color.RED);
            return;
        }

        openHomeScreen(user);
    }

    private void openHomeScreen(User user) {
        try {
            var loader = new javafx.fxml.FXMLLoader(getClass().getResource("/sk/upjs/edo/HomeScreen.fxml"));
            var rootPane = loader.load();
            HomeScreenController controller = loader.getController();
            controller.setUser(user);
            var homeStage = new javafx.stage.Stage();
            homeStage.setScene(new javafx.scene.Scene((Parent) rootPane));
            controller.applyPreferences();
            EdoApp.applyWindowIcon(homeStage);
            homeStage.show();

            ((javafx.stage.Stage) loginButton.getScene().getWindow()).close();
        } catch (java.io.IOException e) {
            infoText.setText(SettingsPresentation.text(languageCode, "login.homeOpenFailed"));
            infoText.setFill(Color.RED);
        }
    }

    @FXML
    private void handleForgotPassword() {
        // password recovery
        System.out.println("Kliknuté na zabudnuté heslo");
    }

}
