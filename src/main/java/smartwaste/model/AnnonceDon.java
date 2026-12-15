package smartwaste.model;

import smartwaste.data.DataManager;
import smartwaste.model.enums.StatutDon;
import smartwaste.model.interfaces.Localisable;
import smartwaste.model.interfaces.Notifiable;
import smartwaste.model.interfaces.Reservataire;
import smartwaste.util.MetierException;
import smartwaste.util.Validator;

import java.io.Serializable;
import java.time.LocalDateTime;

// Représente une annonce de don publiée sur la plateforme
public class AnnonceDon implements Localisable, Serializable {

    private static final long serialVersionUID = 1L;

    // Durée de validité d'une annonce : 72 heures
    public static final int DUREE_HEURES = 72;

    private int id;
    private String description;
    private String photo;
    private String categorie;
    private String etat;

    private StatutDon statut;

    private LocalDateTime datePublication;
    private LocalDateTime dateExpiration;

    private Localisation localisation;
    private Citoyen donneur;

    // La personne qui réserve peut être un citoyen ou un organisme
    private Reservataire reservataire;

    // Empêche de créer plusieurs signalements pour la même annonce
    private boolean signalementGenere;

    // Premier constructeur : utilise la date actuelle
    public AnnonceDon(
            String description,
            String photo,
            String categorie,
            String etat,
            Localisation localisation,
            Citoyen donneur) {

        this(description, photo, categorie, etat, localisation, donneur, null);
    }

    // Deuxième constructeur : permet de préciser la date de publication
    public AnnonceDon(
            String description,
            String photo,
            String categorie,
            String etat,
            Localisation localisation,
            Citoyen donneur,
            LocalDateTime datePublication) {

        // Vérifier les champs obligatoires
        Validator.exigerChamp(description, "description");
        Validator.exigerChamp(categorie, "catégorie");
        Validator.exigerChamp(etat, "état de l'objet");

        if (localisation == null || donneur == null) {
            throw new MetierException("Une annonce doit avoir une localisation et un donneur.");
        }

        // Initialiser les informations de l'annonce
        this.id = DataManager.nouvelId();
        this.description = description.trim();

        if (photo == null) {
            this.photo = "";
        } else {
            this.photo = photo;
        }

        this.categorie = categorie.trim();
        this.etat = etat.trim();

        this.localisation = localisation;
        this.donneur = donneur;

        // Utiliser la date actuelle si aucune date n'est fournie
        if (datePublication == null) {
            this.datePublication = LocalDateTime.now();
        } else {
            this.datePublication = datePublication;
        }

        // Calculer la date d'expiration : publication + 72 heures
        this.dateExpiration = this.datePublication.plusHours(DUREE_HEURES);

        // Une nouvelle annonce est disponible
        this.statut = StatutDon.DISPONIBLE;
    }

    // Getters
    public int getId() {
        return id;
    }

    public String getDescription() {
        return description;
    }

    public String getPhoto() {
        return photo;
    }

    public String getCategorie() {
        return categorie;
    }

    public String getEtat() {
        return etat;
    }

    public StatutDon getStatut() {
        return statut;
    }

    public LocalDateTime getDatePublication() {
        return datePublication;
    }

    public LocalDateTime getDateExpiration() {
        return dateExpiration;
    }

    public Citoyen getDonneur() {
        return donneur;
    }

    public Reservataire getReservataire() {
        return reservataire;
    }

    public boolean isSignalementGenere() {
        return signalementGenere;
    }

    // Retourner la localisation de l'annonce
    @Override
    public Localisation getLocalisation() {
        return localisation;
    }

    // Retourner le nom de la personne qui a réservé
    public String nomReservataire() {

        if (reservataire instanceof Citoyen) {
            return ((Citoyen) reservataire).getNom();
        }

        if (reservataire instanceof OrganismeSolidaire) {
            return ((OrganismeSolidaire) reservataire).getNom();
        }

        return "—";
    }

