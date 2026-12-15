package smartwaste;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import smartwaste.data.DataManager;
import smartwaste.data.DonneesDemo;
import smartwaste.data.Persistance;
import smartwaste.model.Administrateur;
import smartwaste.model.Citoyen;
import smartwaste.model.CitoyenAmbassadeur;
import smartwaste.model.Quartier;
import smartwaste.service.SmartWasteService;
import smartwaste.util.MetierException;

class SecurityRulesTest {
    private static final class InspectableAmbassadeur extends CitoyenAmbassadeur {
        InspectableAmbassadeur(String nom, String email, String password, Quartier q) {
            super(nom, email, password, q);
        }

        String hash() {
            return motDePasse;
        }
    }

    @BeforeEach
    void resetData() {
        Persistance.reinitialiser();
    }

    @Test
    void passwordUsesSaltedPbkdf2AndAuthenticates() {
        InspectableAmbassadeur u =
                new InspectableAmbassadeur(
                        "Test", "test@example.tn", "correct horse", new Quartier("Test"));
        assertTrue(u.sAuthentifier("correct horse"));
        assertFalse(u.sAuthentifier("wrong password"));
        assertNotEquals("correct horse", u.hash());
        assertTrue(u.hash().startsWith("pbkdf2$"));
    }

    @Test
    void publicSignupCannotCreatePrivilegedRoles() {
        SmartWasteService service = new SmartWasteService();
        assertThrows(
                MetierException.class,
                () ->
                        service.inscrireCompte(
                                "Administrateur",
                                "Test",
                                "admin@example.tn",
                                "a-long-password",
                                "Test",
                                "",
                                "",
                                java.util.List.of()));
        assertTrue(DataManager.getUtilisateurs().isEmpty());
    }

    @Test
    void ambassadorRightsRequireEligibility() {
        CitoyenAmbassadeur a =
                new CitoyenAmbassadeur(
                        "Test", "amb@example.tn", "long-password", new Quartier("Test"));
        assertFalse(a.isDroitsValidation());
        assertThrows(MetierException.class, () -> a.setDroitsValidation(true));
        a.offrirPoints(500, "qualification test");
        a.augmenterFiabilite(30);
        a.setDroitsValidation(true);
        assertTrue(a.isDroitsValidation());
    }

    @Test
    void normalCitizenAutomaticallyGetsAmbassadorRoleOnlyAtRequiredThresholds() {
        Quartier q = new Quartier("Test");
        Citoyen c = new Citoyen("Eligible", "eligible@example.tn", "long-password", q);
        DataManager.ajouterUtilisateur(c);
        SmartWasteService service = new SmartWasteService();
        service.connexion(c.getEmail(), "long-password");
        assertFalse(service.estAmbassadeur());
        c.offrirPoints(500, "seuil de test");
        c.augmenterFiabilite(30);
        assertTrue(service.estAmbassadeur());
        assertEquals("Citoyen ambassadeur", service.roleActuel());
    }

    @Test
    void initialAdministratorRequiresValidEmailAndStrongPassword() {
        assertFalse(DataManager.initialiserAdministrateur("bad-email", "short"));
        assertFalse(DataManager.initialiserAdministrateur("admin@example.tn", "shortpass"));
        assertTrue(
                DataManager.initialiserAdministrateur(
                        "Admin du test", "admin@example.tn", "Long-Only-For-Tests-2026!"));
        assertTrue(DataManager.administrateurExiste());
        assertEquals(
                "Admin du test",
                DataManager.getUtilisateurs().stream()
                        .filter(smartwaste.model.Administrateur.class::isInstance)
                        .map(smartwaste.model.Utilisateur::getNom)
                        .findFirst()
                        .orElseThrow());
    }

