package smartwaste.controller;

import static smartwaste.view.Ui.*;

import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import smartwaste.model.*;
import smartwaste.util.*;

/** Espace authentifié de l'équipe, avec prévisualisation réservée à l'administration. */
public class EspaceEquipeController extends BaseController {
    @Override
    protected void construire() {
        boolean adminPreview = s.estAdmin();
        EquipeNettoyage compteTeam = adminPreview ? null : s.compteEquipe().getEquipe();
        ComboBox<EquipeNettoyage> equipeChoisie = new ComboBox<>();
        if (adminPreview) {
            equipeChoisie.getItems().setAll(s.equipes());
            equipeChoisie.setConverter(
                    new javafx.util.StringConverter<>() {
                        public String toString(EquipeNettoyage e) {
                            return e == null ? "" : e.getNom() + " · " + e.getZone().getNom();
                        }

                        public EquipeNettoyage fromString(String value) {
                            return null;
                        }
                    });
            if (!s.equipes().isEmpty()) equipeChoisie.setValue(s.equipes().getFirst());
        } else equipeChoisie.setValue(compteTeam);

        var rows = table(java.util.List.<Intervention>of());
        colonne(rows, "Réf.", i -> "#" + i.getId());
        colonne(rows, "Problème", i -> i.getSignalement().getCategorie());
        colonne(rows, "Déchet", i -> i.getSignalement().getType());
        colonne(
                rows,
                "Priorité",
                i ->
                        i.getSignalement().calculerScoreUrgence()
                                + " · "
                                + i.getSignalement().calculerUrgence());
        colonne(rows, "Quartier", i -> i.getSignalement().getQuartier().getNom());
        statut(rows, Intervention::getEtat);

        Label detail =
                texte(
                        "Sélectionnez une tâche pour consulter son signalement et ses consignes.",
                        "muted");
        ImageView photo = new ImageView();
        photo.setFitWidth(300);
        photo.setFitHeight(180);
        photo.setPreserveRatio(true);
        Label photoLegende = texte("La photo de preuve apparaîtra ici après la clôture.", "small");
        Button demarrer =
                bouton("Démarrer la tâche", () -> agirTache(rows, adminPreview, true, photo));
        Button cloturer =
                secondaire(
                        "Clôturer avec une photo après",
                        () -> agirTache(rows, adminPreview, false, photo));
        demarrer.setDisable(true);
        cloturer.setDisable(true);
        rows.getSelectionModel()
                .selectedItemProperty()
                .addListener(
                        (o, old, i) -> {
                            if (i == null) {
                                demarrer.setDisable(true);
                                cloturer.setDisable(true);
                                return;
                            }
                            Signalement sig = i.getSignalement();
                            detail.setText(
                                    "#"
                                            + sig.getId()
                                            + " · "
                                            + sig.getCategorie()
                                            + " · "
                                            + sig.calculerUrgence()
                                            + "\nQuartier : "
                                            + sig.getQuartier().getNom()
                                            + " · Déchet : "
                                            + sig.getType()
                                            + "\nDescription : "
                                            + sig.getDescription()
                                            + "\nCoordonnées : "
                                            + sig.getLocalisation().getLatitude()
                                            + ", "
                                            + sig.getLocalisation().getLongitude()
                                            + "\nÉtat : "
                                            + i.getEtat()
                                            + " · Contrôle ambassadeur : "
                                            + i.getEtatControleAmbassadeur()
                                            + (i.estRefuseeParAmbassadeur()
                                                    ? "\nMotif du refus : "
                                                            + i.getMotifRefusAmbassadeur()
                                                            + "\nTransmettez une nouvelle preuve après correction."
                                                    : "")
                                            + "\nConsigne : joindre une photo après nettoyage et un commentaire.");
                            demarrer.setDisable(
                                    adminPreview || !Intervention.PLANIFIEE.equals(i.getEtat()));
                            boolean preuveRefusee =
                                    Intervention.TERMINEE.equals(i.getEtat())
                                            && i.estRefuseeParAmbassadeur();
                            cloturer.setText(
                                    preuveRefusee
                                            ? "Remplacer la preuve refusée"
                                            : "Clôturer avec une photo après");
                            cloturer.setDisable(
                                    adminPreview
                                            || (!Intervention.EN_COURS.equals(i.getEtat())
                                                    && !preuveRefusee));
                            chargerImage(photo, i.getPhotoApres());
                            photoLegende.setText(
                                    i.getPhotoApres().isBlank()
                                            ? "Photo après nettoyage non encore déposée."
                                            : photoExiste(i.getPhotoApres())
                                                    ? "Preuve après nettoyage ajoutée."
                                                    : "Ancienne photo introuvable. Demandez à l'ambassadeur de refuser cette preuve pour pouvoir la remplacer.");
                        });

        Label resumeEquipe = texte("", "muted");
        Label ordreRoute =
                texte(
                        "L'ordre de passage tient compte de l'urgence puis de la proximité.",
                        "muted");
        Label plannedCount = texte("0", "metric-value"),
                ongoingCount = texte("0", "metric-value"),
                doneCount = texte("0", "metric-value");
        TilePane metrics =
                tuiles(
                        metricCard("À FAIRE", plannedCount, "Tâches planifiées"),
                        metricCard("EN COURS", ongoingCount, "Interventions démarrées"),
                        metricCard("TERMINÉES", doneCount, "Preuves envoyées"));
        Runnable refresh =
                () -> {
                    EquipeNettoyage equipe = adminPreview ? equipeChoisie.getValue() : compteTeam;
                    java.util.List<Intervention> historique =
                            equipe == null
                                    ? java.util.List.of()
                                    : (adminPreview
                                                    ? s.interventions()
                                                    : s.interventionsDeMonEquipe())
                                            .stream().filter(i -> i.getEquipe() == equipe).toList();
                    java.util.List<Intervention> ordre =
                            equipe == null ? java.util.List.of() : s.ordreDePassage(equipe);
                    java.util.ArrayList<Intervention> affichees = new java.util.ArrayList<>(ordre);
                    historique.stream().filter(i -> !affichees.contains(i)).forEach(affichees::add);
                    rows.getItems().setAll(affichees);
                    ordreRoute.setText(
                            ordre.isEmpty()
                                    ? "Aucune tâche active à ordonnancer. L'historique reste consultable ci-dessous."
                                    : "Ordre de passage conseillé : "
                                            + java.util.stream.IntStream.range(0, ordre.size())
                                                    .mapToObj(
                                                            n ->
                                                                    (n + 1)
                                                                            + ". #"
                                                                            + ordre.get(n)
                                                                                    .getSignalement()
                                                                                    .getId()
                                                                            + " · "
                                                                            + ordre.get(n)
                                                                                    .getSignalement()
                                                                                    .getUrgence())
                                                    .collect(
                                                            java.util.stream.Collectors.joining(
                                                                    "   →   ")));
                    plannedCount.setText(
                            ""
                                    + rows.getItems().stream()
                                            .filter(i -> Intervention.PLANIFIEE.equals(i.getEtat()))
                                            .count());
                    ongoingCount.setText(
                            ""
                                    + rows.getItems().stream()
                                            .filter(i -> Intervention.EN_COURS.equals(i.getEtat()))
                                            .count());
                    doneCount.setText(
                            ""
                                    + rows.getItems().stream()
                                            .filter(i -> Intervention.TERMINEE.equals(i.getEtat()))
                                            .count());
                    if (equipe == null) resumeEquipe.setText("Aucune équipe n'est enregistrée.");
                    else
                        resumeEquipe.setText(
                                equipe.getNom()
                                        + " · "
                                        + equipe.getZone().getNom()
                                        + "\nMembres : "
                                        + String.join(", ", equipe.getMembres())
                                        + "\nÉquipements : "
                                        + String.join(", ", equipe.getEquipement())
                                        + "\nDisponibilité : "
                                        + (equipe.estDisponible()
                                                ? "Disponible"
                                                : "En intervention"));
                };
        equipeChoisie.valueProperty().addListener((o, a, b) -> refresh.run());
        refresh.run();

        var header =
                adminPreview
                        ? boite(
                                "soft-card",
                                texte("Aperçu administrateur", "section-title"),
                                texte(
                                        "Les agents se connectent avec le compte équipe créé à l'inscription. Cet aperçu permet à l'administration de consulter leur file de travail.",
                                        "muted"),
                                champ("Équipe", equipeChoisie),
                                resumeEquipe)
                        : boite(
                                "soft-card",
                                texte("Bienvenue, " + s.compteEquipe().getNom(), "section-title"),
                                resumeEquipe,
                                texte(
                                        "Le tableau ne contient que les interventions affectées à votre équipe.",
                                        "muted"));

        VBox proofCard =
                boite(
                        "photo-card",
                        texte("Preuve après nettoyage", "section-title"),
                        photo,
                        photoLegende);
        HBox workDetails = ligne(boite("card", detail, ligne(demarrer, cloturer)), proofCard);
        HBox.setHgrow(workDetails.getChildren().getFirst(), Priority.ALWAYS);
        content.getChildren()
                .addAll(
                        texte("ESPACE TERRAIN", "eyebrow"),
                        texte("Le travail de mon équipe", "page-title"),
                        header,
                        metrics,
                        boite("soft-card", texte("Ordre de passage", "section-title"), ordreRoute),
                        texte("Interventions actives et historique de l'équipe", "section-title"),
                        rows,
                        workDetails,
                        texte(
                                "Chaque tâche démarre par une prise en charge et se clôture avec une photo de preuve et un commentaire.",
                                "muted"));
    }

