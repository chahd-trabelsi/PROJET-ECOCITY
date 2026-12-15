package smartwaste.model;

import smartwaste.data.DataManager;
import smartwaste.model.enums.NiveauCitoyen;
import smartwaste.model.enums.StatutSignalement;
import smartwaste.model.interfaces.Notifiable;
import smartwaste.model.interfaces.Reservataire;
import smartwaste.util.MetierException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Citoyen extends Utilisateur implements Notifiable, Reservataire {

    private static final long serialVersionUID = 1L;

    // Nombre maximum de points gagnés par jour
    public static final int PLAFOND_QUOTIDIEN = 100;

    // Score minimum de fiabilité pour devenir ambassadeur
    public static final double SEUIL_AMBASSADEUR = 80;

    // Attributs protected pour la classe fille CitoyenAmbassadeur
    protected int points; // Total des points gagnés
    protected NiveauCitoyen niveau;
    protected double scoreFiabilite;

    private EcoWallet ecoWallet;
    private Quartier quartier;

    // Historique des badges et des coupons
    private ArrayList<ObtentionBadge> badges = new ArrayList<>();
    private ArrayList<Coupon> coupons = new ArrayList<>();

    // Gestion du plafond quotidien
    private int pointsDuJour;
    private LocalDate jourPoints;

    // Constructeur : crée un citoyen
    public Citoyen(String nom, String email, String motDePasse, Quartier quartier) {

        // Initialiser les informations héritées de Utilisateur
        super(nom, email, motDePasse);

        if (quartier == null) {
            throw new MetierException("Le quartier est obligatoire.");
        }

        this.points = 0;
        this.niveau = NiveauCitoyen.ECO_DEBUTANT;
        this.scoreFiabilite = 50;
        this.quartier = quartier;

        // Créer le portefeuille du citoyen
        this.ecoWallet = new EcoWallet(this);

        // Ajouter le citoyen à son quartier
        quartier.ajouterCitoyen(this);
    }

    // Getters
    public int getPoints() {
        return points;
    }

    public NiveauCitoyen getNiveau() {
        return niveau;
    }

    public double getScoreFiabilite() {
        return scoreFiabilite;
    }

    /** Le statut ambassadeur dépend des seuils métier, jamais du formulaire d'inscription. */
    public boolean estAmbassadeur() {
        return points >= 500 && scoreFiabilite >= SEUIL_AMBASSADEUR;
    }

    public EcoWallet getEcoWallet() {
        return ecoWallet;
    }

    public Quartier getQuartier() {
        return quartier;
    }

    public void changerQuartier(Quartier nouveauQuartier) {
        if (nouveauQuartier == null) {
            throw new MetierException("Le quartier est obligatoire.");
        }
        if (quartier != nouveauQuartier) {
            quartier.retirerCitoyen(this);
            quartier = nouveauQuartier;
            quartier.ajouterCitoyen(this);
        }
    }

    public List<ObtentionBadge> getBadges() {
        return Collections.unmodifiableList(badges);
    }

    public List<Coupon> getCoupons() {
        return Collections.unmodifiableList(coupons);
    }

    // Ajouter un coupon au citoyen
    public void ajouterCoupon(Coupon c) {
        coupons.add(c);
    }

    // =====================================
    // GESTION DES POINTS ET DE LA FIABILITE
    // =====================================

    // Gagner des points avec un plafond quotidien
    public int gagnerPoints(int pts, String motif) {

        if (pts <= 0) {
            throw new MetierException("Le nombre de points doit être positif.");
        }

        // Vérifier si on est dans un nouveau jour
        LocalDate aujourdhui = LocalDate.now();

        if (!aujourdhui.equals(jourPoints)) {
            jourPoints = aujourdhui;
            pointsDuJour = 0;
        }

        // Calculer le nombre de points réellement accordés
        int accordes = Math.min(pts, PLAFOND_QUOTIDIEN - pointsDuJour);

        if (accordes <= 0) {
            return 0;
        }

        pointsDuJour = pointsDuJour + accordes;

        // Ajouter les points au citoyen
        crediter(accordes, motif);

        return accordes;
    }

    // Offrir des points exceptionnels sans plafond quotidien
    public void offrirPoints(int pts, String motif) {

        if (pts <= 0) {
            throw new MetierException("Le nombre de points doit être positif.");
        }

        crediter(pts, motif);
    }

    // Ajouter les points au total et au portefeuille
    private void crediter(int pts, String motif) {

        points = points + pts;

        ecoWallet.crediter(pts, motif);

        // Actualiser le niveau et vérifier les badges
        mettreAJourNiveau();
        verifierBadges();
    }

    // Diminuer le score de fiabilité
    public void diminuerFiabilite(double valeur) {

        scoreFiabilite = Math.max(0, scoreFiabilite - valeur);

        mettreAJourNiveau();
    }

    // Augmenter le score de fiabilité
    public void augmenterFiabilite(double valeur) {

        scoreFiabilite = Math.min(100, scoreFiabilite + valeur);

        mettreAJourNiveau();
    }

    // Actualiser automatiquement le niveau du citoyen
    private void mettreAJourNiveau() {

        if (points >= 500 && scoreFiabilite >= SEUIL_AMBASSADEUR) {
            niveau = NiveauCitoyen.ECO_AMBASSADEUR;
        } else if (points >= 500) {
            niveau = NiveauCitoyen.ECO_HEROS;
        } else if (points >= 100) {
            niveau = NiveauCitoyen.ECO_CITOYEN;
        } else {
            niveau = NiveauCitoyen.ECO_DEBUTANT;
        }
    }

    // Vérifier si le citoyen peut obtenir de nouveaux badges
    private void verifierBadges() {

        for (Badge b : DataManager.getBadges()) {

            if (points >= b.getSeuil() && !possedeBadge(b)) {

                // Enregistrer le nouveau badge
                badges.add(new ObtentionBadge(this, b));

                // Informer le citoyen
                DataManager.notifier(this, "Nouveau badge débloqué : " + b.getNom() + " !");
            }
        }
    }

    // Vérifier si le citoyen possède déjà ce badge
    private boolean possedeBadge(Badge b) {

        for (ObtentionBadge o : badges) {

            if (o.getBadge() == b) {
                return true;
            }
        }

        return false;
    }

    // =========================
    // ACTIONS DU CITOYEN
    // =========================

    // Inscrire le citoyen dans la plateforme
    public boolean sInscrire() {

        if (DataManager.emailExiste(email, this)) {
            throw new MetierException("Un compte existe déjà avec cet email.");
        }

        DataManager.ajouterUtilisateur(this);

        return true;
    }

    // Envoyer un signalement
    public void signaler(Signalement s) {

        if (s == null || s.getAuteur() != this) {
            throw new MetierException("Vous ne pouvez signaler qu'en votre nom.");
        }

        DataManager.enregistrerSignalement(s);
    }

    // Publier un don
    public void publierDon(AnnonceDon a) {

        if (a == null || a.getDonneur() != this) {
            throw new MetierException("Vous ne pouvez publier qu'un don en votre nom.");
        }

        DataManager.ajouterAnnonce(a);
    }

    // Confirmer un signalement existant
    public void confirmerSignalement(Signalement s) {

        // Récupérer le signalement principal s'il s'agit d'un doublon
        Signalement cible;

        if (s.getPrincipal() != null) {
            cible = s.getPrincipal();
        } else {
            cible = s;
        }

        // Vérifier que le signalement est encore ouvert
        if (cible.getStatut() != StatutSignalement.EN_ATTENTE
                && cible.getStatut() != StatutSignalement.EN_COURS) {

            throw new MetierException(
                    "Ce signalement est déjà clos : il ne peut plus être confirmé.");
        }

        // Vérifier que le citoyen n'est pas l'auteur
        if (cible.estAuteur(this)) {
            throw new MetierException("Vous avez déjà signalé ce problème.");
        }

        // Vérifier que le citoyen n'a pas déjà confirmé
        if (cible.aEteConfirmePar(this)) {
            throw new MetierException("Vous avez déjà confirmé ce signalement.");
        }

        // Créer et enregistrer la confirmation
        Confirmation c = new Confirmation(this, cible);

        cible.ajouterConfirmation(c);
        DataManager.ajouterConfirmation(c);
    }

    // Noter une intervention liée à son propre signalement
    public void noterIntervention(Intervention i, int n) {

        if (i == null || !i.getSignalement().estAuteur(this)) {
            throw new MetierException("Vous ne pouvez noter que vos propres signalements.");
        }

        // Vérifier que l'intervention peut être notée
        i.noter(n);

        // Récompenser le citoyen
        gagnerPoints(5, "Nettoyage évalué (signalement #" + i.getSignalement().getId() + ")");

        // Augmenter sa fiabilité
        augmenterFiabilite(2);
    }

    public void validerNettoyage(Intervention i) {
        exigerStatutAmbassadeur();
        if (i == null) throw new MetierException("Sélectionnez une intervention.");
        if (i.getSignalement().getQuartier() != quartier)
            throw new MetierException(
                    "Vous ne pouvez valider que les nettoyages de votre quartier.");
        i.marquerValideeParAmbassadeur(this);
        gagnerPoints(5, "Nettoyage validé (signalement #" + i.getSignalement().getId() + ")");
        DataManager.notifierAuteurs(
                i.getSignalement(),
                "Le nettoyage du signalement #"
                        + i.getSignalement().getId()
                        + " a été validé par l'ambassadeur "
                        + getNom()
                        + ".");
    }

    public void refuserNettoyage(Intervention i, String motif) {
        exigerStatutAmbassadeur();
        if (i == null) throw new MetierException("Sélectionnez une intervention.");
        if (i.getSignalement().getQuartier() != quartier)
            throw new MetierException(
                    "Vous ne pouvez contrôler que les nettoyages de votre quartier.");
        i.refuserPreuveParAmbassadeur(this, motif);
        DataManager.notifier(
                i.getEquipe(),
                "La preuve de l'intervention #"
                        + i.getId()
                        + " est refusée. Motif : "
                        + motif.trim()
                        + ". Merci de transmettre une nouvelle photo.");
        DataManager.notifierAuteurs(
                i.getSignalement(),
                "La preuve du nettoyage #"
                        + i.getSignalement().getId()
                        + " doit être complétée par l'équipe.");
    }

    private void exigerStatutAmbassadeur() {
        if (!estAmbassadeur())
            throw new MetierException(
                    "Le statut ambassadeur exige au moins 500 points et une fiabilité de 80/100.");
    }

    // Réserver un don
    @Override
    public void reserverDon(AnnonceDon a) {
        a.reserver(this);
    }

    // Recevoir une notification
    @Override
    public void recevoirNotification(Notification n) {
        DataManager.ajouterNotification(n);
    }

    // Afficher les informations du citoyen
    @Override
    public String toString() {
        return nom + " – " + niveau + " – " + points + " pts";
    }
}
