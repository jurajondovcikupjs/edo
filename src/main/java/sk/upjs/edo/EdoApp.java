package sk.upjs.edo;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;
import sk.upjs.edo.controllers.LoginController;
import sk.upjs.edo.settings.SettingsPresentation;

import java.io.IOException;

public class EdoApp extends Application {

    private static final String ICON_PATH = "/sk/upjs/edo/assets/logo.png";
    private static Image windowIcon;

    @Override
    public void start(Stage stage) throws Exception {
        var loader = new FXMLLoader(getClass().getResource("/sk/upjs/edo/LogInScreen.fxml"));
        Parent rootPane = loader.load();
        LoginController controller = loader.getController();
        controller.setLanguageCode(SettingsPresentation.systemLanguageCode());

        var scene = new Scene(rootPane);
        stage.setTitle(SettingsPresentation.text(SettingsPresentation.systemLanguageCode(), "login.title"));
        stage.setScene(scene);
        applyWindowIcon(stage);
        stage.show();
    }

    /**
     * Sets the application icon on the given stage. Call it for every window/stage
     * you open - the icon is loaded once and reused.
     */
    public static void applyWindowIcon(Stage stage) {
        if (windowIcon == null) {
            var url = EdoApp.class.getResource(ICON_PATH);
            if (url == null) {
                System.err.println("Icon resource not found: " + ICON_PATH);
                return;
            }
            var image = new Image(url.toString());
            if (image.isError()) {
                System.err.println("Icon could not be loaded: " + image.getException());
                return;
            }
            windowIcon = image;
        }
        stage.getIcons().setAll(windowIcon);
    }

    public static void showLoginScreen(Stage stage, String languageCode) throws IOException {
        var loader = new FXMLLoader(EdoApp.class.getResource("/sk/upjs/edo/LogInScreen.fxml"));
        Parent rootPane = loader.load();
        LoginController controller = loader.getController();
        controller.setLanguageCode(languageCode);
        stage.setScene(new Scene(rootPane));
        stage.setTitle(SettingsPresentation.text(languageCode, "login.title"));
        stage.setMinWidth(0);
        stage.setMinHeight(0);
        stage.sizeToScene();
        applyWindowIcon(stage);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
