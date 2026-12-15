package smartwaste.model; // Indique que la classe appartient au package smartwaste.model.

import smartwaste.model.enums.TypeSite;
import smartwaste.model.interfaces.Localisable;

import java.io.Serializable;

// La classe représente un lieu sensible : école, hôpital, marché...
// implements Localisable : le site possède une localisation.
// implements Serializable : l'objet peut être sauvegardé.
public class SiteSensible implements Localisable, Serializable {

    // Identifiant utilisé lors de la sérialisation.
    private static final long serialVersionUID = 1L;

    // Nom du site sensible.
    private String nom;

    // Type du site : école, hôpital, marché...
    private TypeSite type;

    // Position géographique du site.
    private Localisation localisation;

    // Constructeur : permet de créer un site sensible.
    public SiteSensible(String nom, TypeSite type, Localisation localisation, Quartier quartier) {

        // Enregistre le nom du site.
        this.nom = nom;

        // Enregistre son type.
        this.type = type;

        // Enregistre sa localisation.
        this.localisation = localisation;

        // Ajoute automatiquement ce site dans le quartier.
        quartier.ajouterSite(this);
    }

    // Retourne le nom du site.
    public String getNom() {
        return nom;
    }

    // Retourne le type du site.
    public TypeSite getType() {
        return type;
    }

    // Redéfinit la méthode de l'interface Localisable.
    // Retourne la localisation du site.
    @Override
    public Localisation getLocalisation() {
        return localisation;
    }

    // Définit comment afficher le site sous forme de texte.
    @Override
    public String toString() {
        return type + " : " + nom;
    }
}
