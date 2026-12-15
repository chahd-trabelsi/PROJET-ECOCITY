package smartwaste.model; // Indique que la classe appartient au package smartwaste.model.

import smartwaste.model.enums.NiveauUrgence;
import smartwaste.model.enums.TypeDechet;
import smartwaste.util.MetierException;

import java.time.LocalDateTime;

// Classe qui représente un signalement concernant un objet encombrant.
// Elle hérite de la classe Signalement.
public class SignalementEncombrant extends Signalement {

    // Identifiant utilisé pour la sérialisation.
    private static final long serialVersionUID = 1L;

    // Poids de l'objet encombrant en kilogrammes.
    private double poids;

    // Premier constructeur : création sans date précise.
    public SignalementEncombrant(
            String description,
            String photo,
            Localisation localisation,
            Citoyen auteur,
            Quartier quartier,
            double poids) {

        // Appelle le deuxième constructeur avec une date null.
        this(description, photo, localisation, auteur, quartier, poids, null);
    }

    // Deuxième constructeur : création avec une date.
    public SignalementEncombrant(
            String description,
            String photo,
            Localisation localisation,
            Citoyen auteur,
            Quartier quartier,
            double poids,
            LocalDateTime date) {

        // Appelle le constructeur de la classe mère Signalement.
        // Le type de déchet est automatiquement ENCOMBRANT.
        super(TypeDechet.ENCOMBRANT, description, photo, localisation, auteur, quartier, date);

        // Vérifie que le poids est positif.
        if (poids <= 0) {

            // Déclenche une erreur si le poids est nul ou négatif.
            throw new MetierException("Le poids de l'encombrant doit être positif.");
        }

        // Enregistre le poids de l'objet.
        this.poids = poids;

        // Recalcule le niveau d'urgence après la création.
        recalculerUrgence();
    }

    // Retourne le poids de l'objet encombrant.
    public double getPoids() {
        return poids;
    }

    // Redéfinit la méthode de calcul de l'urgence.
    @Override
    public NiveauUrgence calculerUrgence() {

        // Calcule le niveau d'urgence à partir du score obtenu.
        NiveauUrgence n = niveauDepuisScore(calculerScoreUrgence());

        // Si le poids est supérieur ou égal à 100 kg,
        // le niveau d'urgence doit être au minimum ELEVE.
        // Sinon, on garde le niveau calculé normalement.
        return poids >= 100 ? auMoins(n, NiveauUrgence.ELEVE) : n;
    }

    // Retourne le poids estimé du signalement en kilogrammes.
    @Override
    public double poidsEstimeKg() {
        return poids;
    }
}
