package smartwaste.view;

import static smartwaste.view.Ui.*;

import javafx.animation.*;
import javafx.beans.property.*;
import javafx.beans.value.*;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import javafx.scene.shape.*;
import javafx.util.Duration;

import java.util.*;

/** Illustrations embarquées et décor animé, indépendant des données métier. */
public final class EcoArt {
    private static final Map<String, Image> CACHE = new HashMap<>();
    private static final BooleanProperty MOTION = new SimpleBooleanProperty(true);

    private EcoArt() {}

    public static ImageView illustration(String name, double width, double height) {
        Image img =
                CACHE.computeIfAbsent(
                        name,
                        key -> {
                            var url = EcoArt.class.getResource("/art/" + key);
                            if (url == null)
                                throw new IllegalStateException("Illustration absente : " + key);
                            return new Image(url.toExternalForm());
                        });
        ImageView view = new ImageView(img);
        view.setFitWidth(width);
        view.setFitHeight(height);
        view.setPreserveRatio(true);
        view.setSmooth(true);
        view.setMouseTransparent(true);
        return view;
    }

    /** L'animation s'arrête dès que le noeud quitte la scène. */
    private static void animer(Node node, Animation animation) {
        animation.setCycleCount(Animation.INDEFINITE);
        Runnable sync =
                () -> {
                    if (node.getScene() != null && MOTION.get()) animation.play();
                    else animation.pause();
                };
        ChangeListener<Boolean> listener = (o, a, b) -> sync.run();
        MOTION.addListener(new WeakChangeListener<>(listener));
        node.getProperties().put("eco-motion-listener", listener);
        node.sceneProperty().addListener((o, a, b) -> sync.run());
        sync.run();
    }

    public static CheckBox mouvement() {
        CheckBox choice = new CheckBox("Animations");
        choice.setSelected(MOTION.get());
        choice.selectedProperty().bindBidirectional(MOTION);
        choice.getStyleClass().add("motion-toggle");
        choice.setTooltip(new Tooltip("Activer ou arrêter les mouvements du décor"));
        return choice;
    }

    public static StackPane planete(double size, boolean flottante) {
        ImageView earth = illustration("earth-v2.png", size, size);
        earth.setEffect(new DropShadow(26, Color.web("#225b3a", .18)));
        StackPane result = new StackPane(earth);
        result.setMinSize(size, size);
        result.setPrefSize(size, size);
        result.setMaxSize(size, size);
        result.setMouseTransparent(true);
        if (flottante) {
            TranslateTransition floaty = new TranslateTransition(Duration.seconds(5), earth);
            floaty.setFromY(4);
            floaty.setToY(-7);
            floaty.setAutoReverse(true);
            floaty.setInterpolator(Interpolator.EASE_BOTH);
            animer(earth, floaty);
        }
        return result;
    }

    private static Path feuille(double size) {
        Path leaf =
                new Path(
                        new MoveTo(0, 0),
                        new CubicCurveTo(
                                -size * .45, -size * .40, -size * .20, -size * .95, 0, -size),
                        new CubicCurveTo(size * .62, -size * .68, size * .52, -size * .12, 0, 0));
        leaf.setFill(
                new LinearGradient(
                        0,
                        0,
                        1,
                        1,
                        true,
                        CycleMethod.NO_CYCLE,
                        new Stop(0, Color.web("#d4ec8e")),
                        new Stop(.45, Color.web("#83b94c")),
                        new Stop(1, Color.web("#2e743b"))));
        leaf.setStroke(Color.web("#7dab4e", .28));
        return leaf;
    }

