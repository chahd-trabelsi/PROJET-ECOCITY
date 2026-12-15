package smartwaste.model;

import java.io.Serializable;
import java.time.LocalDate;

public class ObtentionBadge implements Serializable {

    private static final long serialVersionUID = 1L;

    private LocalDate dateObtention;
    private Citoyen citoyen;
    private Badge badge;

    // Constructeur : enregistre l'obtention d'un badge
    public ObtentionBadge(Citoyen citoyen, Badge badge) {

        this.citoyen = citoyen;
        this.badge = badge;

        // Enregistrer automatiquement la date actuelle
        this.dateObtention = LocalDate.now();
    }

    // Getters
    public LocalDate getDateObtention() {
        return dateObtention;
    }

    public Citoyen getCitoyen() {
        return citoyen;
    }

    public Badge getBadge() {
        return badge;
    }

    // Afficher le badge et sa date d'obtention
    @Override
    public String toString() {
        return badge.getNom() + " (obtenu le " + dateObtention + ")";
    }
}
