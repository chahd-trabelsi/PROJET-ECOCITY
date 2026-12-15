package smartwaste.model;

import java.io.Serializable;
import java.time.LocalDateTime;

// Représente une mesure effectuée par un capteur
public class ReleveCapteur implements Serializable {

    // Identifiant utilisé pour la sérialisation
    private static final long serialVersionUID = 1L;

    // Date et heure de la mesure
    private LocalDateTime date;

    // Niveau de remplissage en pourcentage
    private int niveau;

    // Poubelle concernée par la mesure
    private Poubelle poubelle;

    // Constructeur : initialise les informations du relevé
    public ReleveCapteur(Poubelle poubelle, int niveau, LocalDateTime date) {
        this.poubelle = poubelle;
        this.niveau = niveau;
        this.date = date;
    }

    // Retourne la date du relevé
    public LocalDateTime getDate() {
        return date;
    }

    // Retourne le niveau de remplissage
    public int getNiveau() {
        return niveau;
    }

    // Retourne la poubelle concernée
    public Poubelle getPoubelle() {
        return poubelle;
    }

    // Retourne les informations du relevé sous forme de texte
    @Override
    public String toString() {
        return date + " : " + niveau + " %";
    }
}
