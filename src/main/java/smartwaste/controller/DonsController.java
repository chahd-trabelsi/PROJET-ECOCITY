package smartwaste.controller;

import static smartwaste.view.Ui.*;

import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

import smartwaste.model.*;
import smartwaste.model.enums.*;
import smartwaste.util.*;

public class DonsController extends BaseController {
    private String photo;

    protected void construire() {
        s.citoyen();
        s.expirerDons();
        TextField recherche = champ("Rechercher un objet…", "");
        var t = table(s.annonces());
        colonne(t, "Objet", AnnonceDon::getDescription);
        colonne(t, "Catégorie", AnnonceDon::getCategorie);
        colonne(t, "Donneur", a -> a.getDonneur().getNom());
        colonne(t, "État", AnnonceDon::getEtat);
        statut(t, AnnonceDon::getStatut);
        recherche
                .textProperty()
                .addListener(
                        (o, a, b) ->
                                t.getItems()
                                        .setAll(
                                                s.annonces().stream()
                                                        .filter(
                                                                x ->
                                                                        x.getDescription()
                                                                                .toLowerCase()
                                                                                .contains(
                                                                                        b
                                                                                                .toLowerCase()))
                                                        .toList()));
        TextField description = champ("Ex. Lampe de bureau", "");
        var cat = choix("Maison", "Livres", "Vêtements", "Électronique", "Autre");
        var etat = choix("Bon état", "Comme neuf", "À réparer");
        Localisation centre = s.centreQuartierConnecte();
        TextField latitude = champ("Latitude", Double.toString(centre.getLatitude())),
                longitude = champ("Longitude", Double.toString(centre.getLongitude()));
        Label fichier = texte("Photo facultative", "muted");
        content.getChildren()
                .addAll(
                        texte("DONNEZ AVANT DE JETER", "eyebrow"),
                        texte("Une seconde vie commence ici.", "page-title"),
                        recherche,
                        boite(
                                "card",
                                t,
                                ligne(
                                        bouton(
                                                "Réserver",
                                                () -> {
                                                    s.reserver(selection(t));
                                                    SceneManager.rafraichir();
                                                }),
                                        secondaire(
                                                "Confirmer la remise",
                                                () -> {
                                                    s.remise(selection(t));
                                                    SceneManager.rafraichir();
                                                }),
                                        secondaire(
                                                "Proposer un ramassage",
                                                () -> {
                                                    s.ramasser(selection(t));
                                                    SceneManager.rafraichir();
                                                }))),
                        boite(
                                "soft-card",
                                texte("Publier un don", "section-title"),
                                champ("Description *", description),
                                ligne(champ("Catégorie", cat), champ("État", etat)),
                                secondaire(
                                        "Ajouter une photo",
                                        () -> {
                                            FileChooser f = new FileChooser();
                                            var file = f.showOpenDialog(SceneManager.stage());
                                            if (file != null) {
                                                photo = s.importerPhoto(file.toPath());
                                                fichier.setText(file.getName());
                                            }
                                        }),
                                fichier,
                                ligne(
                                        champ("Latitude du don", latitude),
                                        champ("Longitude du don", longitude)),
                                bouton(
                                        "Publier mon don  →",
                                        () -> {
                                            s.publier(
                                                    description.getText(),
                                                    photo,
                                                    cat.getValue(),
                                                    etat.getValue(),
                                                    new Localisation(
                                                            Double.parseDouble(
                                                                    latitude.getText()
                                                                            .replace(',', '.')),
                                                            Double.parseDouble(
                                                                    longitude
                                                                            .getText()
                                                                            .replace(',', '.'))));
                                            SceneManager.rafraichir();
                                        }),
                                texte(
                                        "Un don non réservé expire après 72 h. Son donneur peut alors demander un ramassage.",
                                        "muted")));
    }
}
