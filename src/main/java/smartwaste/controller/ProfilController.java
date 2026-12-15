package smartwaste.controller;

import static smartwaste.view.Ui.*;

import javafx.scene.control.*;

import smartwaste.model.*;
import smartwaste.util.*;

public class ProfilController extends BaseController {
    protected void construire() {
        var u = s.utilisateur();
        String quartier =
                u instanceof Citoyen c
                        ? c.getQuartier().getNom()
                        : u instanceof CompteEquipe ce
                                ? ce.getEquipe().getZone().getNom()
                                : "Administration";
        TextField nom = champ("Nom", u.getNom()),
                email = champ("E-mail", u.getEmail()),
                q = champ("Quartier", quartier);
        PasswordField mdp = new PasswordField();
        mdp.setPromptText("Laisser vide pour conserver le mot de passe");
        content.getChildren()
                .addAll(
                        texte("MON ESPACE", "eyebrow"),
                        texte("Votre profil", "page-title"),
                        boite(
                                "card",
                                champ("Nom complet", nom),
                                champ("Adresse e-mail", email),
                                champ("Quartier", q),
                                champ("Nouveau mot de passe", mdp),
                                bouton(
                                        "Enregistrer les modifications",
                                        () -> {
                                            s.profil(
                                                    nom.getText(),
                                                    email.getText(),
                                                    mdp.getText(),
                                                    q.getText());
                                            info("Profil enregistré.");
                                            SceneManager.ouvrir();
                                        })));
    }
}
