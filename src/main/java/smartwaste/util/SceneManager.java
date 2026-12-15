package smartwaste.util;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import smartwaste.controller.ShellController;

import java.io.IOException;
import java.net.URL;

/** Charge les vues JavaFX et gère la scène principale. */
public final class SceneManager {
    private static Stage stage;
    private static ShellController shell;

    private SceneManager() {}

    public static void init(Stage primaryStage) {
        stage = primaryStage;
    }

    public static Stage stage() {
        return stage;
    }

    public static Parent charger(String fxml) {
        URL resource = SceneManager.class.getResource("/fxml/" + fxml + ".fxml");
        if (resource == null) {
            throw new IllegalStateException("Écran introuvable : " + fxml);
        }
        try {
            return FXMLLoader.load(resource);
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de charger l'écran : " + fxml, e);
        }
    }

    public static void connexion() {
        shell = null;
        afficher(charger("LoginView"));
    }

    public static void inscription() {
        afficher(charger("InscriptionView"));
    }

    public static void ouvrir() {
        URL resource = SceneManager.class.getResource("/fxml/Shell.fxml");
        if (resource == null) {
            throw new IllegalStateException("Écran introuvable : Shell");
        }
        try {
            FXMLLoader loader = new FXMLLoader(resource);
            Parent root = loader.load();
            shell = loader.getController();
            afficher(root);
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de charger l'écran principal.", e);
        }
    }

    private static void afficher(Parent root) {
        if (stage.getScene() == null) {
            Scene scene =
                    new Scene(
                            root,
                            Integer.getInteger("smartwaste.width", 1360),
                            Integer.getInteger("smartwaste.height", 880));
            URL stylesheet = SceneManager.class.getResource("/css/style.css");
            if (stylesheet == null) {
                throw new IllegalStateException("Feuille de style introuvable : /css/style.css");
            }
            scene.getStylesheets().add(stylesheet.toExternalForm());
            stage.setScene(scene);
        } else {
            stage.getScene().setRoot(root);
        }
    }

    public static void page(String view) {
        if (shell != null) {
            shell.page(view);
        }
    }

    public static void rafraichir() {
        if (shell != null) {
            shell.rafraichir();
        }
    }
}
