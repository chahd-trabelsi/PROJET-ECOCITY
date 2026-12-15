package smartwaste.controller;

import static smartwaste.view.Ui.*;

import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import smartwaste.model.*;
import smartwaste.model.enums.*;
import smartwaste.util.*;

public class CitoyenDashboardController extends BaseController {
    @Override
    protected boolean avecBanniere() {
        return false;
    }

    protected void construire() {
        Citoyen c = s.citoyen();
        long resolus =
                s.signalements().stream()
                        .filter(x -> x.getStatut() == StatutSignalement.RESOLU)
                        .count();
        content.getChildren()
                .addAll(
                        texte(
                                s.estAmbassadeur()
                                        ? "ESPACE CITOYEN AMBASSADEUR"
                                        : "VOTRE QUARTIER, VOTRE IMPACT",
                                "eyebrow"),
                        ligne(
                                texte("Bonjour " + c.getNom().split(" ")[0] + ".", "page-title"),
                                texte(c.getQuartier().getNom(), "badge")));
        if (s.estAmbassadeur()) {
            long aVerifier =
                    s.interventionsDuQuartierAmbassadeur().stream()
                            .filter(i -> Intervention.TERMINEE.equals(i.getEtat()))
                            .filter(
                                    i ->
                                            i.getSignalement().getQuartier() == c.getQuartier()
                                                    && !i.estValideeParAmbassadeur()
                                                    && !i.estRefuseeParAmbassadeur())
                            .count();
            content.getChildren()
                    .add(
                            boite(
                                    "soft-card",
                                    texte("Votre rôle d'ambassadeur", "section-title"),
                                    texte(
                                            "Vérifiez les preuves de nettoyage dans votre quartier. Chaque validation donne 5 points et informe l'auteur du signalement.",
                                            "muted"),
                                    ligne(
                                            carte(
                                                    "À VÉRIFIER",
                                                    "" + aVerifier,
                                                    "Preuves de nettoyage"),
                                            bouton(
                                                    "Ouvrir mes vérifications  →",
                                                    () ->
                                                            SceneManager.page(
                                                                    "VerificationsView")))));
        }
        content.getChildren()
                .addAll(
                        smartwaste.view.EcoArt.accueil(
                                "Une planète vivante.\nUne ville qui respire.",
                                "Signalez, réutilisez et donnez une seconde vie aux objets. Chaque geste fait grandir votre quartier.",
                                ligne(
                                        bouton(
                                                "+  Signaler",
                                                () -> SceneManager.page("SignalementFormView")),
                                        secondaire(
                                                "Explorer la carte  →",
                                                () -> SceneManager.page("PoubellesPointsView")))),
                        tuiles(
                                carte(
                                        "ÉCO-WALLET",
                                        c.getEcoWallet().getSolde() + " pts",
                                        "Votre solde disponible"),
                                carte(
                                        "MES SIGNALEMENTS",
                                        s.signalements().size() + "",
                                        "Dont " + resolus + " résolu(s)"),
                                carte(
                                        "MON NIVEAU",
                                        c.getNiveau().name().replace("ECO_", "").replace('_', ' '),
                                        "Fiabilité : " + c.getScoreFiabilite() + " / 100")),
                        smartwaste.view.EcoArt.cartePaysage(
                                "Demain se construit aujourd'hui.",
                                "Moins de déchets. Plus de nature. Une ville à partager."),
                        texte("Votre suivi en un coup d'œil", "section-title"));
        var table = table(s.signalements());
        colonne(table, "Référence", Signalement::getId);
        colonne(table, "Problème", Signalement::getCategorie);
        colonne(table, "Description", Signalement::getDescription);
        statut(table, Signalement::getStatut);
        content.getChildren()
                .add(
                        boite(
                                "card",
                                table,
                                secondaire(
                                        "Voir mes signalements  →",
                                        () -> SceneManager.page("SignalementsListView"))));
        ProgressBar progress = new ProgressBar(Math.min(1, c.getEcoWallet().getSolde() / 500.0));
        progress.setMaxWidth(Double.MAX_VALUE);
        int rang = s.rangCitoyenConnecte();
        String objectif =
                s.estAmbassadeur()
                        ? "Vous êtes ambassadeur habilité dans votre quartier."
                        : "500 points et une fiabilité élevée sont nécessaires pour devenir ambassadeur.";
        content.getChildren()
                .addAll(
                        boite(
                                "soft-card",
                                texte(
                                        s.estAmbassadeur()
                                                ? "Votre engagement ambassadeur"
                                                : "Prochain cap : Éco-héros",
                                        "section-title"),
                                progress,
                                texte(objectif, "muted")),
                        tuiles(
                                carte(
                                        "MON CLASSEMENT",
                                        rang > 0 ? "#" + rang : "—",
                                        "Parmi les citoyens"),
                                carte("MES BADGES", c.getBadges().size() + "", "Badges obtenus"),
                                secondaire(
                                        "Voir le catalogue et mon historique  →",
                                        () -> SceneManager.page("RecompensesView")),
                                secondaire(
                                        "Consulter le classement des citoyens  →",
                                        () -> {
                                            var classement = s.classementCitoyens();
                                            String contenu =
                                                    classement.stream()
                                                            .limit(10)
                                                            .map(
                                                                    x ->
                                                                            "#"
                                                                                    + (classement
                                                                                                    .indexOf(
                                                                                                            x)
                                                                                            + 1)
                                                                                    + "  "
                                                                                    + x.getNom()
                                                                                    + " · "
                                                                                    + x.getQuartier()
                                                                                            .getNom()
                                                                                    + " · "
                                                                                    + x.getPoints()
                                                                                    + " pts")
                                                            .collect(
                                                                    java.util.stream.Collectors
                                                                            .joining("\n"));
                                            TextArea area =
                                                    new TextArea(
                                                            contenu.isBlank()
                                                                    ? "Aucun classement disponible."
                                                                    : contenu);
                                            area.setEditable(false);
                                            area.setPrefSize(520, 320);
                                            Alert dialog = new Alert(Alert.AlertType.INFORMATION);
                                            dialog.setTitle("Classement écologique");
                                            dialog.setHeaderText("Citoyens les plus engagés");
                                            dialog.getDialogPane().setContent(area);
                                            dialog.showAndWait();
                                        })));
    }
}
