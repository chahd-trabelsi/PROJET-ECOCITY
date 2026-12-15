package smartwaste.service;

import smartwaste.data.DataManager;
import smartwaste.model.*;
import smartwaste.model.enums.TypeDechet;
import smartwaste.model.interfaces.Localisable;

import java.util.ArrayList;
import java.util.List;

/** Aide à la localisation : point le plus proche (Haversine), guide de tri et sites sensibles. */
public final class Cartographie {

    private Cartographie() {}

    // Recherche l'objet le plus proche d'une position donnée.
    // T représente le type d'objet, qui doit implémenter Localisable.
    public static <T extends Localisable> T plusProche(List<T> liste, Localisation pos) {

        T meilleur = null;
        double dmin = Double.MAX_VALUE;

        for (T t : liste) {

            double distance = t.getLocalisation().distanceVers(pos);

            if (distance < dmin) {
                dmin = distance;
                meilleur = t;
            }
        }

        return meilleur;
    }

    // Recherche le point de collecte le plus proche
    // qui accepte le type de déchet demandé.
    // Si type vaut null, tous les points de collecte sont acceptés.
    public static PointCollecte pointCollecteLePlusProche(Localisation pos, TypeDechet type) {

        ArrayList<PointCollecte> candidats = new ArrayList<>();

        for (PointCollecte p : DataManager.getPointsCollecte()) {

            if (type == null || p.accepte(type)) {
                candidats.add(p);
            }
        }

        return plusProche(candidats, pos);
    }

    // Guide de tri : reconnaît le type de déchet grâce à des mots-clés.
    // Retourne null si aucun mot-clé n'est reconnu.
    public static TypeDechet guideDeTri(String objet) {

        if (objet == null) {
            return null;
        }

        String o = objet.toLowerCase();

        // Chaque ligne contient un type de déchet suivi de ses mots-clés
        String[][] regles = {
            {
                "DANGEREUX",
                "peinture",
                "chimique",
                "médicament",
                "medicament",
                "solvant",
                "huile",
                "pesticide",
                "acide"
            },
            {
                "ELECTRONIQUE",
                "pile",
                "batterie",
                "téléphone",
                "telephone",
                "ordinateur",
                "câble",
                "cable",
                "écran",
                "ecran",
                "chargeur"
            },
            {"VERRE", "verre", "bocal", "miroir"},
            {
                "ENCOMBRANT",
                "canapé",
                "canape",
                "matelas",
                "meuble",
                "frigo",
                "armoire",
                "table",
                "chaise"
            },
            {"PAPIER", "papier", "carton", "journal", "magazine", "livre", "cahier"},
            {
                "ORGANIQUE",
                "épluchure",
                "epluchure",
                "restes",
                "organique",
                "fruit",
                "légume",
                "legume",
                "pain"
            },
            {"PLASTIQUE", "plastique", "bouteille", "sachet", "emballage", "bidon", "canette"}
        };

        // Parcourt les règles et compare les mots-clés avec le texte
        for (String[] regle : regles) {

            for (int i = 1; i < regle.length; i++) {

                if (o.contains(regle[i])) {
                    return TypeDechet.valueOf(regle[0]);
                }
            }
        }

        return null;
    }

    // Calcule le centre approximatif d'un quartier.
    // Utilise la moyenne des positions des DataManager.getPoubelles() et des points de collecte.
    // Si le quartier ne contient aucun de ces objets, retourne le centre de Tunis.
    public static Localisation centreDe(Quartier q) {

        double lat = 0;
        double lon = 0;
        int n = 0;

        if (q != null) {

            for (Poubelle p : q.getPoubelles()) {
                lat += p.getLocalisation().getLatitude();
                lon += p.getLocalisation().getLongitude();
                n++;
            }

            for (PointCollecte p : q.getPointsCollecte()) {
                lat += p.getLocalisation().getLatitude();
                lon += p.getLocalisation().getLongitude();
                n++;
            }
        }

        if (n == 0) {
            return new Localisation(36.8065, 10.1815);
        }

        return new Localisation(lat / n, lon / n);
    }

    // Retourne tous les sites sensibles de tous les DataManager.getQuartiers()
    public static List<SiteSensible> getSites() {

        ArrayList<SiteSensible> liste = new ArrayList<>();

        for (Quartier q : DataManager.getQuartiers()) {
            liste.addAll(q.getSites());
        }

        return liste;
    }
}
