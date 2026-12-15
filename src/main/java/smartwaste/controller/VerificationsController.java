package smartwaste.controller;

import static smartwaste.view.Ui.*;

import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;

import smartwaste.model.Intervention;
import smartwaste.util.*;

/** Contrôle des preuves par un citoyen ambassadeur du quartier. */
public class VerificationsController extends BaseController {
    @Override
    protected void construire() {
        var ambassador = s.ambassadeur();
        var eligible =
                s.interventionsDuQuartierAmbassadeur().stream()
                        .filter(i -> Intervention.TERMINEE.equals(i.getEtat()))
                        .filter(i -> i.getSignalement().getQuartier() == ambassador.getQuartier())
                        .toList();
        var rows = table(eligible);
        colonne(rows, "Intervention", i -> "#" + i.getId());
        colonne(
                rows,
                "Signalement",
                i -> "#" + i.getSignalement().getId() + " · " + i.getSignalement().getCategorie());
        colonne(rows, "Date de fin", Intervention::getDateFin);
        colonne(rows, "Photo après", i -> i.getPhotoApres().isBlank() ? "Absente" : "Disponible");
        statut(rows, Intervention::getEtatControleAmbassadeur);
        Label detail = texte("Sélectionnez un nettoyage terminé pour examiner sa preuve.", "muted");
        ImageView preuve = new ImageView();
        preuve.setFitWidth(360);
        preuve.setFitHeight(220);
        preuve.setPreserveRatio(true);
        Button valider =
                bouton(
                        "Valider le nettoyage · +5 points",
                        () -> {
                            Intervention i = selection(rows);
                            if (confirmer(
                                    "Confirmer la preuve de l'intervention #" + i.getId() + " ?")) {
                                s.validerNettoyage(i);
                                SceneManager.rafraichir();
                            }
                        });
        Button refuser =
                secondaire(
                        "Refuser la preuve avec un motif",
                        () -> {
                            Intervention i = selection(rows);
                            String motif =
                                    demander(
                                            "Motif du refus",
                                            "La photo ne montre pas clairement la zone nettoyée.");
                            if (confirmer(
                                    "Refuser la preuve et demander une nouvelle photo à l'équipe ?")) {
                                s.refuserNettoyage(i, motif);
                                SceneManager.rafraichir();
                            }
                        });
        valider.setDisable(true);
        refuser.setDisable(true);
        rows.getSelectionModel()
                .selectedItemProperty()
                .addListener(
                        (o, old, i) -> {
                            if (i != null) {
                                detail.setText(
                                        "Signalement #"
                                                + i.getSignalement().getId()
                                                + " · "
                                                + i.getSignalement().getDescription()
                                                + "\nQuartier : "
                                                + i.getSignalement().getQuartier().getNom()
                                                + " · Terminé le : "
                                                + i.getDateFin()
                                                + "\nCommentaire équipe : "
                                                + i.getCommentaire()
                                                + "\nAuteur : "
                                                + i.getSignalement().getAuteur().getNom()
                                                + "\nPhoto après : "
                                                + (photoDisponible(i)
                                                        ? "Disponible"
                                                        : "Aucune preuve photo disponible. L'équipe doit joindre une photo.")
                                                + (i.getMotifRefusAmbassadeur().isBlank()
                                                        ? ""
                                                        : "\nDernier motif de refus : "
                                                                + i.getMotifRefusAmbassadeur()));
                                valider.setDisable(
                                        i.estValideeParAmbassadeur() || !photoDisponible(i));
                                refuser.setDisable(
                                        i.estValideeParAmbassadeur()
                                                || i.estRefuseeParAmbassadeur());
                                try {
                                    preuve.setImage(
                                            !photoDisponible(i)
                                                    ? null
                                                    : new Image(
                                                            java.nio.file.Path.of(i.getPhotoApres())
                                                                    .toUri()
                                                                    .toString(),
                                                            true));
                                } catch (RuntimeException ex) {
                                    preuve.setImage(null);
                                }
                            }
                        });
        long aVerifier =
                eligible.stream()
                        .filter(i -> !i.estValideeParAmbassadeur() && !i.estRefuseeParAmbassadeur())
                        .count();
        content.getChildren()
                .addAll(
                        texte("CONTRÔLE CITOYEN", "eyebrow"),
                        texte("Vérifier les nettoyages", "page-title"),
                        boite(
                                "soft-card",
                                texte(
                                        "Votre quartier : " + ambassador.getQuartier().getNom(),
                                        "section-title"),
                                texte(
                                        "Examiner les photos transmises par l'équipe. Une validation attribue 5 points et prévient l'auteur du signalement.",
                                        "muted")),
                        tuiles(
                                carte("PREUVES À EXAMINER", "" + aVerifier, "Dans votre quartier"),
                                carte(
                                        "POINTS PAR VALIDATION",
                                        "5 pts",
                                        "Crédités automatiquement")),
                        boite(
                                "card",
                                rows,
                                ligne(
                                        boite("card", detail, ligne(valider, refuser)),
                                        boite(
                                                "photo-card",
                                                texte("Photo après intervention", "section-title"),
                                                preuve))));
    }

    private static boolean photoDisponible(Intervention i) {
        if (i.getPhotoApres() == null || i.getPhotoApres().isBlank()) return false;
        try {
            return java.nio.file.Files.isRegularFile(java.nio.file.Path.of(i.getPhotoApres()));
        } catch (RuntimeException ex) {
            return false;
        }
    }
}
