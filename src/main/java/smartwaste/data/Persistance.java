package smartwaste.data;

import smartwaste.model.*;
import smartwaste.util.MetierException;

import java.io.EOFException;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamClass;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;

/**
 * Persistance locale : lecture et écriture du fichier de sauvegarde (sérialisation Java), migration
 * des anciens noms de classes et initialisation au démarrage. Elle ne contient aucune règle métier
 * : elle ne fait que (re)charger et enregistrer les listes tenues par {@link DataManager}.
 */
public final class Persistance {

    private Persistance() {}

    /** Fichier utilisateur stable, indépendant du dossier depuis lequel JavaFX est lancé. */
    public static final String FICHIER =
            System.getProperty(
                    "smartwaste.data.file",
                    System.getenv().getOrDefault("SMARTWASTE_DATA_FILE", fichierParDefaut()));

    private static String fichierParDefaut() {
        String windowsData = System.getenv("APPDATA");
        Path base;
        if (windowsData != null && !windowsData.isBlank()) base = Path.of(windowsData);
        else base = Path.of(System.getProperty("user.home"), ".local", "share");
        return base.resolve("SmartWaste").resolve("smartwaste.dat").toString();
    }

    // Sauvegarde toutes les listes dans le fichier smartwaste.dat
    public static void sauvegarder() {

        Path destination = Path.of(FICHIER).toAbsolutePath();
        Path temporaire = destination.resolveSibling(destination.getFileName() + ".tmp");
        try {
            Path parent = destination.getParent();
            if (parent != null) Files.createDirectories(parent);
            try (ObjectOutputStream out =
                    new ObjectOutputStream(Files.newOutputStream(temporaire))) {

                out.writeInt(DataManager.compteurId);

                out.writeObject(DataManager.utilisateurs);
                out.writeObject(DataManager.signalements);
                out.writeObject(DataManager.confirmations);
                out.writeObject(DataManager.interventions);
                out.writeObject(DataManager.annonces);
                out.writeObject(DataManager.notifications);
                out.writeObject(DataManager.quartiers);
                out.writeObject(DataManager.poubelles);
                out.writeObject(DataManager.pointsCollecte);
                out.writeObject(DataManager.equipes);
                out.writeObject(DataManager.recompenses);
                out.writeObject(DataManager.coupons);
                out.writeObject(DataManager.badges);
                out.writeObject(DataManager.partenaires);
                out.writeObject(DataManager.organismes);
                out.writeObject(DataManager.historiqueActions);
            }
            try {
                Files.move(
                        temporaire,
                        destination,
                        StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temporaire, destination, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            try {
                Files.deleteIfExists(temporaire);
            } catch (IOException ignored) {
            }
            throw new MetierException(
                    "Sauvegarde impossible. La copie précédente est conservée : " + e.getMessage());
        }
    }

    // Charge les données depuis le fichier de sauvegarde.
    // Retourne false si le fichier n'existe pas ou si le chargement échoue.
    @SuppressWarnings("unchecked")
    public static boolean charger() {

        File f = new File(FICHIER);

        if (!f.exists()) {
            return false;
        }

        try (ObjectInputStream in =
                new ObjectInputStream(new FileInputStream(f)) {
                    @Override
                    protected Class<?> resolveClass(ObjectStreamClass descriptor)
                            throws IOException, ClassNotFoundException {
                        String oldName = descriptor.getName();
                        String newName = oldName;
                        if (oldName.startsWith("[Lmodel.")) {
                            newName =
                                    "[Lsmartwaste.model." + oldName.substring("[Lmodel.".length());
                        } else if (oldName.startsWith("model.")) {
                            newName = "smartwaste." + oldName;
                        } else if (oldName.startsWith("[Ldata.")) {
                            newName = "[Lsmartwaste.data." + oldName.substring("[Ldata.".length());
                        } else if (oldName.startsWith("data.")) {
                            newName = "smartwaste." + oldName;
                        }

                        if (!newName.equals(oldName)) {
                            return Class.forName(
                                    newName, false, Thread.currentThread().getContextClassLoader());
                        }
                        return super.resolveClass(descriptor);
                    }
                }) {
            in.setObjectInputFilter(
                    info -> {
                        Class<?> type = info.serialClass();
                        if (type == null) return java.io.ObjectInputFilter.Status.UNDECIDED;
                        if (type.isArray()) {
                            Class<?> composant = type.getComponentType();
                            if (composant.isPrimitive()
                                    || composant == Object.class
                                    || composant == String.class
                                    || composant.getName().startsWith("smartwaste.model."))
                                return java.io.ObjectInputFilter.Status.ALLOWED;
                        }
                        String nom = type.getName();
                        if (type.isPrimitive()
                                || nom.startsWith("smartwaste.model.")
                                || nom.startsWith("java.lang.")
                                || nom.startsWith("java.util.")
                                || nom.startsWith("java.time.")
                                || nom.startsWith("smartwaste.data."))
                            return java.io.ObjectInputFilter.Status.ALLOWED;
                        return java.io.ObjectInputFilter.Status.REJECTED;
                    });

            // Lecture des données dans le même ordre que la sauvegarde
            int id = in.readInt();

            ArrayList<Utilisateur> u = (ArrayList<Utilisateur>) in.readObject();

            ArrayList<Signalement> s = (ArrayList<Signalement>) in.readObject();

            ArrayList<Confirmation> c = (ArrayList<Confirmation>) in.readObject();

            ArrayList<Intervention> i = (ArrayList<Intervention>) in.readObject();

            ArrayList<AnnonceDon> a = (ArrayList<AnnonceDon>) in.readObject();

            ArrayList<Notification> n = (ArrayList<Notification>) in.readObject();

            ArrayList<Quartier> q = (ArrayList<Quartier>) in.readObject();

            ArrayList<Poubelle> p = (ArrayList<Poubelle>) in.readObject();

            ArrayList<PointCollecte> pc = (ArrayList<PointCollecte>) in.readObject();

            ArrayList<EquipeNettoyage> e = (ArrayList<EquipeNettoyage>) in.readObject();

            ArrayList<Recompense> r = (ArrayList<Recompense>) in.readObject();

            ArrayList<Coupon> cp = (ArrayList<Coupon>) in.readObject();

            ArrayList<Badge> b = (ArrayList<Badge>) in.readObject();

            ArrayList<Partenaire> pa = (ArrayList<Partenaire>) in.readObject();

            ArrayList<OrganismeSolidaire> o = (ArrayList<OrganismeSolidaire>) in.readObject();

            ArrayList<String> actions = new ArrayList<>();
            try {
                actions = (ArrayList<String>) in.readObject();
            } catch (EOFException ancienneSauvegarde) {
                /* Migration du format historique. */
            }

            // Remplace les anciennes données par celles du fichier
            DataManager.compteurId = id;

            DataManager.utilisateurs = u;
            DataManager.signalements = s;
            DataManager.confirmations = c;
            DataManager.interventions = i;
            DataManager.annonces = a;
            DataManager.notifications = n;
            DataManager.quartiers = q;
            DataManager.poubelles = p;
            DataManager.pointsCollecte = pc;
            DataManager.equipes = e;
            DataManager.recompenses = r;
            DataManager.coupons = cp;
            DataManager.badges = b;
            DataManager.partenaires = pa;
            DataManager.organismes = o;
            DataManager.historiqueActions = actions;

            return true;

        } catch (IOException | ClassNotFoundException | ClassCastException e) {

            System.err.println(
                    "Chargement impossible ("
                            + e.getMessage()
                            + ") : données de démonstration recréées.");

            return false;
        }
    }

    // Vide toutes les listes et remet le compteur d'identifiants à zéro
    public static void reinitialiser() {

        DataManager.compteurId = 0;

        DataManager.utilisateurs = new ArrayList<>();
        DataManager.signalements = new ArrayList<>();
        DataManager.confirmations = new ArrayList<>();
        DataManager.interventions = new ArrayList<>();
        DataManager.annonces = new ArrayList<>();
        DataManager.notifications = new ArrayList<>();
        DataManager.quartiers = new ArrayList<>();
        DataManager.poubelles = new ArrayList<>();
        DataManager.pointsCollecte = new ArrayList<>();
        DataManager.equipes = new ArrayList<>();
        DataManager.recompenses = new ArrayList<>();
        DataManager.coupons = new ArrayList<>();
        DataManager.badges = new ArrayList<>();
        DataManager.partenaires = new ArrayList<>();
        DataManager.organismes = new ArrayList<>();
        DataManager.historiqueActions = new ArrayList<>();
    }

    // Initialise l'application :
    // charge la sauvegarde si elle existe, sinon crée les données de démonstration.
    public static void initialiser() {
        if (Files.exists(Path.of(FICHIER))) {
            if (!charger()) {
                throw new MetierException(
                        "Le fichier de sauvegarde est illisible et a été conservé : "
                                + Path.of(FICHIER).toAbsolutePath());
            }
        } else {
            reinitialiser();
            DonneesDemo.chargerDonneesDemo();
            sauvegarder();
        }

        DonneesDemo.completerEquipementEquipesDemo();

        // Un profil administrateur de démonstration permet d'essayer ce rôle dès le premier
        // lancement.
        if (!DataManager.administrateurExiste()) {
            DataManager.ajouterUtilisateur(
                    new Administrateur(
                            "Admin de démonstration",
                            "admin@smartwaste.tn",
                            "demo123",
                            "Service Propreté",
                            Arrays.asList(
                                    Administrateur.DROIT_TRAITER,
                                    Administrateur.DROIT_EQUIPES,
                                    Administrateur.DROIT_POUBELLES,
                                    Administrateur.DROIT_CATALOGUE,
                                    Administrateur.DROIT_COUPONS)));
            sauvegarder();
        }

        DonneesDemo.creerAccesEquipesDemoManquants();

        DataManager.verifierExpirationDons();
        DataManager.verifierDelais();
        sauvegarder();
    }
}
