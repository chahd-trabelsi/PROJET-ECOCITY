package smartwaste.data;

import smartwaste.model.*;
import smartwaste.model.enums.StatutSignalement;
import smartwaste.model.interfaces.Notifiable;
import smartwaste.util.MetierException;
import smartwaste.util.Validator;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Registre central des données de SmartWaste (BNF07 : « ArrayList de tous les objets »).
 *
 * <p>Il tient les listes en mémoire, fournit les identifiants, les accès en lecture et les
 * opérations d'ajout/suppression, ainsi que les notifications et les alertes de délai appelées
 * par le modèle. La sauvegarde est confiée à {@link Persistance}, les données de départ à {@link
 * DonneesDemo}, et les calculs d'exploitation (file priorisée, statistiques…) au package
 * {@code service}.
 */
public final class DataManager {

    private DataManager() {}

    // Compteur utilisé pour générer des identifiants uniques
    static int compteurId = 0;

    // Listes contenant les données de l'application
    static ArrayList<Utilisateur> utilisateurs = new ArrayList<>();
    static ArrayList<Signalement> signalements = new ArrayList<>();
    static ArrayList<Confirmation> confirmations = new ArrayList<>();
    static ArrayList<Intervention> interventions = new ArrayList<>();
    static ArrayList<AnnonceDon> annonces = new ArrayList<>();
    static ArrayList<Notification> notifications = new ArrayList<>();
    static ArrayList<Quartier> quartiers = new ArrayList<>();
    static ArrayList<Poubelle> poubelles = new ArrayList<>();
    static ArrayList<PointCollecte> pointsCollecte = new ArrayList<>();
    static ArrayList<EquipeNettoyage> equipes = new ArrayList<>();
    static ArrayList<Recompense> recompenses = new ArrayList<>();
    static ArrayList<Coupon> coupons = new ArrayList<>();
    static ArrayList<Badge> badges = new ArrayList<>();
    static ArrayList<Partenaire> partenaires = new ArrayList<>();
    static ArrayList<OrganismeSolidaire> organismes = new ArrayList<>();
    static ArrayList<String> historiqueActions = new ArrayList<>();

    // ==================== IDENTIFIANTS ====================

    // Génère un nouvel identifiant
    public static int nouvelId() {
        compteurId++;
        return compteurId;
    }

    // ==================== LECTURE DES DONNÉES ====================

    // Les listes retournées ne peuvent pas être modifiées directement.

    public static List<Utilisateur> getUtilisateurs() {
        return Collections.unmodifiableList(utilisateurs);
    }

    public static List<Signalement> getSignalements() {
        return Collections.unmodifiableList(signalements);
    }

    public static List<Intervention> getInterventions() {
        return Collections.unmodifiableList(interventions);
    }

    public static List<AnnonceDon> getAnnonces() {
        return Collections.unmodifiableList(annonces);
    }

    public static List<Quartier> getQuartiers() {
        return Collections.unmodifiableList(quartiers);
    }

    public static List<Poubelle> getPoubelles() {
        return Collections.unmodifiableList(poubelles);
    }

    public static List<PointCollecte> getPointsCollecte() {
        return Collections.unmodifiableList(pointsCollecte);
    }

    public static List<EquipeNettoyage> getEquipes() {
        return Collections.unmodifiableList(equipes);
    }

    public static List<Recompense> getRecompenses() {
        return Collections.unmodifiableList(recompenses);
    }

    public static List<Coupon> getCoupons() {
        return Collections.unmodifiableList(coupons);
    }

    public static List<Badge> getBadges() {
        return Collections.unmodifiableList(badges);
    }

    public static List<String> historiqueActions() {
        return Collections.unmodifiableList(historiqueActions);
    }

    public static void enregistrerAction(String action) {
        if (action == null || action.isBlank()) return;
        historiqueActions.add(LocalDateTime.now() + " · " + action.trim());
        if (historiqueActions.size() > 5000) historiqueActions.remove(0);
    }

    // Retourne uniquement les utilisateurs qui sont des citoyens
    public static List<Citoyen> getCitoyens() {
        ArrayList<Citoyen> liste = new ArrayList<>();

        for (Utilisateur u : utilisateurs) {
            if (u instanceof Citoyen) {
                liste.add((Citoyen) u);
            }
        }

        return liste;
    }

    // ==================== UTILISATEURS ====================

