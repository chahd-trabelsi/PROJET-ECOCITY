package smartwaste.service;

import smartwaste.data.DataManager;
import smartwaste.data.Persistance;
import smartwaste.model.*;
import smartwaste.model.enums.*;
import smartwaste.model.interfaces.Notifiable;
import smartwaste.util.MetierException;
import smartwaste.util.Validator;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** Adaptateur entre les contrôleurs de l'interface et le modèle SmartWaste existant. */
public class SmartWasteService {
    private Utilisateur session;

    public SmartWasteService() {}

    public Utilisateur utilisateur() {
        return requireSession();
    }

    public boolean estAdmin() {
        return session instanceof Administrateur;
    }

    public boolean estEquipe() {
        return session instanceof CompteEquipe;
    }

    public List<CompteEquipe> comptesDemoEquipes() {
        return DataManager.getUtilisateurs().stream()
                .filter(CompteEquipe.class::isInstance)
                .map(CompteEquipe.class::cast)
                .filter(
                        c ->
                                c.getEmail()
                                        .matches(
                                                "(?i)equipe\\.(marsa|carthage|lac|demo[0-9]+)@smartwaste\\.tn"))
                .toList();
    }

    public CompteEquipe compteEquipe() {
        if (session instanceof CompteEquipe c) return c;
        throw new MetierException("Connectez-vous avec un compte d'équipe de nettoyage.");
    }

    public String roleActuel() {
        return roleDe(requireSession());
    }

    public String roleDe(Utilisateur u) {
        if (u instanceof Administrateur) return "Administrateur";
        if (u instanceof CompteEquipe) return "Équipe de nettoyage";
        if (u instanceof Citoyen c) return c.estAmbassadeur() ? "Citoyen ambassadeur" : "Citoyen";
        return "Citoyen";
    }

    public boolean estAmbassadeur() {
        return session instanceof Citoyen c && c.estAmbassadeur();
    }

    public Citoyen ambassadeur() {
        if (session instanceof Citoyen c && c.estAmbassadeur()) return c;
        throw new MetierException("Cet espace est réservé aux citoyens ambassadeurs habilités.");
    }

    public Citoyen citoyen() {
        if (session instanceof Citoyen c) return c;
        throw new MetierException("Connectez-vous avec un compte citoyen.");
    }

    private Utilisateur requireSession() {
        if (session == null) throw new MetierException("Vous devez vous connecter.");
        return session;
    }

    private Administrateur admin() {
        if (session instanceof Administrateur a) return a;
        throw new MetierException("Cette action est réservée à l'administration.");
    }

    public void connexion(String email, String password) {
        Utilisateur found =
                DataManager.trouverUtilisateur(
                        email == null ? "" : email.trim(), password == null ? "" : password);
        if (found == null) throw new MetierException("E-mail ou mot de passe incorrect.");
        session = found;
    }

    public void connexion(String email, String password, String roleAttendu) {
        Utilisateur found =
                DataManager.trouverUtilisateur(
                        email == null ? "" : email.trim(), password == null ? "" : password);
        if (found == null) throw new MetierException("E-mail ou mot de passe incorrect.");
        if (!roleDe(found).equals(roleAttendu))
            throw new MetierException("Ce compte est enregistré comme « " + roleDe(found) + " ».");
        session = found;
    }

    public void deconnexion() {
        session = null;
    }

    public void preparerCompteAdministrateurDemo() {
        DataManager.retablirCompteAdministrateurDemo();
    }

    public Utilisateur inscrireCompte(
            String role,
            String responsable,
            String email,
            String password,
            String quartierNom,
            String nomEquipe,
            String membresTexte,
            List<String> equipements) {
        if (!"Citoyen".equals(role))
            throw new MetierException(
                    "L'inscription publique est réservée aux citoyens. Les accès privilégiés sont créés par l'administration.");
        if (responsable == null
                || responsable.isBlank()
                || !Validator.emailValide(email)
                || !Validator.motDePasseValide(password))
            throw new MetierException(
                    "Renseignez un nom, un e-mail valide et un mot de passe d'au moins 6 caractères.");
        if (DataManager.emailExiste(email.trim(), null))
            throw new MetierException("Un compte existe déjà avec cet e-mail.");
        Quartier q = DataManager.trouverOuCreerQuartier(quartierNom);
        Utilisateur compte;
        compte = new Citoyen(responsable.trim(), email.trim(), password, q);
        DataManager.ajouterUtilisateur(compte);
        persist();
        return compte;
    }

