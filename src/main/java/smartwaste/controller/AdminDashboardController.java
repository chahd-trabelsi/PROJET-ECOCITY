package smartwaste.controller;

import static smartwaste.view.Ui.*;

import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import smartwaste.model.*;
import smartwaste.model.enums.*;
import smartwaste.util.*;

public class AdminDashboardController extends BaseController {
    protected void construire() {
        var filePriorisee = s.filePriorisee();
        long attente = filePriorisee.size();
        var indicateurs = s.indicateursAdmin();
        var predictions = s.predictionsAdmin();
        var zonesNoires = s.zonesNoiresAdmin();
        var quartiers = s.classementQuartiersAdmin();
        var citoyens = s.classementCitoyens();
        var citoyensTable = table(citoyens.stream().limit(5).toList());
        colonne(citoyensTable, "Rang", x -> citoyens.indexOf(x) + 1);
        colonne(citoyensTable, "Citoyen", Citoyen::getNom);
        colonne(citoyensTable, "Quartier", x -> x.getQuartier().getNom());
        colonne(citoyensTable, "Points", Citoyen::getPoints);
        var quartiersTable = table(quartiers);
        colonne(quartiersTable, "Quartier", Quartier::getNom);
        colonne(quartiersTable, "Propreté", x -> x.getScoreProprete() + " / 100");
        var t = table(filePriorisee);
        colonne(t, "Référence", Signalement::getId);
        colonne(t, "Problème", Signalement::getCategorie);
        colonne(t, "Zone", x -> x.getAuteur().getQuartier());
        colonne(t, "Priorité", x -> x.calculerScoreUrgence() + " · " + x.calculerUrgence());
        colonne(t, "Validation", x -> x.isValide() ? "Validé" : "À examiner");
        statut(t, Signalement::getStatut);
        content.getChildren()
                .addAll(
                        texte("PILOTAGE MUNICIPAL", "eyebrow"),
                        texte("Une vision claire. Des actions utiles.", "page-title"),
                        tuiles(
                                carte("À EXAMINER", attente + "", "Signalements en attente"),
                                carte(
                                        "RÉSOLUS",
                                        indicateurs.getOrDefault("  - RESOLU", "0"),
                                        "Sur "
                                                + indicateurs.getOrDefault(
                                                        "Signalements (hors doublons)", "0")
                                                + " signalements"),
                                carte(
                                        "TAUX DE RÉSOLUTION",
                                        indicateurs.getOrDefault("Taux de résolution", "0 %"),
                                        "Tous les signalements principaux"),
                                carte(
                                        "DÉLAI MOYEN",
                                        indicateurs.getOrDefault("Délai moyen de résolution", "—"),
                                        "De la réception à la clôture"),
                                carte(
                                        "ÉQUIPES DISPONIBLES",
                                        s.equipes().stream()
                                                        .filter(EquipeNettoyage::estDisponible)
                                                        .count()
                                                + " / "
                                                + s.equipes().size(),
                                        "Prêtes pour une affectation")),
                        texte("État de la ville", "section-title"),
                        tuiles(
                                carte(
                                        "DÉCHETS COLLECTÉS",
                                        indicateurs.getOrDefault(
                                                "Déchets collectés (estimation)", "0 kg"),
                                        "Estimation des interventions terminées"),
                                carte(
                                        "CO₂ ÉVITÉ",
                                        indicateurs.getOrDefault("CO2 évité (estimation)", "0 kg"),
                                        "Estimation liée aux gestes réalisés"),
                                carte(
                                        "PRÉVISIONS",
                                        predictions.size() + "",
                                        "Poubelles à surveiller sous 24 h")),
                        boite(
                                "soft-card",
                                texte("Vigilance territoriale", "section-title"),
                                texte(
                                        predictions.isEmpty()
                                                ? "Aucune poubelle ne devrait déborder dans les prochaines 24 heures."
                                                : String.join("\n", predictions),
                                        "muted"),
                                texte(
                                        zonesNoires.isEmpty()
                                                ? "Aucune zone noire récurrente détectée."
                                                : String.join("\n", zonesNoires),
                                        "muted"),
                                texte(
                                        "Propreté par quartier : "
                                                + quartiers.stream()
                                                        .map(
                                                                q ->
                                                                        q.getNom()
                                                                                + " "
                                                                                + q
                                                                                        .getScoreProprete()
                                                                                + "/100")
                                                        .collect(
                                                                java.util.stream.Collectors.joining(
                                                                        " · ")),
                                        "small")),
                        texte("Classements", "section-title"),
                        boite(
                                "card",
                                texte("Citoyens les plus engagés", "section-title"),
                                citoyensTable),
                        boite(
                                "card",
                                texte("Propreté des quartiers", "section-title"),
                                quartiersTable),
                        texte("File priorisée", "section-title"),
                        texte(
                                "Sélectionnez une ligne, validez-la puis confirmez l'équipe proposée.",
                                "muted"),
                        boite(
                                "card",
                                t,
                                ligne(
                                        bouton(
                                                "Valider",
                                                () -> {
                                                    s.valider(selection(t));
                                                    SceneManager.rafraichir();
                                                }),
                                        secondaire(
                                                "Rejeter",
                                                () -> {
                                                    s.rejeter(
                                                            selection(t),
                                                            demander("Motif du rejet", ""));
                                                    SceneManager.rafraichir();
                                                }),
                                        secondaire(
                                                "Affecter à une équipe",
                                                () -> {
                                                    var x = selection(t);
                                                    var suggestion = s.suggerer(x);
                                                    var disponibles = s.equipesDisponiblesPour(x);
                                                    ChoiceDialog<EquipeNettoyage> choix =
                                                            new ChoiceDialog<>(
                                                                    suggestion, disponibles);
                                                    choix.setTitle("Affecter à une équipe");
                                                    choix.setHeaderText(
                                                            "Choisissez l'équipe qui recevra le signalement #"
                                                                    + x.getId()
                                                                    + ".");
                                                    choix.setContentText(
                                                            "Équipes disponibles et équipées :");
                                                    choix.initOwner(SceneManager.stage());
                                                    choix.showAndWait()
                                                            .ifPresent(
                                                                    equipe -> {
                                                                        if (confirmer(
                                                                                "Affecter le signalement #"
                                                                                        + x.getId()
                                                                                        + " à "
                                                                                        + s
                                                                                                .nomEquipe(
                                                                                                        equipe)
                                                                                        + " ?")) {
                                                                            s.affecter(x, equipe);
                                                                            String acces =
                                                                                    s
                                                                                            .adresseConnexionEquipe(
                                                                                                    equipe);
                                                                            info(
                                                                                    acces == null
                                                                                            ? "Signalement affecté à "
                                                                                                    + s
                                                                                                            .nomEquipe(
                                                                                                                    equipe)
                                                                                                    + ". Créez son accès dans « Équipes & terrain » pour que les agents puissent se connecter."
                                                                                            : "Signalement affecté à "
                                                                                                    + s
                                                                                                            .nomEquipe(
                                                                                                                    equipe)
                                                                                                    + ". Il apparaît dans son espace équipe. Connexion de cette équipe : "
                                                                                                    + acces
                                                                                                    + ".");
                                                                        }
                                                                        SceneManager.rafraichir();
                                                                    });
                                                }))),
                        boite(
                                "soft-card",
                                texte("Interventions & traçabilité", "section-title"),
                                ligne(
                                        secondaire(
                                                "Suivre les interventions  →",
                                                () -> SceneManager.page("InterventionsView")),
                                        secondaire(
                                                "Gérer les équipes  →",
                                                () -> SceneManager.page("EquipesView")),
                                        secondaire(
                                                "Exporter CSV",
                                                () -> {
                                                    FileChooser f = new FileChooser();
                                                    f.setInitialFileName("smartwaste-rapport.csv");
                                                    f.getExtensionFilters()
                                                            .add(
                                                                    new FileChooser.ExtensionFilter(
                                                                            "Rapports CSV",
                                                                            "*.csv"));
                                                    var file =
                                                            f.showSaveDialog(SceneManager.stage());
                                                    if (file != null) {
                                                        s.exporter(file.toPath());
                                                        info("Rapport exporté.");
                                                    }
                                                }),
                                        secondaire(
                                                "Journal des actions",
                                                () -> {
                                                    TextArea area =
                                                            new TextArea(
                                                                    String.join("\n", s.journal()));
                                                    area.setEditable(false);
                                                    area.setPrefSize(800, 450);
                                                    Dialog<Void> d = new Dialog<>();
                                                    d.setTitle("Journal des actions");
                                                    d.getDialogPane().setContent(area);
                                                    d.getDialogPane()
                                                            .getButtonTypes()
                                                            .add(ButtonType.CLOSE);
                                                    d.showAndWait();
                                                }))),
                        texte(
                                "Alerte SLA : "
                                        + s.signalementsHorsDelai().size()
                                        + " signalement(s) hors délai. Les scores sont recalculés à chaque affichage.",
                                "muted"));
    }
}
