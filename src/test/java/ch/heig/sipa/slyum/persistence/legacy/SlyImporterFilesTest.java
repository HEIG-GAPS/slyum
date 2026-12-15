package ch.heig.sipa.slyum.persistence.legacy;

import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml.Classifier;
import ch.heig.sipa.slyum.model.uml.Multi;
import ch.heig.sipa.slyum.model.uml.Element;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Imports every {@code .sly} file of the released versions kept in the resources of the tests (files of the
 * repository of Slyum, from 2011 to 2014, versions 1.x to 4.x, and a file written as Slyum 5.x writes it): each one
 * must open as a project whose diagrams show elements of its model only (AGENTS.md §1, §6).
 */
final class SlyImporterFilesTest {

  /** The name given to a diagram not named by its file. */
  private static final String DEFAULT_DIAGRAM = "Diagram";

  /**
   * Returns the {@code .sly} files of the resources.
   *
   * @return the paths of the files, sorted.
   *
   * @throws IOException if the folder cannot be listed.
   * @throws URISyntaxException if the folder has no valid address.
   */
  static Stream<Path> files() throws IOException, URISyntaxException {
    final URL folder = Objects.requireNonNull(SlyImporterFilesTest.class.getResource("."), "folder of the resources");
    try (Stream<Path> listed = Files.list(Path.of(folder.toURI()))) {
      return listed.filter(path -> path.toString().endsWith(".sly")).sorted().toList().stream();
    }
  }

  /**
   * Each file opens as a project with at least one diagram and classifiers, and its diagrams show only elements of
   * the model.
   *
   * @param file the file.
   *
   * @throws IOException if the file cannot be opened.
   */
  @ParameterizedTest
  @MethodSource("files")
  @DisplayName("Compatibility: every .sly file of the released versions is imported")
  void testImport(final Path file) throws IOException {
    final Project project = SlyImporter.read(file, DEFAULT_DIAGRAM).project();
    final List<Diagram> diagrams = project.getDiagrams();
    assertAll(
        () -> assertFalse(diagrams.isEmpty(), "diagrams"),
        () -> assertFalse(project.getModel().getClassifiers().isEmpty(), "classifiers"),
        () -> assertTrue(diagrams.stream().allMatch(diagram -> diagram.getNodes().keySet().stream()
            .allMatch(id -> project.getModel().find(id).filter(Classifier.class::isInstance).isPresent())), "nodes"),
        () -> assertTrue(diagrams.stream().allMatch(diagram -> diagram.getEdges().keySet().stream()
            .allMatch(id -> project.getModel().find(Math.abs(id)).isPresent())), "edges"),
        () -> assertTrue(diagrams.stream().allMatch(diagram -> diagram.getMultis().keySet().stream()
            .allMatch(id -> project.getModel().find(id).map(Element.class::cast)
                                   .filter(Multi.class::isInstance).isPresent())), "n-ary associations"));
  }

}