    // Réserver une annonce
    public void reserver(Reservataire r) {

        // Vérifier si l'annonce a expiré
        if (verifierExpiration()) {
            throw new MetierException("Cette annonce a expiré.");
        }

        // Vérifier si le don est encore disponible
        if (statut != StatutDon.DISPONIBLE) {
            throw new MetierException("Ce don n'est plus disponible (statut : " + statut + ").");
        }

        // Le donneur ne peut pas réserver son propre don
        if (r == donneur) {
            throw new MetierException("Vous ne pouvez pas réserver votre propre don.");
        }

        // Enregistrer le réservataire et changer le statut
        reservataire = r;
        statut = StatutDon.RESERVE;

        // Informer le donneur
        DataManager.notifier(
                donneur,
                "Votre don « " + description + " » a été réservé par " + nomReservataire() + ".");
    }

    // Confirmer que le don a été remis au réservataire
    public void confirmerRemise() {

        if (statut != StatutDon.RESERVE) {
            throw new MetierException(
                    "Seul un don réservé peut être remis (statut : " + statut + ").");
        }

        // Changer le statut du don
        statut = StatutDon.REMIS;

        // Récompenser le donneur avec 20 points
        donneur.gagnerPoints(20, "Don remis (Éco-Troc)");

        // Informer le réservataire s'il peut recevoir des notifications
        if (reservataire instanceof Notifiable) {

            DataManager.notifier(
                    (Notifiable) reservataire, "Remise confirmée pour « " + description + " ».");
        }
        DataManager.enregistrerAction("Remise du don #" + id + " confirmée par son donneur.");
    }

    // Expirer une annonce disponible
    public void expirer() {

        if (statut != StatutDon.DISPONIBLE) {
            throw new MetierException(
                    "Seule une annonce disponible peut expirer (statut : " + statut + ").");
        }

        statut = StatutDon.EXPIRE;
        DataManager.enregistrerAction("Annonce de don #" + id + " expirée après 72 h.");

        // Informer le donneur de l'expiration
        DataManager.notifier(
                donneur,
                "Votre annonce « "
                        + description
                        + " » n'a pas trouvé preneur en 72 h. "
                        + "Vous pouvez créer un signalement d'encombrant pour planifier un ramassage.");
    }

    // Vérifier si l'annonce a dépassé sa date d'expiration
    public boolean verifierExpiration() {

        if (statut == StatutDon.DISPONIBLE && LocalDateTime.now().isAfter(dateExpiration)) {

            expirer();
            return true;
        }

        return false;
    }

    // Créer un signalement d'encombrant pour un don non récupéré
    public SignalementEncombrant genererSignalementEncombrant() {

        // Vérifier que l'annonce est expirée
        if (statut != StatutDon.EXPIRE) {
            throw new MetierException(
                    "Seule une annonce expirée peut générer un signalement d'encombrant.");
        }

        // Vérifier qu'aucun signalement n'a déjà été créé
        if (signalementGenere) {
            throw new MetierException(
                    "Un signalement d'encombrant a déjà été créé pour cette annonce.");
        }

        // Indiquer qu'un signalement a été généré
        signalementGenere = true;

        // Créer le signalement avec les informations de l'annonce
        return new SignalementEncombrant(
                "Don non récupéré : " + description,
                photo,
                localisation,
                donneur,
                donneur.getQuartier(),
                10);
    }

    // Afficher les informations de l'annonce
    @Override
    public String toString() {

        String resultat =
                "#"
                        + id
                        + " ["
                        + statut
                        + "] "
                        + description
                        + " ("
                        + categorie
                        + ", "
                        + etat
                        + ") – "
                        + donneur.getNom();

        // Afficher la date d'expiration seulement si le don est disponible
        if (statut == StatutDon.DISPONIBLE) {

            resultat =
                    resultat
                            + " – expire le "
                            + dateExpiration.toLocalDate()
                            + " "
                            + dateExpiration.toLocalTime().withSecond(0).withNano(0);
        }

        return resultat;
    }
}
