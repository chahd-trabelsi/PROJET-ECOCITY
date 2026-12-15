package smartwaste.model;

import smartwaste.data.DataManager;
import smartwaste.model.enums.TypeDechet;
import smartwaste.model.interfaces.Localisable;
import smartwaste.util.MetierException;
import smartwaste.util.Validator;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Classe qui représente un point de collecte
public class PointCollecte implements Localisable, Serializable {

    private static final long serialVersionUID = 1L;

    // Attributs du point de collecte
    private int id;
    private String nom;
    private ArrayList<TypeDechet> typesAcceptes;
    private String horaires;
    private Localisation localisation;
    private Quartier quartier;

    // Constructeur
    public PointCollecte(
            String nom,
            List<TypeDechet> typesAcceptes,
            String horaires,
            Localisation localisation,
            Quartier quartier) {

        // Vérifie que le nom est renseigné
        Validator.exigerChamp(nom, "nom du point de collecte");

        // Vérifie qu'au moins un type de déchet est accepté
        if (typesAcceptes == null || typesAcceptes.isEmpty()) {
            throw new MetierException(
                    "Un point de collecte doit accepter au moins un type de déchet.");
        }

        // Vérifie la localisation et le quartier
        if (localisation == null || quartier == null) {
            throw new MetierException(
                    "Un point de collecte doit avoir une localisation et un quartier.");
        }

        // Initialise les attributs
        this.id = DataManager.nouvelId();
        this.nom = nom.trim();

        // Copie les types de déchets acceptés dans une nouvelle liste
        this.typesAcceptes = new ArrayList<>(typesAcceptes);

        // Si les horaires sont absents, on utilise une chaîne vide
        if (horaires == null) {
            this.horaires = "";
        } else {
            this.horaires = horaires;
        }

        this.localisation = localisation;
        this.quartier = quartier;

        // Ajoute automatiquement le point de collecte à son quartier
        quartier.ajouterPointCollecte(this);
    }

    // Retourne l'identifiant
    public int getId() {
        return id;
    }

    // Retourne le nom
    public String getNom() {
        return nom;
    }

    // Retourne les horaires
    public String getHoraires() {
        return horaires;
    }

    // Retourne le quartier
    public Quartier getQuartier() {
        return quartier;
    }

    // Retourne les types acceptés sans permettre leur modification directe
    public List<TypeDechet> getTypesAcceptes() {
        return Collections.unmodifiableList(typesAcceptes);
    }

    // Vérifie si le point accepte un type de déchet
    public boolean accepte(TypeDechet t) {
        return typesAcceptes.contains(t);
    }

    /** Met à jour les informations administratives du point de collecte. */
    public void modifier(
            String nom,
            List<TypeDechet> typesAcceptes,
            String horaires,
            Localisation localisation,
            Quartier quartier) {
        Validator.exigerChamp(nom, "nom du point de collecte");
        if (typesAcceptes == null || typesAcceptes.isEmpty()) {
            throw new MetierException("Sélectionnez au moins un type de déchet.");
        }
        if (localisation == null || quartier == null) {
            throw new MetierException("La position et le quartier sont obligatoires.");
        }
        if (this.quartier != quartier) {
            this.quartier.retirerPointCollecte(this);
            quartier.ajouterPointCollecte(this);
            this.quartier = quartier;
        }
        this.nom = nom.trim();
        this.typesAcceptes = new ArrayList<>(typesAcceptes);
        this.horaires = horaires == null ? "" : horaires.trim();
        this.localisation = localisation;
    }

    // Retourne la localisation du point de collecte
    @Override
    public Localisation getLocalisation() {
        return localisation;
    }

    // Affiche les informations du point de collecte
    @Override
    public String toString() {
        return "Point #"
                + id
                + " "
                + nom
                + " – "
                + quartier.getNom()
                + " "
                + typesAcceptes
                + " ("
                + horaires
                + ")";
    }
}
