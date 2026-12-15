package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.persistence.ProjectFormat;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Writes the diagram in front into the file of a project being closed, so that the project opens again on it (decided
 * by the maintainer on 2026-12-11), without the changes abandoned in the window.
 *
 * <p><b>Algorithm</b>: the file is read again, its diagram of the same name selected, and the file is written again,
 * atomically, when the selection changes. The content replaced and the content written are returned, so that the
 * window does not take its own change for one of another program ({@link KnownFile#rewritten}).</p>
 *
 * <p>Preconditions: the file can be written. Postconditions: a file of an older format version, never converted
 * without the user, or a file that cannot be read is left as it is.</p>
 *
 * <p>Stateless; runs off the JavaFX Application Thread.</p>
 */
final class SelectedDiagram {

  // *******************************************************************************************************************
  // Inner types
  // *******************************************************************************************************************

  /**
   * The contents of a file written again.
   *
   * @param before the content replaced, read-only.
   * @param after the content written, read-only.
   */
  record Contents(ByteBuffer before, ByteBuffer after) {
  }

  // *******************************************************************************************************************
  // Constants
  // *******************************************************************************************************************

  /** The logger, which never logs the content of a project. */
  private static final System.Logger LOGGER = System.getLogger(SelectedDiagram.class.getName());

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Not instantiable.
   */
  private SelectedDiagram() {
  }

  // *******************************************************************************************************************
  // Methods
  // *******************************************************************************************************************

  /**
   * Writes the diagram selected into the file of a project; a failure is only logged.
   *
   * @param file the file of the project.
   * @param name the name of the diagram in front.
   *
   * @return the contents replaced and written, or nothing if the file is left as it is.
   */
  static Optional<Contents> write(final Path file, final String name) {
    try {
      final byte[] before = Files.readAllBytes(file);
      final ProjectFormat.Loaded loaded = ProjectFormat.load(new ByteArrayInputStream(before));
      final Project saved = loaded.project();
      final Diagram selected = saved.getDiagrams().stream().filter(diagram -> diagram.getName().equals(name))
                                    .findFirst().orElse(null);
      if (loaded.converted() || selected == null || saved.getSelectedDiagram().orElse(null) == selected) {
        return Optional.empty();
      }
      saved.setSelectedDiagram(selected);
      final byte[] after = Session.snapshot(saved);
      MainWindow.writeAtomically(file, after);
      return Optional.of(new Contents(KnownFile.of(before), KnownFile.of(after)));
    } catch (final IOException e) {
      LOGGER.log(System.Logger.Level.DEBUG, "The selected diagram is not kept: {0}", e.getClass().getSimpleName());
      return Optional.empty();
    }
  }

}