    // Ajoute un utilisateur après avoir vérifié que son email n'est pas déjà utilisé
    public static void ajouterUtilisateur(Utilisateur u) {

        if (emailExiste(u.getEmail(), u)) {
            throw new MetierException("Un compte existe déjà avec l'email " + u.getEmail() + ".");
        }

        // Évite d'ajouter deux fois le même objet
        if (!utilisateurs.contains(u)) {
            utilisateurs.add(u);
        }
    }

    // Vérifie si un autre utilisateur possède déjà cet email
    // Le paramètre "ignorer" permet d'exclure un utilisateur de la recherche
    public static boolean emailExiste(String email, Utilisateur ignorer) {

        for (Utilisateur u : utilisateurs) {
            if (u != ignorer && u.getEmail().equalsIgnoreCase(email.trim())) {
                return true;
            }
        }

        return false;
    }

    // Recherche un utilisateur et vérifie son mot de passe
    // Retourne null si les informations sont incorrectes
    public static Utilisateur trouverUtilisateur(String email, String mdp) {

        if (email == null) {
            return null;
        }

        for (Utilisateur u : utilisateurs) {
            if (u.getEmail().equalsIgnoreCase(email.trim()) && u.sAuthentifier(mdp)) {
                Persistance.sauvegarder(); // conserve aussi la migration du hash à la première
                // connexion
                return u;
            }
        }

        return null;
    }

    /** Crée une seule fois l'administrateur initial depuis une configuration locale. */
    public static boolean initialiserAdministrateur(String email, String motDePasse) {
        return initialiserAdministrateur("Administrateur SmartWaste", email, motDePasse);
    }

    /** Crée l'administrateur initial en conservant le nom saisi dans l'écran de configuration. */
    public static boolean initialiserAdministrateur(String nom, String email, String motDePasse) {
        if (utilisateurs.stream().anyMatch(Administrateur.class::isInstance)) return true;
        if (nom == null
                || nom.isBlank()
                || email == null
                || !Validator.emailValide(email)
                || motDePasse == null
                || motDePasse.length() < 12) return false;
        Quartier quartier = trouverOuCreerQuartier("Administration");
        ajouterUtilisateur(
                new Administrateur(
                        nom.trim(),
                        email,
                        motDePasse,
                        "Administration",
                        Arrays.asList(
                                Administrateur.DROIT_TRAITER,
                                Administrateur.DROIT_EQUIPES,
                                Administrateur.DROIT_POUBELLES,
                                Administrateur.DROIT_CATALOGUE,
                                Administrateur.DROIT_COUPONS)));
        Persistance.sauvegarder();
        return true;
    }

    /** Indique si un compte administrateur est déjà enregistré. */
    public static boolean administrateurExiste() {
        return utilisateurs.stream().anyMatch(Administrateur.class::isInstance);
    }

    /**
     * Rétablit le compte de démonstration admin lorsque l'utilisateur choisit ce profil à la
     * connexion.
     */
    public static void retablirCompteAdministrateurDemo() {
        String email = "admin@smartwaste.tn";
        Utilisateur compte =
                utilisateurs.stream()
                        .filter(u -> u.getEmail().equalsIgnoreCase(email))
                        .findFirst()
                        .orElse(null);
        if (compte instanceof Administrateur admin) {
            if (!admin.sAuthentifier("demo123"))
                admin.modifierProfil(admin.getNom(), admin.getEmail(), "demo123");
            admin.ajouterDroit(Administrateur.DROIT_CATALOGUE);
        } else if (compte == null) {
            if (quartiers.isEmpty()) trouverOuCreerQuartier("Administration");
            ajouterUtilisateur(
                    new Administrateur(
                            "Admin de démonstration",
                            email,
                            "demo123",
                            "Service Propreté",
                            Arrays.asList(
                                    Administrateur.DROIT_TRAITER,
                                    Administrateur.DROIT_EQUIPES,
                                    Administrateur.DROIT_POUBELLES,
                                    Administrateur.DROIT_CATALOGUE,
                                    Administrateur.DROIT_COUPONS)));
        } else {
            throw new MetierException(
                    "L'adresse admin@smartwaste.tn est déjà utilisée par un autre rôle.");
        }
        Persistance.sauvegarder();
    }

    // ==================== AJOUTS ET SUPPRESSIONS ====================

