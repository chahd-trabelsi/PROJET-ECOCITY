package smartwaste.model;

import smartwaste.util.MetierException;

import java.time.LocalDate;

// Cette classe hérite de Recompense
public class RecompenseReduction extends Recompense {

    // Identifiant utilisé pour la sérialisation
    private static final long serialVersionUID = 1L;

    // Pourcentage de réduction
    private double pourcentage;

    // Constructeur de la récompense réduction
    public RecompenseReduction(
            String nom, int coutPoints, int stock, LocalDate validite, double pourcentage) {

        // Initialise les attributs de la classe mère
        super(nom, coutPoints, stock, validite);

        // Vérifie que le pourcentage est compris entre 0 et 100
        if (pourcentage <= 0 || pourcentage > 100) {
            throw new MetierException(
                    "Le pourcentage de réduction doit être compris entre 0 et 100.");
        }

        // Enregistre le pourcentage
        this.pourcentage = pourcentage;
    }

    // Retourne le pourcentage de réduction
    public double getPourcentage() {
        return pourcentage;
    }

    // Génère un coupon valable pendant 30 jours
    @Override
    public Coupon genererCoupon() {
        return new Coupon("RED", expirationCoupon(30), this);
    }

    // Affiche les informations de la récompense
    @Override
    public String toString() {
        return "[Réduction " + (int) pourcentage + " %] " + super.toString();
    }
}
