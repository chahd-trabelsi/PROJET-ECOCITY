package smartwaste.controller;

import static smartwaste.view.Ui.*;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import smartwaste.util.*;

public class ShellController {
    @FXML private VBox navigation;
    @FXML private StackPane body;
    @FXML private Label compte;
    @FXML private StackPane ambience;
    @FXML private VBox identite;
    @FXML private HBox outils;
    private String current;
    private final java.util.Map<String, Button> boutons = new java.util.LinkedHashMap<>();

    @FXML
    public void initialize() {
        ambience.getChildren().setAll(smartwaste.view.EcoArt.fond());
        identite.getChildren().add(0, smartwaste.view.EcoArt.planete(82, false));
        outils.getChildren().add(smartwaste.view.EcoArt.mouvement());
        var s = AppSession.service;
        compte.setText(s.utilisateur().getNom() + "  /  " + s.roleActuel());
        if (s.estEquipe()) {
            ajouter("⌂   Espace de mon équipe", "EspaceEquipeView");
            ajouter("◉   Notifications", "NotificationsView");
            ajouter("○   Mon profil", "ProfilView");
        } else {
            ajouter("⌂   Vue d'ensemble", s.estAdmin() ? "AdminDashboard" : "CitoyenDashboard");
            ajouter("◎   Carte & points", "PoubellesPointsView");
            if (!s.estAdmin()) ajouter("＋   Signaler un problème", "SignalementFormView");
            ajouter("≡   Signalements", "SignalementsListView");
            if (s.estAdmin()) ajouter("✓   Suivi des interventions", "InterventionsView");
            if (s.estAdmin()) ajouter("◇   Équipes & terrain", "EquipesView");
            else ajouter("♧   Éco-Troc", "DonsView");
            if (s.estAdmin()) ajouter("♻   Aperçu espace équipe", "EspaceEquipeView");
            if (s.estAmbassadeur()) ajouter("✦   Vérifier un nettoyage", "VerificationsView");
            ajouter("☆   Récompenses", "RecompensesView");
            ajouter("▱   Coupons", "CouponsView");
            ajouter("◉   Notifications", "NotificationsView");
            ajouter("○   Mon profil", "ProfilView");
        }
        navigation
                .getChildren()
                .add(
                        secondaire(
                                "Se déconnecter",
                                () -> {
                                    s.deconnexion();
                                    SceneManager.connexion();
                                }));
        page(
                s.estAdmin()
                        ? "AdminDashboard"
                        : s.estEquipe() ? "EspaceEquipeView" : "CitoyenDashboard");
    }

    private void ajouter(String label, String view) {
        Button b = bouton(label, () -> page(view));
        b.getStyleClass().add("nav");
        b.setMaxWidth(Double.MAX_VALUE);
        boutons.put(view, b);
        navigation.getChildren().add(b);
    }

    public void page(String view) {
        var s = AppSession.service;
        if (!s.estAdmin()
                && (view.equals("AdminDashboard")
                        || view.equals("EquipesView")
                        || view.equals("InterventionsView")))
            throw new MetierException("Accès administrateur requis.");
        if (s.estEquipe()
                && !java.util.Set.of("EspaceEquipeView", "NotificationsView", "ProfilView")
                        .contains(view))
            throw new MetierException("Cet écran n'est pas accessible au compte équipe.");
        if (view.equals("EspaceEquipeView") && !s.estAdmin() && !s.estEquipe())
            throw new MetierException("Accès équipe ou administration requis.");
        if (view.equals("VerificationsView") && !AppSession.service.estAmbassadeur())
            throw new MetierException("Accès ambassadeur requis.");
        current = view;
        body.getChildren().setAll(SceneManager.charger(view));
        boutons.forEach(
                (v, b) -> {
                    b.getStyleClass().remove("active");
                    if (v.equals(view)) b.getStyleClass().add("active");
                });
    }

    public void rafraichir() {
        if (current != null) page(current);
    }
}
