package smartwaste.model;

import smartwaste.util.Validator;

import java.time.LocalDate;

// Cette classe hérite de Recompense
public class RecompenseSymbolique extends Recompense {

    // Identifiant utilisé pour la sérialisation
    private static final long serialVersionUID = 1L;

    // Titre de la reconnaissance symbolique
    private String titre;

    // Constructeur de la récompense symbolique
    public RecompenseSymbolique(
            String nom, int coutPoints, int stock, LocalDate validite, String titre) {

        // Initialise les attributs hérités de Recompense
        super(nom, coutPoints, stock, validite);

        // Vérifie que le titre n'est pas vide
        Validator.exigerChamp(titre, "titre");

        // Enregistre le titre sans espaces inutiles
        this.titre = titre.trim();
    }

    // Retourne le titre
    public String getTitre() {
        return titre;
    }

    // Génère un coupon valable pendant un an
    @Override
    public Coupon genererCoupon() {
        return new Coupon("SYM", expirationCoupon(365), this);
    }

    // Retourne les informations de la récompense
    @Override
    public String toString() {
        return "[Symbolique] " + super.toString() + " – « " + titre + " »";
    }
}
