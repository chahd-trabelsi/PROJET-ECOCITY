package smartwaste.controller;

import static smartwaste.view.Ui.*;

import javafx.scene.control.*;
import javafx.scene.layout.*;

import smartwaste.model.*;
import smartwaste.model.enums.*;
import smartwaste.util.*;

public class SignalementsListController extends BaseController {
    protected void construire() {
        TextField search = champ("Rechercher une référence, une description…", "");
        var filter = choix("Tous", "EN_ATTENTE", "EN_COURS", "RESOLU", "REJETE");
        var t = table(s.signalements());
        colonne(t, "Référence", Signalement::getId);
        colonne(t, "Type", Signalement::getCategorie);
        colonne(t, "Description", Signalement::getDescription);
        colonne(t, "Urgence", x -> x.calculerScoreUrgence() + " / 100");
        statut(t, Signalement::getStatut);
        Runnable filtrer =
                () ->
                        t.getItems()
                                .setAll(
                                        s.signalements().stream()
                                                .filter(
                                                        x ->
                                                                filter.getValue().equals("Tous")
                                                                        || x.getStatut()
                                                                                .name()
                                                                                .equals(
                                                                                        filter
                                                                                                .getValue()))
                                                .filter(
                                                        x ->
                                                                (x.getId()
                                                                                + x.getDescription()
                                                                                + x.getCategorie())
                                                                        .toLowerCase()
                                                                        .contains(
                                                                                search.getText()
                                                                                        .toLowerCase()))
                                                .toList());
        search.textProperty().addListener((o, a, b) -> filtrer.run());
        filter.valueProperty().addListener((o, a, b) -> filtrer.run());
        VBox details =
                boite(
                        "soft-card",
                        texte("Sélectionnez un signalement", "section-title"),
                        texte(
                                "Retrouvez ses informations, ses photos et son intervention.",
                                "muted"));
        t.getSelectionModel()
                .selectedItemProperty()
                .addListener(
                        (o, a, x) -> {
                            if (x == null) return;
                            details.getChildren()
                                    .setAll(
                                            texte(
                                                    "#" + x.getId() + " · " + x.getCategorie(),
                                                    "section-title"),
                                            texte(
                                                    x.getDescription()
                                                            + "\nPosition : "
                                                            + x.getLocalisation()
                                                            + "\nUrgence : "
                                                            + x.calculerUrgence()
                                                            + " · Citoyens : "
                                                            + x.getNbSignalements()
                                                            + (x.estHorsDelai()
                                                                    ? " · DÉLAI DÉPASSÉ"
                                                                    : "")
                                                            + (x.getMotifRejet().isBlank()
                                                                    ? ""
                                                                    : "\nMotif : "
                                                                            + x.getMotifRejet()),
                                                    "muted"));
                            Intervention i = s.intervention(x);
                            HBox photos =
                                    ligne(
                                            boite(
                                                    "photo-card",
                                                    texte("AVANT", "eyebrow"),
                                                    x.getPhoto() == null
                                                            ? texte("Photo non fournie", "muted")
                                                            : image(x.getPhoto())));
                            if (i != null) {
                                photos.getChildren()
                                        .add(
                                                boite(
                                                        "photo-card",
                                                        texte("APRÈS", "eyebrow"),
                                                        i.getPhotoApres() == null
                                                                ? texte(
                                                                        "Nettoyage à venir",
                                                                        "muted")
                                                                : image(i.getPhotoApres())));
                                details.getChildren()
                                        .add(
                                                texte(
                                                        i.getEquipe().getNom()
                                                                + " · "
                                                                + i.getEtat()
                                                                + " · Note : "
                                                                + (i.getNote() == 0
                                                                        ? "à venir"
                                                                        : i.getNote() + "/5"),
                                                        "field-label"));
                            }
                            details.getChildren().add(photos);
                            if (!s.estAdmin()
                                    && i != null
                                    && x.getStatut() == StatutSignalement.RESOLU
                                    && i.getNote() == 0
                                    && x.getAuteur().getId() == s.citoyen().getId()) {
                                var note = choix(5, 4, 3, 2, 1);
                                details.getChildren()
                                        .add(
                                                ligne(
                                                        note,
                                                        bouton(
                                                                "Évaluer le nettoyage",
                                                                () -> {
                                                                    s.noter(i, note.getValue());
                                                                    SceneManager.rafraichir();
                                                                })));
                            }
                        });
        content.getChildren()
                .addAll(
                        texte("SUIVI & TRANSPARENCE", "eyebrow"),
                        texte(
                                s.estAdmin() ? "Tous les signalements" : "Mes signalements",
                                "page-title"),
                        ligne(search, filter),
                        boite("card", t),
                        details);
    }
}
