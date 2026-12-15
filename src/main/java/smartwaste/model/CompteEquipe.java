package smartwaste.model;

import smartwaste.data.DataManager;
import smartwaste.model.interfaces.Notifiable;
import smartwaste.util.MetierException;

/** Compte authentifiable donnant accès à l'espace d'une équipe de nettoyage. */
public class CompteEquipe extends Utilisateur implements Notifiable {
    private static final long serialVersionUID = 1L;
    private final EquipeNettoyage equipe;

    public CompteEquipe(
            String responsable, String email, String motDePasse, EquipeNettoyage equipe) {
        super(responsable, email, motDePasse);
        if (equipe == null) throw new MetierException("Le compte doit être lié à une équipe.");
        this.equipe = equipe;
    }

    public EquipeNettoyage getEquipe() {
        return equipe;
    }

    @Override
    public void recevoirNotification(Notification n) {
        DataManager.ajouterNotification(n);
    }

    @Override
    public String toString() {
        return getNom() + " · " + equipe.getNom();
    }
}
