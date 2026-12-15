package smartwaste.model;

import smartwaste.model.enums.StatutSignalement;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Classe qui représente un quartier
public class Quartier implements Serializable {

    private static final long serialVersionUID = 1L;

    // Nom du quartier
    private String nom;

    // Score de propreté du quartier (entre 0 et 100)
    private int scoreProprete;

    // Liste des citoyens du quartier
    private ArrayList<Citoyen> citoyens = new ArrayList<Citoyen>();

    // Liste des signalements du quartier
    private ArrayList<Signalement> signalements = new ArrayList<Signalement>();

    // Liste des poubelles du quartier
    private ArrayList<Poubelle> poubelles = new ArrayList<Poubelle>();

    // Liste des points de collecte du quartier
    private ArrayList<PointCollecte> pointsCollecte = new ArrayList<PointCollecte>();

    // Liste des sites sensibles du quartier
    private ArrayList<SiteSensible> sites = new ArrayList<SiteSensible>();

    // Constructeur du quartier
    public Quartier(String nom) {

        // Initialise le nom du quartier
        this.nom = nom;

        // Au départ, le quartier a un score de 100
        this.scoreProprete = 100;
    }

    // ---------------- GETTERS ----------------

    public String getNom() {
        return nom;
    }

    public int getScoreProprete() {
        return scoreProprete;
    }

    // Retourne la liste des citoyens sans permettre sa modification directe
    public List<Citoyen> getCitoyens() {
        return Collections.unmodifiableList(citoyens);
    }

    // Retourne la liste des signalements
    public List<Signalement> getSignalements() {
        return Collections.unmodifiableList(signalements);
    }

    // Retourne la liste des poubelles
    public List<Poubelle> getPoubelles() {
        return Collections.unmodifiableList(poubelles);
    }

    // Retourne la liste des points de collecte
    public List<PointCollecte> getPointsCollecte() {
        return Collections.unmodifiableList(pointsCollecte);
    }

    // Retourne la liste des sites sensibles
    public List<SiteSensible> getSites() {
        return Collections.unmodifiableList(sites);
    }

    // ---------------- AJOUT ET SUPPRESSION ----------------

    // Ajoute un citoyen s'il n'est pas déjà dans la liste
    public void ajouterCitoyen(Citoyen c) {
        if (!citoyens.contains(c)) {
            citoyens.add(c);
        }
    }

    public void retirerCitoyen(Citoyen c) {
        citoyens.remove(c);
    }

    // Ajoute un signalement au quartier
    public void ajouterSignalement(Signalement s) {
        signalements.add(s);
    }

    // Ajoute une poubelle au quartier
    public void ajouterPoubelle(Poubelle p) {
        poubelles.add(p);
    }

    // Retire une poubelle du quartier
    public void retirerPoubelle(Poubelle p) {
        poubelles.remove(p);
    }

    // Ajoute un point de collecte
    public void ajouterPointCollecte(PointCollecte p) {
        pointsCollecte.add(p);
    }

    // Retire un point de collecte
    public void retirerPointCollecte(PointCollecte p) {
        pointsCollecte.remove(p);
    }

    // Ajoute un site sensible au quartier
    public void ajouterSite(SiteSensible s) {
        sites.add(s);
    }

    // ---------------- SCORE DE PROPRETE ----------------

    // Calcule le score de propreté du quartier
    public int calculerScoreProprete() {

        // Le score commence à 100
        int score = 100;

        // Parcourt tous les signalements du quartier
        for (Signalement s : signalements) {

            // Vérifie si le signalement est encore ouvert
            boolean ouvert =
                    s.getStatut() == StatutSignalement.EN_ATTENTE
                            || s.getStatut() == StatutSignalement.EN_COURS;

            // Ignore les signalements qui sont des doublons
            if (ouvert && s.getPrincipal() == null) {

                // La pénalité dépend du niveau d'urgence
                switch (s.getUrgence()) {
                    case CRITIQUE:
                        score -= 20;
                        break;

                    case ELEVE:
                        score -= 15;
                        break;

                    case MOYEN:
                        score -= 10;
                        break;

                    // Pour une urgence faible
                    default:
                        score -= 5;
                        break;
                }
            }
        }

        // Parcourt toutes les poubelles du quartier
        for (Poubelle p : poubelles) {

            // Une poubelle pleine diminue le score de 5 points
            if (p.estPleine()) {
                score -= 5;
            }
        }

        // Le score ne peut jamais être négatif
        if (score < 0) {
            score = 0;
        }

        // Enregistre le nouveau score
        scoreProprete = score;

        // Retourne le score calculé
        return score;
    }

    // Retourne le nom du quartier lorsqu'on affiche l'objet
    @Override
    public String toString() {
        return nom;
    }
}
