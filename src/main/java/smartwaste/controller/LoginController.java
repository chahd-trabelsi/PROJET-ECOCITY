package smartwaste.controller;

import static smartwaste.view.Ui.*;

import javafx.scene.control.*;
import javafx.scene.layout.*;

import smartwaste.model.CompteEquipe;
import smartwaste.util.*;

import java.util.List;

/** Connexion et accès visibles aux quatre espaces de démonstration. */
public class LoginController extends BaseController {
    @Override
    protected boolean pageAuthentification() {
        return true;
    }

    @Override
    protected void construire() {
        StackPane brand = smartwaste.view.EcoArt.panneauConnexion();
        TextField email = champ("vous@exemple.fr", "");
        PasswordField mdp = new PasswordField();
        mdp.setPromptText("Votre mot de passe");
        Button login =
                bouton(
                        "Se connecter  →",
                        () -> {
                            s.connexion(email.getText(), mdp.getText());
                            SceneManager.ouvrir();
                        });
        login.setDefaultButton(true);
        login.setMaxWidth(Double.MAX_VALUE);

        List<CompteEquipe> equipesDemo = s.comptesDemoEquipes();
        String loginsEquipes =
                equipesDemo.stream()
                        .map(c -> c.getEquipe().getNom() + " : " + c.getEmail() + " / demo123")
                        .collect(java.util.stream.Collectors.joining("\n"));
        VBox profils =
                boite(
                        "soft-card",
                        texte("PROFILS DE DÉMONSTRATION", "section-title"),
                        texte(
                                "Citoyen : ahmed@smartwaste.tn / demo123\nAmbassadrice : mariem@smartwaste.tn / demo123\n"
                                        + loginsEquipes
                                        + "\nAdministrateur : admin@smartwaste.tn / demo123",
                                "small"),
                        ligne(
                                secondaire(
                                        "Citoyen",
                                        () -> remplir(email, mdp, "ahmed@smartwaste.tn")),
                                secondaire(
                                        "Ambassadrice",
                                        () -> remplir(email, mdp, "mariem@smartwaste.tn")),
                                secondaire(
                                        "Équipe",
                                        () -> choisirEquipeDemo(equipesDemo, email, mdp))),
                        secondaire(
                                "Administrateur",
                                () -> {
                                    s.preparerCompteAdministrateurDemo();
                                    remplir(email, mdp, "admin@smartwaste.tn");
                                }));
        VBox form =
                boite(
                        "auth-form",
                        texte("BIENVENUE CHEZ SMARTWASTE", "eyebrow"),
                        texte("Heureux de vous revoir.", "page-title"),
                        texte(
                                "Connectez-vous avec l'un des profils ci-dessous. L'espace correspondant au rôle s'ouvrira automatiquement.",
                                "muted"),
                        champ("Adresse e-mail", email),
                        champ("Mot de passe", mdp),
                        login,
                        secondaire("Créer un compte citoyen", SceneManager::inscription),
                        profils);
        form.setMaxWidth(530);
        HBox row = ligne(brand, form);
        row.getStyleClass().add("auth-row");
        content.getChildren().add(row);
    }

    private void remplir(TextField email, PasswordField mdp, String adresse) {
        email.setText(adresse);
        mdp.setText("demo123");
    }

    private void choisirEquipeDemo(List<CompteEquipe> equipes, TextField email, PasswordField mdp) {
        if (equipes.isEmpty()) {
            erreur("Aucun compte d'équipe de démonstration n'est disponible.");
            return;
        }
        java.util.Map<String, CompteEquipe> comptes = new java.util.LinkedHashMap<>();
        for (CompteEquipe c : equipes)
            comptes.put(c.getEquipe().getNom() + " · " + c.getEmail(), c);
        List<String> options = List.copyOf(comptes.keySet());
        ChoiceDialog<String> choix = new ChoiceDialog<>(options.getFirst(), options);
        choix.setTitle("Connexion équipe");
        choix.setHeaderText(
                "Choisissez l'équipe à connecter. Une affectation apparaît uniquement dans le compte de l'équipe destinataire.");
        choix.setContentText("Équipe :");
        if (SceneManager.stage() != null) choix.initOwner(SceneManager.stage());
        choix.showAndWait().map(comptes::get).ifPresent(c -> remplir(email, mdp, c.getEmail()));
    }
}
