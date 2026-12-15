package smartwaste.view;

import javafx.geometry.Point2D;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Tooltip;
import javafx.scene.paint.Color;

import smartwaste.model.Localisation;
import smartwaste.model.PointCollecte;
import smartwaste.model.Poubelle;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Plan schématique interactif avec repères numérotés pour éviter le chevauchement des noms. */
public class PlanQuartier extends Canvas {
    private final List<Object> points;
    private final Consumer<Object> clic;
    private final Map<Object, Point2D> positions = new IdentityHashMap<>();
    private double minLat, maxLat, minLon, maxLon;

    public PlanQuartier(List<Object> points, Consumer<Object> clic) {
        super(940, 340);
        this.points = List.copyOf(points);
        this.clic = clic;
        minLat = points.stream().mapToDouble(p -> loc(p).getLatitude()).min().orElse(36.79);
        maxLat = points.stream().mapToDouble(p -> loc(p).getLatitude()).max().orElse(36.82);
        minLon = points.stream().mapToDouble(p -> loc(p).getLongitude()).min().orElse(10.17);
        maxLon = points.stream().mapToDouble(p -> loc(p).getLongitude()).max().orElse(10.20);
        double latPad = Math.max((maxLat - minLat) * .12, .002);
        double lonPad = Math.max((maxLon - minLon) * .12, .002);
        minLat -= latPad;
        maxLat += latPad;
        minLon -= lonPad;
        maxLon += lonPad;
        widthProperty().addListener(o -> dessiner());
        heightProperty().addListener(o -> dessiner());
        setOnMouseClicked(
                e ->
                        points.stream()
                                .filter(
                                        p -> {
                                            Point2D pos = positions.get(p);
                                            return pos != null
                                                    && pos.distance(e.getX(), e.getY()) <= 18;
                                        })
                                .findFirst()
                                .ifPresent(clic));
        Tooltip.install(
                this,
                new Tooltip(
                        "Cliquez sur un repère numéroté. Retrouvez son numéro dans le tableau sous le plan."));
        dessiner();
    }

    private Localisation loc(Object p) {
        return p instanceof Poubelle b
                ? b.getLocalisation()
                : ((PointCollecte) p).getLocalisation();
    }

    private Point2D positionBrute(Object p) {
        double w = Math.max(1, getWidth()), h = Math.max(1, getHeight());
        double x = 44 + (loc(p).getLongitude() - minLon) / safeRange(minLon, maxLon) * (w - 88);
        double y = h - 40 - (loc(p).getLatitude() - minLat) / safeRange(minLat, maxLat) * (h - 80);
        return new Point2D(x, y);
    }

    private double safeRange(double min, double max) {
        return Math.max(max - min, .0001);
    }

    private boolean estProche(List<Point2D> placed, Point2D candidate) {
        for (Point2D other : placed) if (other.distance(candidate) < 28) return true;
        return false;
    }

    private Color couleur(Object p) {
        if (!(p instanceof Poubelle b)) return Color.web("#397b9b");
        int niveau = b.getNiveauRemplissage();
        return niveau > 80
                ? Color.web("#c95742")
                : niveau >= 50 ? Color.web("#bc8524") : Color.web("#28754f");
    }

    private void dessiner() {
        double w = Math.max(1, getWidth()), h = Math.max(1, getHeight());
        GraphicsContext g = getGraphicsContext2D();
        positions.clear();

        g.setFill(Color.web("#eef3eb"));
        g.fillRoundRect(0, 0, w, h, 20, 20);
        // Parcs et blocs doux en arrière-plan.
        g.setFill(Color.web("#dcebd7"));
        g.fillRoundRect(w * .04, h * .13, w * .20, h * .25, 18, 18);
        g.fillRoundRect(w * .70, h * .57, w * .24, h * .28, 18, 18);
        g.fillRoundRect(w * .47, h * .08, w * .13, h * .14, 16, 16);

        // Rues principales et rues secondaires dessinent un plan lisible sans cacher les repères.
        g.setStroke(Color.web("#ffffff"));
        g.setLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
        g.setLineWidth(15);
        for (int i = 1; i <= 4; i++) g.strokeLine(w * i / 5.0, 0, w * i / 5.0, h);
        for (int i = 1; i <= 3; i++) g.strokeLine(0, h * i / 4.0, w, h * i / 4.0);
        g.setStroke(Color.web("#d1dbce"));
        g.setLineWidth(1.2);
        for (int i = 1; i <= 4; i++) g.strokeLine(w * i / 5.0 + 10, 0, w * i / 5.0 + 10, h);
        for (int i = 1; i <= 3; i++) g.strokeLine(0, h * i / 4.0 + 9, w, h * i / 4.0 + 9);

        g.setFill(Color.web("#42614d"));
        g.setFont(javafx.scene.text.Font.font("Segoe UI", javafx.scene.text.FontWeight.BOLD, 11));
        g.fillText("N ↑", 18, 25);
        g.setFont(javafx.scene.text.Font.font("Segoe UI", 10));
        g.fillText("PLAN SCHÉMATIQUE · REPÈRES ALIGNÉS SUR LE TABLEAU", 60, 25);

        List<Point2D> placed = new ArrayList<>();
        for (int i = 0; i < points.size(); i++) {
            Object p = points.get(i);
            Point2D base = positionBrute(p), pos = base;
            // Décale légèrement les repères qui se superposent, de façon stable.
            int attempt = 0;
            while (estProche(placed, pos) && attempt < 18) {
                double angle = attempt * 2.399963;
                double radius = 15 + 2.2 * attempt;
                pos =
                        new Point2D(
                                Math.max(
                                        24,
                                        Math.min(w - 24, base.getX() + Math.cos(angle) * radius)),
                                Math.max(
                                        38,
                                        Math.min(h - 22, base.getY() + Math.sin(angle) * radius)));
                attempt++;
            }
            placed.add(pos);
            positions.put(p, pos);
            g.setFill(Color.color(0.08, 0.20, 0.12, .14));
            g.fillOval(pos.getX() - 14, pos.getY() - 12, 28, 28);
            g.setFill(Color.WHITE);
            g.fillOval(pos.getX() - 13, pos.getY() - 13, 26, 26);
            g.setFill(couleur(p));
            g.fillOval(pos.getX() - 10, pos.getY() - 10, 20, 20);
            g.setFill(Color.WHITE);
            g.setFont(
                    javafx.scene.text.Font.font("Segoe UI", javafx.scene.text.FontWeight.BOLD, 9));
            String index = Integer.toString(i + 1);
            g.fillText(
                    index,
                    pos.getX() - g.getFont().getSize() * index.length() * .27,
                    pos.getY() + 3.5);
        }
        if (points.isEmpty()) {
            g.setFill(Color.web("#607366"));
            g.setFont(javafx.scene.text.Font.font("Segoe UI", 14));
            g.fillText("Aucun équipement ou point de collecte n'est enregistré.", 28, h / 2);
        }
    }
}