    public List<Signalement> signalements() {
        return estAdmin()
                ? DataManager.getSignalements()
                : TraitementSignalements.signalementsDe(citoyen());
    }

    public void valider(Signalement s) {
        admin().validerSignalement(s);
        persist();
    }

    public void rejeter(Signalement s, String motif) {
        admin().rejeterSignalement(s, motif);
        persist();
    }

    public List<Signalement> filePriorisee() {
        admin();
        return TraitementSignalements.filePriorisee();
    }

    public List<Signalement> signalementsHorsDelai() {
        admin();
        return DataManager.signalementsHorsDelai();
    }

    public EquipeNettoyage suggerer(Signalement s) {
        admin();
        return Optional.ofNullable(TraitementSignalements.suggererEquipe(s))
                .orElseThrow(
                        () ->
                                new MetierException(
                                        "Aucune équipe disponible pour ce type de déchet."));
    }

    public List<EquipeNettoyage> equipesDisponiblesPour(Signalement s) {
        admin();
        if (s == null) throw new MetierException("Sélectionnez un signalement.");
        return DataManager.getEquipes().stream()
                .filter(EquipeNettoyage::estDisponible)
                .filter(e -> e.peutTraiter(s.getType()))
                .toList();
    }

    public Intervention affecter(Signalement s, EquipeNettoyage e) {
        Intervention i = admin().affecterEquipe(s, e);
        persist();
        return i;
    }

    public void exporter(Path path) {
        admin();
        if (path == null) throw new MetierException("Choisissez un fichier CSV de destination.");
        Statistiques.exporterCSV(path.toString());
        DataManager.enregistrerAction("Rapport CSV exporté.");
        persist();
    }

    public List<String> journal() {
        admin();
        List<String> actions = DataManager.historiqueActions();
        int debut = Math.max(0, actions.size() - 100);
        ArrayList<String> recentes = new ArrayList<>(actions.subList(debut, actions.size()));
        Collections.reverse(recentes);
        return List.copyOf(recentes);
    }

    public List<Coupon> coupons() {
        return estAdmin() ? DataManager.getCoupons() : citoyen().getCoupons();
    }

    public void utiliser(Coupon c) {
        admin().validerCoupon(c);
        persist();
    }

    public Coupon couponParCode(String code) {
        return DataManager.getCoupons().stream()
                .filter(c -> c.getCode().equalsIgnoreCase(code == null ? "" : code.trim()))
                .findFirst()
                .orElseThrow(() -> new MetierException("Aucun coupon ne correspond à ce code."));
    }

    public List<AnnonceDon> annonces() {
        return DataManager.getAnnonces();
    }

    public void expirerDons() {
        DataManager.verifierExpirationDons();
        persist();
    }

    public void reserver(AnnonceDon a) {
        citoyen().reserverDon(a);
        persist();
    }

    public void remise(AnnonceDon a) {
        Citoyen c = citoyen();
        if (a == null || a.getDonneur() != c)
            throw new MetierException("Seul le donneur peut confirmer la remise.");
        a.confirmerRemise();
        persist();
    }

    public void ramasser(AnnonceDon a) {
        Citoyen c = citoyen();
        if (a == null || a.getDonneur() != c)
            throw new MetierException("Seul le donneur peut proposer le ramassage de son annonce.");
        a.genererSignalementEncombrant();
        persist();
    }

    public Localisation centreQuartierConnecte() {
        return Cartographie.centreDe(citoyen().getQuartier());
    }

    public void publier(
            String description,
            String photo,
            String category,
            String state,
            Localisation location) {
        Citoyen c = citoyen();
        AnnonceDon a = new AnnonceDon(description, photo, category, state, location, c);
        c.publierDon(a);
        persist();
    }

