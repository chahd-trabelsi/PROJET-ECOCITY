package smartwaste.controller;

import static smartwaste.view.Ui.*;

import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.stage.FileChooser;

import smartwaste.model.*;
import smartwaste.model.enums.*;
import smartwaste.util.*;

import java.util.*;

public class EquipesController extends BaseController {
    protected void construire() {
        var equipes = table(s.equipes());
        colonne(equipes, "Équipe", s::nomEquipe);
        colonne(equipes, "Zone", e -> e.getZone().getNom());
        colonne(equipes, "Membres", e -> e.getMembres().size());
        colonne(equipes, "Équipement", EquipeNettoyage::getEquipement);
        statut(equipes, e -> e.estDisponible() ? "DISPONIBLE" : "INDISPONIBLE");
        var interventions = table(s.interventions());
        colonne(interventions, "Signalement", i -> i.getSignalement().getId());
        colonne(interventions, "Équipe", i -> s.nomEquipe(i.getEquipe()));
        colonne(
                interventions,
                "Début",
                i -> i.getDateDebut() == null ? "À démarrer" : i.getDateDebut());
        statut(interventions, Intervention::getEtat);
        content.getChildren()
                .addAll(
                        texte("COORDONNER LES ACTIONS", "eyebrow"),
                        texte("Équipes & interventions", "page-title"),
                        boite(
                                "card",
                                equipes,
                                ligne(
                                        secondaire(
                                                "+ Ajouter une équipe",
                                                () -> {
                                                    String nom = demander("Nom de l'équipe", "");
                                                    String zone = demander("Zone", "Centre-ville");
                                                    int membres =
                                                            Integer.parseInt(
                                                                    demander(
                                                                            "Nombre de membres",
                                                                            "3"));
                                                    Quartier quartier = s.quartier(zone);
                                                    List<String> noms =
                                                            java.util.stream.IntStream.rangeClosed(
                                                                            1, membres)
                                                                    .mapToObj(i -> "Agent " + i)
                                                                    .toList();
                                                    s.ajouterEquipe(
                                                            new EquipeNettoyage(
                                                                    nom,
                                                                    noms,
                                                                    List.of(
                                                                            EquipeNettoyage.BENNE,
                                                                            EquipeNettoyage
                                                                                    .ENCOMBRANTS,
                                                                            EquipeNettoyage
                                                                                    .DANGEREUX,
                                                                            EquipeNettoyage.DEEE),
                                                                    quartier));
                                                    SceneManager.rafraichir();
                                                }),
                                        secondaire(
                                                "Créer un accès équipe", () -> creerAcces(equipes)),
                                        secondaire(
                                                "Modifier l'équipe",
                                                () -> modifierEquipe(selection(equipes)))),
                                ligne(
                                        secondaire(
                                                "Changer la disponibilité",
                                                () -> {
                                                    var e = selection(equipes);
                                                    s.changerDisponibilite(e, !e.estDisponible());
                                                    SceneManager.rafraichir();
                                                }),
                                        secondaire(
                                                "Ordre de passage",
                                                () -> afficherOrdre(selection(equipes))),
                                        secondaire(
                                                "Supprimer l'équipe",
                                                () -> {
                                                    if (confirmer(
                                                            "Supprimer cette équipe disponible ?")) {
                                                        s.supprimerEquipe(selection(equipes));
                                                        SceneManager.rafraichir();
                                                    }
                                                }))),
                        texte("Espace terrain · supervisé par l'administrateur", "section-title"),
                        boite(
                                "card",
                                interventions,
                                ligne(
                                        bouton(
                                                "Démarrer",
                                                () -> {
                                                    s.demarrer(selection(interventions));
                                                    SceneManager.rafraichir();
                                                }),
                                        secondaire(
                                                "Clôturer avec une photo après",
                                                () -> {
                                                    var i = selection(interventions);
                                                    FileChooser f = new FileChooser();
                                                    f.getExtensionFilters()
                                                            .add(
                                                                    new FileChooser.ExtensionFilter(
                                                                            "Photos", "*.png",
                                                                            "*.jpg", "*.jpeg"));
                                                    var file =
                                                            f.showOpenDialog(SceneManager.stage());
                                                    if (file != null) {
                                                        String photo =
                                                                s.importerPhoto(file.toPath());
                                                        s.cloturer(
                                                                i,
                                                                photo,
                                                                demander(
                                                                        "Commentaire de clôture",
                                                                        "Nettoyage effectué"));
                                                        SceneManager.rafraichir();
                                                    }
                                                }))),
                        texte(
                                "Cette version locale regroupe les actions de terrain dans le compte municipal. Les nouveaux effectifs sont équipés pour tous les types, à la position du centre de démonstration.",
                                "muted"));
    }

