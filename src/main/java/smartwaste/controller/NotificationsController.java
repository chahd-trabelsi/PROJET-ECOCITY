package smartwaste.controller;

import static smartwaste.view.Ui.*;

import smartwaste.util.*;

public class NotificationsController extends BaseController {
    protected void construire() {
        content.getChildren()
                .addAll(
                        texte("RESTEZ INFORMÉ", "eyebrow"),
                        texte("Vos notifications", "page-title"),
                        secondaire(
                                "Tout marquer comme lu",
                                () -> {
                                    s.lireNotifications();
                                    SceneManager.rafraichir();
                                }));
        var list = new java.util.ArrayList<>(s.notifications());
        java.util.Collections.reverse(list);
        if (list.isEmpty())
            content.getChildren()
                    .add(
                            boite(
                                    "card",
                                    texte("Tout est à jour.", "section-title"),
                                    texte("Vos prochaines nouvelles apparaîtront ici.", "muted")));
        for (var n : list)
            content.getChildren()
                    .add(
                            boite(
                                    n.isLue() ? "card" : "soft-card",
                                    texte(n.getMessage(), "section-title"),
                                    texte(
                                            n.getDate().toString().replace('T', ' ')
                                                    + " · "
                                                    + (n.isLue() ? "Lu" : "Nouveau"),
                                            "muted")));
    }
}
