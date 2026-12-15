package smartwaste.util;

/** Erreur applicative affichable à l'utilisateur : saisie invalide ou règle métier violée. */
public class MetierException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public MetierException(String message) {
        super(message);
    }
}
