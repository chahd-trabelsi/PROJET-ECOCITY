package smartwaste.model;

import smartwaste.model.enums.NiveauUrgence;
import smartwaste.model.enums.StatutSignalement;
import smartwaste.model.enums.TypeDechet;
import smartwaste.model.interfaces.Localisable;
import smartwaste.model.interfaces.Priorisable;
import smartwaste.util.MetierException;
import smartwaste.util.Validator;

import java.io.Serializable;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Classe mère abstraite de tous les signalements
public abstract class Signalement implements Priorisable, Localisable, Serializable {

    private static final long serialVersionUID = 1L;

    // Distances utilisées pour les règles de fusion et de proximité
    public static final double RAYON_FUSION_METRES = 50;
    public static final double RAYON_SITE_SENSIBLE_METRES = 200;

    // Informations principales du signalement
    protected int id;
    protected TypeDechet type;
    protected String description;
    protected String photo;
    protected LocalDateTime date;
    protected StatutSignalement statut;

    // Informations liées à l'urgence
    protected NiveauUrgence urgence;
    protected int scoreUrgence;

    // Nombre de citoyens ayant signalé le même problème
    protected int nbSignalements;

    // Informations sur le rejet et la validation
    protected String motifRejet;
    protected boolean valide;

    // Informations sur la localisation et l'auteur
    protected Localisation localisation;
    protected Citoyen auteur;
    protected Quartier quartier;

    // Gestion des doublons et des confirmations
    protected Signalement principal;
    protected ArrayList<Signalement> doublons = new ArrayList<>();
    protected ArrayList<Confirmation> confirmations = new ArrayList<>();

    // Constructeur commun à tous les types de signalement
    protected Signalement(
            TypeDechet type,
            String description,
            String photo,
            Localisation localisation,
            Citoyen auteur,
            Quartier quartier,
            LocalDateTime date) {

        // Vérification des informations obligatoires
        if (type == null) {
            throw new MetierException("Le type de déchet est obligatoire.");
        }

        Validator.exigerChamp(description, "description");

        if (localisation == null) {
            throw new MetierException("La localisation est obligatoire.");
        }

        if (auteur == null) {
            throw new MetierException("Le signalement doit avoir un auteur.");
        }

        if (quartier == null) {
            throw new MetierException("Le quartier est obligatoire.");
        }

        // Initialisation des informations
        this.id = smartwaste.data.DataManager.nouvelId();
        this.type = type;
        this.description = description.trim();
        this.photo = photo == null ? "" : photo;
        this.date = date == null ? LocalDateTime.now() : date;
        this.localisation = localisation;
        this.auteur = auteur;
        this.quartier = quartier;

        // Valeurs initiales
        this.statut = StatutSignalement.EN_ATTENTE;
        this.nbSignalements = 1;
        this.urgence = NiveauUrgence.FAIBLE;

        // Ajoute ce signalement au quartier
        quartier.ajouterSignalement(this);

        // L'urgence sera calculée dans le constructeur de la sous-classe
        // après l'initialisation de ses propres attributs.
    }

    // ---------------- ACCESSEURS ----------------

    public int getId() {
        return id;
    }

    public TypeDechet getType() {
        return type;
    }

    public String getCategorie() {
        return type == null ? "" : type.toString().replace('_', ' ');
    }

    public String getDescription() {
        return description;
    }

    public String getPhoto() {
        return photo;
    }

    public LocalDateTime getDate() {
        return date;
    }

    public StatutSignalement getStatut() {
        return statut;
    }

    public NiveauUrgence getUrgence() {
        return urgence;
    }

    public int getScoreUrgence() {
        return scoreUrgence;
    }

    public int getNbSignalements() {
        return nbSignalements;
    }

    public String getMotifRejet() {
        return motifRejet;
    }

    public boolean isValide() {
        return valide;
    }

    public Citoyen getAuteur() {
        return auteur;
    }

    public Quartier getQuartier() {
        return quartier;
    }

    public Signalement getPrincipal() {
        return principal;
    }