    /**
     * Copie les photos choisies dans le dossier de données pour qu'elles restent disponibles après
     * déplacement du fichier source.
     */
    public String importerPhoto(Path path) {
        if (path == null || !Files.isRegularFile(path))
            throw new MetierException("Choisissez un fichier photo existant.");
        try {
            long taille = Files.size(path);
            if (taille == 0 || taille > 10L * 1024 * 1024)
                throw new MetierException(
                        "La photo doit faire moins de 10 Mo et ne pas être vide.");
            String extension =
                    Optional.ofNullable(path.getFileName().toString())
                            .filter(n -> n.lastIndexOf('.') >= 0)
                            .map(n -> n.substring(n.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT))
                            .orElse("");
            if (!Set.of("png", "jpg", "jpeg").contains(extension))
                throw new MetierException("Format photo non pris en charge. Utilisez PNG ou JPEG.");
            Path dossierDonnees = Path.of(Persistance.FICHIER).toAbsolutePath().getParent();
            Path dossierPhotos = dossierDonnees.resolve("smartwaste-photos");
            Files.createDirectories(dossierPhotos);
            Path destination = dossierPhotos.resolve(UUID.randomUUID() + "." + extension);
            Files.copy(path, destination);
            return destination.toString();
        } catch (IOException e) {
            throw new MetierException("Impossible de conserver la photo : " + e.getMessage());
        }
    }

    public void lireNotifications() {
        for (Notification n : notifications()) n.marquerLue();
        persist();
    }

    public List<Notification> notifications() {
        if (session instanceof CompteEquipe ce) return DataManager.notificationsDe(ce.getEquipe());
        return DataManager.notificationsDe((Notifiable) requireSession());
    }

    public void profil(String nom, String email, String motDePasse, String quartierNom) {
        Utilisateur u = requireSession();
        if (u instanceof Administrateur
                && motDePasse != null
                && !motDePasse.isBlank()
                && motDePasse.length() < 12)
            throw new MetierException(
                    "Le mot de passe administrateur doit contenir au moins 12 caractères.");
        u.modifierProfil(nom, email, motDePasse);
        if (u instanceof Citoyen c)
            c.changerQuartier(DataManager.trouverOuCreerQuartier(quartierNom));
        if (u instanceof CompteEquipe ce)
            ce.getEquipe().setZone(DataManager.trouverOuCreerQuartier(quartierNom));
        persist();
    }

    public List<Object> points() {
        ArrayList<Object> all = new ArrayList<>();
        all.addAll(DataManager.getPoubelles());
        all.addAll(DataManager.getPointsCollecte());
        return all;
    }

    public String nomPoint(Object p) {
        return p instanceof Poubelle b
                ? "Poubelle #" + b.getId() + " · " + b.getType()
                : ((PointCollecte) p).getNom();
    }

    /** Noms des quartiers connus, triés, pour alimenter les listes de choix. */
    public List<String> nomsQuartiers() {
        return DataManager.getQuartiers().stream()
                .map(Quartier::getNom)
                .distinct()
                .sorted()
                .toList();
    }

    /** Nom du premier quartier, proposé par défaut dans les formulaires. */
    public String nomQuartierParDefaut() {
        return DataManager.getQuartiers().getFirst().getNom();
    }

    /** Guide de tri : type de déchet correspondant à un objet saisi (BF10). */
    public TypeDechet guideDeTri(String objet) {
        return Cartographie.guideDeTri(objet);
    }

    public String quartierPoint(Object p) {
        return p instanceof Poubelle b
                ? b.getQuartier().getNom()
                : ((PointCollecte) p).getQuartier().getNom();
    }

    public String typesPoint(Object p) {
        return p instanceof Poubelle b
                ? b.getType().toString()
                : ((PointCollecte) p).getTypesAcceptes().toString();
    }

    public String fillPoint(Object p) {
        return p instanceof Poubelle b ? b.getNiveauRemplissage() + " %" : "Point de collecte";
    }

