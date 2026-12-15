package smartwaste.model;

import smartwaste.data.DataManager;
import smartwaste.model.interfaces.Reservataire;
import smartwaste.util.Validator;

import java.io.Serializable;

public class OrganismeSolidaire implements Reservataire, Serializable {

    private static final long serialVersionUID = 1L;

    private int id;
    private String nom;
    private String categorie;

    // Constructeur : crée un organisme solidaire
    public OrganismeSolidaire(String nom, String categorie) {

        // Vérifier que le nom n'est pas vide
        Validator.exigerChamp(nom, "nom de l'organisme");

        // Générer un identifiant unique
        this.id = DataManager.nouvelId();

        this.nom = nom.trim();

        // Si la catégorie est null, on utilise une chaîne vide
        if (categorie == null) {
            this.categorie = "";
        } else {
            this.categorie = categorie;
        }
    }

    // Getters
    public int getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getCategorie() {
        return categorie;
    }

    // Réserver un don pour cet organisme
    @Override
    public void reserverDon(AnnonceDon a) {
        a.reserver(this);
    }

    // Afficher les informations de l'organisme
    @Override
    public String toString() {
        return nom + " (" + categorie + ")";
    }
}