    public static void ajouterQuartier(Quartier q) {
        if (!quartiers.contains(q)) {
            quartiers.add(q);
        }
    }

    /** Retourne le quartier par son nom, ou le crée s'il n'existe pas encore. */
    public static Quartier trouverOuCreerQuartier(String nom) {
        if (nom == null || nom.isBlank()) {
            throw new MetierException("Saisissez un nom de quartier.");
        }
        String propre = nom.trim().replaceAll("\\s+", " ");
        for (Quartier quartier : quartiers) {
            if (quartier.getNom().equalsIgnoreCase(propre)) return quartier;
        }
        Quartier nouveau = new Quartier(propre);
        ajouterQuartier(nouveau);
        return nouveau;
    }

    public static void ajouterEquipe(EquipeNettoyage e) {
        if (!equipes.contains(e)) {
            equipes.add(e);
        }
    }

    public static void supprimerEquipe(EquipeNettoyage e) {
        if (e == null || !equipes.contains(e))
            throw new MetierException("Cette équipe n'existe plus.");
        if (interventions.stream().anyMatch(i -> i.getEquipe() == e))
            throw new MetierException(
                    "Cette équipe a un historique d'interventions et ne peut pas être supprimée.");
        equipes.remove(e);
        utilisateurs.removeIf(u -> u instanceof CompteEquipe compte && compte.getEquipe() == e);
        enregistrerAction(
                "Équipe #" + e.getId() + " supprimée; son accès de connexion est révoqué.");
    }

    public static void ajouterIntervention(Intervention i) {
        interventions.add(i);
    }

    public static void ajouterAnnonce(AnnonceDon a) {
        annonces.add(a);
    }

    public static void ajouterConfirmation(Confirmation c) {
        confirmations.add(c);
    }

    public static void ajouterCoupon(Coupon c) {
        coupons.add(c);
    }

    public static void ajouterBadge(Badge b) {
        badges.add(b);
    }

    public static void ajouterPartenaire(Partenaire p) {
        partenaires.add(p);
    }

    public static void ajouterOrganisme(OrganismeSolidaire o) {
        organismes.add(o);
    }

    public static void ajouterRecompense(Recompense r) {
        if (!recompenses.contains(r)) {
            recompenses.add(r);
        }
    }

    public static void ajouterPoubelle(Poubelle p) {
        if (!poubelles.contains(p)) {
            poubelles.add(p);
        }
    }

    public static void ajouterPointCollecte(PointCollecte p) {
        if (!pointsCollecte.contains(p)) {
            pointsCollecte.add(p);
        }
    }

    public static void ajouterNotification(Notification n) {
        notifications.add(n);
    }

    // Supprime une poubelle de la liste centrale et de son quartier
    public static void supprimerPoubelle(Poubelle p) {
        poubelles.remove(p);
        p.getQuartier().retirerPoubelle(p);
    }

    // Supprime un point de collecte de la liste centrale et de son quartier
    public static void supprimerPointCollecte(PointCollecte p) {
        pointsCollecte.remove(p);
        p.getQuartier().retirerPointCollecte(p);
    }

    // ==================== NOTIFICATIONS ====================

    // Envoie une notification à n'importe quel objet qui implémente Notifiable
    // Exemple : Citoyen, Administrateur ou EquipeNettoyage
    public static void notifier(Notifiable destinataire, String message) {
        Notification n = new Notification(message, destinataire);
        destinataire.recevoirNotification(n);
    }

    // Envoie le même message à tous les auteurs d'un signalement
    public static void notifierAuteurs(Signalement s, String message) {
        for (Citoyen c : s.tousLesAuteurs()) {
            notifier(c, message);
        }
    }

    // Envoie une notification à tous les administrateurs
    public static void notifierAdmins(String message) {
        for (Utilisateur u : utilisateurs) {
            if (u instanceof Administrateur) {
                notifier((Administrateur) u, message);
            }
        }
    }

    // Retourne les notifications d'un destinataire
    // Les plus récentes sont placées en premier
    public static List<Notification> notificationsDe(Notifiable d) {
        ArrayList<Notification> liste = new ArrayList<>();

        for (Notification n : notifications) {
            if (n.getDestinataire() == d) {
                liste.add(n);
            }
        }

        Collections.reverse(liste);
        return liste;
    }

