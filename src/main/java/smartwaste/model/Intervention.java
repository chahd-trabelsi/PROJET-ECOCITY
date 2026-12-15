package smartwaste.model;

import smartwaste.data.DataManager;
import smartwaste.model.enums.StatutSignalement;
import smartwaste.util.MetierException;
import smartwaste.util.Validator;

import java.io.Serializable;
import java.time.LocalDateTime;

public class Intervention implements Serializable {

    private static final long serialVersionUID = 1L;

    // Les trois états possibles d'une intervention
    public static final String PLANIFIEE = "PLANIFIEE";
    public static final String EN_COURS = "EN_COURS";
    public static final String TERMINEE = "TERMINEE";

    private int id;
    private LocalDateTime dateDebut;
    private LocalDateTime dateFin;
    private String etat;
    private String photoApres;
    private String commentaire;
    private String etatControleAmbassadeur = "A_VERIFIER";
    private String motifRefusAmbassadeur = "";
    private int note; // 0 signifie que l'intervention n'est pas encore notée

    private Signalement signalement;
    private EquipeNettoyage equipe;
    private Administrateur administrateur;

    // Constructeur : crée une nouvelle intervention
    public Intervention(
            Signalement signalement, EquipeNettoyage equipe, Administrateur administrateur) {

        // Vérifier que les trois éléments sont présents
        if (signalement == null || equipe == null || administrateur == null) {
            throw new MetierException(
                    "Une intervention nécessite un signalement, une équipe et un administrateur.");
        }

        // Une intervention doit être liée au signalement principal
        if (signalement.getPrincipal() != null) {
            throw new MetierException(
                    "Une intervention se rattache au signalement principal, pas à un doublon.");
        }

        this.id = DataManager.nouvelId();
        this.signalement = signalement;
        this.equipe = equipe;
        this.administrateur = administrateur;

        // Valeurs initiales
        this.etat = PLANIFIEE;
        this.commentaire = "";
        this.photoApres = "";
        this.note = 0;
    }

    // Getters
    public int getId() {
        return id;
    }

    public LocalDateTime getDateDebut() {
        return dateDebut;
    }

    public LocalDateTime getDateFin() {
        return dateFin;
    }

    public String getEtat() {
        return etat;
    }

    public String getPhotoApres() {
        return photoApres;
    }

    public String getCommentaire() {
        return commentaire;
    }

    public String getEtatControleAmbassadeur() {
        if (etatControleAmbassadeur == null || etatControleAmbassadeur.isBlank())
            return estValideeParAmbassadeur() ? "VALIDEE" : "A_VERIFIER";
        return etatControleAmbassadeur;
    }

    public String getMotifRefusAmbassadeur() {
        return motifRefusAmbassadeur == null ? "" : motifRefusAmbassadeur;
    }

    public int getNote() {
        return note;
    }

    public Signalement getSignalement() {
        return signalement;
    }

    public EquipeNettoyage getEquipe() {
        return equipe;
    }

    public Administrateur getAdministrateur() {
        return administrateur;
    }

    // Modifier le commentaire
    public void setCommentaire(String commentaire) {

        if (commentaire == null) {
            this.commentaire = "";
        } else {
            this.commentaire = commentaire.trim();
        }
    }

    // Démarrer une intervention planifiée
    public void demarrer() {

        if (!PLANIFIEE.equals(etat)) {
            throw new MetierException(
                    "Seule une intervention planifiée peut être démarrée (état actuel : "
                            + etat
                            + ").");
        }

        dateDebut = LocalDateTime.now();
        etat = EN_COURS;
        DataManager.enregistrerAction(
                "Intervention #" + id + " démarrée par l'équipe #" + equipe.getId() + ".");
    }

    // Terminer une intervention avec une photo obligatoire
    public void cloturer(String photo) {

        if (!EN_COURS.equals(etat)) {
            throw new MetierException(
                    "Seule une intervention en cours peut être clôturée (état actuel : "
                            + etat
                            + ").");
        }

        if (Validator.champVide(photo)) {
            throw new MetierException(
                    "Impossible de clôturer : la photo « après nettoyage » est obligatoire.");
        }

        photoApres = photo.trim();
        dateFin = LocalDateTime.now();
        etat = TERMINEE;

        // Passer le signalement au statut RESOLU
        signalement.changerStatut(StatutSignalement.RESOLU);

        // Informer les auteurs du signalement
        DataManager.notifierAuteurs(
                signalement,
                "Votre signalement #"
                        + signalement.getId()
                        + " est résolu. Consultez la photo avant/après et notez l'intervention !");

        // Actualiser les statistiques
        DataManager.mettreAJourStatistiques();
        DataManager.enregistrerAction(
                "Intervention #"
                        + id
                        + " clôturée avec photo; signalement #"
                        + signalement.getId()
                        + " résolu.");
    }

