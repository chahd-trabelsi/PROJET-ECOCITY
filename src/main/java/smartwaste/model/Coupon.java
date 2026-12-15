package smartwaste.model;

import smartwaste.data.DataManager;
import smartwaste.util.MetierException;

import java.io.Serializable;
import java.time.LocalDate;

public class Coupon implements Serializable {

    private static final long serialVersionUID = 1L;

    private String code;
    private LocalDate dateExpiration;
    private boolean utilise;
    private Citoyen proprietaire;
    private Recompense recompense;

    // Constructeur : crée un coupon avec un code unique
    public Coupon(String prefixe, LocalDate dateExpiration, Recompense recompense) {

        // Générer un code avec un préfixe et un identifiant unique
        this.code = prefixe + "-" + String.format("%05d", DataManager.nouvelId());

        this.dateExpiration = dateExpiration;
        this.recompense = recompense;

        // Un nouveau coupon n'est pas encore utilisé
        this.utilise = false;
    }

    // Getters
    public String getCode() {
        return code;
    }

    public LocalDate getDateExpiration() {
        return dateExpiration;
    }

    public boolean isUtilise() {
        return utilise;
    }

    public Citoyen getProprietaire() {
        return proprietaire;
    }

    public Recompense getRecompense() {
        return recompense;
    }

    public String getOffre() {
        return recompense == null ? "Récompense" : recompense.getNom();
    }

    // Définir le propriétaire du coupon
    public void setProprietaire(Citoyen c) {
        this.proprietaire = c;
    }

    // Vérifier si le coupon est encore valide
    public boolean estValide() {

        if (utilise) {
            return false;
        }

        if (dateExpiration.isBefore(LocalDate.now())) {
            return false;
        }

        return true;
    }

    // Utiliser le coupon
    public void utiliser() {
        if (!estValide()) {
            throw new MetierException("Ce coupon a expiré ou a déjà été utilisé.");
        }
        utilise = true;
        DataManager.enregistrerAction("Coupon " + code + " utilisé une fois.");
    }

    // Afficher les informations du coupon
    @Override
    public String toString() {

        String etat;

        if (utilise) {
            etat = "utilisé";
        } else if (estValide()) {
            etat = "valide";
        } else {
            etat = "expiré";
        }

        return code
                + " – "
                + recompense.getNom()
                + " – jusqu'au "
                + dateExpiration
                + " ("
                + etat
                + ")";
    }
}
