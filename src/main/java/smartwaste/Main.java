package smartwaste;

import javafx.application.Application;
import javafx.stage.Stage;

import smartwaste.data.DataManager;
import smartwaste.data.Persistance;
import smartwaste.service.SmartWasteService;
import smartwaste.util.AppSession;
import smartwaste.util.SceneManager;

public class Main extends Application {
    @Override
    public void start(Stage stage) {
        SceneManager.init(stage);
        stage.setTitle("SmartWaste · Nature vivante");
        stage.setMinWidth(1080);
        stage.setMinHeight(720);
        try {
            Persistance.initialiser();
            if (!DataManager.administrateurExiste())
                throw new IllegalStateException(
                        "Le profil administrateur de démonstration n'a pas été initialisé.");
            DataManager.verifierDelais();
            AppSession.service = new SmartWasteService();
            var icon = getClass().getResource("/art/earth-v2.png");
            if (icon != null)
                stage.getIcons().add(new javafx.scene.image.Image(icon.toExternalForm()));
            SceneManager.connexion();
            stage.show();
        } catch (Exception e) {
            smartwaste.view.Ui.erreur(
                    "Impossible d'ouvrir les données SmartWaste.\n" + e.getMessage());
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
