package smartwaste.model;

import smartwaste.util.MetierException;
import smartwaste.util.Validator;

import java.io.Serializable;
import java.util.Locale;

public class Localisation implements Serializable {

    private static final long serialVersionUID = 1L;

    // Rayon moyen de la Terre en mètres
    private static final double RAYON_TERRE_METRES = 6371000;

    private double latitude;
    private double longitude;

    // Constructeur : crée une localisation
    public Localisation(double latitude, double longitude) {

        // Vérifier si les coordonnées sont correctes
        if (!Validator.coordonneesValides(latitude, longitude)) {
            throw new MetierException(
                    "Coordonnées invalides (latitude entre -90 et 90, longitude entre -180 et 180).");
        }

        this.latitude = latitude;
        this.longitude = longitude;
    }

    // Getters
    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    // Calculer la distance entre deux localisations en mètres
    public double distanceVers(Localisation l) {

        // Convertir les coordonnées en radians
        double phi1 = Math.toRadians(latitude);
        double phi2 = Math.toRadians(l.latitude);

        double dPhi = Math.toRadians(l.latitude - latitude);
        double dLambda = Math.toRadians(l.longitude - longitude);

        // Appliquer la formule de Haversine
        double a =
                Math.sin(dPhi / 2) * Math.sin(dPhi / 2)
                        + Math.cos(phi1)
                                * Math.cos(phi2)
                                * Math.sin(dLambda / 2)
                                * Math.sin(dLambda / 2);

        return 2 * RAYON_TERRE_METRES * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    // Afficher les coordonnées avec 5 chiffres après la virgule
    @Override
    public String toString() {
        return String.format(Locale.US, "%.5f, %.5f", latitude, longitude);
    }
}
