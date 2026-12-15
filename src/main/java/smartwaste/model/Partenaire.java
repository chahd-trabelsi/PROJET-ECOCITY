package smartwaste.model;

import smartwaste.data.DataManager;
import smartwaste.util.MetierException;
import smartwaste.util.Validator;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Classe qui représente un partenaire de SmartWaste
public class Partenaire implements Serializable {

    private static final long serialVersionUID = 1L;

    // Nom du partenaire
    private String nom;

    // Liste des récompenses proposées par le partenaire
    private ArrayList<Recompense> offres = new ArrayList<>();

    // Constructeur
    public Partenaire(String nom) {

        // Vérifie que le nom est renseigné
        Validator.exigerChamp(nom, "nom du partenaire");

        // Enregistre le nom sans espaces inutiles au début et à la fin
        this.nom = nom.trim();
    }

    // Retourne le nom du partenaire
    public String getNom() {
        return nom;
    }

    // Retourne les offres sans permettre leur modification directe
    public List<Recompense> getOffres() {
        return Collections.unmodifiableList(offres);
    }

    // ---------------- GESTION DES OFFRES ----------------

    // Ajoute une récompense au catalogue du partenaire
    public void proposerOffre(Recompense r) {

        // Vérifie que la récompense existe
        if (r == null) {
            throw new MetierException("Offre invalide.");
        }

        // Vérifie que l'offre n'est pas déjà présente
        if (!offres.contains(r)) {

            // Ajoute la récompense à la liste du partenaire
            offres.add(r);

            // Associe la récompense à ce partenaire
            r.setPartenaire(this);

            // Ajoute la récompense au catalogue général
            DataManager.ajouterRecompense(r);
        }
    }

    // ---------------- VALIDATION DES COUPONS ----------------

    // Vérifie et utilise un coupon appartenant à ce partenaire
    public boolean validerCoupon(Coupon c) {

        // Vérifie que le coupon existe
        if (c == null) {
            return false;
        }

        // Vérifie que la récompense du coupon appartient au partenaire
        if (!offres.contains(c.getRecompense())) {
            return false;
        }

        // Vérifie que le coupon est encore valide
        if (!c.estValide()) {
            return false;
        }

        // Utilise le coupon
        c.utiliser();

        return true;
    }

    // Retourne le nom du partenaire lors de l'affichage
    @Override
    public String toString() {
        return nom;
    }
}