    @Test
    void removingAnUnusedTeamAlsoRevokesItsLogin() {
        Quartier q = new Quartier("Test");
        smartwaste.model.EquipeNettoyage equipe =
                new smartwaste.model.EquipeNettoyage(
                        "Marsa",
                        java.util.List.of("Agent"),
                        java.util.List.of(smartwaste.model.EquipeNettoyage.BENNE),
                        q);
        DataManager.ajouterEquipe(equipe);
        smartwaste.model.CompteEquipe compte =
                new smartwaste.model.CompteEquipe(
                        "Chef", "equipe@example.tn", "long-password", equipe);
        DataManager.ajouterUtilisateur(compte);

        DataManager.supprimerEquipe(equipe);

        assertFalse(DataManager.getEquipes().contains(equipe));
        assertFalse(DataManager.getUtilisateurs().contains(compte));
        SmartWasteService service = new SmartWasteService();
        assertThrows(
                MetierException.class, () -> service.connexion(compte.getEmail(), "long-password"));
    }

    @Test
    void administratorDemoProfileCanLogIn() {
        DonneesDemo.chargerDonneesDemo();
        SmartWasteService service = new SmartWasteService();
        service.connexion("admin@smartwaste.tn", "demo123");
        assertTrue(service.estAdmin());
        assertEquals("Administrateur", service.roleActuel());
    }

    @Test
    void administratorDemoShortcutRestoresChangedPasswordAndCanLogIn() {
        DonneesDemo.chargerDonneesDemo();
        smartwaste.model.Administrateur admin =
                DataManager.getUtilisateurs().stream()
                        .filter(smartwaste.model.Administrateur.class::isInstance)
                        .map(smartwaste.model.Administrateur.class::cast)
                        .findFirst()
                        .orElseThrow();
        admin.modifierProfil(admin.getNom(), admin.getEmail(), "mot-de-passe-change");

        SmartWasteService service = new SmartWasteService();
        service.preparerCompteAdministrateurDemo();
        service.connexion("admin@smartwaste.tn", "demo123");

        assertTrue(service.estAdmin());
        assertNotNull(service.filePriorisee());
        assertNotNull(service.indicateursAdmin());
    }

    @Test
    void adminCanSuspendAndReactivateOfferAndChangesSurviveReload() throws Exception {
        java.nio.file.Files.deleteIfExists(java.nio.file.Path.of(Persistance.FICHIER));
        Administrateur admin =
                new Administrateur(
                        "Admin de démonstration",
                        "admin@smartwaste.tn",
                        "ancien-mot-de-passe",
                        "Service Propreté",
                        java.util.List.of(Administrateur.DROIT_TRAITER));
        DataManager.ajouterUtilisateur(admin);
        smartwaste.model.Recompense offre =
                new smartwaste.model.RecompenseMaterielle(
                        "Offre de test",
                        50,
                        4,
                        java.time.LocalDate.now().plusDays(30),
                        "Article de test");
        DataManager.ajouterRecompense(offre);
        Persistance.sauvegarder();

        DataManager.retablirCompteAdministrateurDemo();
        SmartWasteService service = new SmartWasteService();
        service.connexion("admin@smartwaste.tn", "demo123");
        assertTrue(((Administrateur) service.utilisateur()).aDroit(Administrateur.DROIT_CATALOGUE));
        service.definirOffreActive(offre, false);
        assertFalse(offre.isActive());

        Persistance.reinitialiser();
        assertTrue(Persistance.charger());
        smartwaste.model.Recompense restauree =
                DataManager.getRecompenses().stream()
                        .filter(r -> r.getNom().equals("Offre de test"))
                        .findFirst()
                        .orElseThrow();
        assertFalse(restauree.isActive());
        service = new SmartWasteService();
        service.connexion("admin@smartwaste.tn", "demo123");
        service.definirOffreActive(restauree, true);
        assertTrue(restauree.isActive());

        Persistance.reinitialiser();
        assertTrue(Persistance.charger());
        assertTrue(
                DataManager.getRecompenses().stream()
                        .filter(r -> r.getNom().equals("Offre de test"))
                        .findFirst()
                        .orElseThrow()
                        .isActive());
    }

