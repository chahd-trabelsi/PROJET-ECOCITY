package smartwaste;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import smartwaste.data.DataManager;
import smartwaste.data.Persistance;
import smartwaste.model.*;
import smartwaste.model.enums.StatutDon;
import smartwaste.model.enums.TypeDechet;
import smartwaste.service.SmartWasteService;
import smartwaste.util.MetierException;

import java.time.LocalDate;

class CoreBusinessRulesTest {
    private Quartier quartier;

    @BeforeEach
    void reset() {
        Persistance.reinitialiser();
        quartier = new Quartier("Test");
        DataManager.ajouterQuartier(quartier);
    }

    private Citoyen citoyen(String nom, String email) {
        Citoyen c = new Citoyen(nom, email, "mot-de-passe-test", quartier);
        DataManager.ajouterUtilisateur(c);
        return c;
    }

    @Test
    void haversineDistanceIsSymmetricAndZeroAtSamePoint() {
        Localisation a = new Localisation(0, 0);
        Localisation b = new Localisation(1, 0);
        assertEquals(0, a.distanceVers(a), 0.001);
        assertEquals(111_195, a.distanceVers(b), 150);
        assertEquals(a.distanceVers(b), b.distanceVers(a), 0.001);
    }

    @Test
    void reportsOfSameTypeWithinFiftyMetresAreMerged() {
        Citoyen a = citoyen("A", "a@example.tn");
        Citoyen b = citoyen("B", "b@example.tn");
        Signalement principal =
                new SignalementPoubelle(
                        TypeDechet.PLASTIQUE,
                        "Pleine",
                        "",
                        new Localisation(36.8, 10.1),
                        a,
                        quartier);
        Signalement doublon =
                new SignalementPoubelle(
                        TypeDechet.PLASTIQUE,
                        "Déborde",
                        "",
                        new Localisation(36.8001, 10.1),
                        b,
                        quartier);
        a.signaler(principal);
        b.signaler(doublon);
        assertSame(principal, doublon.getPrincipal());
        assertEquals(2, principal.getNbSignalements());
    }

    @Test
    void dailyPointsCapLimitsEarnedPoints() {
        Citoyen c = citoyen("A", "a@example.tn");
        assertEquals(80, c.gagnerPoints(80, "premier événement"));
        assertEquals(20, c.gagnerPoints(50, "deuxième événement"));
        assertEquals(100, c.getPoints());
        assertEquals(100, c.getEcoWallet().getSolde());
    }

    @Test
    void rewardExchangeChecksBalanceStockAndCouponIsSingleUse() {
        Citoyen c = citoyen("A", "a@example.tn");
        Recompense r =
                new RecompenseSymbolique(
                        "Arbre", 50, 1, LocalDate.now().plusDays(10), "Arbre planté");
        assertThrows(MetierException.class, () -> c.getEcoWallet().echanger(r));
        c.offrirPoints(50, "test");
        Coupon coupon = c.getEcoWallet().echanger(r);
        assertEquals(0, c.getEcoWallet().getSolde());
        assertTrue(coupon.estValide());
        assertThrows(MetierException.class, () -> c.getEcoWallet().echanger(r));
        coupon.utiliser();
        assertFalse(coupon.estValide());
        assertThrows(MetierException.class, coupon::utiliser);
    }

    @Test
    void onlyReservedDonationCanBeHandedOverAndDonorGetsPoints() {
        Citoyen donor = citoyen("Donneur", "donor@example.tn");
        Citoyen recipient = citoyen("Réservataire", "recipient@example.tn");
        AnnonceDon a =
                new AnnonceDon(
                        "Lampe", "", "Maison", "Bon état", new Localisation(36.8, 10.1), donor);
        assertThrows(MetierException.class, a::confirmerRemise);
        a.reserver(recipient);
        a.confirmerRemise();
        assertEquals(StatutDon.REMIS, a.getStatut());
        assertEquals(20, donor.getPoints());
        assertEquals(0, recipient.getPoints());
    }

