package smartwaste.model;

import smartwaste.data.DataManager;
import smartwaste.model.enums.StatutSignalement;
import smartwaste.model.interfaces.Notifiable;
import smartwaste.util.MetierException;
import smartwaste.util.Validator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Représente un administrateur de la plateforme
public class Administrateur extends Utilisateur implements Notifiable {

    private static final long serialVersionUID = 1L;

    private String service;

    // Liste des droits de l'administrateur
    private ArrayList<String> droits;

    // Les différents droits disponibles
    public static final String DROIT_TRAITER = "TRAITER";
    public static final String DROIT_EQUIPES = "EQUIPES";
    public static final String DROIT_POUBELLES = "POUBELLES";
    public static final String DROIT_CATALOGUE = "CATALOGUE";
    public static final String DROIT_COUPONS = "COUPONS";

    // Constructeur
    public Administrateur(
            String nom, String email, String motDePasse, String service, List<String> droits) {

        super(nom, email, motDePasse);

        // Vérifier le service
        Validator.exigerChamp(service, "service");

        this.service = service.trim();

        // Copier les droits reçus
        this.droits = new ArrayList<>(droits);
    }

    // Getters
    public String getService() {
        return service;
    }

    public List<String> getDroits() {
        return Collections.unmodifiableList(droits);
    }

    /** Ajoute un droit manquant au compte administrateur de démonstration lors de sa réparation. */
    public void ajouterDroit(String droit) {
        if (droit != null && !droit.isBlank() && !droits.contains(droit)) droits.add(droit);
    }

    // Vérifier si l'administrateur possède un droit
    public boolean aDroit(String droit) {
        return droits.contains(droit);
    }

    // Vérifier le droit avant d'exécuter une action
    private void exigerDroit(String droit) {

        if (!aDroit(droit)) {
            throw new MetierException(
                    "Vous n'avez pas le droit d'effectuer cette action (" + droit + ").");
        }
    }

    // =====================================
    // TRAITEMENT DES SIGNALEMENTS
    // =====================================

    // Valider un signalement
    public void validerSignalement(Signalement s) {

        exigerDroit(DROIT_TRAITER);

        // Vérifier que le signalement est principal et en attente
        controlerPrincipalEnAttente(s);

        if (s.isValide()) {
            throw new MetierException("Ce signalement est déjà validé : affectez-lui une équipe.");
        }

        // Valider le signalement
        s.setValide(true);

        // Attribuer les points aux auteurs
        for (Citoyen c : s.tousLesAuteurs()) {

            int points;

            // L'auteur principal reçoit 10 points
            if (c == s.getAuteur()) {
                points = 10;
            } else {
                // Les autres auteurs reçoivent 3 points
                points = 3;
            }

            c.gagnerPoints(points, "Signalement #" + s.getId() + " validé");

            // Augmenter la fiabilité de chaque auteur
            c.augmenterFiabilite(5);
        }

        // Donner 5 points supplémentaires si une photo existe
        if (!Validator.champVide(s.getPhoto())) {

            s.getAuteur().gagnerPoints(5, "Photo exploitable (signalement #" + s.getId() + ")");
        }

        // Donner 3 points à chaque personne ayant confirmé
        for (Confirmation conf : s.getConfirmations()) {

            conf.getCitoyen().gagnerPoints(3, "Confirmation du signalement #" + s.getId());
        }

        // Informer les auteurs de la validation
        DataManager.notifierAuteurs(
                s, "Votre signalement #" + s.getId() + " a été validé par l'administration.");
        DataManager.enregistrerAction(
                "Signalement #" + s.getId() + " validé par l'administration.");
    }

    // Rejeter un signalement
    public void rejeterSignalement(Signalement s, String motif) {

        exigerDroit(DROIT_TRAITER);

        controlerPrincipalEnAttente(s);

        // Vérifier que le motif est obligatoire
        Validator.exigerChamp(motif, "motif du rejet");

        if (s.isValide()) {
            throw new MetierException(
                    "Ce signalement est déjà validé : il ne peut plus être rejeté.");
        }

        // Enregistrer le motif et changer le statut
        s.setMotifRejet(motif.trim());
        s.changerStatut(StatutSignalement.REJETE);

        // Diminuer la fiabilité des auteurs
        for (Citoyen c : s.tousLesAuteurs()) {
            c.diminuerFiabilite(10);
        }

        // Informer les auteurs du rejet
        DataManager.notifierAuteurs(
                s, "Votre signalement #" + s.getId() + " a été rejeté. Motif : " + motif.trim());
        DataManager.enregistrerAction("Signalement #" + s.getId() + " rejeté (motif enregistré).");
    }