    private void afficherOrdre(EquipeNettoyage equipe) {
        var ordre = s.ordreDePassage(equipe);
        String texte =
                ordre.isEmpty()
                        ? "Aucune intervention active pour cette équipe."
                        : java.util.stream.IntStream.range(0, ordre.size())
                                .mapToObj(
                                        n -> {
                                            var i = ordre.get(n);
                                            return (n + 1)
                                                    + ". Signalement #"
                                                    + i.getSignalement().getId()
                                                    + " · "
                                                    + i.getSignalement().getCategorie()
                                                    + " · "
                                                    + i.getSignalement().getUrgence()
                                                    + " ("
                                                    + i.getSignalement().calculerScoreUrgence()
                                                    + ") · "
                                                    + i.getSignalement().getQuartier().getNom()
                                                    + " · "
                                                    + i.getSignalement().getLocalisation();
                                        })
                                .collect(java.util.stream.Collectors.joining("\n"));
        TextArea details = new TextArea(texte);
        details.setEditable(false);
        details.setWrapText(true);
        details.setPrefSize(680, 340);
        Alert dialog = new Alert(Alert.AlertType.INFORMATION);
        dialog.setTitle("Ordre de passage calculé");
        dialog.setHeaderText(equipe.getNom() + " · urgence puis proximité");
        dialog.getDialogPane().setContent(details);
        dialog.showAndWait();
    }

    private void modifierEquipe(EquipeNettoyage equipe) {
        String nom = demander("Nom de l'équipe", equipe.getNom());
        String membres =
                demander(
                        "Membres (séparés par des virgules)",
                        String.join(", ", equipe.getMembres()));
        String equipements =
                demander(
                        "Équipements (BENNE, ENCOMBRANTS, DANGEREUX, DEEE)",
                        String.join(", ", equipe.getEquipement()));
        String zone = demander("Quartier de rattachement", equipe.getZone().getNom());
        List<String> listeMembres =
                Arrays.stream(membres.split(","))
                        .map(String::trim)
                        .filter(x -> !x.isEmpty())
                        .toList();
        List<String> listeEquipements =
                Arrays.stream(equipements.split(","))
                        .map(String::trim)
                        .filter(x -> !x.isEmpty())
                        .map(x -> x.toUpperCase(Locale.ROOT))
                        .toList();
        s.modifierEquipe(equipe, nom, listeMembres, listeEquipements, zone);
        SceneManager.rafraichir();
    }

    private void creerAcces(TableView<EquipeNettoyage> equipes) {
        EquipeNettoyage equipe = selection(equipes);
        TextField responsable = new TextField();
        responsable.setPromptText("Nom du responsable");
        TextField email = new TextField();
        email.setPromptText("Adresse e-mail de connexion");
        PasswordField password = new PasswordField();
        password.setPromptText("6 caractères minimum");
        GridPane fields = new GridPane();
        fields.setHgap(10);
        fields.setVgap(10);
        fields.addRow(0, new Label("Équipe"), new Label(equipe.getNom()));
        fields.addRow(1, new Label("Responsable"), responsable);
        fields.addRow(2, new Label("E-mail"), email);
        fields.addRow(3, new Label("Mot de passe"), password);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Créer un accès équipe");
        dialog.setHeaderText("Le compte n'aura accès qu'aux interventions de cette équipe.");
        dialog.getDialogPane().setContent(fields);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.initOwner(SceneManager.stage());
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            s.creerCompteEquipe(equipe, responsable.getText(), email.getText(), password.getText());
            info("Accès équipe créé. À la connexion, le rôle sera détecté automatiquement.");
        }
    }
}
