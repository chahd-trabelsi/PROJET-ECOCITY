package smartwaste.controller;

import static smartwaste.view.Ui.*;

import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import smartwaste.model.*;
import smartwaste.model.enums.*;
import smartwaste.util.*;

public class SignalementFormController extends BaseController {
    private String photo;

    protected void construire() {
        s.citoyen();
        var categorie = choix("Poubelle pleine", "Dépôt sauvage", "Encombrant", "Déchet dangereux");
        var type = choix(TypeDechet.values());
        TextArea description = new TextArea();
        description.setPromptText("Décrivez le problème et les repères utiles…");
        description.setPrefRowCount(3);
        description.setWrapText(true);
        TextField lat = champ("Latitude", "36.805"), lon = champ("Longitude", "10.181");
        CheckBox sensible = new CheckBox("À proximité d'une école, d'un hôpital ou d'un marché");
        Label fichier = texte("Aucune photo sélectionnée", "muted");
        Button choisir =
                secondaire(
                        "Ajouter une photo (PNG / JPEG)",
                        () -> {
                            FileChooser f = new FileChooser();
                            f.getExtensionFilters()
                                    .add(
                                            new FileChooser.ExtensionFilter(
                                                    "Photos", "*.png", "*.jpg", "*.jpeg"));
                            var file = f.showOpenDialog(SceneManager.stage());
                            if (file != null) {
                                photo = s.importerPhoto(file.toPath());
                                fichier.setText(file.getName());
                            }
                        });
        categorie
                .valueProperty()
                .addListener(
                        (o, a, b) -> {
                            boolean typeFixe =
                                    "Encombrant".equals(b) || "Déchet dangereux".equals(b);
                            type.setDisable(typeFixe);
                            if ("Encombrant".equals(b)) type.setValue(TypeDechet.ENCOMBRANT);
                            else if ("Déchet dangereux".equals(b))
                                type.setValue(TypeDechet.DANGEREUX);
                            else if (typeFixe == false
                                    && (type.getValue() == TypeDechet.ENCOMBRANT
                                            || type.getValue() == TypeDechet.DANGEREUX))
                                type.setValue(TypeDechet.PLASTIQUE);
                        });
        content.getChildren()
                .addAll(
                        texte("AGIR DANS MON QUARTIER", "eyebrow"),
                        texte("Signaler un problème", "page-title"),
                        texte(
                                "Un seul formulaire. Le service municipal prend ensuite le relais.",
                                "muted"),
                        boite(
                                "card",
                                champ("Nature du problème", categorie),
                                champ("Type de déchet", type),
                                champ("Description *", description),
                                ligne(champ("Latitude *", lat), champ("Longitude *", lon)),
                                sensible,
                                choisir,
                                fichier,
                                bouton(
                                        "Envoyer le signalement  →",
                                        () -> {
                                            var report =
                                                    s.signaler(
                                                            categorie.getValue(),
                                                            type.getValue(),
                                                            description.getText(),
                                                            photo,
                                                            new Localisation(
                                                                    Double.parseDouble(
                                                                            lat.getText()
                                                                                    .replace(
                                                                                            ',',
                                                                                            '.')),
                                                                    Double.parseDouble(
                                                                            lon.getText()
                                                                                    .replace(
                                                                                            ',',
                                                                                            '.'))),
                                                            sensible.isSelected());
                                            info(
                                                    "Signalement enregistré sous #"
                                                            + report.getId()
                                                            + ". Les problèmes similaires proches sont regroupés.");
                                            SceneManager.page("SignalementsListView");
                                        }),
                                secondaire(
                                        "Confirmer un problème déjà signalé à proximité",
                                        () -> {
                                            Localisation l =
                                                    new Localisation(
                                                            Double.parseDouble(lat.getText()),
                                                            Double.parseDouble(lon.getText()));
                                            var proches = s.voisins(l);
                                            Validator.exiger(
                                                    !proches.isEmpty(),
                                                    "Aucun signalement actif à moins de 50 mètres.");
                                            ChoiceDialog<
                                                            smartwaste.service.SmartWasteService
                                                                    .SignalementVoisin>
                                                    choix =
                                                            new ChoiceDialog<>(
                                                                    proches.getFirst(), proches);
                                            choix.setTitle("Confirmer un signalement proche");
                                            choix.setHeaderText(
                                                    "Sélectionnez le problème constaté");
                                            choix.showAndWait()
                                                    .ifPresent(
                                                            x -> {
                                                                s.confirmer(x.id(), l);
                                                                info("Confirmation enregistrée.");
                                                                SceneManager.page(
                                                                        "SignalementsListView");
                                                            });
                                        })),
                        boite(
                                "soft-card",
                                texte("Et après ?", "section-title"),
                                texte(
                                        "Réception → Validation → Affectation → Nettoyage → Votre évaluation\nLes points sont attribués après validation. Une photo facilite le traitement.",
                                        "muted")));
    }
}
