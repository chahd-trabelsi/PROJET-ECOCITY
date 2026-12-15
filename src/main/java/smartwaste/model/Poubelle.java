package smartwaste.model;

import smartwaste.data.DataManager;
import smartwaste.model.enums.TypeDechet;
import smartwaste.model.interfaces.Localisable;
import smartwaste.util.MetierException;

import java.io.Serializable;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Classe qui représente une poubelle connectée
public class Poubelle implements Localisable, Serializable {

    private static final long serialVersionUID = 1L;

    // Seuil d'alerte : une poubelle est pleine au-dessus de 80 %
    public static final int SEUIL_ALERTE = 80;

    // Attributs de la poubelle
    private int id;
    private TypeDechet type;
    private double capacite;
    private int niveauRemplissage;
    private Localisation localisation;
    private Quartier quartier;

    // Historique des relevés du capteur
    private ArrayList<ReleveCapteur> historique = new ArrayList<>();

    // Constructeur
    public Poubelle(
            TypeDechet type,
            double capacite,
            int niveauRemplissage,
            Localisation localisation,
            Quartier quartier) {

        // Vérification des informations obligatoires
        if (type == null || localisation == null || quartier == null) {
            throw new MetierException(
                    "Une poubelle doit avoir un type, une localisation et un quartier.");
        }

        // Vérification de la capacité
        if (capacite <= 0) {
            throw new MetierException("La capacité d'une poubelle doit être positive.");
        }

        // Vérification du niveau de remplissage
        if (niveauRemplissage < 0 || niveauRemplissage > 100) {
            throw new MetierException(
                    "Le niveau de remplissage doit être compris entre 0 et 100 %.");
        }

        // Initialisation des attributs
        this.id = DataManager.nouvelId();
        this.type = type;
        this.capacite = capacite;
        this.niveauRemplissage = niveauRemplissage;
        this.localisation = localisation;
        this.quartier = quartier;

        // Ajout de la poubelle dans son quartier
        quartier.ajouterPoubelle(this);
    }

    // Retourne les informations de la poubelle
    public int getId() {
        return id;
    }

    public TypeDechet getType() {
        return type;
    }

    public double getCapacite() {
        return capacite;
    }

    public int getNiveauRemplissage() {
        return niveauRemplissage;
    }

    public Quartier getQuartier() {
        return quartier;
    }

    // Retourne l'historique sans autoriser sa modification directe
    public List<ReleveCapteur> getHistorique() {
        return Collections.unmodifiableList(historique);
    }

    // Retourne la localisation
    @Override
    public Localisation getLocalisation() {
        return localisation;
    }

    // Met à jour le niveau avec la date actuelle
    public void mettreAJourNiveau(int n) {
        mettreAJourNiveau(n, LocalDateTime.now());
    }

    // Met à jour le niveau avec une date précise
    public void mettreAJourNiveau(int n, LocalDateTime date) {

        // Vérifie que le niveau est correct
        if (n < 0 || n > 100) {
            throw new MetierException(
                    "Le niveau de remplissage doit être compris entre 0 et 100 %.");
        }

        // Vérifie si la poubelle était déjà pleine
        boolean etaitPleine = estPleine();

        // Enregistre le nouveau niveau
        niveauRemplissage = n;

        // Ajoute le relevé à l'historique
        historique.add(new ReleveCapteur(this, n, date));

        // Déclenche une alerte si la poubelle vient de dépasser 80 %
        if (estPleine() && !etaitPleine) {
            DataManager.alerterPoubellePleine(this);
        }
    }

    /** Met à jour les paramètres d'une poubelle sous le contrôle municipal. */
    public void modifier(
            TypeDechet type,
            double capacite,
            int niveau,
            Localisation localisation,
            Quartier quartier) {
        if (type == null || localisation == null || quartier == null)
            throw new MetierException("Type, localisation et quartier sont obligatoires.");
        if (capacite <= 0) throw new MetierException("La capacité doit être positive.");
        if (niveau < 0 || niveau > 100)
            throw new MetierException("Le remplissage doit être compris entre 0 et 100 %.");
        if (this.quartier != quartier) {
            this.quartier.retirerPoubelle(this);
            quartier.ajouterPoubelle(this);
            this.quartier = quartier;
        }
        this.type = type;
        this.capacite = capacite;
        this.localisation = localisation;
        if (niveau != niveauRemplissage) mettreAJourNiveau(niveau);
    }

    // Vérifie si la poubelle est pleine
    public boolean estPleine() {
        return niveauRemplissage > SEUIL_ALERTE;
    }

    // Estime le nombre d'heures avant le débordement
    // Retourne -1 si la prédiction est impossible
    public double heuresAvantDebordement() {

        // Il faut au moins deux relevés
        int n = historique.size();

        if (n < 2) {
            return -1;
        }

        // Récupère le premier des trois derniers relevés disponibles
        int indicePremier = n - 3;

        if (indicePremier < 0) {
            indicePremier = 0;
        }

        ReleveCapteur premier = historique.get(indicePremier);

        // Récupère le dernier relevé
        ReleveCapteur dernier = historique.get(n - 1);

        // Calcule le temps écoulé en heures
        double heures = Duration.between(premier.getDate(), dernier.getDate()).toMinutes() / 60.0;

        if (heures <= 0) {
            return -1;
        }

        // Calcule la vitesse de remplissage par heure
        double vitesse = (dernier.getNiveau() - premier.getNiveau()) / heures;

        // Si le niveau ne monte pas, la prédiction est impossible
        if (vitesse <= 0) {
            return -1;
        }

        // Calcule le temps restant avant d'atteindre 100 %
        double tempsRestant = (100 - niveauRemplissage) / vitesse;

        return Math.max(0, tempsRestant);
    }

    // Affiche les informations de la poubelle
    @Override
    public String toString() {
        return "Poubelle #"
                + id
                + " ["
                + type
                + "] "
                + niveauRemplissage
                + " % – "
                + quartier.getNom();
    }
}