    public String horairesPoint(Object p) {
        return p instanceof PointCollecte point ? point.getHoraires() : "Capteur connecté";
    }

    public PointCollecte plusProche(Localisation l, TypeDechet type) {
        PointCollecte point = Cartographie.pointCollecteLePlusProche(l, type);
        if (point == null)
            throw new MetierException("Aucun point de collecte n'accepte ce type de déchet.");
        return point;
    }

    public void ajouterPoint(PointCollecte p) {
        admin().ajouterPointCollecte(p);
        persist();
    }

    public void ajouterPoubelle(Poubelle p) {
        admin().ajouterPoubelle(p);
        persist();
    }

    public void supprimerPoint(Object p) {
        if (p instanceof Poubelle b) admin().supprimerPoubelle(b);
        else if (p instanceof PointCollecte point) admin().supprimerPointCollecte(point);
        persist();
    }

    public void modifierPoubelle(
            Poubelle p,
            TypeDechet type,
            double capacite,
            int niveau,
            Localisation localisation,
            Quartier quartier) {
        admin().modifierPoubelle(p, type, capacite, niveau, localisation, quartier);
        persist();
    }

    public void modifierPoint(
            PointCollecte p,
            String nom,
            String horaires,
            String quartier,
            List<TypeDechet> types,
            Localisation l) {
        admin().gererPoubellesEtPoints();
        Quartier q = quartier(quartier);
        p.modifier(nom, types, horaires, l, q);
        DataManager.enregistrerAction("Point de collecte #" + p.getId() + " modifié.");
        persist();
    }

    public void simuler() {
        admin().gererPoubellesEtPoints();
        Statistiques.simulerCapteurs();
        persist();
    }

    public Map<String, String> indicateursAdmin() {
        admin();
        return Statistiques.indicateurs();
    }

    public List<String> predictionsAdmin() {
        admin();
        return Statistiques.predictionsDebordement();
    }

    public List<String> zonesNoiresAdmin() {
        admin();
        return Statistiques.zonesNoires();
    }

    public List<Quartier> classementQuartiersAdmin() {
        admin();
        return Statistiques.classementQuartiers();
    }

    public List<Citoyen> classementCitoyens() {
        if (!estAdmin() && !(session instanceof Citoyen))
            throw new MetierException(
                    "Le classement est réservé aux espaces citoyen et administrateur.");
        return Statistiques.classementCitoyens();
    }

    public int rangCitoyenConnecte() {
        Citoyen c = citoyen();
        return Statistiques.classementCitoyens().indexOf(c) + 1;
    }

    public List<Intervention> ordreDePassage(EquipeNettoyage equipe) {
        if (estAdmin()) admin();
        else if (!estEquipe() || compteEquipe().getEquipe() != equipe)
            throw new MetierException(
                    "Vous ne pouvez consulter que l'ordre de passage de votre équipe.");
        if (equipe == null) throw new MetierException("Sélectionnez une équipe.");
        return TraitementSignalements.ordreDePassage(equipe);
    }

    public List<Recompense> recompenses() {
        return DataManager.getRecompenses();
    }

    public void activer(Recompense r) {
        definirOffreActive(r, !r.isActive());
    }

    public void definirOffreActive(Recompense r, boolean active) {
        admin().activerRecompense(r, active);
        DataManager.enregistrerAction(
                "Offre « " + r.getNom() + " » " + (active ? "activée." : "suspendue."));
        persist();
    }

    public void echanger(Recompense r) {
        Coupon c = citoyen().getEcoWallet().echanger(r);
        if (c == null) throw new MetierException("L'échange n'a pas pu être créé.");
        persist();
    }

    public void ajouterRecompense(Recompense r) {
        admin().ajouterRecompense(r);
        persist();
    }

    public String avantage(Recompense r) {
        if (r instanceof RecompenseReduction x) return (int) x.getPourcentage() + " %";
        if (r instanceof RecompenseMaterielle x) return x.getArticle();
        if (r instanceof RecompenseSymbolique x) return x.getTitre();
        return "Éco-avantage";
    }

    public List<EquipeNettoyage> equipes() {
        admin().gererEquipes();
        return DataManager.getEquipes();
    }

