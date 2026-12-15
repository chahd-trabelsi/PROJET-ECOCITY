package smartwaste.model; // Indique que la classe appartient au package smartwaste.model.

import smartwaste.model.enums.NiveauUrgence;
import smartwaste.model.enums.TypeDechet;

import java.time.LocalDateTime;

// La classe représente un signalement concernant une poubelle.
// extends Signalement : elle hérite des attributs et méthodes de Signalement.
public class SignalementPoubelle extends Signalement {

    // Identifiant utilisé pour la sérialisation.
    private static final long serialVersionUID = 1L;

    // Premier constructeur : utilisé lorsqu'on ne fournit pas de date.
    public SignalementPoubelle(
            TypeDechet type,
            String description,
            String photo,
            Localisation localisation,
            Citoyen auteur,
            Quartier quartier) {

        // Appelle le deuxième constructeur en envoyant null comme date.
        this(type, description, photo, localisation, auteur, quartier, null);
    }

    // Deuxième constructeur : utilisé lorsqu'on fournit une date.
    public SignalementPoubelle(
            TypeDechet type,
            String description,
            String photo,
            Localisation localisation,
            Citoyen auteur,
            Quartier quartier,
            LocalDateTime date) {

        // Appelle le constructeur de la classe mère Signalement.
        // Il initialise les informations communes du signalement.
        super(type, description, photo, localisation, auteur, quartier, date);

        // Recalcule le niveau d'urgence après la création.
        recalculerUrgence();
    }

    // Redéfinit la méthode calculerUrgence() de la classe mère.
    @Override
    public NiveauUrgence calculerUrgence() {

        // Calcule le score d'urgence puis le transforme en niveau d'urgence.
        return niveauDepuisScore(calculerScoreUrgence());
    }

    // Retourne le poids estimé du problème en kilogrammes.
    @Override
    public double poidsEstimeKg() {
        return 15;
    }
}