    // Alerte les citoyens du quartier et les administrateurs
    // lorsqu'une poubelle dépasse le seuil de remplissage
    public static void alerterPoubellePleine(Poubelle p) {

        String msg =
                "Alerte : la poubelle #"
                        + p.getId()
                        + " ("
                        + p.getType()
                        + ") de "
                        + p.getQuartier().getNom()
                        + " est pleine à "
                        + p.getNiveauRemplissage()
                        + " %.";

        for (Citoyen c : p.getQuartier().getCitoyens()) {
            notifier(c, msg);
        }

        notifierAdmins(msg);
    }

    // ==================== SIGNALEMENTS ====================

    // Enregistre un signalement.
    // Si un signalement proche du même type existe, les deux sont fusionnés.
    public static void enregistrerSignalement(Signalement s) {

        if (signalements.contains(s)) {
            throw new MetierException("Ce signalement est déjà enregistré.");
        }

        Signalement principal = chercherDoublon(s);

        // On enregistre d'abord le nouveau signalement
        signalements.add(s);

        if (principal != null) {

            // Un signalement proche existe : on le fusionne avec le nouveau
            principal.fusionner(s);

            notifier(
                    s.getAuteur(),
                    "Votre signalement #"
                            + s.getId()
                            + " a été regroupé avec le signalement #"
                            + principal.getId()
                            + " (même problème à moins de 50 m). L'urgence augmente.");

        } else {

            // Aucun doublon : le signalement reste indépendant
            s.recalculerUrgence();

            notifier(
                    s.getAuteur(),
                    "Votre signalement #"
                            + s.getId()
                            + " est bien reçu (EN_ATTENTE, urgence "
                            + s.getUrgence()
                            + ").");

            notifierAdmins(
                    "Nouveau signalement #"
                            + s.getId()
                            + " ("
                            + s.getType()
                            + ", urgence "
                            + s.getUrgence()
                            + ") à "
                            + s.getQuartier().getNom()
                            + ".");
        }

        mettreAJourStatistiques();
    }

    // Recherche un signalement proche qui peut être considéré comme un doublon
    private static Signalement chercherDoublon(Signalement s) {

        Signalement meilleur = null;
        double meilleureDistance = Signalement.RAYON_FUSION_METRES;

        for (Signalement t : signalements) {

            boolean actif =
                    t.getStatut() == StatutSignalement.EN_ATTENTE
                            || t.getStatut() == StatutSignalement.EN_COURS;

            // Le signalement doit être principal, actif et du même type
            if (t != s && t.getPrincipal() == null && actif && t.getType() == s.getType()) {

                double distance = t.getLocalisation().distanceVers(s.getLocalisation());

                if (distance <= meilleureDistance) {
                    meilleur = t;
                    meilleureDistance = distance;
                }
            }
        }

        return meilleur;
    }

    // ==================== DÉLAIS ET DONS ====================

    // Retourne les signalements qui ont dépassé leur délai de traitement
    public static List<Signalement> signalementsHorsDelai() {

        ArrayList<Signalement> liste = new ArrayList<>();

        for (Signalement s : signalements) {

            s.recalculerUrgence();

            if (s.getPrincipal() == null && s.estHorsDelai()) {
                liste.add(s);
            }
        }

        return liste;
    }

    // Vérifie les délais et envoie une seule alerte par signalement
    public static void verifierDelais() {

        for (Signalement s : signalementsHorsDelai()) {

            String msg =
                    "Alerte délai : le signalement #"
                            + s.getId()
                            + " (urgence "
                            + s.getUrgence()
                            + ") dépasse son délai de traitement de "
                            + s.delaiMaxHeures()
                            + " h.";

            boolean dejaEnvoyee = false;

            // Vérifie si cette notification a déjà été envoyée
            for (Notification n : notifications) {
                if (n.getMessage()
                        .startsWith("Alerte délai : le signalement #" + s.getId() + " ")) {
                    dejaEnvoyee = true;
                }
            }

            if (!dejaEnvoyee) {
                notifierAdmins(msg);
            }
        }
    }

    // Vérifie l'expiration de toutes les annonces de dons
    public static void verifierExpirationDons() {

        for (AnnonceDon a : annonces) {
            a.verifierExpiration();
        }
    }

    // Recalcule le score de propreté de chaque quartier
    public static void mettreAJourStatistiques() {

        for (Quartier q : quartiers) {
            q.calculerScoreProprete();
        }
    }
}
