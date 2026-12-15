package smartwaste.model;

import smartwaste.data.DataManager;
import smartwaste.util.MetierException;
import smartwaste.util.Validator;

import java.io.Serializable;
import java.time.LocalDate;

// Classe mère abstraite de toutes les récompenses
public abstract class Recompense implements Serializable {

    private static final long serialVersionUID = 1L;

    // Informations communes à toutes les récompenses
    protected int id;
    protected String nom;
    protected int coutPoints;
    protected int stock;
    protected LocalDate validite;
    protected boolean active;
    protected Partenaire partenaire;

    // Constructeur commun à toutes les récompenses
    protected Recompense(String nom, int coutPoints, int stock, LocalDate validite) {

        // Vérifie que le nom est renseigné
        Validator.exigerChamp(nom, "nom de la récompense");

        // Vérifie que le coût est positif
        if (coutPoints <= 0) {
            throw new MetierException("Le coût en points doit être positif.");
        }

        // Vérifie que le stock n'est pas négatif
        if (stock < 0) {
            throw new MetierException("Le stock ne peut pas être négatif.");
        }

        // Vérifie que la date de validité n'est pas passée
        if (validite == null || validite.isBefore(LocalDate.now())) {
            throw new MetierException("La date de validité doit être aujourd'hui ou plus tard.");
        }

        // Initialise les informations de la récompense
        this.id = DataManager.nouvelId();
        this.nom = nom.trim();
        this.coutPoints = coutPoints;
        this.stock = stock;
        this.validite = validite;

        // Une nouvelle récompense est active par défaut
        this.active = true;
    }

    // ---------------- ACCESSEURS ----------------

    public int getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getAvantage() {
        if (this instanceof RecompenseReduction reduction)
            return (int) reduction.getPourcentage() + " %";
        if (this instanceof RecompenseMaterielle materielle) return materielle.getArticle();
        if (this instanceof RecompenseSymbolique symbolique) return symbolique.getTitre();
        return nom;
    }

    public int getCoutPoints() {
        return coutPoints;
    }

    public int getStock() {
        return stock;
    }

    public LocalDate getValidite() {
        return validite;
    }

    public boolean isActive() {
        return active;
    }

    public Partenaire getPartenaire() {
        return partenaire;
    }

    // ---------------- MODIFICATEURS ----------------

    // Active ou désactive la récompense
    public void setActive(boolean active) {
        this.active = active;
    }

    // Associe un partenaire à la récompense
    public void setPartenaire(Partenaire p) {
        this.partenaire = p;
    }

    // Modifie le stock après vérification
    public void setStock(int stock) {

        if (stock < 0) {
            throw new MetierException("Le stock ne peut pas être négatif.");
        }

        this.stock = stock;
    }

    // ---------------- DISPONIBILITE ----------------

    // Vérifie si la récompense peut être utilisée
    public boolean estDisponible() {

        return active && stock > 0 && !validite.isBefore(LocalDate.now());
    }

    // Retire une unité du stock
    public void retirerUnite() {

        if (stock <= 0) {
            throw new MetierException("Stock épuisé.");
        }

        stock--;
    }

    // Chaque sous-classe doit définir sa propre génération de coupon
    public abstract Coupon genererCoupon();

    // Calcule la date d'expiration du coupon
    protected LocalDate expirationCoupon(int jours) {

        // Calcule la date après le nombre de jours demandé
        LocalDate expiration = LocalDate.now().plusDays(jours);

        // Le coupon ne peut pas dépasser la validité de l'offre
        return expiration.isAfter(validite) ? validite : expiration;
    }

    // Affiche les informations de la récompense
    @Override
    public String toString() {

        return nom + " – " + coutPoints + " pts – stock " + stock + (active ? "" : " – désactivée");
    }
}
