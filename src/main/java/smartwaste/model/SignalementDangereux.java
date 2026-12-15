package smartwaste.model;

import smartwaste.model.enums.NiveauUrgence;
import smartwaste.model.enums.TypeDechet;
import smartwaste.util.Validator;

import java.time.LocalDateTime;

// Cette classe hérite de SignalementDepotSauvage
public class SignalementDangereux extends SignalementDepotSauvage {

    // Identifiant utilisé pour la sérialisation
    private static final long serialVersionUID = 1L;

    // Risque lié au déchet dangereux
    private String risque;

    // Premier constructeur : sans date personnalisée
    public SignalementDangereux(
            String description,
            String photo,
            Localisation localisation,
            Citoyen auteur,
            Quartier quartier,
            double volume,
            String risque) {

        // Appelle le deuxième constructeur avec une date null
        this(description, photo, localisation, auteur, quartier, volume, risque, null);
    }

    // Deuxième constructeur : avec une date
    public SignalementDangereux(
            String description,
            String photo,
            Localisation localisation,
            Citoyen auteur,
            Quartier quartier,
            double volume,
            String risque,
            LocalDateTime date) {

        // Appelle le constructeur de SignalementDepotSauvage
        // Le type du déchet est automatiquement DANGEREUX
        super(
                TypeDechet.DANGEREUX,
                description,
                photo,
                localisation,
                auteur,
                quartier,
                volume,
                date);

        // Vérifie que le risque n'est pas vide
        Validator.exigerChamp(risque, "risque");

        // Enregistre le risque sans espaces inutiles
        this.risque = risque.trim();

        // Recalcule le niveau d'urgence
        recalculerUrgence();
    }

    // Retourne le risque
    public String getRisque() {
        return risque;
    }

    // Redéfinit le calcul de l'urgence
    @Override
    public NiveauUrgence calculerUrgence() {

        // Un déchet dangereux est au minimum de niveau ELEVE
        NiveauUrgence n = auMoins(niveauDepuisScore(calculerScoreUrgence()), NiveauUrgence.ELEVE);

        // Si le risque est critique, l'urgence devient CRITIQUE
        if (risque != null && risque.equalsIgnoreCase("critique")) {
            n = NiveauUrgence.CRITIQUE;
        }

        // Retourne le niveau d'urgence final
        return n;
    }

    // Estime le poids du déchet à partir de son volume
    @Override
    public double poidsEstimeKg() {
        return volume * 100;
    }
}
