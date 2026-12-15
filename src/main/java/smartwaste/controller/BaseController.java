package smartwaste.controller;

import javafx.fxml.FXML;
import javafx.scene.layout.VBox;

import smartwaste.service.SmartWasteService;
import smartwaste.util.AppSession;
import smartwaste.view.EcoArt;

/** Base commune des contrôleurs de pages : construit la vue puis ajoute l'habillage commun. */
public abstract class BaseController {
    @FXML protected VBox content;
    protected SmartWasteService s = AppSession.service;

    @FXML
    public void initialize() {
        construire();
        if (pageAuthentification()) {
            content.getStyleClass().add("eco-auth-background");
            content.setMinHeight(830);
        }
        if (avecBanniere()) {
            content.getChildren()
                    .add(
                            EcoArt.cartePaysage(
                                    "Ensemble, pour une ville plus verte.",
                                    "La nature a sa place dans chacun de nos gestes."));
        }
    }

    /** Construit les composants de la page. */
    protected abstract void construire();

    /** Vrai pour les pages de connexion et d'inscription (fond illustré). */
    protected boolean pageAuthentification() {
        return false;
    }

    /** Vrai si la bannière « paysage » doit terminer la page. */
    protected boolean avecBanniere() {
        return !pageAuthentification();
    }
}
