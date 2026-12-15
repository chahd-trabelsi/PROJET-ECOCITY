package smartwaste.controller;

import static smartwaste.view.Ui.*;

import javafx.scene.control.*;
import javafx.scene.layout.*;

import smartwaste.model.*;
import smartwaste.model.enums.TypeDechet;
import smartwaste.util.*;
import smartwaste.view.PlanQuartier;

import java.util.*;

/** Carte de secteur avec filtre de quartier, recherche et repères alignés sur la liste. */
public class PoubellesPointsController extends BaseController {
    @Override
    protected void construire() {
        List<Object> all = s.points();
        TextField recherche = champ("Nom de point, type de déchet…", "");
        ComboBox<String> zone = new ComboBox<>();
        zone.getItems().add("Tous les quartiers");
        s.nomsQuartiers().forEach(zone.getItems()::add);
        zone.setValue("Tous les quartiers");

        var table = table(all);
        colonne(table, "Repère", p -> "#" + (table.getItems().indexOf(p) + 1));
        colonne(table, "Équipement / point", s::nomPoint);
        colonne(table, "Quartier", s::quartierPoint);
        colonne(table, "Déchets acceptés", s::typesPoint);
        colonne(table, "Remplissage", s::fillPoint);
        colonne(table, "Horaires", s::horairesPoint);

        Label detail =
                texte(
                        "Choisissez un repère sur la carte ou une ligne du tableau pour consulter la fiche.",
                        "muted");
        StackPane mapHost = new StackPane();
        Label total = texte("0", "metric-value"),
                capacite = texte("0", "metric-value"),
                alertes = texte("0", "metric-value");
        TilePane indicators =
                tuiles(
                        metricCard("POINTS AFFICHÉS", total, "Après filtres"),
                        metricCard("POUBELLES", capacite, "Équipements connectés"),
                        metricCard("À COLLECTER", alertes, "Remplissage ≥ 80 %"));

        table.getSelectionModel()
                .selectedItemProperty()
                .addListener(
                        (o, previous, p) -> {
                            if (p != null)
                                detail.setText(
                                        s.nomPoint(p)
                                                + "\nQuartier : "
                                                + s.quartierPoint(p)
                                                + " · Déchets : "
                                                + s.typesPoint(p)
                                                + "\nRemplissage : "
                                                + s.fillPoint(p)
                                                + " · Horaires : "
                                                + s.horairesPoint(p));
                        });

        Runnable refresh =
                () -> {
                    String q = zone.getValue();
                    String term =
                            recherche.getText() == null
                                    ? ""
                                    : recherche.getText().trim().toLowerCase(Locale.ROOT);
                    List<Object> filtered =
                            all.stream()
                                    .filter(
                                            p ->
                                                    q == null
                                                            || q.equals("Tous les quartiers")
                                                            || s.quartierPoint(p)
                                                                    .equalsIgnoreCase(q))
                                    .filter(
                                            p ->
                                                    term.isEmpty()
                                                            || s.nomPoint(p)
                                                                    .toLowerCase(Locale.ROOT)
                                                                    .contains(term)
                                                            || s.typesPoint(p)
                                                                    .toLowerCase(Locale.ROOT)
                                                                    .contains(term)
                                                            || s.quartierPoint(p)
                                                                    .toLowerCase(Locale.ROOT)
                                                                    .contains(term))
                                    .toList();
                    table.getItems().setAll(filtered);
                    total.setText("" + filtered.size());
                    capacite.setText(
                            "" + filtered.stream().filter(Poubelle.class::isInstance).count());
                    alertes.setText(
                            ""
                                    + filtered.stream()
                                            .filter(Poubelle.class::isInstance)
                                            .map(Poubelle.class::cast)
                                            .filter(Poubelle::estPleine)
                                            .count());
                    PlanQuartier plan =
                            new PlanQuartier(
                                    filtered,
                                    p -> {
                                        table.getSelectionModel().select(p);
                                        table.scrollTo(p);
                                    });
                    plan.setHeight(360);
                    plan.widthProperty().bind(mapHost.widthProperty().subtract(28));
                    mapHost.getChildren().setAll(plan);
                };
        recherche.textProperty().addListener((o, a, b) -> refresh.run());
        zone.valueProperty().addListener((o, a, b) -> refresh.run());
        refresh.run();

        TextField lat = champ("Latitude", "36.8785"), lon = champ("Longitude", "10.3255");
        ComboBox<TypeDechet> type = choix(TypeDechet.values());
        Button proche =
                bouton(
                        "Trouver le point adapté",
                        () -> {
                            Localisation location =
                                    new Localisation(
                                            Double.parseDouble(lat.getText()),
                                            Double.parseDouble(lon.getText()));
                            Object point = s.plusProche(location, type.getValue());
                            zone.setValue(s.quartierPoint(point));
                            recherche.clear();
                            refresh.run();
                            table.getSelectionModel().select(point);
                            table.scrollTo(point);
                            detail.setText(
                                    s.nomPoint(point)
                                            + " · "
                                            + Math.round(
                                                    location.distanceVers(
                                                            ((PointCollecte) point)
                                                                    .getLocalisation()))
                                            + " m · "
                                            + s.quartierPoint(point)
                                            + " · "
                                            + s.horairesPoint(point));
                        });

        content.getChildren()
                .addAll(
                        texte("LE BON GESTE, AU BON ENDROIT", "eyebrow"),
                        texte("Carte des points de collecte", "page-title"),
                        texte(
                                "La carte est schématique. Les repères numérotés correspondent aux lignes du tableau ; le nord est indiqué en haut à gauche.",
                                "muted"),
                        indicators,
                        boite(
                                "card",
                                texte("Carte du secteur", "section-title"),
                                ligne(champ("Quartier", zone), champ("Rechercher", recherche)),
                                mapHost,
                                ligne(
                                        texte("●  Poubelle peu remplie", "badge"),
                                        texte("●  À moitié pleine", "badge amber"),
                                        texte("●  À vider", "badge red"),
                                        texte("●  Point de collecte", "badge blue")),
                                texte(
                                        "Cliquez sur un numéro pour sélectionner sa ligne et lire les détails ci-dessous.",
                                        "small"),
                                detail),
                        boite("card", texte("Liste des équipements", "section-title"), table),
                        boite(
                                "card",
                                texte("Chercher le point adapté à un déchet", "section-title"),
                                ligne(
                                        champ("Latitude de départ", lat),
                                        champ("Longitude de départ", lon),
                                        champ("Type de déchet", type)),
                                proche));

        if (s.estAdmin())
            content.getChildren()
                    .addAll(
                            ligne(
                                    secondaire(
                                            "+ Ajouter un point de collecte", () -> edition(null)),
                                    secondaire(
                                            "Modifier le point sélectionné",
                                            () -> edition(selection(table))),
                                    secondaire(
                                            "Supprimer l'équipement sélectionné",
                                            () -> {
                                                if (confirmer("Supprimer cet équipement ?")) {
                                                    s.supprimerPoint(selection(table));
                                                    SceneManager.rafraichir();
                                                }
                                            })),
                            ligne(
                                    secondaire(
                                            "+ Ajouter une poubelle", () -> editerPoubelle(null)),
                                    secondaire(
                                            "Modifier la poubelle sélectionnée",
                                            () -> {
                                                Object selected = selection(table);
                                                Validator.exiger(
                                                        selected instanceof Poubelle,
                                                        "Sélectionnez une poubelle dans la liste.");
                                                editerPoubelle((Poubelle) selected);
                                            }),
                                    secondaire(
                                            "Simuler les capteurs",
                                            () -> {
                                                s.simuler();
                                                SceneManager.rafraichir();
                                            })));

        TextField objet = champ("Ex. pile, bouteille, journal…", "");
        content.getChildren()
                .add(
                        boite(
                                "soft-card",
                                texte("Guide de tri", "section-title"),
                                ligne(
                                        objet,
                                        secondaire(
                                                "Où le jeter ?",
                                                () -> {
                                                    TypeDechet dechet =
                                                            s.guideDeTri(objet.getText());
                                                    Validator.exiger(
                                                            dechet != null,
                                                            "Objet inconnu. Essayez : pile, téléphone, verre, journal, plastique.");
                                                    Localisation depart =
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
                                                                                            '.')));
                                                    PointCollecte p = s.plusProche(depart, dechet);
                                                    info(
                                                            dechet
                                                                    + " → "
                                                                    + p.getNom()
                                                                    + " · "
                                                                    + p.getHoraires());
                                                }))));
    }

    private VBox metricCard(String title, Label value, String caption) {
        return boite("card metric", texte(title, "muted"), value, texte(caption, "small"));
    }

    private void edition(Object selected) {
        if (selected != null && !(selected instanceof PointCollecte))
            throw new MetierException(
                    "Les poubelles connectées sont mises à jour par leurs capteurs.");
        PointCollecte p = (PointCollecte) selected;
        String n = demander("Nom", p == null ? "Nouveau point" : p.getNom());
        String q =
                demander(
                        "Quartier (saisie libre)",
                        p == null ? s.nomQuartierParDefaut() : p.getQuartier().getNom());
        String h = demander("Horaires", p == null ? "08h - 18h" : p.getHoraires());
        double latitude =
                Double.parseDouble(
                        demander(
                                "Latitude",
                                p == null ? "36.8785" : "" + p.getLocalisation().getLatitude()));
        double longitude =
                Double.parseDouble(
                        demander(
                                "Longitude",
                                p == null ? "10.3255" : "" + p.getLocalisation().getLongitude()));
        String typesSaisis =
                demander(
                        "Types acceptés (séparés par des virgules)",
                        p == null
                                ? String.join(
                                        ",",
                                        Arrays.stream(TypeDechet.values()).map(Enum::name).toList())
                                : String.join(
                                        ",",
                                        p.getTypesAcceptes().stream().map(Enum::name).toList()));
        List<TypeDechet> types =
                Arrays.stream(typesSaisis.split(","))
                        .map(String::trim)
                        .filter(x -> !x.isEmpty())
                        .map(x -> TypeDechet.valueOf(x.toUpperCase(Locale.ROOT)))
                        .distinct()
                        .toList();
        Quartier quartier = s.quartier(q);
        Localisation location = new Localisation(latitude, longitude);
        if (p == null) s.ajouterPoint(new PointCollecte(n, types, h, location, quartier));
        else s.modifierPoint(p, n, h, q, types, location);
        SceneManager.rafraichir();
    }

    private void editerPoubelle(Poubelle p) {
        TypeDechet type =
                TypeDechet.valueOf(
                        demander(
                                        "Type de déchet ("
                                                + String.join(
                                                        ",",
                                                        Arrays.stream(TypeDechet.values())
                                                                .map(Enum::name)
                                                                .toList())
                                                + ")",
                                        p == null
                                                ? TypeDechet.PLASTIQUE.name()
                                                : p.getType().name())
                                .trim()
                                .toUpperCase(Locale.ROOT));
        double capacite =
                Double.parseDouble(
                        demander(
                                        "Capacité en litres",
                                        p == null ? "240" : Double.toString(p.getCapacite()))
                                .replace(',', '.'));
        int niveau =
                Integer.parseInt(
                        demander(
                                "Remplissage (0 à 100 %)",
                                p == null ? "0" : Integer.toString(p.getNiveauRemplissage())));
        String nomQuartier =
                demander(
                        "Quartier",
                        p == null ? s.nomQuartierParDefaut() : p.getQuartier().getNom());
        double latitude =
                Double.parseDouble(
                        demander(
                                        "Latitude",
                                        p == null
                                                ? "36.8785"
                                                : Double.toString(
                                                        p.getLocalisation().getLatitude()))
                                .replace(',', '.'));
        double longitude =
                Double.parseDouble(
                        demander(
                                        "Longitude",
                                        p == null
                                                ? "10.3255"
                                                : Double.toString(
                                                        p.getLocalisation().getLongitude()))
                                .replace(',', '.'));
        Quartier quartier = s.quartier(nomQuartier);
        Localisation localisation = new Localisation(latitude, longitude);
        if (p == null)
            s.ajouterPoubelle(new Poubelle(type, capacite, niveau, localisation, quartier));
        else s.modifierPoubelle(p, type, capacite, niveau, localisation, quartier);
        SceneManager.rafraichir();
    }
}
