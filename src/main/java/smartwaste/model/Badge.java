package smartwaste.model;

import java.io.Serializable;

// Représente un badge que le citoyen peut obtenir
public class Badge implements Serializable {

    private static final long serialVersionUID = 1L;

    private String nom;
    private int seuil; // Nombre de points nécessaires pour obtenir le badge

    // Constructeur
    public Badge(String nom, int seuil) {
        this.nom = nom;
        this.seuil = seuil;
    }

    // Retourner le nom du badge
    public String getNom() {
        return nom;
    }

    // Retourner le seuil de points
    public int getSeuil() {
        return seuil;
    }

    // Afficher les informations du badge
    @Override
    public String toString() {
        return nom + " (dès " + seuil + " points)";
    }
}
