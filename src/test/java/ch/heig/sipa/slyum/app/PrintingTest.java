package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.app.diagram.FxTextMeasurer;
import ch.heig.sipa.slyum.geometry.Dimension;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.persistence.legacy.SlyImporter;
import ch.heig.sipa.slyum.render.export.DiagramExport;
import ch.heig.sipa.slyum.render.uml14.ClassDiagramFigures;
import ch.heig.sipa.slyum.render.uml14.DiagramStyle;
import javafx.geometry.Bounds;
import javafx.print.PageOrientation;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the printing of a diagram ({@link Printing}) on a replaced printer ({@link FakePrinter}): the outcomes of the
 * dialogs and of the printer, the name of the job, the white paper, the orientation and the scale of the page.
 */
@ExtendWith(ApplicationExtension.class)
final class PrintingTest {

  /** A diagram of the resources, written by Slyum 3.x, with classes, relations and notes. */
  private static final String DIAGRAM = "/ch/heig/sipa/slyum/persistence/legacy/"
                                        + "2013-09-09_diagram-test-big_0a00cba.sly";
  /** The fictitious name of a diagram. */
  private static final String TITLE = "Library";
  /** A diagram wider than high. */
  private static final Dimension WIDE = new Dimension(300, 200);
  /** A diagram higher than wide. */
  private static final Dimension HIGH = new Dimension(200, 300);
  /** A square diagram. */
  private static final Dimension SQUARE = new Dimension(200, 200);
  /** A printable area. */
  private static final Dimension AREA = new Dimension(400, 600);
  /** A diagram smaller than {@link #AREA}. */
  private static final Dimension SMALL = new Dimension(100, 100);
  /** A diagram twice as wide as {@link #AREA}. */
  private static final Dimension TWICE_WIDER = new Dimension(800, 600);
  /** A diagram four times as high as {@link #AREA}. */
  private static final Dimension FOUR_TIMES_HIGHER = new Dimension(400, 2400);
  /** The scale of {@link #TWICE_WIDER} in {@link #AREA}. */
  private static final double HALF = 0.5;
  /** The scale of {@link #FOUR_TIMES_HIGHER} in {@link #AREA}. */
  private static final double QUARTER = 0.25;
  /** The precision of the sizes compared. */
  private static final double PRECISION = 1e-6;
  /** The precision of the printed sizes, rounded up to a pixel of the canvas. */
  private static final double PIXEL = 1 / Printing.RESOLUTION;

  /** The stage provided by TestFX, owner of the dialogs. */
  private Stage stage;

  /**
   * Keeps the stage.
   *
   * @param primaryStage the stage provided by TestFX.
   */
  @Start
  void start(final Stage primaryStage) {
    stage = primaryStage;
  }

  /**
   * Lays the diagram of the resources out with the measure of JavaFX.
   *
   * @param measurer the measure of the texts.
   *
   * @return the figures.
   *
   * @throws IOException if the diagram cannot be read.
   * @throws URISyntaxException if the resource has no valid address.
   */
  private static ClassDiagramFigures figures(final FxTextMeasurer measurer) throws IOException, URISyntaxException {
    final URL url = Objects.requireNonNull(PrintingTest.class.getResource(DIAGRAM), DIAGRAM);
    final Project project = SlyImporter.read(Path.of(url.toURI()), "Diagram").project();
    return ClassDiagramFigures.layout(project, project.getDiagrams().getFirst(), DiagramStyle.DEFAULT, measurer);
  }

  /**
   * Prints the diagram of the resources on a printer.
   *
   * @param robot the TestFX robot.
   * @param printer the printer.
   *
   * @return the outcome.
   *
   * @throws Exception if the diagram cannot be read.
   */
  private Printing.Outcome print(final FxRobot robot, final FakePrinter printer) throws Exception {
    final FxTextMeasurer measurer = new FxTextMeasurer();
    final ClassDiagramFigures figures = figures(measurer);
    final List<Printing.Outcome> outcomes = new ArrayList<>();
    robot.interact(() -> outcomes.add(new Printing(printer).print(stage, "", figures, DiagramStyle.DEFAULT, measurer,
                                                                  DiagramExport.Options.DEFAULT)));
    return outcomes.getFirst();
  }

