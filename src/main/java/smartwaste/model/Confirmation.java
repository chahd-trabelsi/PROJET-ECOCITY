package smartwaste.model;

import java.io.Serializable;

/** Confirmation qu'un citoyen apporte à un signalement. */
public class Confirmation implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Citoyen citoyen;
    private final Signalement signalement;

    public Confirmation(Citoyen citoyen, Signalement signalement) {
        if (citoyen == null || signalement == null) {
            throw new IllegalArgumentException("Le citoyen et le signalement sont obligatoires.");
        }
        this.citoyen = citoyen;
        this.signalement = signalement;
    }

    public Citoyen getCitoyen() {
        return citoyen;
    }

    public Signalement getSignalement() {
        return signalement;
    }
}
