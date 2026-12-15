package smartwaste.data;

import smartwaste.model.*;
import smartwaste.model.enums.TypeDechet;
import smartwaste.model.enums.TypeSite;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/**
 * Jeu de données de démonstration chargé au premier lancement (quartiers, équipes, poubelles,
 * comptes…).
 */
public final class DonneesDemo {

    private DonneesDemo() {}

    /**
     * Donne un compte de connexion à chaque équipe de démonstration pouvant recevoir une
     * affectation.
     */
    static void creerAccesEquipesDemoManquants() {
        boolean modifie = false;
        for (EquipeNettoyage equipe : DataManager.equipes) {
            List<String> membres = equipe.getMembres();
            boolean equipeDemo =
                    membres.contains("Karim")
                            || membres.contains("Mehdi")
                            || membres.contains("Rim");
            if (!equipeDemo
                    || DataManager.utilisateurs.stream()
                            .anyMatch(
                                    u ->
                                            u instanceof CompteEquipe compte
                                                    && compte.getEquipe() == equipe)) continue;

            String zone = equipe.getZone().getNom();
            String email =
                    switch (zone) {
                        case "La Marsa" -> "equipe.marsa@smartwaste.tn";
                        case "Carthage" -> "equipe.carthage@smartwaste.tn";
                        case "Lac 1" -> "equipe.lac@smartwaste.tn";
                        default -> "equipe.demo" + equipe.getId() + "@smartwaste.tn";
                    };
            if (DataManager.emailExiste(email, null))
                email = "equipe.demo" + equipe.getId() + "@smartwaste.tn";
            if (DataManager.emailExiste(email, null)) continue;
            DataManager.ajouterUtilisateur(
                    new CompteEquipe("Responsable " + equipe.getNom(), email, "demo123", equipe));
            modifie = true;
        }
        if (modifie) Persistance.sauvegarder();
    }

    /** Les équipes de démonstration sont toutes équipées afin de tester chaque type de collecte. */
    static void completerEquipementEquipesDemo() {
        List<String> equipementsDemo =
                List.of(
                        EquipeNettoyage.BENNE,
                        EquipeNettoyage.ENCOMBRANTS,
                        EquipeNettoyage.DANGEREUX,
                        EquipeNettoyage.DEEE);
        boolean modifie = false;
        for (EquipeNettoyage equipe : DataManager.equipes) {
            List<String> membres = equipe.getMembres();
            boolean equipeDemo =
                    membres.contains("Karim")
                            || membres.contains("Mehdi")
                            || membres.contains("Rim");
            if (!equipeDemo) continue;
            String nom =
                    switch (equipe.getZone().getNom()) {
                        case "La Marsa" -> "Équipe La Marsa";
                        case "Carthage" -> "Équipe Carthage";
                        case "Lac 1" -> "Équipe Lac 1";
                        default -> equipe.getNom();
                    };
            if (!equipe.getEquipement().containsAll(equipementsDemo)
                    || !equipe.getNom().equals(nom)) {
                equipe.modifier(nom, membres, equipementsDemo, equipe.getZone());
                modifie = true;
            }
        }
        if (modifie) Persistance.sauvegarder();
    }