  /**
   * The diagram is printed on one page of the printable area: its dialog owned by the window, the page oriented
   * after the shape of the diagram, reduced to fit the area, then the job ended.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the diagram cannot be read.
   */
  @Test
  @DisplayName("Printing: the diagram is printed on one page, reduced to fit its printable area")
  void testPrint(final FxRobot robot) throws Exception {
    final FakePrinter printer = new FakePrinter();
    final Printing.Outcome outcome = print(robot, printer);
    final FxTextMeasurer measurer = new FxTextMeasurer();
    final Dimension size = DiagramExport.size(figures(measurer), DiagramStyle.DEFAULT, measurer,
                                              DiagramExport.Options.DEFAULT);
    final Bounds printed = printer.pages().getFirst().getBoundsInParent();
    final double scale = Printing.scale(size, FakePrinter.A4);
    assertAll(
        () -> assertEquals(Printing.Outcome.DONE, outcome),
        () -> assertEquals(List.of("print", "end"), printer.events()),
        () -> assertSame(stage, printer.owners().getFirst()),
        () -> assertEquals(List.of(Printing.orientation(size)), printer.orientations()),
        () -> assertTrue(scale < 1, "the diagram is larger than an A4 page"),
        () -> assertEquals(size.width() * scale, printed.getWidth(), PIXEL),
        () -> assertEquals(size.height() * scale, printed.getHeight(), PIXEL),
        () -> assertTrue(printed.getWidth() <= FakePrinter.A4.width() + PIXEL),
        () -> assertTrue(printed.getHeight() <= FakePrinter.A4.height() + PIXEL));
  }

  /**
   * The job is named after the diagram, and the page is printed without the background of the diagram: the paper
   * stays white around the diagram; a diagram without title leaves the job its default name.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the diagram cannot be read.
   */
  @Test
  @DisplayName("Printing: the job is named after the diagram and the paper stays white")
  void testPaper(final FxRobot robot) throws Exception {
    final FxTextMeasurer measurer = new FxTextMeasurer();
    final ClassDiagramFigures figures = figures(measurer);
    final DiagramExport.TitleBlock block = new DiagramExport.TitleBlock(List.of(new DiagramExport.Field("View",
                                                                                                         TITLE)));
    final DiagramExport.Options titled = new DiagramExport.Options(DiagramExport.MARGIN, block, true);
    final FakePrinter named = new FakePrinter();
    final FakePrinter unnamed = new FakePrinter();
    final List<Color> corners = new ArrayList<>();
    robot.interact(() -> {
      new Printing(named).print(stage, TITLE, figures, DiagramStyle.DEFAULT, measurer, titled);
      new Printing(unnamed).print(stage, " ", figures, DiagramStyle.DEFAULT, measurer, DiagramExport.Options.DEFAULT);
      final SnapshotParameters parameters = new SnapshotParameters();
      parameters.setFill(Color.TRANSPARENT);
      final Canvas page = Printing.page(figures, DiagramStyle.DEFAULT, measurer,
                                        Printing.paper(DiagramExport.Options.DEFAULT), 1 / Printing.RESOLUTION);
      corners.add(page.snapshot(parameters, null).getPixelReader().getColor(0, 0));
    });
    final DiagramExport.Options paper = Printing.paper(titled);
    assertAll(
        () -> assertEquals(List.of(TITLE), named.names()),
        () -> assertEquals(List.of(), unnamed.names()),
        () -> assertFalse(paper.background()),
        () -> assertEquals(new DiagramExport.Options(DiagramExport.MARGIN, block, false), paper),
        () -> assertEquals(0, corners.getFirst().getOpacity(), PRECISION));
  }

  /**
   * A page setup chosen by the user keeps its orientation.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the diagram cannot be read.
   */
  @Test
  @DisplayName("Printing: a page setup chosen by the user keeps its orientation")
  void testPageSetUp(final FxRobot robot) throws Exception {
    final FakePrinter printer = new FakePrinter().pageSetUp(true);
    final Printing.Outcome outcome = print(robot, printer);
    assertAll(
        () -> assertEquals(Printing.Outcome.DONE, outcome),
        () -> assertEquals(List.of(), printer.orientations()));
  }

