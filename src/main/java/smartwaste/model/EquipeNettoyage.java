package smartwaste.model;

import smartwaste.data.DataManager;
import smartwaste.model.enums.TypeDechet;
import smartwaste.model.interfaces.Notifiable;
import smartwaste.util.MetierException;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class EquipeNettoyage implements Notifiable, Serializable {

    private static final long serialVersionUID = 1L;

    // Les équipements possibles
    public static final String BENNE = "BENNE";
    public static final String ENCOMBRANTS = "ENCOMBRANTS";
    public static final String DANGEREUX = "DANGEREUX";
    public static final String DEEE = "DEEE";

    private int id;
    private ArrayList<String> membres;
    private ArrayList<String> equipement;
    private boolean disponibilite;
    private Quartier zone;
    private String nom;

    // Constructeur : crée une équipe de nettoyage
    public EquipeNettoyage(List<String> membres, List<String> equipement, Quartier zone) {
        this(null, membres, equipement, zone);
    }

    public EquipeNettoyage(
            String nom, List<String> membres, List<String> equipement, Quartier zone) {

        // Vérifier que l'équipe possède au moins un membre
        if (membres == null || membres.isEmpty()) {
            throw new MetierException("Une équipe doit avoir au moins un membre.");
        }

        // Vérifier que l'équipe possède au moins un équipement
        if (equipement == null || equipement.isEmpty()) {
            throw new MetierException("Une équipe doit avoir au moins un équipement.");
        }

        // Vérifier que la zone est renseignée
        if (zone == null) {
            throw new MetierException("Une équipe doit avoir une zone.");
        }

        this.id = DataManager.nouvelId();

        // Copier les listes reçues
        this.membres = new ArrayList<>(membres);
        this.equipement = new ArrayList<>(equipement);

        this.zone = zone;
        this.nom = nom == null || nom.isBlank() ? null : nom.trim();

        // Une nouvelle équipe est disponible par défaut
        this.disponibilite = true;
    }

    // Getters
    public int getId() {
        return id;
    }

    public String getNom() {
        return nom == null ? "Équipe " + id : nom;
    }

    public Quartier getZone() {
        return zone;
    }

    public List<String> getMembres() {
        return Collections.unmodifiableList(membres);
    }

    public List<String> getEquipement() {
        return Collections.unmodifiableList(equipement);
    }

    // Modifier la disponibilité de l'équipe
    public void setDisponibilite(boolean disponibilite) {
        this.disponibilite = disponibilite;
    }

    // Modifier la zone de l'équipe
    public void setZone(Quartier zone) {
        this.zone = zone;
    }

    public void setNom(String nom) {
        if (nom == null || nom.isBlank())
            throw new MetierException("Le nom de l'équipe est obligatoire.");
        this.nom = nom.trim();
    }

    public void modifier(String nom, List<String> membres, List<String> equipement, Quartier zone) {
        if (nom == null || nom.isBlank())
            throw new MetierException("Le nom de l'équipe est obligatoire.");
        if (membres == null || membres.stream().noneMatch(m -> m != null && !m.isBlank()))
            throw new MetierException("Renseignez au moins un membre.");
        if (equipement == null || equipement.isEmpty())
            throw new MetierException("Sélectionnez au moins un équipement.");
        if (zone == null) throw new MetierException("La zone de l'équipe est obligatoire.");
        List<String> equipementsPermis = List.of(BENNE, ENCOMBRANTS, DANGEREUX, DEEE);
        if (equipement.stream().anyMatch(e -> !equipementsPermis.contains(e)))
            throw new MetierException("Un équipement sélectionné n'est pas reconnu.");
        this.nom = nom.trim();
        this.membres =
                new ArrayList<>(
                        membres.stream()
                                .map(String::trim)
                                .filter(m -> !m.isEmpty())
                                .distinct()
                                .toList());
        this.equipement = new ArrayList<>(equipement.stream().distinct().toList());
        this.zone = zone;
    }

    // Vérifier si l'équipe est disponible
    public boolean estDisponible() {
        return disponibilite;
    }

    // Déterminer l'équipement nécessaire selon le type de déchet
    public static String equipementRequis(TypeDechet t) {

        switch (t) {
            case ENCOMBRANT:
                return ENCOMBRANTS;

            case DANGEREUX:
                return DANGEREUX;

            case ELECTRONIQUE:
                return DEEE;

            default:
                return BENNE;
        }
    }

    // Vérifier si l'équipe possède l'équipement nécessaire
    public boolean peutTraiter(TypeDechet t) {

        String equipementNecessaire = equipementRequis(t);

        return equipement.contains(equipementNecessaire);
    }

    // Recevoir une notification
    @Override
    public void recevoirNotification(Notification n) {
        DataManager.ajouterNotification(n);
    }

    // Afficher les informations de l'équipe
    @Override
    public String toString() {

        String etat = "indisponible";

        if (disponibilite) {
            etat = "disponible";
        }

        return "Équipe #"
                + id
                + " – "
                + zone.getNom()
                + " – "
                + etat
                + " – "
                + equipement
                + " – "
                + membres;
    }
}