    public void changerDisponibilite(EquipeNettoyage e, boolean disponible) {
        admin().gererEquipes();
        if (e == null || !DataManager.getEquipes().contains(e))
            throw new MetierException("Cette équipe n'existe plus.");
        if (disponible
                && DataManager.getInterventions().stream()
                        .anyMatch(
                                i ->
                                        i.getEquipe() == e
                                                && Intervention.EN_COURS.equals(i.getEtat())))
            throw new MetierException(
                    "Une équipe avec une intervention en cours ne peut pas être marquée disponible.");
        admin().changerDisponibilite(e, disponible);
        persist();
    }

    public void modifierEquipe(
            EquipeNettoyage e,
            String nom,
            List<String> membres,
            List<String> equipement,
            String quartierNom) {
        admin().modifierEquipe(e, nom, membres, equipement, quartier(quartierNom));
        persist();
    }

    public String nomEquipe(EquipeNettoyage e) {
        return e.getNom();
    }

    public String adresseConnexionEquipe(EquipeNettoyage e) {
        if (e == null) return null;
        return DataManager.getUtilisateurs().stream()
                .filter(CompteEquipe.class::isInstance)
                .map(CompteEquipe.class::cast)
                .filter(c -> c.getEquipe() == e)
                .map(CompteEquipe::getEmail)
                .findFirst()
                .orElse(null);
    }

    public void ajouterEquipe(EquipeNettoyage e) {
        admin().gererEquipes();
        DataManager.ajouterEquipe(e);
        DataManager.enregistrerAction("Équipe #" + e.getId() + " ajoutée.");
        persist();
    }

    public CompteEquipe creerCompteEquipe(
            EquipeNettoyage equipe, String responsable, String email, String password) {
        admin().gererEquipes();
        if (equipe == null || !DataManager.getEquipes().contains(equipe))
            throw new MetierException("Choisissez une équipe existante.");
        if (responsable == null
                || responsable.isBlank()
                || !Validator.emailValide(email)
                || !Validator.motDePasseValide(password)
                || DataManager.emailExiste(email.trim(), null))
            throw new MetierException(
                    "Renseignez un responsable, un e-mail disponible et un mot de passe d'au moins 6 caractères.");
        CompteEquipe compte = new CompteEquipe(responsable.trim(), email.trim(), password, equipe);
        DataManager.ajouterUtilisateur(compte);
        DataManager.enregistrerAction("Accès de l'équipe #" + equipe.getId() + " créé.");
        persist();
        return compte;
    }

    public void supprimerEquipe(EquipeNettoyage e) {
        admin().gererEquipes();
        DataManager.supprimerEquipe(e);
        persist();
    }

    public List<Intervention> interventions() {
        admin();
        return DataManager.getInterventions();
    }

    public List<Intervention> interventionsDuQuartierAmbassadeur() {
        Citoyen a = ambassadeur();
        return DataManager.getInterventions().stream()
                .filter(i -> i.getSignalement().getQuartier() == a.getQuartier())
                .toList();
    }

    public Intervention intervention(Signalement s) {
        Intervention i = TraitementSignalements.interventionDe(s);
        if (i == null) return null;
        if (session instanceof Administrateur) return i;
        if (session instanceof CompteEquipe ce && i.getEquipe() == ce.getEquipe()) return i;
        if (session instanceof Citoyen c && i.getSignalement().estAuteur(c)) return i;
        throw new MetierException("Vous ne pouvez pas consulter cette intervention.");
    }

    public void demarrer(Intervention i) {
        admin();
        i.demarrer();
        i.getEquipe().setDisponibilite(false);
        persist();
    }

    public void cloturer(Intervention i, String photo, String comment) {
        admin();
        i.setCommentaire(comment);
        i.cloturer(photo);
        boolean autreEnCours =
                DataManager.getInterventions().stream()
                        .anyMatch(
                                x ->
                                        x != i
                                                && x.getEquipe() == i.getEquipe()
                                                && Intervention.EN_COURS.equals(x.getEtat()));
        if (!autreEnCours) i.getEquipe().setDisponibilite(true);
        persist();
    }

