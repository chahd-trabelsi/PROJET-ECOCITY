package smartwaste.model;

import smartwaste.model.enums.NiveauUrgence;
import smartwaste.model.enums.TypeDechet;
import smartwaste.util.MetierException;

import java.time.LocalDateTime;

// Cette classe hérite de Signalement
public class SignalementDepotSauvage extends Signalement {

    // Identifiant utilisé pour la sérialisation
    private static final long serialVersionUID = 1L;

    // Volume du dépôt sauvage en mètres cubes
    protected double volume;

    // Premier constructeur : sans date personnalisée
    public SignalementDepotSauvage(
            TypeDechet type,
            String description,
            String photo,
            Localisation localisation,
            Citoyen auteur,
            Quartier quartier,
            double volume) {

        // Appelle le deuxième constructeur avec une date null
        this(type, description, photo, localisation, auteur, quartier, volume, null);
    }

    // Deuxième constructeur : avec une date
    public SignalementDepotSauvage(
            TypeDechet type,
            String description,
            String photo,
            Localisation localisation,
            Citoyen auteur,
            Quartier quartier,
            double volume,
            LocalDateTime date) {

        // Initialise les attributs hérités de Signalement
        super(type, description, photo, localisation, auteur, quartier, date);

        // Vérifie que le volume est positif
        if (volume <= 0) {
            throw new MetierException("Le volume du dépôt doit être positif.");
        }

        // Enregistre le volume
        this.volume = volume;

        // Calcule le niveau d'urgence
        recalculerUrgence();
    }

    // Retourne le volume du dépôt
    public double getVolume() {
        return volume;
    }

    // Redéfinit le calcul de l'urgence pour un dépôt sauvage
    @Override
    public NiveauUrgence calculerUrgence() {

        // Calcule le niveau d'urgence à partir du score
        NiveauUrgence n = niveauDepuisScore(calculerScoreUrgence());

        // Si le volume est au moins égal à 5 m3,
        // le niveau d'urgence ne peut pas être inférieur à ELEVE
        return volume >= 5 ? auMoins(n, NiveauUrgence.ELEVE) : n;
    }

    // Estime le poids du dépôt à partir de son volume
    @Override
    public double poidsEstimeKg() {
        return volume * 150;
    }
}
