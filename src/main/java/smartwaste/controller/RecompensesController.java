package smartwaste.controller;

import static smartwaste.view.Ui.*;

import javafx.scene.control.*;
import javafx.scene.layout.*;

import smartwaste.model.*;
import smartwaste.util.*;

import java.time.LocalDate;

public class RecompensesController extends BaseController {
    protected void construire() {
        content.getChildren()
                .addAll(
                        texte("LES GESTES UTILES SONT RÉCOMPENSÉS", "eyebrow"),
                        texte("Votre engagement a de la valeur.", "page-title"));
        if (!s.estAdmin())
            content.getChildren()
                    .add(
                            carte(
                                    "MON SOLDE",
                                    s.citoyen().getEcoWallet().getSolde() + " points",
                                    "Gagnez des points grâce aux actions validées."));
        TilePane cards = tuiles();
        for (Recompense r : s.recompenses()) {
            VBox card =
                    boite(
                            "card reward",
                            texte(r.getAvantage(), "reward-symbol"),
                            texte(r.getNom(), "section-title"),
                            texte(r.getCoutPoints() + " points", "metric-value"),
                            texte(
                                    "Stock : "
                                            + r.getStock()
                                            + " · Jusqu'au "
                                            + r.getValidite()
                                            + "\n"
                                            + (r.isActive() ? "État : active" : "État : suspendue"),
                                    "muted"));
            Button action =
                    s.estAdmin()
                            ? secondaire(
                                    r.isActive() ? "Suspendre l'offre" : "Activer l'offre",
                                    () -> {
                                        boolean activer = !r.isActive();
                                        s.definirOffreActive(r, activer);
                                        info(
                                                "L'offre « "
                                                        + r.getNom()
                                                        + " » est maintenant "
                                                        + (activer ? "active." : "suspendue."));
                                        SceneManager.rafraichir();
                                    })
                            : bouton(
                                    "Échanger mes points  →",
                                    () -> {
                                        if (confirmer(
                                                "Utiliser "
                                                        + r.getCoutPoints()
                                                        + " points pour "
                                                        + r.getNom()
                                                        + " ?")) {
                                            s.echanger(r);
                                            info("Coupon créé. Retrouvez-le dans Mes coupons.");
                                            SceneManager.rafraichir();
                                        }
                                    });
            if (!s.estAdmin()) action.setDisable(!r.estDisponible());
            card.getChildren().add(action);
            cards.getChildren().add(card);
        }
        content.getChildren().add(cards);
        if (s.estAdmin())
            content.getChildren()
                    .add(
                            secondaire(
                                    "+ Créer une offre",
                                    () -> {
                                        String n = demander("Nom de la récompense", "");
                                        int cout =
                                                Integer.parseInt(demander("Coût en points", "100"));
                                        int stock =
                                                Integer.parseInt(demander("Stock initial", "10"));
                                        String type =
                                                demander(
                                                                "Type : MATERIELLE, REDUCTION ou SYMBOLIQUE",
                                                                "MATERIELLE")
                                                        .trim()
                                                        .toUpperCase(java.util.Locale.ROOT);
                                        Recompense offre =
                                                switch (type) {
                                                    case "REDUCTION" ->
                                                            new RecompenseReduction(
                                                                    n,
                                                                    cout,
                                                                    stock,
                                                                    LocalDate.now().plusDays(30),
                                                                    10);
                                                    case "SYMBOLIQUE" ->
                                                            new RecompenseSymbolique(
                                                                    n,
                                                                    cout,
                                                                    stock,
                                                                    LocalDate.now().plusDays(30),
                                                                    n);
                                                    default ->
                                                            new RecompenseMaterielle(
                                                                    n,
                                                                    cout,
                                                                    stock,
                                                                    LocalDate.now().plusDays(30),
                                                                    n);
                                                };
                                        s.ajouterRecompense(offre);
                                        SceneManager.rafraichir();
                                    }));
        else {
            var t = table(s.citoyen().getEcoWallet().getHistorique());
            colonne(t, "Date", MouvementPoints::date);
            colonne(t, "Points", MouvementPoints::points);
            colonne(t, "Action", MouvementPoints::motif);
            content.getChildren()
                    .add(boite("card", texte("Historique de votre wallet", "section-title"), t));
        }
        content.getChildren()
                .add(
                        texte(
                                "Catalogue de démonstration : les coupons sont locaux et ne constituent pas des offres de commerçants réels.",
                                "muted"));
    }
}
