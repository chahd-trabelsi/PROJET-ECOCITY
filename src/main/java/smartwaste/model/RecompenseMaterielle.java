package smartwaste.model;

import smartwaste.util.Validator;

import java.time.LocalDate;

// Cette classe hérite de Recompense
public class RecompenseMaterielle extends Recompense {

    // Identifiant utilisé pour la sérialisation
    private static final long serialVersionUID = 1L;

    // Nom de l'article matériel
    private String article;

    // Constructeur de la récompense matérielle
    public RecompenseMaterielle(
            String nom, int coutPoints, int stock, LocalDate validite, String article) {

        // Initialise les attributs de la classe mère
        super(nom, coutPoints, stock, validite);

        // Vérifie que le nom de l'article n'est pas vide
        Validator.exigerChamp(article, "article");

        // Enregistre l'article sans espaces inutiles
        this.article = article.trim();
    }

    // Retourne le nom de l'article
    public String getArticle() {
        return article;
    }

    // Génère un coupon valable pendant 60 jours
    @Override
    public Coupon genererCoupon() {
        return new Coupon("MAT", expirationCoupon(60), this);
    }

    // Affiche les informations de la récompense
    @Override
    public String toString() {
        return "[Matériel] " + super.toString() + " – " + article;
    }
}
