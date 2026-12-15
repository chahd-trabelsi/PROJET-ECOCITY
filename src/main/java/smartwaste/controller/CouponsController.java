package smartwaste.controller;

import static smartwaste.view.Ui.*;

import javafx.scene.control.*;

import smartwaste.model.*;
import smartwaste.util.*;

public class CouponsController extends BaseController {
    protected void construire() {
        var t = table(s.coupons());
        colonne(t, "Code unique", Coupon::getCode);
        colonne(t, "Avantage", Coupon::getOffre);
        colonne(t, "Expiration", Coupon::getDateExpiration);
        statut(t, c -> c.isUtilise() ? "UTILISE" : c.estValide() ? "VALIDE" : "EXPIRE");
        content.getChildren()
                .addAll(
                        texte("ÉCO-WALLET", "eyebrow"),
                        texte(s.estAdmin() ? "Valider un coupon" : "Mes coupons", "page-title"),
                        texte(
                                "Chaque coupon possède un code unique, une date limite et un usage unique.",
                                "muted"),
                        boite("card", t));
        if (s.estAdmin())
            content.getChildren()
                    .add(
                            bouton(
                                    "Consommer le coupon sélectionné",
                                    () -> {
                                        if (confirmer("Marquer ce coupon comme utilisé ?")) {
                                            s.utiliser(selection(t));
                                            SceneManager.rafraichir();
                                        }
                                    }));
        else
            content.getChildren()
                    .add(
                            secondaire(
                                    "Copier le code sélectionné",
                                    () -> {
                                        var c = selection(t);
                                        var clip =
                                                javafx.scene.input.Clipboard.getSystemClipboard();
                                        var text = new javafx.scene.input.ClipboardContent();
                                        text.putString(c.getCode());
                                        clip.setContent(text);
                                        info("Code copié.");
                                    }));
        if (s.estAdmin()) {
            TextField code = champ("Saisir ou scanner le code unique", "");
            Label resultat =
                    texte(
                            "La vérification affiche l'offre, l'expiration et l'état du coupon.",
                            "muted");
            content.getChildren()
                    .add(
                            boite(
                                    "soft-card",
                                    texte("Validation partenaire", "section-title"),
                                    ligne(
                                            code,
                                            secondaire(
                                                    "Vérifier le code",
                                                    () -> {
                                                        Coupon c = s.couponParCode(code.getText());
                                                        t.getSelectionModel().select(c);
                                                        resultat.setText(
                                                                c.getOffre()
                                                                        + " · expiration : "
                                                                        + c.getDateExpiration()
                                                                        + " · "
                                                                        + (c.isUtilise()
                                                                                ? "déjà utilisé"
                                                                                : c.estValide()
                                                                                        ? "valide"
                                                                                        : "expiré"));
                                                    })),
                                    resultat,
                                    bouton(
                                            "Valider l'utilisation du code",
                                            () -> {
                                                Coupon c = s.couponParCode(code.getText());
                                                if (confirmer(
                                                        "Confirmer l'utilisation de "
                                                                + c.getCode()
                                                                + " ?")) {
                                                    s.utiliser(c);
                                                    SceneManager.rafraichir();
                                                }
                                            })));
        }
    }
}