    public static Pane feuillage(boolean animated) {
        Pane layer = new Pane();
        layer.setMouseTransparent(true);
        layer.setMinSize(0, 0);
        layer.setPrefSize(0, 0);
        layer.setPickOnBounds(false);
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(layer.widthProperty());
        clip.heightProperty().bind(layer.heightProperty());
        layer.setClip(clip);
        for (int i = 0; i < 8; i++) {
            double size = 30 + (i % 3) * 14;
            Path leaf = feuille(size);
            leaf.setManaged(false);
            leaf.setOpacity(.30 + (i % 3) * .12);
            if (i < 4) {
                leaf.layoutXProperty().bind(layer.widthProperty().subtract(12 + i * 24));
                leaf.setLayoutY(13 + i * 14);
                leaf.setRotate(-105 - i * 24);
            } else {
                leaf.setLayoutX(8 + (i - 4) * 26);
                leaf.layoutYProperty().bind(layer.heightProperty().subtract(6 + (i - 4) * 12));
                leaf.setRotate(30 + (i - 4) * 24);
            }
            layer.getChildren().add(leaf);
            if (animated) {
                RotateTransition sway = new RotateTransition(Duration.seconds(5 + i * .4), leaf);
                sway.setByAngle(7);
                sway.setAutoReverse(true);
                sway.setInterpolator(Interpolator.EASE_BOTH);
                animer(leaf, sway);
            }
        }
        return layer;
    }

    public static StackPane fond() {
        Region haze = new Region();
        haze.getStyleClass().add("eco-ambient");
        return new StackPane(haze, feuillage(true));
    }

    /** Bandeau principal : texte à gauche, Terre réaliste et feuillage à droite. */
    public static StackPane accueil(String title, String subtitle, Node actions) {
        VBox copy =
                boite(
                        "eco-hero-copy",
                        texte("ENSEMBLE, FAISONS RESPIRER LA VILLE", "eyebrow"),
                        texte(title, "eco-hero-title"),
                        texte(subtitle, "hero-copy"),
                        actions);
        copy.setMinWidth(0);
        copy.setMaxWidth(570);
        HBox.setHgrow(copy, Priority.ALWAYS);
        copy.setMaxHeight(Region.USE_PREF_SIZE);
        StackPane globe = planete(265, true);
        HBox row = ligne(copy, globe);
        row.getStyleClass().add("eco-hero-row");
        StackPane hero = new StackPane(feuillage(true), row);
        hero.setMinHeight(300);
        hero.setPrefHeight(300);
        hero.setMaxHeight(300);
        hero.getStyleClass().add("eco-hero");
        return hero;
    }

    public static StackPane cartePaysage(String title, String subtitle) {
        ImageView landscape = illustration("city-v2.png", 1050, 330);
        landscape.setManaged(false);
        landscape.setPreserveRatio(false);
        Region veil = new Region();
        veil.getStyleClass().add("landscape-veil");
        VBox copy =
                boite(
                        "landscape-copy",
                        texte(title, "landscape-title"),
                        texte(subtitle, "landscape-subtitle"));
        copy.setMaxWidth(520);
        StackPane.setAlignment(copy, Pos.CENTER_LEFT);
        StackPane card = new StackPane(landscape, veil, feuillage(false), copy);
        card.setMinWidth(0);
        card.setPrefWidth(850);
        card.setMinHeight(180);
        card.setPrefHeight(180);
        card.setMaxHeight(180);
        landscape.fitWidthProperty().bind(card.widthProperty());
        landscape.setFitHeight(245);
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(card.widthProperty());
        clip.heightProperty().bind(card.heightProperty());
        clip.setArcWidth(32);
        clip.setArcHeight(32);
        card.setClip(clip);
        return card;
    }

    public static StackPane panneauConnexion() {
        VBox text =
                boite(
                        "eco-auth-copy",
                        texte("SMARTWASTE", "eco-auth-brand"),
                        texte("Notre planète.\nNotre quartier.\nNotre avenir.", "eco-auth-title"),
                        texte(
                                "Chaque geste nous rapproche\nd'une ville plus vivante.",
                                "eco-auth-subtitle"));
        StackPane earth = planete(350, true);
        VBox stack = new VBox(0, text, earth);
        stack.setAlignment(Pos.TOP_CENTER);
        stack.getStyleClass().add("eco-auth-stack");
        StackPane panel = new StackPane(stack, feuillage(true));
        panel.getStyleClass().add("eco-auth-panel");
        panel.setPrefWidth(520);
        panel.setMinWidth(430);
        panel.setMaxWidth(520);
        return panel;
    }
}