    // Ajouter une note à une intervention terminée
    public void noter(int n) {

        // Vérifier que l'intervention est terminée et le signalement résolu
        if (!TERMINEE.equals(etat) || signalement.getStatut() != StatutSignalement.RESOLU) {
            throw new MetierException(
                    "Seule une intervention terminée (signalement résolu) peut être notée.");
        }

        // Vérifier qu'elle n'a pas déjà été notée
        if (note != 0) {
            throw new MetierException("Cette intervention a déjà été notée.");
        }

        // La note doit être entre 1 et 5
        if (n < 1 || n > 5) {
            throw new MetierException("La note doit être comprise entre 1 et 5.");
        }

        note = n;
    }

    // Vérifier si un ambassadeur a déjà validé le nettoyage
    public boolean estValideeParAmbassadeur() {
        return "VALIDEE".equals(etatControleAmbassadeur)
                || (commentaire != null && commentaire.contains("[Nettoyage validé par "));
    }

    public boolean estRefuseeParAmbassadeur() {
        return "REFUSEE".equals(etatControleAmbassadeur);
    }

    // Valider le nettoyage par un ambassadeur
    public void marquerValideeParAmbassadeur(Citoyen ambassadeur) {

        if (!TERMINEE.equals(etat)) {
            throw new MetierException("Seule une intervention terminée peut être validée.");
        }

        if (estValideeParAmbassadeur()) {
            throw new MetierException("Ce nettoyage a déjà été validé par un ambassadeur.");
        }

        commentaire = (commentaire + " [Nettoyage validé par " + ambassadeur.getNom() + "]").trim();
        etatControleAmbassadeur = "VALIDEE";
        DataManager.enregistrerAction("Intervention #" + id + " validée par l'ambassadeur.");
    }

    public void refuserPreuveParAmbassadeur(Citoyen ambassadeur, String motif) {
        if (!TERMINEE.equals(etat))
            throw new MetierException("Seule une intervention terminée peut être contrôlée.");
        if (estValideeParAmbassadeur())
            throw new MetierException("Une preuve déjà validée ne peut pas être refusée.");
        if (estRefuseeParAmbassadeur())
            throw new MetierException(
                    "Cette preuve est déjà refusée. L'équipe doit transmettre une nouvelle photo.");
        if (motif == null || motif.isBlank())
            throw new MetierException("Indiquez le motif du refus.");
        motifRefusAmbassadeur = motif.trim();
        etatControleAmbassadeur = "REFUSEE";
        commentaire =
                (commentaire
                                + " [Preuve refusée par "
                                + ambassadeur.getNom()
                                + " : "
                                + motif.trim()
                                + "]")
                        .trim();
        DataManager.enregistrerAction(
                "Preuve de l'intervention #"
                        + id
                        + " refusée; l'équipe doit en fournir une nouvelle.");
    }

    /** Remplace une preuve refusée sans rouvrir le signalement déjà résolu. */
    public void remplacerPreuveRefusee(String photo, String nouveauCommentaire) {
        if (!estRefuseeParAmbassadeur())
            throw new MetierException("Seule une preuve refusée peut être remplacée.");
        if (photo == null || photo.isBlank())
            throw new MetierException("La nouvelle photo après nettoyage est obligatoire.");
        if (nouveauCommentaire == null || nouveauCommentaire.isBlank())
            throw new MetierException("Ajoutez un commentaire pour la nouvelle preuve.");
        this.photoApres = photo.trim();
        this.commentaire =
                nouveauCommentaire.trim()
                        + " [Nouvelle preuve après refus : "
                        + getMotifRefusAmbassadeur()
                        + "]";
        this.etatControleAmbassadeur = "A_VERIFIER";
        DataManager.enregistrerAction("Nouvelle preuve envoyée pour l'intervention #" + id + ".");
    }

    // Afficher les informations de l'intervention
    @Override
    public String toString() {

        String resultat =
                "Intervention #"
                        + id
                        + " ["
                        + etat
                        + "]"
                        + " – signalement #"
                        + signalement.getId()
                        + " ("
                        + signalement.getType()
                        + ")"
                        + " – équipe #"
                        + equipe.getId();

        // Afficher la note uniquement si elle existe
        if (note > 0) {
            resultat = resultat + " – note " + note + "/5";
        }

        return resultat;
    }
}