  /**
   * Without printer, a cancelled dialog, a page or a job refused: nothing is printed and the outcome says why.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Printing: no printer, a cancelled dialog or a refused job prints nothing and says why")
  void testFailures(final FxRobot robot) {
    final FakePrinter absent = new FakePrinter().available(false);
    final FakePrinter cancelled = new FakePrinter().accept(true, false);
    final FakePrinter pageRefused = new FakePrinter().succeed(false, true);
    final FakePrinter jobRefused = new FakePrinter().succeed(true, false);
    assertAll(
        () -> assertEquals(Printing.Outcome.NO_PRINTER, print(robot, absent)),
        () -> assertEquals(Printing.Outcome.CANCELLED, print(robot, cancelled)),
        () -> assertEquals(List.of("print", "cancel"), cancelled.events()),
        () -> assertEquals(List.of(), cancelled.pages()),
        () -> assertEquals(Printing.Outcome.FAILED, print(robot, pageRefused)),
        () -> assertEquals(List.of("print"), pageRefused.events()),
        () -> assertEquals(Printing.Outcome.FAILED, print(robot, jobRefused)),
        () -> assertEquals(List.of("print", "end"), jobRefused.events()));
  }

  /**
   * The page setup dialog is owned by the window and its job cancelled; without printer, nothing is shown.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Page setup: accepted, cancelled, or no printer")
  void testPageSetup(final FxRobot robot) {
    final FakePrinter accepted = new FakePrinter();
    final FakePrinter cancelled = new FakePrinter().accept(false, true);
    final FakePrinter absent = new FakePrinter().available(false);
    final List<Printing.Outcome> outcomes = new ArrayList<>();
    robot.interact(() -> {
      outcomes.add(new Printing(accepted).pageSetup(stage));
      outcomes.add(new Printing(cancelled).pageSetup(stage));
      outcomes.add(new Printing(absent).pageSetup(stage));
    });
    assertAll(
        () -> assertEquals(List.of(Printing.Outcome.DONE, Printing.Outcome.CANCELLED, Printing.Outcome.NO_PRINTER),
                           outcomes),
        () -> assertEquals(List.of("setup", "cancel"), accepted.events()),
        () -> assertSame(stage, accepted.owners().getFirst()),
        () -> assertEquals(List.of("setup", "cancel"), cancelled.events()));
  }

  /**
   * The orientation follows the shape of the diagram: landscape only when it is wider than high.
   */
  @Test
  @DisplayName("Printing: the page is in landscape only for a diagram wider than high")
  void testOrientation() {
    assertAll(
        () -> assertEquals(PageOrientation.LANDSCAPE, Printing.orientation(WIDE)),
        () -> assertEquals(PageOrientation.PORTRAIT, Printing.orientation(HIGH)),
        () -> assertEquals(PageOrientation.PORTRAIT, Printing.orientation(SQUARE)));
  }

  /**
   * A diagram is reduced to fit the printable area, never enlarged.
   */
  @Test
  @DisplayName("Printing: a diagram is reduced to fit the page, never enlarged")
  void testScale() {
    assertAll(
        () -> assertEquals(1, Printing.scale(SMALL, AREA), PRECISION),
        () -> assertEquals(HALF, Printing.scale(TWICE_WIDER, AREA), PRECISION),
        () -> assertEquals(QUARTER, Printing.scale(FOUR_TIMES_HIGHER, AREA), PRECISION));
  }

  /**
   * The page is drawn at {@value Printing#RESOLUTION} pixels per point, at most {@value Printing#MAX_PIXELS} pixels in
   * each direction, and scaled down to its printed size.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the diagram cannot be read.
   */
  @Test
  @DisplayName("Printing: the page is sharp, its canvas bounded, at its printed size")
  void testPage(final FxRobot robot) throws Exception {
    final FxTextMeasurer measurer = new FxTextMeasurer();
    final ClassDiagramFigures figures = figures(measurer);
    final Dimension size = DiagramExport.size(figures, DiagramStyle.DEFAULT, measurer, DiagramExport.Options.DEFAULT);
    final double largest = Math.max(size.width(), size.height());
    final double small = Printing.MAX_PIXELS / Printing.RESOLUTION / 2 / largest;
    final double huge = 2 * Printing.MAX_PIXELS / largest;
    final List<Canvas> pages = new ArrayList<>();
    robot.interact(() -> {
      pages.add(Printing.page(figures, DiagramStyle.DEFAULT, measurer, DiagramExport.Options.DEFAULT, small));
      pages.add(Printing.page(figures, DiagramStyle.DEFAULT, measurer, DiagramExport.Options.DEFAULT, huge));
    });
    final Canvas normal = pages.getFirst();
    final Canvas bounded = pages.getLast();
    assertAll(
        () -> assertEquals(Math.ceil(size.width() * small * Printing.RESOLUTION), normal.getWidth(), PRECISION),
        () -> assertEquals(size.width() * small, normal.getBoundsInParent().getWidth(), PIXEL),
        () -> assertEquals(Printing.MAX_PIXELS, Math.max(bounded.getWidth(), bounded.getHeight()), 1),
        () -> assertEquals(size.width() * huge, bounded.getBoundsInParent().getWidth(), 1));
  }

}
