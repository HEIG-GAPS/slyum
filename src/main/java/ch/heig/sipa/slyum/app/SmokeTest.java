package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.app.diagram.FxPainter;
import ch.heig.sipa.slyum.app.diagram.FxTextMeasurer;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.persistence.ProjectFormat;
import ch.heig.sipa.slyum.persistence.legacy.SlyImporter;
import ch.heig.sipa.slyum.render.uml.ClassDiagramFigures;
import ch.heig.sipa.slyum.render.uml.DiagramStyle;
import javafx.application.Platform;
import javafx.scene.canvas.Canvas;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * The smoke test of the packaged application ({@code Launcher --smoke-test}, AGENTS.md §7), run by the release
 * workflow on each installer: it imports a small file of Slyum 5.x, saves and opens it again in the project format,
 * starts the JavaFX toolkit, loads the bundled font and draws the diagram on a canvas. Any failure ends the process
 * with an exception (non-zero status).
 *
 * <p>Stateless; {@link #run()} or {@link #run(String)} is called at most once per JVM, as it starts the JavaFX
 * toolkit.</p>
 */
final class SmokeTest {

  /** The argument of the command line that runs the smoke test. */
  public static final String ARGUMENT = "--smoke-test";
  /** The longest wait for the JavaFX toolkit, in seconds. */
  private static final long TIMEOUT = 60;
  /** A small file of Slyum 5.x: one class. */
  private static final String LEGACY = """
      <?xml version="1.0" encoding="UTF-8"?>
      <classDiagram name="Smoke">
        <diagramElements><entity id="1" name="Smoke" entityType="CLASS"/></diagramElements>
        <umlView name="View" grid="10">
          <componentView componentID="1" color="-1"><geometry><x>10</x><y>10</y><w>150</w><h>60</h></geometry>
          </componentView>
        </umlView>
      </classDiagram>
      """;

  /**
   * Prevents the instantiation of this class.
   */
  private SmokeTest() {
  }

  /**
   * Runs the smoke test on its small file of Slyum 5.x.
   *
   * @throws IOException if the project cannot be imported, saved or opened.
   * @throws InterruptedException if the wait for the toolkit is interrupted.
   * @throws ExecutionException if drawing fails.
   * @throws TimeoutException if the toolkit does not start in time.
   * @throws IllegalStateException if the diagram drawn is empty.
   */
  static void run() throws IOException, InterruptedException, ExecutionException, TimeoutException {
    run(LEGACY);
  }

  /**
   * Runs the smoke test on a file of Slyum 5.x: imports it, saves and opens it again in the project format, starts the
   * JavaFX toolkit (loading the bundled font on its thread), then draws its first diagram on the JavaFX Application
   * Thread and stops the toolkit.
   *
   * @param legacy the content of the file of Slyum 5.x, one class diagram at least.
   *
   * @throws IOException if the project cannot be imported, saved or opened.
   * @throws InterruptedException if the wait for the toolkit is interrupted.
   * @throws ExecutionException if drawing fails.
   * @throws TimeoutException if the toolkit does not start in time.
   * @throws IllegalStateException if the diagram drawn is empty.
   */
  static void run(final String legacy) throws IOException, InterruptedException, ExecutionException,
      TimeoutException {
    final Project imported = SlyImporter.read(new ByteArrayInputStream(legacy.getBytes(StandardCharsets.UTF_8)),
                                              "Smoke", "View").project();
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    ProjectFormat.write(imported, out);
    final Project project = ProjectFormat.read(new ByteArrayInputStream(out.toByteArray()));
    Platform.startup(FxTextMeasurer::loadBundledFont);
    final boolean ok = CompletableFuture.supplyAsync(() -> draws(project), Platform::runLater)
                                        .get(TIMEOUT, TimeUnit.SECONDS);
    Platform.exit();
    if (!ok) {
      throw new IllegalStateException("The diagram of the smoke test is empty.");
    }
  }

  /**
   * Lays out the first diagram of a project and draws it on a canvas, through the painter of the screen.
   *
   * @param project the project, one diagram at least.
   *
   * @return {@code true} if the diagram has at least one classifier.
   */
  private static boolean draws(final Project project) {
    final FxTextMeasurer measurer = new FxTextMeasurer();
    final Diagram diagram = project.getDiagrams().getFirst();
    final ClassDiagramFigures figures = ClassDiagramFigures.layout(project, diagram, DiagramStyle.DEFAULT, measurer);
    final Canvas canvas = new Canvas(figures.bounds().maxX(), figures.bounds().maxY());
    figures.paint(new FxPainter(canvas.getGraphicsContext2D(), measurer));
    return !figures.entities().isEmpty();
  }

}