    @Test
    void realRoleFlowMovesFromCitizenReportToTeamWorkAndAmbassadorReview() {
        Citoyen auteur = citoyen("Auteur", "auteur@example.tn");
        Citoyen ambassadeur = citoyen("Ambassadeur", "amb@example.tn");
        ambassadeur.offrirPoints(500, "qualification");
        ambassadeur.augmenterFiabilite(30);

        Administrateur admin =
                new Administrateur(
                        "Admin",
                        "admin@example.tn",
                        "admin-test",
                        "Municipalité",
                        java.util.List.of(
                                Administrateur.DROIT_TRAITER, Administrateur.DROIT_EQUIPES));
        DataManager.ajouterUtilisateur(admin);
        EquipeNettoyage equipe =
                new EquipeNettoyage(
                        "Marsa 1",
                        java.util.List.of("Agent 1"),
                        java.util.List.of(EquipeNettoyage.BENNE),
                        quartier);
        DataManager.ajouterEquipe(equipe);
        CompteEquipe compteEquipe =
                new CompteEquipe("Chef d'équipe", "equipe@example.tn", "equipe-test", equipe);
        DataManager.ajouterUtilisateur(compteEquipe);

        SmartWasteService serviceCitoyen = new SmartWasteService();
        serviceCitoyen.connexion(auteur.getEmail(), "mot-de-passe-test");
        Signalement signalement =
                serviceCitoyen.signaler(
                        "Poubelle pleine",
                        TypeDechet.PLASTIQUE,
                        "Bac plein",
                        "",
                        new Localisation(36.8, 10.1),
                        false);
        assertEquals(1, serviceCitoyen.signalements().size());

        SmartWasteService serviceAdmin = new SmartWasteService();
        serviceAdmin.connexion(admin.getEmail(), "admin-test");
        serviceAdmin.valider(signalement);
        assertTrue(serviceAdmin.equipesDisponiblesPour(signalement).contains(equipe));
        Intervention intervention = serviceAdmin.affecter(signalement, equipe);

        SmartWasteService serviceEquipe = new SmartWasteService();
        serviceEquipe.connexion(compteEquipe.getEmail(), "equipe-test");
        assertEquals(java.util.List.of(intervention), serviceEquipe.interventionsDeMonEquipe());
        assertThrows(MetierException.class, serviceEquipe::filePriorisee);
        serviceEquipe.demarrerPourMonEquipe(intervention);
        serviceEquipe.cloturerPourMonEquipe(intervention, "preuve-test.jpg", "Zone nettoyée");

        SmartWasteService serviceAmbassadeur = new SmartWasteService();
        serviceAmbassadeur.connexion(ambassadeur.getEmail(), "mot-de-passe-test");
        assertTrue(serviceAmbassadeur.estAmbassadeur());
        serviceAmbassadeur.validerNettoyage(intervention);
        assertTrue(intervention.estValideeParAmbassadeur());
        assertEquals(505, ambassadeur.getPoints());
    }

    @Test
    void selectedPhotosAreCopiedIntoTheLocalAppStorage() throws Exception {
        java.nio.file.Path source = java.nio.file.Files.createTempFile("smartwaste-photo-", ".jpg");
        java.nio.file.Files.writeString(source, "photo-test");
        String stored = new SmartWasteService().importerPhoto(source);
        java.nio.file.Path destination = java.nio.file.Path.of(stored);
        assertNotEquals(source.toAbsolutePath(), destination);
        assertTrue(java.nio.file.Files.exists(destination));
        assertEquals("photo-test", java.nio.file.Files.readString(destination));
    }

    @Test
    void localFileStorageRestoresAccountsAndTheirData() {
        Citoyen c = citoyen("Persisté", "persist@example.tn");
        c.offrirPoints(42, "test sauvegarde");
        Persistance.sauvegarder();

        Persistance.reinitialiser();
        assertTrue(Persistance.charger());
        Citoyen restaure =
                DataManager.getCitoyens().stream()
                        .filter(x -> x.getEmail().equals("persist@example.tn"))
                        .findFirst()
                        .orElseThrow();
        assertEquals(42, restaure.getPoints());
        assertTrue(restaure.sAuthentifier("mot-de-passe-test"));
    }
}