    // Retourne une liste qu'on ne peut pas modifier directement
    public List<Signalement> getDoublons() {
        return Collections.unmodifiableList(doublons);
    }

    public List<Confirmation> getConfirmations() {
        return Collections.unmodifiableList(confirmations);
    }

    // Retourne la localisation du signalement
    @Override
    public Localisation getLocalisation() {
        return localisation;
    }

    // Modifie les informations de validation et de rejet
    public void setValide(boolean valide) {
        this.valide = valide;
    }

    public void setMotifRejet(String motif) {
        this.motifRejet = motif;
    }

    // ---------------- CALCUL DE L'URGENCE ----------------

    // Chaque sous-classe doit définir son propre calcul d'urgence
    public abstract NiveauUrgence calculerUrgence();

    // Calcule le score d'urgence sur 100 points
    @Override
    public int calculerScoreUrgence() {

        // Points liés à l'ancienneté du signalement
        long heures = Duration.between(date, LocalDateTime.now()).toHours();
        int pointsAge = (int) Math.min(20, Math.max(0, heures) * 20 / 72);

        // 5 points par signalement supplémentaire, maximum 20
        int pointsDoublons = Math.min(20, (nbSignalements - 1) * 5);

        // Additionne les quatre catégories de points
        int total = pointsDuType() + pointsAge + pointsDoublons + pointsSiteSensible();

        // Le score ne peut pas dépasser 100
        return Math.min(100, total);
    }

    // Donne des points selon le type de déchet
    private int pointsDuType() {
        switch (type) {
            case DANGEREUX:
                return 40;

            case ENCOMBRANT:
                return 25;

            case ELECTRONIQUE:
            case ORGANIQUE:
                return 20;

            default:
                return 10;
        }
    }

    // Donne des points si le signalement est proche d'un site sensible
    private int pointsSiteSensible() {

        int meilleur = 0;

        // Parcourt les sites sensibles du quartier
        for (SiteSensible site : quartier.getSites()) {

            // Vérifie si le site est à 200 mètres ou moins
            if (localisation.distanceVers(site.getLocalisation()) <= RAYON_SITE_SENSIBLE_METRES) {

                // Un marché donne 15 points, les autres sites 20
                int points = site.getType() == smartwaste.model.enums.TypeSite.MARCHE ? 15 : 20;

                // Garde le meilleur nombre de points
                meilleur = Math.max(meilleur, points);
            }
        }

        return meilleur;
    }

    // Transforme le score en niveau d'urgence
    public static NiveauUrgence niveauDepuisScore(int score) {

        if (score >= 75) return NiveauUrgence.CRITIQUE;
        if (score >= 50) return NiveauUrgence.ELEVE;
        if (score >= 25) return NiveauUrgence.MOYEN;

        return NiveauUrgence.FAIBLE;
    }

    // Retourne le niveau le plus élevé entre deux niveaux
    protected static NiveauUrgence auMoins(NiveauUrgence niveau, NiveauUrgence minimum) {

        return niveau.compareTo(minimum) >= 0 ? niveau : minimum;
    }

    // Met à jour le score et le niveau d'urgence
    public void recalculerUrgence() {
        scoreUrgence = calculerScoreUrgence();
        urgence = calculerUrgence();
    }

    // ---------------- DELAI DE TRAITEMENT ----------------

    // Retourne le délai maximum autorisé selon l'urgence
    public int delaiMaxHeures() {

        switch (urgence) {
            case CRITIQUE:
                return 24;

            case ELEVE:
                return 48;

            case MOYEN:
                return 72;

            default:
                return 7 * 24;
        }
    }

    // Vérifie si le signalement a dépassé son délai de traitement
    public boolean estHorsDelai() {

        boolean ouvert =
                statut == StatutSignalement.EN_ATTENTE || statut == StatutSignalement.EN_COURS;

        return ouvert && Duration.between(date, LocalDateTime.now()).toHours() > delaiMaxHeures();
    }

    // ---------------- GESTION DES STATUTS ----------------

