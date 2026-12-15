package smartwaste.service;

import smartwaste.data.DataManager;
import smartwaste.model.*;
import smartwaste.model.enums.StatutDon;
import smartwaste.model.enums.StatutSignalement;
import smartwaste.model.enums.TypeDechet;
import smartwaste.util.MetierException;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Indicateurs et analyses : capteurs simulés, prédictions de débordement, zones noires,
 * classements, score de propreté, impact écologique et export CSV.
 */
public final class Statistiques {

    private Statistiques() {}

    /** Générateur de nombres aléatoires pour simuler les capteurs. */
    private static final java.util.Random ALEA = new java.util.Random();

    // Simule une mise à jour des capteurs de toutes les DataManager.getPoubelles().
    // Le niveau augmente de 0 à 25 %.
    // Si le niveau dépasse 100 %, on simule le vidage de la poubelle.
    public static void simulerCapteurs() {

        for (Poubelle p : DataManager.getPoubelles()) {

            int niveau = p.getNiveauRemplissage() + ALEA.nextInt(26);

            if (niveau > 100) {
                niveau = ALEA.nextInt(15);
            }

            p.mettreAJourNiveau(niveau);
        }
    }

    // Retourne les DataManager.getPoubelles() qui risquent de déborder dans moins de 24 heures
    public static List<String> predictionsDebordement() {

        ArrayList<Poubelle> candidates = new ArrayList<>();

        for (Poubelle p : DataManager.getPoubelles()) {

            double h = p.heuresAvantDebordement();

            if (h >= 0 && h < 24 && !p.estPleine()) {
                candidates.add(p);
            }
        }

        // Trie les DataManager.getPoubelles() selon le temps estimé avant débordement
        Collections.sort(
                candidates,
                (a, b) -> Double.compare(a.heuresAvantDebordement(), b.heuresAvantDebordement()));

        ArrayList<String> lignes = new ArrayList<>();

        for (Poubelle p : candidates) {

            lignes.add(
                    String.format(
                            "Poubelle #%d (%s) : débordement estimé dans %.1f h",
                            p.getId(), p.getQuartier().getNom(), p.heuresAvantDebordement()));
        }

        return lignes;
    }

    // Recherche les DataManager.getQuartiers() ayant au moins deux dépôts sauvages ou encombrants
    public static List<String> zonesNoires() {

        ArrayList<String> lignes = new ArrayList<>();

        for (Quartier q : DataManager.getQuartiers()) {

            int nb = 0;

            for (Signalement s : q.getSignalements()) {

                if (s.getPrincipal() == null
                        && (s instanceof SignalementDepotSauvage
                                || s instanceof SignalementEncombrant)) {
                    nb++;
                }
            }

            if (nb >= 2) {
                lignes.add(
                        "Zone noire : "
                                + q.getNom()
                                + " ("
                                + nb
                                + " dépôts / encombrants signalés)");
            }
        }

        return lignes;
    }

    // Retourne les citoyens classés selon leurs points, du plus grand au plus petit
    public static List<Citoyen> classementCitoyens() {

        List<Citoyen> liste = DataManager.getCitoyens();

        Collections.sort(liste, (a, b) -> Integer.compare(b.getPoints(), a.getPoints()));

        return liste;
    }

    // Retourne les DataManager.getQuartiers() classés selon leur score de propreté
    public static List<Quartier> classementQuartiers() {

        DataManager.mettreAJourStatistiques();

        ArrayList<Quartier> liste = new ArrayList<>(DataManager.getQuartiers());

        Collections.sort(
                liste, (a, b) -> Integer.compare(b.getScoreProprete(), a.getScoreProprete()));

        return liste;
    }

