package smartwaste.controller;

import static smartwaste.view.Ui.*;

import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import smartwaste.model.Intervention;
import smartwaste.util.*;

/** Suivi détaillé des interventions pour le compte municipal. */
public class InterventionsController extends BaseController {
    @Override
    protected void construire() {
        var rows = table(s.interventions());
        colonne(rows, "Réf.", i -> "#" + i.getId());
        colonne(
                rows,
                "Signalement",
                i -> "#" + i.getSignalement().getId() + " · " + i.getSignalement().getCategorie());
        colonne(rows, "Quartier", i -> i.getSignalement().getQuartier().getNom());
        colonne(rows, "Équipe", i -> s.nomEquipe(i.getEquipe()));
        colonne(rows, "Début", i -> i.getDateDebut() == null ? "À démarrer" : i.getDateDebut());
        statut(rows, Intervention::getEtat);
        Label detail =
                texte(
                        "Sélectionnez une intervention pour consulter sa chronologie et sa preuve.",
                        "muted");
        rows.getSelectionModel()
                .selectedItemProperty()
                .addListener(
                        (o, old, i) -> {
                            if (i != null)
                                detail.setText(
                                        "Signalement #"
                                                + i.getSignalement().getId()
                                                + " · "
                                                + i.getSignalement().getDescription()
                                                + "\nÉtat : "
                                                + i.getEtat()
                                                + " · Équipe : "
                                                + s.nomEquipe(i.getEquipe())
                                                + "\nDébut : "
                                                + (i.getDateDebut() == null
                                                        ? "—"
                                                        : i.getDateDebut())
                                                + " · Fin : "
                                                + (i.getDateFin() == null ? "—" : i.getDateFin())
                                                + "\nCommentaire : "
                                                + (i.getCommentaire().isBlank()
                                                        ? "Aucun"
                                                        : i.getCommentaire())
                                                + "\nPreuve après : "
                                                + (i.getPhotoApres().isBlank()
                                                        ? "Non fournie"
                                                        : i.getPhotoApres()));
                        });
        content.getChildren()
                .addAll(
                        texte("SUIVI OPÉRATIONNEL", "eyebrow"),
                        texte("Interventions & preuves", "page-title"),
                        tuiles(
                                carte(
                                        "TOTAL",
                                        "" + s.interventions().size(),
                                        "Interventions enregistrées"),
                                carte(
                                        "EN COURS",
                                        ""
                                                + s.interventions().stream()
                                                        .filter(
                                                                i ->
                                                                        Intervention.EN_COURS
                                                                                .equals(
                                                                                        i
                                                                                                .getEtat()))
                                                        .count(),
                                        "À suivre sur le terrain"),
                                carte(
                                        "À VÉRIFIER",
                                        ""
                                                + s.interventions().stream()
                                                        .filter(
                                                                i ->
                                                                        Intervention.TERMINEE
                                                                                        .equals(
                                                                                                i
                                                                                                        .getEtat())
                                                                                && !i
                                                                                        .estValideeParAmbassadeur())
                                                        .count(),
                                        "Preuves en attente de validation citoyenne")),
                        boite(
                                "card",
                                rows,
                                detail,
                                ligne(
                                        bouton(
                                                "Démarrer l'intervention",
                                                () -> {
                                                    s.demarrer(selection(rows));
                                                    SceneManager.rafraichir();
                                                }),
                                        secondaire(
                                                "Clôturer avec une photo après",
                                                () -> {
                                                    var i = selection(rows);
                                                    FileChooser f = new FileChooser();
                                                    f.getExtensionFilters()
                                                            .add(
                                                                    new FileChooser.ExtensionFilter(
                                                                            "Images", "*.png",
                                                                            "*.jpg", "*.jpeg"));
                                                    var file =
                                                            f.showOpenDialog(SceneManager.stage());
                                                    if (file != null) {
                                                        s.cloturer(
                                                                i,
                                                                s.importerPhoto(file.toPath()),
                                                                demander(
                                                                        "Commentaire de clôture",
                                                                        "Nettoyage effectué"));
                                                        SceneManager.rafraichir();
                                                    }
                                                }))),
                        texte(
                                "La clôture exige une photo après nettoyage. L'historique et les horodatages sont conservés dans le modèle local.",
                                "muted"));
    }
}