    // Change le statut du signalement en respectant les règles
    public void changerStatut(StatutSignalement nouveauStatut) {

        if (nouveauStatut == null) {
            throw new MetierException("Le nouveau statut est obligatoire.");
        }

        // Un signalement terminé ne peut plus changer de statut
        if (statut == StatutSignalement.RESOLU || statut == StatutSignalement.REJETE) {

            throw new MetierException(
                    "Un signalement résolu ou rejeté ne peut plus changer de statut.");
        }

        // Vérifie les changements de statut autorisés
        boolean autorise =
                (statut == StatutSignalement.EN_ATTENTE
                                && (nouveauStatut == StatutSignalement.EN_COURS
                                        || nouveauStatut == StatutSignalement.REJETE))
                        || (statut == StatutSignalement.EN_COURS
                                && nouveauStatut == StatutSignalement.RESOLU);

        if (!autorise) {
            throw new MetierException(
                    "Transition interdite : " + statut + " → " + nouveauStatut + ".");
        }

        // Modifie le statut
        statut = nouveauStatut;

        // Les doublons prennent le même statut que le principal
        for (Signalement doublon : doublons) {
            doublon.statut = nouveauStatut;
            doublon.motifRejet = motifRejet;
        }
    }

    // ---------------- FUSION DES DOUBLONS ----------------

    // Fusionne un autre signalement avec celui-ci
    public void fusionner(Signalement s) {

        // Vérifie que les deux signalements peuvent être fusionnés
        if (s == this || s.principal != null || !doublons.isEmpty()) {
            throw new MetierException(
                    "Fusion impossible : signalement déjà fusionné ou identique.");
        }

        // Les deux signalements doivent avoir le même type
        if (s.type != this.type) {
            throw new MetierException(
                    "Seuls des signalements du même type peuvent être fusionnés.");
        }

        // Ils doivent être à 50 mètres ou moins
        if (localisation.distanceVers(s.localisation) > RAYON_FUSION_METRES) {
            throw new MetierException(
                    "Fusion impossible : les signalements sont distants de plus de 50 m.");
        }

        // Le signalement ajouté devient un doublon
        s.principal = this;
        s.statut = this.statut;
        doublons.add(s);

        // Augmente le nombre de signalements
        nbSignalements++;

        // Recalcule l'urgence des deux signalements
        recalculerUrgence();
        s.recalculerUrgence();
    }

    // ---------------- CONFIRMATIONS ----------------

    // Ajoute une confirmation d'un citoyen
    public void ajouterConfirmation(Confirmation c) {
        confirmations.add(c);
        nbSignalements++;
        recalculerUrgence();
    }

    // Vérifie si un citoyen a déjà confirmé ce signalement
    public boolean aEteConfirmePar(Citoyen c) {

        for (Confirmation confirmation : confirmations) {
            if (confirmation.getCitoyen() == c) {
                return true;
            }
        }

        return false;
    }

    // Vérifie si le citoyen est l'auteur du principal ou d'un doublon
    public boolean estAuteur(Citoyen c) {

        if (auteur == c) {
            return true;
        }

        for (Signalement doublon : doublons) {
            if (doublon.auteur == c) {
                return true;
            }
        }

        return false;
    }

    // Retourne tous les auteurs sans répétition
    public List<Citoyen> tousLesAuteurs() {

        ArrayList<Citoyen> liste = new ArrayList<>();

        liste.add(auteur);

        for (Signalement doublon : doublons) {

            if (!liste.contains(doublon.auteur)) {
                liste.add(doublon.auteur);
            }
        }

        return liste;
    }

    // Poids estimé par défaut : chaque sous-classe peut redéfinir cette méthode
    public double poidsEstimeKg() {
        return 20;
    }

    // ---------------- AFFICHAGE ----------------

    @Override
    public String toString() {

        // Affiche le numéro du principal si ce signalement est un doublon
        String fusion =
                principal != null
                        ? " (doublon de #" + principal.id + ")"
                        : (nbSignalements > 1 ? " ×" + nbSignalements : "");

        return "#"
                + id
                + " ["
                + statut
                + "] "
                + urgence
                + " ("
                + scoreUrgence
                + ") "
                + type
                + " – "
                + description
                + fusion;
    }
}
