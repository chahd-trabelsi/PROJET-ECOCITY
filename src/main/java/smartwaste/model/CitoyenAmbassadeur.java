package smartwaste.model;

import smartwaste.util.MetierException;

/** Spécialisation conservée pour les profils ambassadeurs historiques. */
public class CitoyenAmbassadeur extends Citoyen {
    private static final long serialVersionUID = 1L;

    public CitoyenAmbassadeur(String nom, String email, String motDePasse, Quartier quartier) {
        super(nom, email, motDePasse, quartier);
    }

    /**
     * Compatibilité avec les sauvegardes précédentes : l'éligibilité reste déterminée par les
     * seuils.
     */
    public boolean isDroitsValidation() {
        return estAmbassadeur();
    }

    public void setDroitsValidation(boolean droitsValidation) {
        if (droitsValidation && !estAmbassadeur())
            throw new MetierException(
                    "Le citoyen ne remplit pas les critères d'éligibilité ambassadeur.");
    }
}