    @Test
    void freshInstallationStartsWithWorkingAdminAndDashboardData() throws Exception {
        java.nio.file.Files.deleteIfExists(java.nio.file.Path.of(Persistance.FICHIER));
        Persistance.initialiser();

        SmartWasteService service = new SmartWasteService();
        service.connexion("admin@smartwaste.tn", "demo123");
        assertTrue(service.estAdmin());
        assertNotNull(service.filePriorisee());
        assertNotNull(service.indicateursAdmin());
        assertFalse(service.equipes().isEmpty());
        assertEquals(
                3,
                service.comptesDemoEquipes().size(),
                "Chaque équipe de démonstration doit avoir son propre compte de connexion.");
        for (smartwaste.model.enums.TypeDechet type : smartwaste.model.enums.TypeDechet.values()) {
            assertTrue(
                    DataManager.getEquipes().stream()
                            .anyMatch(e -> e.estDisponible() && e.peutTraiter(type)),
                    "Une équipe de démonstration doit pouvoir prendre en charge " + type);
        }
    }

    @Test
    void assignedWorkAppearsInTheCorrectTeamAccountAfterReload() throws Exception {
        java.nio.file.Files.deleteIfExists(java.nio.file.Path.of(Persistance.FICHIER));
        Persistance.initialiser();

        SmartWasteService serviceAdmin = new SmartWasteService();
        serviceAdmin.connexion("admin@smartwaste.tn", "demo123");
        java.util.Map<Integer, Integer> interventionIdByTeam = new java.util.HashMap<>();
        int n = 0;
        for (smartwaste.model.EquipeNettoyage equipe : DataManager.getEquipes()) {
            if (equipe.getMembres().stream()
                    .noneMatch(java.util.Set.of("Karim", "Mehdi", "Rim")::contains)) continue;
            String emailCitoyen = "signalant-equipe-" + (++n) + "@example.tn";
            smartwaste.model.Citoyen auteur =
                    new smartwaste.model.Citoyen(
                            "Signalant " + n, emailCitoyen, "citoyen-test", equipe.getZone());
            DataManager.ajouterUtilisateur(auteur);
            SmartWasteService serviceCitoyen = new SmartWasteService();
            serviceCitoyen.connexion(emailCitoyen, "citoyen-test");
            smartwaste.model.Signalement signalement =
                    serviceCitoyen.signaler(
                            "Poubelle pleine",
                            smartwaste.model.enums.TypeDechet.PLASTIQUE,
                            "Débordement devant le quartier " + n,
                            "",
                            new smartwaste.model.Localisation(36.8 + n * 0.1, 10.1 + n * 0.1),
                            false);
            serviceAdmin.valider(signalement);
            smartwaste.model.Intervention intervention = serviceAdmin.affecter(signalement, equipe);
            interventionIdByTeam.put(equipe.getId(), intervention.getId());
        }

        assertEquals(3, interventionIdByTeam.size());
        Persistance.reinitialiser();
        assertTrue(Persistance.charger());
        for (smartwaste.model.CompteEquipe compte :
                DataManager.getUtilisateurs().stream()
                        .filter(smartwaste.model.CompteEquipe.class::isInstance)
                        .map(smartwaste.model.CompteEquipe.class::cast)
                        .toList()) {
            SmartWasteService serviceEquipe = new SmartWasteService();
            serviceEquipe.connexion(compte.getEmail(), "demo123");
            java.util.List<smartwaste.model.Intervention> file =
                    serviceEquipe.interventionsDeMonEquipe();
            for (var entree : interventionIdByTeam.entrySet()) {
                boolean visible = file.stream().anyMatch(i -> i.getId() == entree.getValue());
                assertEquals(
                        compte.getEquipe().getId() == entree.getKey(),
                        visible,
                        "L'intervention doit apparaître uniquement au compte de l'équipe destinataire.");
            }
        }
    }
}
