package smartwaste.model;

import smartwaste.data.DataManager;
import smartwaste.util.MetierException;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class EcoWallet implements Serializable {

    private static final long serialVersionUID = 1L;

    // Le solde contient les points disponibles pour les échanges
    private int solde;

    // Citoyen propriétaire du portefeuille
    private Citoyen proprietaire;

    // Historique des points gagnés et dépensés
    private ArrayList<MouvementPoints> historique = new ArrayList<>();

    // Constructeur : crée un portefeuille pour un citoyen
    public EcoWallet(Citoyen proprietaire) {
        this.proprietaire = proprietaire;
        this.solde = 0;
    }

    // Getters
    public int getSolde() {
        return solde;
    }

    public Citoyen getProprietaire() {
        return proprietaire;
    }

    public List<MouvementPoints> getHistorique() {
        return Collections.unmodifiableList(historique);
    }

    // Ajouter des points au portefeuille
    public void crediter(int pts, String motif) {

        if (pts <= 0) {
            throw new MetierException("Le nombre de points à créditer doit être positif.");
        }

        solde = solde + pts;

        // Enregistrer le mouvement dans l'historique
        historique.add(new MouvementPoints(this, pts, motif));
    }

    // Dépenser des points avec un motif par défaut
    public boolean debiter(int pts) {
        return debiter(pts, "Débit de points");
    }

    // Débiter le portefeuille avec un motif personnalisé
    private boolean debiter(int pts, String motif) {

        // Refuser si le nombre de points est invalide ou le solde insuffisant
        if (pts <= 0 || pts > solde) {
            return false;
        }

        solde = solde - pts;

        // Enregistrer le débit comme un mouvement négatif
        historique.add(new MouvementPoints(this, -pts, motif));

        return true;
    }

    // Échanger des points contre une récompense
    public Coupon echanger(Recompense r) {

        // Vérifier que la récompense existe
        if (r == null) {
            throw new MetierException("Choisissez une récompense.");
        }

        // Vérifier que la récompense est disponible
        if (!r.estDisponible()) {
            throw new MetierException(
                    "Cette récompense n'est plus disponible (stock épuisé, désactivée ou expirée).");
        }

        // Vérifier que le solde est suffisant
        if (solde < r.getCoutPoints()) {
            throw new MetierException(
                    "Solde insuffisant : il vous faut "
                            + r.getCoutPoints()
                            + " points, vous en avez "
                            + solde
                            + ".");
        }

        // Retirer les points du portefeuille
        debiter(r.getCoutPoints(), "Échange : " + r.getNom());

        // Retirer une unité du stock de la récompense
        r.retirerUnite();

        // Générer le coupon correspondant à la récompense
        Coupon c = r.genererCoupon();

        // Associer le coupon au citoyen
        c.setProprietaire(proprietaire);
        proprietaire.ajouterCoupon(c);

        // Enregistrer le coupon dans DataManager
        DataManager.ajouterCoupon(c);
        DataManager.enregistrerAction(
                "Récompense « " + r.getNom() + " » échangée contre un coupon.");

        return c;
    }

    // Afficher le solde du portefeuille
    @Override
    public String toString() {
        return "EcoWallet : " + solde + " points";
    }
}
