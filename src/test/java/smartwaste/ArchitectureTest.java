package smartwaste;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Vérifie les dépendances entre couches (BNF09 : architecture MVC, code organisé en packages). */
class ArchitectureTest {
    private static final Path SOURCES = Path.of("src", "main", "java", "smartwaste");

    private static List<Path> fichiers(String paquet) throws IOException {
        try (Stream<Path> s = Files.walk(SOURCES.resolve(paquet))) {
            return s.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList());
        }
    }

    private static void interdit(String paquet, String importInterdit) throws IOException {
        for (Path f : fichiers(paquet)) {
            boolean fautif =
                    Files.readAllLines(f).stream()
                            .anyMatch(l -> l.startsWith("import ") && l.contains(importInterdit));
            assertTrue(
                    !fautif,
                    f.getFileName() + " (" + paquet + ") ne doit pas importer " + importInterdit);
        }
    }

    @Test
    void controllersAndViewsNeverTouchTheDataLayerDirectly() throws IOException {
        interdit("controller", "smartwaste.data");
        interdit("view", "smartwaste.data");
    }

    @Test
    void businessAndDataLayersAreIndependentFromJavaFx() throws IOException {
        for (String paquet : List.of("model", "service", "data")) interdit(paquet, "javafx.");
    }

    @Test
    void modelNeverDependsOnControllersOrViews() throws IOException {
        interdit("model", "smartwaste.controller");
        interdit("model", "smartwaste.view");
        interdit("service", "smartwaste.controller");
        interdit("service", "smartwaste.view");
    }
}
