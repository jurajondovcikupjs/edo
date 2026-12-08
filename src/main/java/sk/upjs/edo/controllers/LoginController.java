package sk.upjs.edo.controllers;

import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import sk.upjs.edo.EdoApp;
import sk.upjs.edo.Factory;
import sk.upjs.edo.exceptions.NotFoundException;
import sk.upjs.edo.users.User;
import sk.upjs.edo.users.UserAuthenticationService;

public class LoginController {

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Button loginButton;

    @FXML
    private Button createAccountButton;

    @FXML
    private Text infoText;

    private final UserAuthenticationService authenticationService =
            Factory.INSTANCE.getUserAuthenticationService();

    @FXML
    private void handleLoginAction() {
        String username = usernameField.getText();
        String password = passwordField.getText();
        User user;

        try {
            if (!authenticationService.authenticate(username, password)) {
                infoText.setText("Nesprávny e-mail alebo heslo");
                infoText.setFill(Color.RED);
                return;
            }
            user = Factory.INSTANCE.getUserDao().findByEmail(username);
        } catch (RuntimeException | NotFoundException e) {
            infoText.setText("Nepodarilo sa pripojiť k databáze");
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
            infoText.setText("Nepodarilo sa otvoriť domovskú obrazovku");
            infoText.setFill(Color.RED);
        }
    }

    @FXML
    private void handleForgotPassword() {
        // password recovery
        System.out.println("Kliknuté na zabudnuté heslo");
    }

    @FXML
    private void createAccountButtonOnAction() {
        var loader = new javafx.fxml.FXMLLoader(getClass().getResource("/sk/upjs/edo/Register.fxml"));

        try {
            var rootPane = loader.load();
            var scene = new javafx.scene.Scene((Parent) rootPane);
            var stage = new javafx.stage.Stage();
            stage.setTitle("Registrácia");
            stage.setScene(scene);
            EdoApp.applyWindowIcon(stage);
            stage.show();
        } catch (java.io.IOException e) {
            e.printStackTrace();
        }
    }
}