    // Calcule les indicateurs généraux de l'application
    public static Map<String, String> indicateurs() {

        DataManager.mettreAJourStatistiques();

        LinkedHashMap<String, String> m = new LinkedHashMap<>();

        int total = 0;

        // Tableau qui compte les DataManager.getSignalements() selon leur statut
        int[] parStatut = new int[StatutSignalement.values().length];

        // Compte uniquement les DataManager.getSignalements() principaux
        for (Signalement s : DataManager.getSignalements()) {

            if (s.getPrincipal() == null) {
                total++;
                parStatut[s.getStatut().ordinal()]++;
            }
        }

        m.put("Signalements (hors doublons)", String.valueOf(total));

        // Ajoute le nombre de DataManager.getSignalements() pour chaque statut
        for (StatutSignalement st : StatutSignalement.values()) {
            m.put("  - " + st, String.valueOf(parStatut[st.ordinal()]));
        }

        // Compte les DataManager.getSignalements() selon le type de déchet
        for (TypeDechet t : TypeDechet.values()) {

            int nb = 0;

            for (Signalement s : DataManager.getSignalements()) {
                if (s.getPrincipal() == null && s.getType() == t) {
                    nb++;
                }
            }

            if (nb > 0) {
                m.put("Type " + t, String.valueOf(nb));
            }
        }

        // Calcule le taux de résolution
        double tauxResolution = 0;

        if (total != 0) {
            tauxResolution = 100.0 * parStatut[StatutSignalement.RESOLU.ordinal()] / total;
        }

        m.put("Taux de résolution", String.format("%.0f %%", tauxResolution));

        // Informations concernant les DataManager.getInterventions()
        double sommeHeures = 0;
        int nbTermines = 0;

        double sommeNotes = 0;
        int nbNotes = 0;

        double kg = 0;

        for (Intervention i : DataManager.getInterventions()) {

            // Calcule le délai de résolution des DataManager.getInterventions() terminées
            if (Intervention.TERMINEE.equals(i.getEtat())) {

                sommeHeures +=
                        Duration.between(i.getSignalement().getDate(), i.getDateFin()).toMinutes()
                                / 60.0;

                nbTermines++;
                kg += i.getSignalement().poidsEstimeKg();
            }

            // Calcule la moyenne des notes reçues
            if (i.getNote() > 0) {
                sommeNotes += i.getNote();
                nbNotes++;
            }
        }

        if (nbTermines == 0) {
            m.put("Délai moyen de résolution", "—");
        } else {
            m.put("Délai moyen de résolution", String.format("%.1f h", sommeHeures / nbTermines));
        }

        if (nbNotes == 0) {
            m.put("Satisfaction moyenne", "—");
        } else {
            m.put("Satisfaction moyenne", String.format("%.1f / 5", sommeNotes / nbNotes));
        }

        // Compte les dons qui ont été remis
        int dons = 0;

        for (AnnonceDon a : DataManager.getAnnonces()) {
            if (a.getStatut() == StatutDon.REMIS) {
                dons++;
            }
        }

        // Estimations de déchets évités et de CO2
        double kgDevies = dons * 5.0;

        m.put("Déchets collectés (estimation)", String.format("%.0f kg", kg));

        m.put("Déchets déviés par Éco-Troc (estimation)", String.format("%.0f kg", kgDevies));

        m.put("CO2 évité (estimation)", String.format("%.0f kg", (kg + kgDevies) * 0.5));

        // Nombre total de points distribués
        int pointsDistribues = 0;

        for (Citoyen c : DataManager.getCitoyens()) {
            pointsDistribues += c.getPoints();
        }

        m.put("Points distribués", String.valueOf(pointsDistribues));

        // Nombre de récompenses échangées et de dons réalisés
        m.put(
                "Récompenses échangées (DataManager.getCoupons())",
                String.valueOf(DataManager.getCoupons().size()));
        m.put("Dons réalisés", String.valueOf(dons));

        // Ajoute le score de propreté de chaque quartier
        for (Quartier q : classementQuartiers()) {
            m.put("Propreté " + q.getNom(), q.getScoreProprete() + " / 100");
        }

        return m;
    }

    // Exporte les indicateurs dans un fichier CSV
    // Le point-virgule est utilisé comme séparateur pour Excel en français.
    public static String exporterCSV(String chemin) {

        StringBuilder sb =
                new StringBuilder(
                        "\uFEFFSection;Référence;Valeur 1;Valeur 2;Valeur 3;Valeur 4;Date\r\n");
        for (Map.Entry<String, String> e : indicateurs().entrySet())
            ligneCsv(sb, "Indicateur", e.getKey().trim(), e.getValue(), "", "", "", "");
        for (Signalement s : DataManager.getSignalements()) {
            if (s.getPrincipal() != null) continue;
            ligneCsv(
                    sb,
                    "Signalement",
                    "#" + s.getId(),
                    s.getType().name(),
                    s.getStatut().name(),
                    s.getQuartier().getNom(),
                    s.getUrgence().name() + " · " + s.getScoreUrgence(),
                    s.getDate().toString());
        }
        for (Intervention i : DataManager.getInterventions())
            ligneCsv(
                    sb,
                    "Intervention",
                    "#" + i.getId(),
                    "Signalement #" + i.getSignalement().getId(),
                    i.getEquipe().getNom(),
                    i.getEtat(),
                    i.getCommentaire(),
                    i.getDateFin() == null ? "" : i.getDateFin().toString());
        for (Quartier q : classementQuartiers())
            ligneCsv(sb, "Quartier", q.getNom(), q.getScoreProprete() + " / 100", "", "", "", "");

        try {
            Files.writeString(Path.of(chemin), sb.toString(), StandardCharsets.UTF_8);

        } catch (IOException ex) {
            throw new MetierException("Export impossible : " + ex.getMessage());
        }

        return new File(chemin).getAbsolutePath();
    }

    private static void ligneCsv(StringBuilder sb, String... valeurs) {
        for (int i = 0; i < valeurs.length; i++) {
            if (i > 0) sb.append(';');
            String valeur = valeurs[i] == null ? "" : valeurs[i];
            sb.append('"')
                    .append(valeur.replace("\"", "\"\"").replace("\r", " ").replace("\n", " "))
                    .append('"');
        }
        sb.append("\r\n");
    }
}
