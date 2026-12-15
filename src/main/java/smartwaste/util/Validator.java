package smartwaste.util;

/** Validations partagées par le modèle métier et les services de l'application. */
public final class Validator {
    private Validator() {}

    public static String requis(String valeur) {
        if (valeur == null || valeur.isBlank()) {
            throw new MetierException("Complétez tous les champs obligatoires.");
        }
        return valeur.trim();
    }

    public static String email(String valeur) {
        String email = requis(valeur).toLowerCase(java.util.Locale.ROOT);
        if (!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            throw new MetierException("Adresse e-mail invalide.");
        }
        return email;
    }

    public static void exiger(boolean condition, String message) {
        if (!condition) {
            throw new MetierException(message);
        }
    }

    public static boolean champVide(String texte) {
        return texte == null || texte.trim().isEmpty();
    }

    public static boolean emailValide(String valeur) {
        return valeur != null && valeur.trim().matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    }

    public static boolean motDePasseValide(String valeur) {
        return valeur != null && valeur.length() >= 6;
    }

    public static boolean dansIntervalle(double valeur, double minimum, double maximum) {
        return valeur >= minimum && valeur <= maximum;
    }

    public static boolean coordonneesValides(double latitude, double longitude) {
        return dansIntervalle(latitude, -90, 90) && dansIntervalle(longitude, -180, 180);
    }

    public static void exigerChamp(String valeur, String nomChamp) {
        if (champVide(valeur)) {
            throw new MetierException("Le champ « " + nomChamp + " » est obligatoire.");
        }
    }
}
