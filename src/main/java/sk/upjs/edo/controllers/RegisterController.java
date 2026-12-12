package sk.upjs.edo.controllers;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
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

    private final UserAuthenticationService authenticationService =
            Factory.INSTANCE.getUserAuthenticationService();
    private final SettingsDao settingsDao = Factory.INSTANCE.getSettingsDao();

    @FXML
    private void handleRegisterAction() {
        String name = nameField.getText();
        String username = usernameField.getText();
        String email = emailField.getText();
        String password = passwordField.getText();
        String confirmPassword = confirmPasswordField.getText();

        if (name == null || name.isBlank() || username == null || username.isBlank()
                || email == null || email.isBlank() || password == null || password.isEmpty()) {
            infoText.setText("Všetky polia sú povinné!");
            infoText.setFill(Color.RED);
            return;
        }

        if (!password.equals(confirmPassword)) {
            infoText.setText("Heslá sa nezhodujú!");
            infoText.setFill(Color.RED);
            return;
        }

        try {
            var createdUser = authenticationService.register(name, username, email, password);
            settingsDao.initialize(createdUser.user_id(),
                    new Settings(createdUser.user_id(), SettingsPresentation.systemLanguageCode(),
                            "system", "blue", true));

            infoText.setText("Registrácia úspešná!");
            infoText.setFill(Color.GREEN);
        } catch (Exception e) {
            infoText.setText("Registrácia zlyhala. Skontrolujte údaje a skúste znova.");
            infoText.setFill(Color.RED);
        }
    }

    @FXML
    private void handleBackToLogin() {
        // Logika pre návrat na prihlasovacie okno (zmena scény)
        System.out.println("Prechod na prihlásenie");
    }

}