    public List<Intervention> interventionsDeMonEquipe() {
        EquipeNettoyage e = compteEquipe().getEquipe();
        return DataManager.getInterventions().stream().filter(i -> i.getEquipe() == e).toList();
    }

    public void demarrerPourMonEquipe(Intervention i) {
        exigerInterventionMonEquipe(i);
        i.demarrer();
        i.getEquipe().setDisponibilite(false);
        persist();
    }

    public void cloturerPourMonEquipe(Intervention i, String photo, String commentaire) {
        exigerInterventionMonEquipe(i);
        i.setCommentaire(commentaire);
        i.cloturer(photo);
        boolean autreEnCours =
                DataManager.getInterventions().stream()
                        .anyMatch(
                                x ->
                                        x != i
                                                && x.getEquipe() == i.getEquipe()
                                                && Intervention.EN_COURS.equals(x.getEtat()));
        if (!autreEnCours) i.getEquipe().setDisponibilite(true);
        persist();
    }

    public void remplacerPreuvePourMonEquipe(Intervention i, String photo, String commentaire) {
        exigerInterventionMonEquipe(i);
        i.remplacerPreuveRefusee(photo, commentaire);
        persist();
    }

    private void exigerInterventionMonEquipe(Intervention i) {
        if (i == null || i.getEquipe() != compteEquipe().getEquipe())
            throw new MetierException("Cette intervention n'est pas attribuée à votre équipe.");
    }

    public void noter(Intervention i, int note) {
        citoyen().noterIntervention(i, note);
        persist();
    }

    public void validerNettoyage(Intervention i) {
        ambassadeur().validerNettoyage(i);
        persist();
    }

    public void refuserNettoyage(Intervention i, String motif) {
        ambassadeur().refuserNettoyage(i, motif);
        persist();
    }

    public Signalement signaler(
            String category,
            TypeDechet type,
            String description,
            String photo,
            Localisation location,
            boolean sensible) {
        Citoyen c = citoyen();
        Quartier q = c.getQuartier();
        Signalement s;
        if (sensible
                && Cartographie.getSites().stream()
                        .noneMatch(
                                site ->
                                        site.getLocalisation().distanceVers(location)
                                                <= Signalement.RAYON_SITE_SENSIBLE_METRES))
            throw new MetierException(
                    "La position saisie n'est pas à moins de 200 m d'une école, d'un hôpital ou d'un marché.");
        if ("Encombrant".equals(category))
            s = new SignalementEncombrant(description, photo, location, c, q, 30);
        else if ("Dépôt sauvage".equals(category))
            s = new SignalementDepotSauvage(type, description, photo, location, c, q, 1.0);
        else if ("Déchet dangereux".equals(category))
            s = new SignalementDangereux(description, photo, location, c, q, 0.5, "à vérifier");
        else s = new SignalementPoubelle(type, description, photo, location, c, q);
        c.signaler(s);
        persist();
        return s;
    }

    public record SignalementVoisin(int id, String description) {
        @Override
        public String toString() {
            return "#" + id + " · " + description;
        }
    }

    public List<SignalementVoisin> voisins(Localisation location) {
        return DataManager.getSignalements().stream()
                .filter(
                        s ->
                                s.getStatut() == StatutSignalement.EN_ATTENTE
                                        || s.getStatut() == StatutSignalement.EN_COURS)
                .filter(s -> s.getLocalisation().distanceVers(location) <= 50)
                .map(s -> new SignalementVoisin(s.getId(), s.getDescription()))
                .toList();
    }

    public void confirmer(int id, Localisation location) {
        Signalement s =
                DataManager.getSignalements().stream()
                        .filter(x -> x.getId() == id)
                        .findFirst()
                        .orElseThrow(() -> new MetierException("Signalement introuvable."));
        citoyen().confirmerSignalement(s);
        persist();
    }

    public void persist() {
        Persistance.sauvegarder();
    }

    public Quartier quartier(String name) {
        return DataManager.trouverOuCreerQuartier(name);
    }
}
