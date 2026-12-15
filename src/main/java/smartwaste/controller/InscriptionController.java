package smartwaste.controller;

import static smartwaste.view.Ui.*;

import javafx.scene.control.*;
import javafx.scene.layout.*;

import smartwaste.util.*;

import java.util.*;

public class InscriptionController extends BaseController {
    @Override
    protected boolean pageAuthentification() {
        return true;
    }

    protected void construire() {
        ComboBox<String> role = choix("Citoyen");
        TextField nom = champ("Nom du citoyen", ""),
                email = champ("E-mail", ""),
                q = champ("Votre quartier", ""),
                teamName = champ("Nom de l'équipe", "");
        TextField members = champ("Membres (séparés par des virgules)", "");
        PasswordField pass = new PasswordField();
        pass.setPromptText("6 caractères minimum");
        CheckBox benne = new CheckBox("Collecte courante"),
                encombrants = new CheckBox("Encombrants"),
                dangereux = new CheckBox("Déchets dangereux"),
                deee = new CheckBox("Équipements électroniques");
        benne.setSelected(true);
        encombrants.setSelected(true);
        dangereux.setSelected(true);
        deee.setSelected(true);
        VBox teamBox =
                boite(
                        "soft-card",
                        texte("Profil équipe de nettoyage", "section-title"),
                        texte("Les accès équipe sont créés par l'administration.", "muted"));
        teamBox.setVisible(false);
        teamBox.setManaged(false);
        role.valueProperty()
                .addListener(
                        (o, a, b) -> {
                            boolean equipe = "Équipe de nettoyage".equals(b);
                            teamBox.setVisible(equipe);
                            teamBox.setManaged(equipe);
                        });
        Label intro = texte("Créez un compte adapté à votre rôle dans SmartWaste.", "muted");
        VBox form =
                boite(
                        "card",
                        texte("Rejoignez SmartWaste.", "page-title"),
                        intro,
                        champ("Type de compte", role),
                        champ("Nom du citoyen", nom),
                        champ("E-mail", email),
                        champ("Mot de passe", pass),
                        champ("Quartier (saisie libre)", q),
                        teamBox,
                        bouton(
                                "Créer mon compte  →",
                                () -> {
                                    s.inscrireCompte(
                                            role.getValue(),
                                            nom.getText(),
                                            email.getText(),
                                            pass.getText(),
                                            q.getText(),
                                            teamName.getText(),
                                            members.getText(),
                                            List.of());
                                    s.connexion(email.getText(), pass.getText(), role.getValue());
                                    SceneManager.ouvrir();
                                }),
                        secondaire("Revenir à la connexion", SceneManager::connexion));
        form.setMaxWidth(480);
        form.setPrefWidth(480);
        HBox row = ligne(smartwaste.view.EcoArt.panneauConnexion(), form);
        row.getStyleClass().add("auth-row");
        content.getChildren().add(row);
    }
}