    // Crée les données utilisées pour tester l'application
    public static void chargerDonneesDemo() {

        // Création des DataManager.quartiers
        Quartier marsa = new Quartier("La Marsa");
        Quartier carthage = new Quartier("Carthage");
        Quartier lac = new Quartier("Lac 1");

        DataManager.ajouterQuartier(marsa);
        DataManager.ajouterQuartier(carthage);
        DataManager.ajouterQuartier(lac);

        // Administrateur technique non authentifiable, uniquement utilisé
        // comme auteur des DataManager.interventions de démonstration.
        Administrateur admin =
                new Administrateur(
                        "Service Propreté (démonstration)",
                        "demo-service@smartwaste.invalid",
                        java.util.UUID.randomUUID().toString(),
                        "Service Propreté",
                        Arrays.asList(
                                Administrateur.DROIT_TRAITER,
                                Administrateur.DROIT_EQUIPES,
                                Administrateur.DROIT_POUBELLES,
                                Administrateur.DROIT_CATALOGUE,
                                Administrateur.DROIT_COUPONS));

        // Création des sites sensibles
        new SiteSensible(
                "École Ibn Khaldoun", TypeSite.ECOLE, new Localisation(36.8780, 10.3250), marsa);

        new SiteSensible(
                "Hôpital de la Marsa", TypeSite.HOPITAL, new Localisation(36.8800, 10.3200), marsa);

        new SiteSensible(
                "Marché de Carthage",
                TypeSite.MARCHE,
                new Localisation(36.8530, 10.3230),
                carthage);

        new SiteSensible("École du Lac", TypeSite.ECOLE, new Localisation(36.8330, 10.2380), lac);

        // Création des DataManager.poubelles avec leur historique de remplissage
        LocalDateTime maintenant = LocalDateTime.now();

        creerPoubelle(
                TypeDechet.PLASTIQUE,
                240,
                new int[] {30, 45, 60},
                36.8785,
                10.3255,
                marsa,
                maintenant);

        creerPoubelle(
                TypeDechet.ORGANIQUE,
                360,
                new int[] {50, 62, 72},
                36.8770,
                10.3235,
                marsa,
                maintenant);

        creerPoubelle(
                TypeDechet.VERRE,
                240,
                new int[] {85, 88, 92},
                36.8525,
                10.3225,
                carthage,
                maintenant);

        creerPoubelle(
                TypeDechet.PAPIER,
                240,
                new int[] {10, 15, 20},
                36.8535,
                10.3240,
                carthage,
                maintenant);

        creerPoubelle(
                TypeDechet.PLASTIQUE,
                240,
                new int[] {40, 55, 70},
                36.8335,
                10.2375,
                lac,
                maintenant);

        // Création des points de collecte
        DataManager.ajouterPointCollecte(
                new PointCollecte(
                        "Éco-point La Marsa",
                        Arrays.asList(
                                TypeDechet.PLASTIQUE,
                                TypeDechet.VERRE,
                                TypeDechet.PAPIER,
                                TypeDechet.ELECTRONIQUE),
                        "8h-18h",
                        new Localisation(36.8790, 10.3260),
                        marsa));

        DataManager.ajouterPointCollecte(
                new PointCollecte(
                        "Déchetterie de Carthage",
                        Arrays.asList(
                                TypeDechet.ENCOMBRANT,
                                TypeDechet.DANGEREUX,
                                TypeDechet.ELECTRONIQUE),
                        "9h-17h",
                        new Localisation(36.8520, 10.3210),
                        carthage));

        DataManager.ajouterPointCollecte(
                new PointCollecte(
                        "Point de tri du Lac",
                        Arrays.asList(
                                TypeDechet.PLASTIQUE, TypeDechet.PAPIER, TypeDechet.ORGANIQUE),
                        "7h-20h",
                        new Localisation(36.8325, 10.2395),
                        lac));

        // Création des DataManager.utilisateurs
        Citoyen ahmed = new Citoyen("Ahmed Ben Salah", "ahmed@smartwaste.tn", "demo123", marsa);

        Citoyen sarra = new Citoyen("Sarra Trabelsi", "sarra@smartwaste.tn", "demo123", carthage);

        Citoyen youssef = new Citoyen("Youssef Gharbi", "youssef@smartwaste.tn", "demo123", lac);

        CitoyenAmbassadeur mariem =
                new CitoyenAmbassadeur("Mariem Jlassi", "mariem@smartwaste.tn", "demo123", marsa);

        DataManager.ajouterUtilisateur(ahmed);
        DataManager.ajouterUtilisateur(sarra);
        DataManager.ajouterUtilisateur(youssef);
        DataManager.ajouterUtilisateur(mariem);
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

        // Création des DataManager.badges
        DataManager.ajouterBadge(new Badge("Premier pas", 10));
        DataManager.ajouterBadge(new Badge("Citoyen engagé", 100));
        DataManager.ajouterBadge(new Badge("Éco-héros", 500));

        // Donne des points et augmente la fiabilité de Mariem
        mariem.offrirPoints(600, "Participation à des défis collectifs");
        mariem.augmenterFiabilite(45);
        mariem.setDroitsValidation(true);

        // Création des DataManager.partenaires et de leurs récompenses
        Partenaire cafe = new Partenaire("Café du Lac");
        Partenaire librairie = new Partenaire("Librairie Al Kitab");

        DataManager.ajouterPartenaire(cafe);
        DataManager.ajouterPartenaire(librairie);

        LocalDate fin = LocalDate.now().plusMonths(6);

        cafe.proposerOffre(new RecompenseReduction("10 % au Café du Lac", 40, 20, fin, 10));

        librairie.proposerOffre(
                new RecompenseReduction("15 % à la librairie Al Kitab", 60, 10, fin, 15));

        DataManager.ajouterRecompense(
                new RecompenseMaterielle("Gourde réutilisable", 80, 15, fin, "Gourde inox 50 cl"));

        DataManager.ajouterRecompense(
                new RecompenseMaterielle("Kit de tri", 120, 5, fin, "3 sacs de tri + guide"));

        DataManager.ajouterRecompense(
                new RecompenseSymbolique(
                        "Un arbre planté à votre nom", 150, 30, fin, "Éco-héros du quartier"));

        DataManager.ajouterOrganisme(
                new OrganismeSolidaire("Association El Amal", "Aide aux familles"));

        // Création des équipes de nettoyage
        DataManager.ajouterEquipe(
                new EquipeNettoyage(
                        "Équipe La Marsa",
                        Arrays.asList("Karim", "Slim"),
                        Arrays.asList(
                                EquipeNettoyage.BENNE,
                                EquipeNettoyage.ENCOMBRANTS,
                                EquipeNettoyage.DANGEREUX,
                                EquipeNettoyage.DEEE),
                        marsa));

        DataManager.ajouterEquipe(
                new EquipeNettoyage(
                        "Équipe Carthage",
                        Arrays.asList("Mehdi", "Walid", "Hatem"),
                        Arrays.asList(
                                EquipeNettoyage.BENNE,
                                EquipeNettoyage.ENCOMBRANTS,
                                EquipeNettoyage.DANGEREUX,
                                EquipeNettoyage.DEEE),
                        carthage));

        DataManager.ajouterEquipe(
                new EquipeNettoyage(
                        "Équipe Lac 1",
                        Arrays.asList("Rim", "Anis"),
                        Arrays.asList(
                                EquipeNettoyage.BENNE,
                                EquipeNettoyage.ENCOMBRANTS,
                                EquipeNettoyage.DANGEREUX,
                                EquipeNettoyage.DEEE),
                        lac));

        // Création des DataManager.signalements de démonstration

        // Premier signalement : il sera validé puis traité par une équipe
        SignalementPoubelle resolu =
                new SignalementPoubelle(
                        TypeDechet.PLASTIQUE,
                        "Poubelle qui déborde devant l'école",
                        "",
                        new Localisation(36.8781, 10.3249),
                        ahmed,
                        marsa,
                        maintenant.minusDays(3));

        ajouterSignalementDemo(resolu);

        admin.validerSignalement(resolu);

        Intervention i1 = admin.affecterEquipe(resolu, DataManager.equipes.get(0));

        i1.demarrer();
        // La tâche reste réellement à traiter : l'équipe ajoute sa propre photo après le nettoyage.

        // Signalements en attente
        ajouterSignalementDemo(
                new SignalementDepotSauvage(
                        TypeDechet.PLASTIQUE,
                        "Sacs plastiques abandonnés au bord de la route",
                        "",
                        new Localisation(36.8531, 10.3228),
                        sarra,
                        carthage,
                        2,
                        maintenant.minusHours(30)));

        // Ce signalement est proche du précédent : il peut être fusionné avec lui
        ajouterSignalementDemo(
                new SignalementDepotSauvage(
                        TypeDechet.PLASTIQUE,
                        "Dépôt de plastique près du marché",
                        "",
                        new Localisation(36.8532, 10.3229),
                        youssef,
                        carthage,
                        1,
                        maintenant.minusHours(10)));

        ajouterSignalementDemo(
                new SignalementEncombrant(
                        "Vieux canapé sur le trottoir",
                        "",
                        new Localisation(36.8775, 10.3240),
                        ahmed,
                        marsa,
                        60,
                        maintenant.minusHours(6)));

        ajouterSignalementDemo(
                new SignalementDangereux(
                        "Bidons de peinture abandonnés",
                        "",
                        new Localisation(36.8328, 10.2372),
                        youssef,
                        lac,
                        0.5,
                        "toxique",
                        maintenant.minusHours(2)));

        ajouterSignalementDemo(
                new SignalementPoubelle(
                        TypeDechet.VERRE,
                        "Conteneur à verre plein",
                        "",
                        new Localisation(36.8526, 10.3226),
                        sarra,
                        carthage,
                        maintenant.minusHours(100)));

        // Création des DataManager.annonces de dons

        // Don disponible
        ahmed.publierDon(
                new AnnonceDon(
                        "Table de chevet en bon état",
                        "",
                        "Meubles",
                        "Bon état",
                        new Localisation(36.8778, 10.3245),
                        ahmed));

        // Don réservé
        AnnonceDon reserve =
                new AnnonceDon(
                        "Lot de livres scolaires",
                        "",
                        "Livres",
                        "Très bon état",
                        new Localisation(36.8531, 10.3227),
                        sarra);

        sarra.publierDon(reserve);
        youssef.reserverDon(reserve);

        // Don expiré
        AnnonceDon vieux =
                new AnnonceDon(
                        "Vélo d'enfant",
                        "",
                        "Jouets",
                        "À réparer",
                        new Localisation(36.8334, 10.2376),
                        youssef,
                        maintenant.minusHours(80));

        youssef.publierDon(vieux);
        vieux.verifierExpiration();

        // Met à jour les scores de propreté après la création des données
        DataManager.mettreAJourStatistiques();
    }

    // Crée une poubelle et ajoute plusieurs relevés pour son historique
    private static void creerPoubelle(
            TypeDechet type,
            double capacite,
            int[] niveaux,
            double lat,
            double lon,
            Quartier q,
            LocalDateTime fin) {

        Poubelle p = new Poubelle(type, capacite, niveaux[0], new Localisation(lat, lon), q);

        // Ajoute les relevés avec un intervalle de deux heures
        // Le dernier relevé correspond à la date actuelle.
        for (int k = 0; k < niveaux.length; k++) {

            p.mettreAJourNiveau(niveaux[k], fin.minusHours(2L * (niveaux.length - 1 - k)));
        }

        DataManager.ajouterPoubelle(p);
    }

    // Ajoute un signalement de démonstration s'il n'est pas déjà présent
    private static void ajouterSignalementDemo(Signalement s) {

        if (!DataManager.signalements.contains(s)) {
            DataManager.enregistrerSignalement(s);
        }
    }
}