    // Affecter une équipe à un signalement
    public Intervention affecterEquipe(Signalement s, EquipeNettoyage e) {

        exigerDroit(DROIT_TRAITER);

        controlerPrincipalEnAttente(s);

        // Le signalement doit être validé
        if (!s.isValide()) {
            throw new MetierException("Validez d'abord le signalement avant de l'affecter.");
        }

        // Vérifier que l'équipe existe
        if (e == null) {
            throw new MetierException("Choisissez une équipe.");
        }

        // Vérifier sa disponibilité
        if (!e.estDisponible()) {
            throw new MetierException("Cette équipe n'est pas disponible.");
        }

        // Vérifier que l'équipe possède le bon équipement
        if (!e.peutTraiter(s.getType())) {

            throw new MetierException(
                    "Cette équipe n'a pas l'équipement requis ("
                            + EquipeNettoyage.equipementRequis(s.getType())
                            + ") pour ce type de déchet.");
        }

        // Créer l'intervention
        Intervention i = new Intervention(s, e, this);

        // Changer le statut du signalement
        s.changerStatut(StatutSignalement.EN_COURS);

        // Enregistrer l'intervention
        DataManager.ajouterIntervention(i);

        // Informer l'équipe
        DataManager.notifier(
                e,
                "Nouvelle intervention #"
                        + i.getId()
                        + " : signalement #"
                        + s.getId()
                        + " ("
                        + s.getType()
                        + ").");

        // Informer les auteurs
        DataManager.notifierAuteurs(
                s,
                "Votre signalement #"
                        + s.getId()
                        + " est pris en charge (équipe #"
                        + e.getId()
                        + ").");
        DataManager.enregistrerAction(
                "Signalement #" + s.getId() + " affecté à l'équipe #" + e.getId() + ".");

        return i;
    }

    // Vérifier qu'un signalement est principal et en attente
    private void controlerPrincipalEnAttente(Signalement s) {

        if (s == null) {
            throw new MetierException("Sélectionnez un signalement.");
        }

        // Un doublon doit être traité à travers son signalement principal
        if (s.getPrincipal() != null) {
            throw new MetierException(
                    "C'est un doublon : traitez le signalement principal #"
                            + s.getPrincipal().getId()
                            + ".");
        }

        // Vérifier que le signalement est en attente
        if (s.getStatut() != StatutSignalement.EN_ATTENTE) {
            throw new MetierException(
                    "Ce signalement n'est plus en attente (statut : " + s.getStatut() + ").");
        }
    }

    // =====================================
    // GESTION DES EQUIPES
    // =====================================

    // Vérifier le droit de gérer les équipes
    public void gererEquipes() {
        exigerDroit(DROIT_EQUIPES);
    }

    // Modifier la disponibilité d'une équipe
    public void changerDisponibilite(EquipeNettoyage e, boolean disponible) {

        gererEquipes();

        e.setDisponibilite(disponible);
        DataManager.enregistrerAction("Disponibilité de l'équipe #" + e.getId() + " modifiée.");
    }

    public void modifierEquipe(
            EquipeNettoyage e,
            String nom,
            List<String> membres,
            List<String> equipement,
            Quartier zone) {
        gererEquipes();
        if (e == null || !DataManager.getEquipes().contains(e))
            throw new MetierException("Cette équipe n'existe plus.");
        e.modifier(nom, membres, equipement, zone);
        DataManager.enregistrerAction("Équipe #" + e.getId() + " modifiée.");
    }

    // =====================================
    // GESTION DES POUBELLES ET POINTS
    // =====================================

    // Vérifier le droit de gérer les poubelles et points de collecte
    public void gererPoubellesEtPoints() {
        exigerDroit(DROIT_POUBELLES);
    }

    // Ajouter une poubelle
    public void ajouterPoubelle(Poubelle p) {

        gererPoubellesEtPoints();

        DataManager.ajouterPoubelle(p);
        DataManager.enregistrerAction("Poubelle #" + p.getId() + " ajoutée.");
    }

    // Supprimer une poubelle
    public void supprimerPoubelle(Poubelle p) {

        gererPoubellesEtPoints();

        DataManager.supprimerPoubelle(p);
        DataManager.enregistrerAction("Poubelle supprimée.");
    }

    public void modifierPoubelle(
            Poubelle p,
            smartwaste.model.enums.TypeDechet type,
            double capacite,
            int niveau,
            Localisation localisation,
            Quartier quartier) {
        gererPoubellesEtPoints();
        if (p == null || !DataManager.getPoubelles().contains(p))
            throw new MetierException("Cette poubelle n'existe plus.");
        p.modifier(type, capacite, niveau, localisation, quartier);
        DataManager.enregistrerAction("Poubelle #" + p.getId() + " modifiée.");
    }

    // Ajouter un point de collecte
    public void ajouterPointCollecte(PointCollecte p) {

        gererPoubellesEtPoints();

        DataManager.ajouterPointCollecte(p);
        DataManager.enregistrerAction("Point de collecte #" + p.getId() + " ajouté.");
    }

    // Supprimer un point de collecte
    public void supprimerPointCollecte(PointCollecte p) {

        gererPoubellesEtPoints();

        DataManager.supprimerPointCollecte(p);
        DataManager.enregistrerAction("Point de collecte supprimé.");
    }

    // =====================================
    // GESTION DU CATALOGUE
    // =====================================

    // Vérifier le droit de gérer le catalogue
    public void gererCatalogue() {
        exigerDroit(DROIT_CATALOGUE);
    }

    // Ajouter une récompense
    public void ajouterRecompense(Recompense r) {

        gererCatalogue();

        DataManager.ajouterRecompense(r);
    }

    // Activer ou désactiver une récompense
    public void activerRecompense(Recompense r, boolean active) {

        gererCatalogue();

        r.setActive(active);
    }

    // =====================================
    // GESTION DES COUPONS
    // =====================================

    // Vérifier et utiliser un coupon
    public boolean validerCoupon(Coupon c) {

        exigerDroit(DROIT_COUPONS);

        if (c == null || !c.estValide()) {
            return false;
        }

        c.utiliser();

        return true;
    }

    // Recevoir une notification
    @Override
    public void recevoirNotification(Notification n) {
        DataManager.ajouterNotification(n);
    }

    // Afficher le nom et le service de l'administrateur
    @Override
    public String toString() {
        return nom + " – " + service;
    }
}
