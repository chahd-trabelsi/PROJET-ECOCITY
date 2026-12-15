package smartwaste.service;

import smartwaste.data.DataManager;
import smartwaste.model.*;
import smartwaste.model.enums.StatutSignalement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Requêtes et règles d'exploitation autour des signalements : file priorisée, suggestion d'équipe
 * (zone, disponibilité, équipement) et ordre de passage d'une équipe.
 */
public final class TraitementSignalements {

    private TraitementSignalements() {}

    // Retourne les DataManager.getSignalements() principaux en attente,
    // classés du plus urgent au moins urgent
    public static List<Signalement> filePriorisee() {

        ArrayList<Signalement> file = new ArrayList<>();

        for (Signalement s : DataManager.getSignalements()) {
            if (s.getPrincipal() == null && s.getStatut() == StatutSignalement.EN_ATTENTE) {

                // Le score est recalculé car l'ancienneté évolue avec le temps
                s.recalculerUrgence();
                file.add(s);
            }
        }

        Collections.sort(
                file,
                (a, b) -> Integer.compare(b.calculerScoreUrgence(), a.calculerScoreUrgence()));

        return file;
    }

    // Retourne les DataManager.getSignalements() créés par un citoyen
    public static List<Signalement> signalementsDe(Citoyen c) {

        ArrayList<Signalement> liste = new ArrayList<>();

        for (Signalement s : DataManager.getSignalements()) {
            if (s.getAuteur() == c) {
                liste.add(s);
            }
        }

        Collections.reverse(liste);
        return liste;
    }

    // Recherche l'intervention associée à un signalement
    public static Intervention interventionDe(Signalement s) {

        Signalement cible = s;

        // Si le signalement est un doublon, on cherche l'intervention du principal
        if (s.getPrincipal() != null) {
            cible = s.getPrincipal();
        }

        for (Intervention i : DataManager.getInterventions()) {
            if (i.getSignalement() == cible) {
                return i;
            }
        }

        return null;
    }

    // Propose une équipe disponible et équipée, en privilégiant le quartier puis la proximité.
    public static EquipeNettoyage suggererEquipe(Signalement s) {

        EquipeNettoyage meilleure = null;

        for (EquipeNettoyage e : DataManager.getEquipes()) {

            // Ignore les équipes indisponibles ou non équipées
            if (!e.estDisponible() || !e.peutTraiter(s.getType())) {
                continue;
            }

            if (meilleure == null) {
                meilleure = e;
                continue;
            }

            boolean memeZoneE = e.getZone() == s.getQuartier();
            boolean memeZoneM = meilleure.getZone() == s.getQuartier();

            // Si une seule équipe est dans le bon quartier, on la choisit
            if (memeZoneE != memeZoneM) {
                if (memeZoneE) {
                    meilleure = e;
                }
            } else if (Cartographie.centreDe(e.getZone()).distanceVers(s.getLocalisation())
                    < Cartographie.centreDe(meilleure.getZone())
                            .distanceVers(s.getLocalisation())) {
                meilleure = e;
            }
        }

        return meilleure;
    }

    // Organise l'ordre de passage des DataManager.getInterventions() d'une équipe.
    // On commence par la plus urgente, puis on choisit la plus proche.
    public static List<Intervention> ordreDePassage(EquipeNettoyage e) {

        ArrayList<Intervention> restantes = new ArrayList<>();

        // Récupère les DataManager.getInterventions() qui ne sont pas terminées
        for (Intervention i : DataManager.getInterventions()) {
            if (i.getEquipe() == e && !Intervention.TERMINEE.equals(i.getEtat())) {
                i.getSignalement().recalculerUrgence();
                restantes.add(i);
            }
        }

        ArrayList<Intervention> ordre = new ArrayList<>();

        if (restantes.isEmpty()) {
            return ordre;
        }

        // Recherche l'intervention ayant le score d'urgence le plus élevé
        Intervention courante = restantes.get(0);

        for (Intervention i : restantes) {
            if (i.getSignalement().getScoreUrgence()
                    > courante.getSignalement().getScoreUrgence()) {
                courante = i;
            }
        }

        restantes.remove(courante);
        ordre.add(courante);

        // Ajoute ensuite à chaque étape l'intervention la plus proche
        while (!restantes.isEmpty()) {

            Intervention proche = restantes.get(0);

            double dmin =
                    courante.getSignalement()
                            .getLocalisation()
                            .distanceVers(proche.getSignalement().getLocalisation());

            for (Intervention i : restantes) {

                double distance =
                        courante.getSignalement()
                                .getLocalisation()
                                .distanceVers(i.getSignalement().getLocalisation());

                if (distance < dmin) {
                    dmin = distance;
                    proche = i;
                }
            }

            restantes.remove(proche);
            ordre.add(proche);
            courante = proche;
        }

        return ordre;
    }
}
