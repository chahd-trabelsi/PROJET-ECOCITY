package smartwaste.view;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;

import smartwaste.util.*;

import java.util.*;
import java.util.function.Function;

public final class Ui {
    private Ui() {}

    public static Label texte(String s, String style) {
        Label l = new Label(s);
        l.getStyleClass().addAll(style.split(" "));
        l.setWrapText(true);
        return l;
    }

    public static VBox boite(String style, Node... nodes) {
        VBox b = new VBox(14, nodes);
        b.getStyleClass().addAll(style.split(" "));
        return b;
    }

    public static HBox ligne(Node... nodes) {
        HBox h = new HBox(16, nodes);
        h.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        return h;
    }

    public static Button bouton(String s, Runnable action) {
        Button b = new Button(s);
        b.setOnAction(e -> agir(action));
        return b;
    }

    public static Button secondaire(String s, Runnable a) {
        Button b = bouton(s, a);
        b.getStyleClass().add("secondary");
        return b;
    }

    public static void agir(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            erreur(e.getMessage() == null ? "Action impossible." : e.getMessage());
            SceneManager.rafraichir();
        }
    }

    public static void erreur(String s) {
        afficher(Alert.AlertType.ERROR, "Vérifiez votre saisie", s, ButtonType.OK).showAndWait();
    }

    public static void info(String s) {
        afficher(Alert.AlertType.INFORMATION, "SmartWaste", s, ButtonType.OK).showAndWait();
    }

    public static boolean confirmer(String s) {
        return afficher(
                                Alert.AlertType.CONFIRMATION,
                                "Confirmer l'action",
                                s,
                                ButtonType.OK,
                                ButtonType.CANCEL)
                        .showAndWait()
                        .orElse(ButtonType.CANCEL)
                == ButtonType.OK;
    }

    private static Alert afficher(
            Alert.AlertType type, String titre, String message, ButtonType... boutons) {
        Alert a = new Alert(type);
        a.setTitle(titre);
        a.setHeaderText(titre);
        a.getButtonTypes().setAll(boutons);
        String complet =
                message == null || message.isBlank() ? "Une erreur est survenue." : message;
        TextArea corps = new TextArea(complet);
        corps.setEditable(false);
        corps.setWrapText(true);
        corps.setFocusTraversable(false);
        corps.setPrefColumnCount(58);
        int lignes =
                complet.lines()
                        .mapToInt(l -> Math.max(1, (int) Math.ceil(l.length() / 72.0)))
                        .sum();
        corps.setPrefRowCount(Math.max(3, Math.min(16, lignes + 1)));
        corps.setMinHeight(Region.USE_PREF_SIZE);
        corps.setMaxWidth(Double.MAX_VALUE);
        a.getDialogPane().setContent(corps);
        a.getDialogPane().setPrefWidth(700);
        a.setResizable(true);
        if (SceneManager.stage() != null) a.initOwner(SceneManager.stage());
        return a;
    }

    public static String demander(String titre, String defaut) {
        TextInputDialog d = new TextInputDialog(defaut);
        d.setTitle(titre);
        d.setHeaderText(titre);
        d.getDialogPane().setPrefWidth(620);
        d.setResizable(true);
        if (SceneManager.stage() != null) d.initOwner(SceneManager.stage());
        return d.showAndWait().orElseThrow(() -> new MetierException("Action annulée."));
    }

    public static TextField champ(String hint, String valeur) {
        TextField f = new TextField(valeur);
        f.setPromptText(hint);
        return f;
    }

    public static VBox champ(String label, Node field) {
        return new VBox(6, texte(label, "field-label"), field);
    }

    @SafeVarargs
    public static <T> ComboBox<T> choix(T... values) {
        ComboBox<T> c = new ComboBox<>();
        c.getItems().addAll(values);
        if (values.length > 0) c.setValue(values[0]);
        c.setMaxWidth(Double.MAX_VALUE);
        return c;
    }

    public static VBox carte(String titre, String valeur, String detail) {
        return boite(
                "card metric",
                texte(titre, "muted"),
                texte(valeur, "metric-value"),
                texte(detail, "small"));
    }

    public static TilePane tuiles(Node... nodes) {
        TilePane p = new TilePane(16, 16);
        p.setPrefColumns(3);
        p.setPrefTileWidth(290);
        p.getChildren().addAll(nodes);
        return p;
    }

    public static <T> TableView<T> table(List<T> rows) {
        TableView<T> t = new TableView<>();
        t.getItems().setAll(rows);
        t.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        t.setFixedCellSize(48);
        t.setPrefHeight(Math.min(385, 85 + rows.size() * 48));
        t.setMinHeight(150);
        t.setPlaceholder(texte("Aucun élément à afficher.", "muted"));
        return t;
    }

    public static <T> void colonne(TableView<T> t, String titre, Function<T, Object> fn) {
        TableColumn<T, String> col = new TableColumn<>(titre);
        col.setCellValueFactory(
                c -> new ReadOnlyStringWrapper(String.valueOf(fn.apply(c.getValue()))));
        col.setMinWidth(90);
        t.getColumns().add(col);
    }

    public static <T> void statut(TableView<T> t, Function<T, Object> fn) {
        TableColumn<T, String> col = new TableColumn<>("Statut");
        col.setCellValueFactory(
                c -> new ReadOnlyStringWrapper(String.valueOf(fn.apply(c.getValue()))));
        col.setMinWidth(125);
        col.setCellFactory(
                c ->
                        new TableCell<>() {
                            @Override
                            protected void updateItem(String item, boolean empty) {
                                super.updateItem(item, empty);
                                setText(null);
                                setGraphic(null);
                                if (!empty && item != null) {
                                    Label l = texte(item.replace('_', ' '), "badge");
                                    if (item.contains("ATTENTE") || item.contains("RESERVE"))
                                        l.getStyleClass().add("amber");
                                    if (item.contains("REJETE") || item.contains("EXPIRE"))
                                        l.getStyleClass().add("red");
                                    setGraphic(l);
                                }
                            }
                        });
        t.getColumns().add(col);
    }

    public static <T> T selection(TableView<T> t) {
        T s = t.getSelectionModel().getSelectedItem();
        Validator.exiger(s != null, "Sélectionnez une ligne dans le tableau.");
        return s;
    }

    public static ImageView image(String path) {
        ImageView v = new ImageView();
        v.setFitWidth(290);
        v.setFitHeight(190);
        v.setPreserveRatio(true);
        if (path != null) {
            Image img = new Image(java.nio.file.Path.of(path).toUri().toString(), true);
            v.setImage(img);
        }
        return v;
    }
}