    private void agirTache(
            TableView<Intervention> rows, boolean adminPreview, boolean start, ImageView preview) {
        Intervention i = selection(rows);
        if (start) {
            if (adminPreview) s.demarrer(i);
            else s.demarrerPourMonEquipe(i);
        } else {
            FileChooser f = new FileChooser();
            f.setTitle("Ajouter la photo après nettoyage");
            f.getExtensionFilters()
                    .add(new FileChooser.ExtensionFilter("Photos", "*.png", "*.jpg", "*.jpeg"));
            var image = f.showOpenDialog(SceneManager.stage());
            if (image == null) return;
            String commentaire =
                    demander("Commentaire de l'équipe", "Nettoyage terminé et zone sécurisée");
            if (adminPreview) s.cloturer(i, s.importerPhoto(image.toPath()), commentaire);
            else if (i.estRefuseeParAmbassadeur())
                s.remplacerPreuvePourMonEquipe(i, s.importerPhoto(image.toPath()), commentaire);
            else s.cloturerPourMonEquipe(i, s.importerPhoto(image.toPath()), commentaire);
            chargerImage(preview, image.toURI().toString());
        }
        SceneManager.rafraichir();
    }

    private void chargerImage(ImageView view, String path) {
        try {
            if (path == null || path.isBlank()) {
                view.setImage(null);
                return;
            }
            String uri =
                    path.startsWith("file:")
                            ? path
                            : java.nio.file.Path.of(path).toUri().toString();
            view.setImage(
                    path.startsWith("file:") || photoExiste(path) ? new Image(uri, true) : null);
        } catch (RuntimeException ignored) {
            view.setImage(null);
        }
    }

    private boolean photoExiste(String path) {
        try {
            return path != null
                    && !path.isBlank()
                    && java.nio.file.Files.isRegularFile(java.nio.file.Path.of(path));
        } catch (RuntimeException ex) {
            return false;
        }
    }

    private VBox metricCard(String title, Label value, String caption) {
        return boite("card metric", texte(title, "muted"), value, texte(caption, "small"));
    }
}
