package smartwaste.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class MouvementPoints implements Serializable {

    private static final long serialVersionUID = 1L;

    private LocalDateTime date;
    private int points; // Positif : points gagnés, négatif : points dépensés
    private String motif;
    private EcoWallet wallet;

    // Constructeur : crée un mouvement de points
    public MouvementPoints(EcoWallet wallet, int points, String motif) {

        this.wallet = wallet;
        this.points = points;
        this.motif = motif;

        // Enregistrer automatiquement la date et l'heure actuelles
        this.date = LocalDateTime.now();
    }

    // Getters
    public LocalDateTime getDate() {
        return date;
    }

    public LocalDateTime date() {
        return getDate();
    }

    public int getPoints() {
        return points;
    }

    public int points() {
        return getPoints();
    }

    public String getMotif() {
        return motif;
    }

    public String motif() {
        return getMotif();
    }

    public EcoWallet getWallet() {
        return wallet;
    }

    // Afficher le mouvement sous forme de texte
    @Override
    public String toString() {

        DateTimeFormatter format = DateTimeFormatter.ofPattern("dd/MM HH:mm");

        String signe = "";

        // Ajouter + si les points sont positifs
        if (points > 0) {
            signe = "+";
        }

        return date.format(format) + "  " + signe + points + "  " + motif;
    }
}
