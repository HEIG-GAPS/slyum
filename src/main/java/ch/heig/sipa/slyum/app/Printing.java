package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.app.diagram.FxPainter;
import ch.heig.sipa.slyum.app.diagram.FxTextMeasurer;
import ch.heig.sipa.slyum.geometry.Dimension;
import ch.heig.sipa.slyum.render.export.DiagramExport;
import ch.heig.sipa.slyum.render.uml14.ClassDiagramFigures;
import ch.heig.sipa.slyum.render.uml14.DiagramStyle;
import javafx.print.PageOrientation;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.transform.Scale;
import javafx.stage.Window;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * The printing of a diagram and the page setup, as Slyum 5.x: the diagram is printed on one page, as its exports
 * (same layout and title block) but without the background colour of the diagram, the paper staying white,
 * reduced to fit the printable area of the page when it is larger, never enlarged; unless the user chose a page
 * setup, the orientation of the page follows the shape of the diagram (landscape when it is wider than high). The job
 * is named after the diagram, the name shown by the queue of the printer.
 *
 * <p><b>Algorithm</b>: the size of the export ({@link DiagramExport#size}) is compared with the printable area of the
 * page chosen in the print dialog; the scale is the smallest of 1 and of the two ratios area / diagram. The page is a
 * {@link Canvas} drawn through a {@link FxPainter} at {@value #RESOLUTION} pixels per point (288 dpi), at most
 * {@value #MAX_PIXELS} pixels in each direction, then scaled down by a transform, so that the printer receives a sharp
 * image of the diagram at its printed size.</p>
 *
 * <p>The printer of the system is reached through a supplier of jobs ({@link Dialogs.Natives#printer()}), so that the
 * tests replace it: the printers are not available in the headless tests.</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
final class Printing {

  // *******************************************************************************************************************
  // Constants
  // *******************************************************************************************************************

  /** The number of pixels of the page per point (1/72 inch) of the paper: 288 dpi. */
  public static final double RESOLUTION = 4;
  /** The largest width or height of the page, in pixels, below the size of the textures of the graphic cards. */
  public static final double MAX_PIXELS = 8192;

  // *******************************************************************************************************************
  // Inner types
  // *******************************************************************************************************************

  /**
   * The outcomes of a printing or of a page setup.
   */
  enum Outcome {

    /** The diagram was sent to the printer, or the page setup was chosen. */
    DONE,

    /** The user cancelled the dialog. */
    CANCELLED,

    /** The system has no printer. */
    NO_PRINTER,

    /** The printer refused the job. */
    FAILED

  }

  /**
   * A job of the printer of the system, reduced to what the printing of a diagram needs.
   */
  interface Job {

    /**
     * Tells whether the user chose a page setup, which the printing keeps.
     *
     * @return {@code true} if a page setup was chosen in the application.
     */
    boolean pageSetUp();

    /**
     * Names the job, the name shown by the queue of the printer.
     *
     * @param name the name, not blank.
     */
    void name(String name);

    /**
     * Sets the orientation of the page of the job, on its paper with the default margins.
     *
     * @param orientation the orientation.
     */
    void orient(PageOrientation orientation);

    /**
     * Shows the page setup dialog of the system and waits for the user; an accepted page setup is kept for the next
     * jobs.
     *
     * @param owner the owner window.
     *
     * @return {@code true} if the user accepted the page setup.
     */
    boolean showPageSetupDialog(Window owner);

    /**
     * Shows the print dialog of the system and waits for the user.
     *
     * @param owner the owner window.
     *
     * @return {@code true} if the user chose to print.
     */
    boolean showPrintDialog(Window owner);

    /**
     * Returns the size of the printable area of the page of the job.
     *
     * @return the size, in points (1/72 inch).
     */
    Dimension printableArea();

    /**
     * Prints a page.
     *
     * @param page the page, at the size of the paper in points.
     *
     * @return {@code true} if the page was printed.
     */
    boolean printPage(Node page);

    /**
     * Ends the job, sending its pages to the printer.
     *
     * @return {@code true} if the job was sent.
     */
    boolean endJob();

    /**
     * Cancels the job.
     */
    void cancelJob();

  }

  // *******************************************************************************************************************
  // Attributes
  // *******************************************************************************************************************

  /** The printer of the system: creates a job on its default printer, or nothing if the system has no printer. */
  private final Supplier<Optional<Job>> printer;

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Creates the printing.
   *
   * @param printer the printer of the system: creates a job on the default printer of the system, with the page setup
   *                chosen before, if any, or gives nothing if the system has no printer.
   */
  Printing(final Supplier<Optional<Job>> printer) {
    this.printer = printer;
  }

  // *******************************************************************************************************************
  // Printing
  // *******************************************************************************************************************

  /**
   * Shows the page setup dialog; the page setup accepted is kept for the next printings of the application.
   *
   * @param owner the owner window.
   *
   * @return {@link Outcome#DONE}, {@link Outcome#CANCELLED} or {@link Outcome#NO_PRINTER}.
   */
  Outcome pageSetup(final Window owner) {
    final Optional<Job> created = printer.get();
    if (created.isEmpty()) {
      return Outcome.NO_PRINTER;
    }
    final Job job = created.get();
    final boolean accepted = job.showPageSetupDialog(owner);
    job.cancelJob();
    return accepted ? Outcome.DONE : Outcome.CANCELLED;
  }

  /**
   * Prints a diagram on one page, after the print dialog of the system.
   *
   * @param owner the owner window.
   * @param name the name of the diagram, which names the job when it is not blank.
   * @param figures the figures of the diagram.
   * @param style the style of the diagram.
   * @param measurer the measure of the texts, a measure of JavaFX.
   * @param options the options of the page, as its exports; the background is never printed.
   *
   * @return {@link Outcome#DONE} when the page was sent, otherwise why it was not.
   */
  Outcome print(final Window owner, final String name, final ClassDiagramFigures figures, final DiagramStyle style,
                final FxTextMeasurer measurer, final DiagramExport.Options options) {
    final Optional<Job> created = printer.get();
    if (created.isEmpty()) {
      return Outcome.NO_PRINTER;
    }
    final Job job = created.get();
    if (!name.isBlank()) {
      job.name(name);
    }
    final DiagramExport.Options paper = paper(options);
    final Dimension size = DiagramExport.size(figures, style, measurer, paper);
    if (!job.pageSetUp()) {
      job.orient(orientation(size));
    }
    if (!job.showPrintDialog(owner)) {
      job.cancelJob();
      return Outcome.CANCELLED;
    }
    final Node page = page(figures, style, measurer, paper, scale(size, job.printableArea()));
    return job.printPage(page) && job.endJob() ? Outcome.DONE : Outcome.FAILED;
  }

  /**
   * Returns the options of a page printed on paper: those of the exports, without the background colour of the
   * diagram, so that the paper stays white.
   *
   * @param options the options of the exports.
   *
   * @return the same options, without background.
   */
  static DiagramExport.Options paper(final DiagramExport.Options options) {
    return new DiagramExport.Options(options.margin(), options.titleBlock(), false);
  }

  /**
   * Returns the orientation of the page that suits a diagram: landscape when it is wider than high.
   *
   * @param size the size of the diagram.
   *
   * @return the orientation.
   */
  static PageOrientation orientation(final Dimension size) {
    return size.width() > size.height() ? PageOrientation.LANDSCAPE : PageOrientation.PORTRAIT;
  }

  /**
   * Returns the scale that fits a diagram into the printable area of a page: 1 when it fits, smaller otherwise.
   *
   * @param size the size of the diagram, in units of the diagram (points).
   * @param area the printable area, in points.
   *
   * @return the scale, in ]0, 1].
   */
  static double scale(final Dimension size, final Dimension area) {
    return Math.min(1, Math.min(area.width() / size.width(), area.height() / size.height()));
  }

  /**
   * Draws the page of a diagram: a canvas at a high resolution, scaled down by a transform to the printed size.
   *
   * @param figures the figures of the diagram.
   * @param style the style of the diagram.
   * @param measurer the measure of the texts.
   * @param options the options of the page.
   * @param scale the scale of the diagram on the paper, in ]0, 1].
   *
   * @return the page, whose bounds are the printed size of the diagram, in points.
   */
  static Canvas page(final ClassDiagramFigures figures, final DiagramStyle style, final FxTextMeasurer measurer,
                     final DiagramExport.Options options, final double scale) {
    final Dimension size = DiagramExport.size(figures, style, measurer, options);
    final double printed = Math.max(size.width(), size.height()) * scale;
    final double resolution = Math.min(RESOLUTION, MAX_PIXELS / printed);
    final Canvas canvas = new Canvas(Math.ceil(size.width() * scale * resolution),
                                     Math.ceil(size.height() * scale * resolution));
    final FxPainter painter = new FxPainter(canvas.getGraphicsContext2D(), measurer);
    painter.scale(scale * resolution);
    DiagramExport.paint(painter, figures, style, options);
    canvas.getTransforms().add(new Scale(1 / resolution, 1 / resolution, 0, 0));
    return canvas;
  }

}
