package ch.heig.sipa.slyum.persistence;

import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.persistence.legacy.SlyImporter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Converts every {@code .sly} file of the released versions into the project format, then reads it back: the project
 * read must be written exactly as the project converted (AGENTS.md §6, compatibility of the projects).
 */
final class ProjectFormatRoundTripTest {

  /** The folder of the {@code .sly} files, in the resources of the tests. */
  private static final String LEGACY = "/ch/heig/sipa/slyum/persistence/legacy/";

  /**
   * Returns the {@code .sly} files of the resources.
   *
   * @return the paths of the files, sorted.
   *
   * @throws IOException if the folder cannot be listed.
   * @throws URISyntaxException if the folder has no valid address.
   */
  static Stream<Path> files() throws IOException, URISyntaxException {
    final URL folder = Objects.requireNonNull(ProjectFormatRoundTripTest.class.getResource(LEGACY), LEGACY);
    try (Stream<Path> listed = Files.list(Path.of(folder.toURI()))) {
      return listed.filter(path -> path.toString().endsWith(".sly")).sorted().toList().stream();
    }
  }

  /**
   * Writes a project into an archive in memory.
   *
   * @param project the project.
   *
   * @return the archive.
   *
   * @throws IOException if the project cannot be written.
   */
  private static byte[] bytes(final Project project) throws IOException {
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    ProjectFormat.write(project, out);
    return out.toByteArray();
  }

  /**
   * A converted project is saved, opened again, and written exactly as before.
   *
   * @param file the {@code .sly} file.
   * @param folder a temporary folder.
   *
   * @throws IOException if a file cannot be read or written.
   */
  @ParameterizedTest
  @MethodSource("files")
  @DisplayName("Compatibility: a converted .sly file is saved and opened again without loss")
  void testRoundTrip(final Path file, @TempDir final Path folder) throws IOException {
    final Project converted = SlyImporter.read(file, "Diagram").project();
    final Path saved = folder.resolve("project." + ProjectFormat.EXTENSION);
    ProjectFormat.save(converted, saved);
    final Project opened = ProjectFormat.open(saved);
    assertEquals(converted.getModel().getElements().size(), opened.getModel().getElements().size());
    assertArrayEquals(bytes(converted), bytes(ProjectFormat.read(new ByteArrayInputStream(bytes(opened)))));
  }

  /**
   * A project of the format version 2, written by the alphas, is read as the {@code .sly} file it was converted from:
   * both are written in the format version 3 as the same bytes (beta.2, the older format versions read and
   * converted). The files of the version 2 are the {@code .sly} files of the tests, written by the format version 2 of
   * 6.0.0-beta.1.
   *
   * @param file the {@code .sly} file.
   *
   * @throws IOException if a file cannot be read.
   */
  @ParameterizedTest
  @MethodSource("files")
  @DisplayName("Compatibility: a project of the format version 2 is read as the .sly file it comes from")
  void testFormatVersion2(final Path file) throws IOException {
    final Path older = file.resolveSibling("../v2/" + file.getFileName().toString().replace(".sly", ".slyum"))
                           .normalize();
    final Project converted = SlyImporter.read(file, "Diagram").project();
    assertArrayEquals(bytes(converted), bytes(ProjectFormat.open(older)));
  }

}
