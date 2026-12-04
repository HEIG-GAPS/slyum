package ch.heig.sipa.slyum.render.export;

import ch.heig.sipa.slyum.geometry.Dimension;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.render.Painter;
import ch.heig.sipa.slyum.render.TextMeasurer;
import ch.heig.sipa.slyum.render.uml14.ClassDiagramFigures;
import ch.heig.sipa.slyum.render.uml14.DiagramStyle;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Exports a class diagram: a vector document (SVG, EPS, PDF) or, from the pixels drawn by the application, a PNG or
 * JPEG picture, of the drawing surrounded by a margin, with a title block at the bottom right if asked.
 *
 * <p><b>Algorithm</b>: the page is laid out ({@link ExportLayout}) from the bounds of the figures, then drawn on the
 * surface of the format with the top left corner of the page at the origin: the background of the diagram if asked,
 * the figures, then the frame of the page and the title block. The same
 * {@link #paint(Painter, ClassDiagramFigures, DiagramStyle, Options)} serves the application to draw the page on a
 * canvas of the size given by {@link #size(ClassDiagramFigures, DiagramStyle, TextMeasurer, Options)} before taking
 * its pixels for a PNG or JPEG picture.</p>
 *
 * <p>A file is written atomically (AGENTS.md §5): into a temporary file of the same folder, then moved over the file
 * chosen, so that a failure leaves the previous file as it was.</p>
 *
 * <p>Stateless, safe for concurrent use; the figures are immutable once laid out.</p>
 */
public final class DiagramExport {

  /** The margin around the drawing, as Slyum 5.x. */
  public static final double MARGIN = 20;

  /**
   * The vector formats of the exports.
   */
  public enum Format {

    /** Scalable Vector Graphics 1.1. */
    SVG,

    /** Encapsulated PostScript 3.0. */
    EPS,

    /** Portable Document Format, one page. */
    PDF;

    /**
     * Returns the usual extension of the files of this format.
     *
     * @return the extension, in lower case, without dot.
     */
    public String extension() {
      return name().toLowerCase(Locale.ROOT);
    }

  }

  /**
   * A field of the title block: its label and its value, both already localized by the caller.
   *
   * @param label the label, e.g. "Project".
   * @param value the value, possibly empty or of several lines.
   */
  public record Field(String label, String value) {

    /**
     * Checks the field.
     *
     * @param label the label.
     * @param value the value.
     *
     * @throws NullPointerException if the label or the value is {@code null}.
     */
    public Field {
      Objects.requireNonNull(label, "label");
      Objects.requireNonNull(value, "value");
    }

  }

  /**
   * The title block of an export, at the bottom right of the page, as on a technical drawing.
   *
   * @param fields the fields, in order from the top; none for no title block.
   */
  public record TitleBlock(List<Field> fields) {

    /** No title block. */
    public static final TitleBlock NONE = new TitleBlock(List.of());

    /**
     * Copies the fields.
     *
     * @param fields the fields.
     *
     * @throws NullPointerException if the list or a field is {@code null}.
     */
    public TitleBlock {
      fields = List.copyOf(fields);
    }

  }

  /**
   * The options of an export.
   *
   * @param margin the margin around the drawing, in units of the diagram, not negative.
   * @param titleBlock the title block, {@link TitleBlock#NONE} for none.
   * @param background {@code true} to fill the page with the background colour of the diagram, {@code false} to leave
   *     it transparent as Slyum 5.x did.
   */
  public record Options(double margin, TitleBlock titleBlock, boolean background) {

    /** The options by default: the margin of Slyum 5.x, no title block, no background. */
    public static final Options DEFAULT = new Options(MARGIN, TitleBlock.NONE, false);

    /**
     * Checks the options.
     *
     * @param margin the margin.
     * @param titleBlock the title block.
     * @param background {@code true} to fill the background.
     *
     * @throws IllegalArgumentException if the margin is negative or not finite.
     * @throws NullPointerException if the title block is {@code null}.
     */
    public Options {
      if (margin < 0 || !Double.isFinite(margin)) {
        throw new IllegalArgumentException("The margin must be positive or zero, and finite.");
      }
      Objects.requireNonNull(titleBlock, "titleBlock");
    }

  }

  /**
   * Writes the content of a file.
   */
  @FunctionalInterface
  interface Content {

    /**
     * Writes the content.
     *
     * @param out the stream of the file, closed by the caller.
     *
     * @throws IOException if the content cannot be written.
     */
    void writeTo(OutputStream out) throws IOException;

  }

  /**
   * Moves a file, as {@link Files#move(Path, Path, CopyOption...)}.
   */
  @FunctionalInterface
  interface Mover {

    /**
     * Moves a file.
     *
     * @param source the file moved.
     * @param target the file created or replaced.
     * @param options the options of the move.
     *
     * @throws IOException if the file cannot be moved, {@link AtomicMoveNotSupportedException} if an atomic move was
     *     asked and the file system cannot do it.
     */
    void move(Path source, Path target, CopyOption... options) throws IOException;

  }

  /**
   * Prevents the instantiation of this utility class.
   */
  private DiagramExport() {
  }

  /**
   * Returns the size of the page of an export.
   *
   * @param figures the figures of the diagram.
   * @param style the style of the diagram.
   * @param measurer the measure of the texts.
   * @param options the options of the export.
   *
   * @return the size of the page, in units of the diagram, at least one unit in each direction.
   */
  public static Dimension size(final ClassDiagramFigures figures, final DiagramStyle style,
                               final TextMeasurer measurer, final Options options) {
    return new ExportLayout(figures, style, measurer, options).page().size();
  }

  /**
   * Draws the page of an export on a surface, its top left corner at the origin.
   *
   * @param painter the surface, whose measurer lays the page out.
   * @param figures the figures of the diagram.
   * @param style the style of the diagram.
   * @param options the options of the export.
   */
  public static void paint(final Painter painter, final ClassDiagramFigures figures, final DiagramStyle style,
                           final Options options) {
    new ExportLayout(figures, style, painter.measurer(), options).paint(painter, figures, style);
  }

  /**
   * Writes the export of a diagram into a stream.
   *
   * @param format the format.
   * @param figures the figures of the diagram.
   * @param style the style of the diagram.
   * @param measurer the measure of the texts, the one used to lay the figures out.
   * @param options the options of the export.
   * @param out the stream, left open.
   *
   * @throws IOException if the document cannot be written.
   */
  public static void write(final Format format, final ClassDiagramFigures figures, final DiagramStyle style,
                           final TextMeasurer measurer, final Options options, final OutputStream out)
      throws IOException {
    final ExportLayout layout = new ExportLayout(figures, style, measurer, options);
    final Rectangle page = layout.page();
    final Content content = switch (format) {
      case SVG -> stream -> writeSvg(layout, figures, style, measurer, page, stream);
      case EPS -> stream -> writeEps(layout, figures, style, measurer, page, stream);
      case PDF -> stream -> writePdf(layout, figures, style, measurer, page, stream);
    };
    content.writeTo(out);
  }

  /**
   * Draws the page of an export on an SVG surface, then writes the document.
   *
   * @param layout the layout of the page.
   * @param figures the figures of the diagram.
   * @param style the style of the diagram.
   * @param measurer the measure of the texts, the one used to lay the page out.
   * @param page the page, its size giving the size of the document.
   * @param stream the stream, left open.
   *
   * @throws IOException if the document cannot be written.
   */
  private static void writeSvg(final ExportLayout layout, final ClassDiagramFigures figures, final DiagramStyle style,
                               final TextMeasurer measurer, final Rectangle page, final OutputStream stream)
      throws IOException {
    final SvgPainter painter = new SvgPainter(measurer, page.width(), page.height());
    layout.paint(painter, figures, style);
    painter.write(stream);
  }

  /**
   * Draws the page of an export on an EPS surface, then writes the document.
   *
   * @param layout the layout of the page.
   * @param figures the figures of the diagram.
   * @param style the style of the diagram.
   * @param measurer the measure of the texts, the one used to lay the page out.
   * @param page the page, its size giving the size of the document.
   * @param stream the stream, left open.
   *
   * @throws IOException if the document cannot be written.
   */
  private static void writeEps(final ExportLayout layout, final ClassDiagramFigures figures, final DiagramStyle style,
                               final TextMeasurer measurer, final Rectangle page, final OutputStream stream)
      throws IOException {
    final EpsPainter painter = new EpsPainter(measurer, page.width(), page.height());
    layout.paint(painter, figures, style);
    painter.write(stream);
  }

  /**
   * Draws the page of an export on a PDF surface, then writes the document and releases the surface.
   *
   * @param layout the layout of the page.
   * @param figures the figures of the diagram.
   * @param style the style of the diagram.
   * @param measurer the measure of the texts, the one used to lay the page out.
   * @param page the page, its size giving the size of the document.
   * @param stream the stream, left open.
   *
   * @throws IOException if the document cannot be written.
   */
  private static void writePdf(final ExportLayout layout, final ClassDiagramFigures figures, final DiagramStyle style,
                               final TextMeasurer measurer, final Rectangle page, final OutputStream stream)
      throws IOException {
    try (PdfPainter painter = new PdfPainter(measurer, page.width(), page.height())) {
      layout.paint(painter, figures, style);
      painter.write(stream);
    }
  }

  /**
   * Saves the export of a diagram into a file, atomically.
   *
   * @param format the format.
   * @param figures the figures of the diagram.
   * @param style the style of the diagram.
   * @param measurer the measure of the texts, the one used to lay the figures out.
   * @param options the options of the export.
   * @param file the file, created or replaced.
   *
   * @throws IOException if the file cannot be written; the previous file, if any, is then unchanged.
   */
  public static void save(final Format format, final ClassDiagramFigures figures, final DiagramStyle style,
                          final TextMeasurer measurer, final Options options, final Path file) throws IOException {
    save(file, out -> write(format, figures, style, measurer, options, out), Files::move);
  }

  /**
   * Saves a picture as a PNG file, atomically.
   *
   * @param argb the pixels, {@code width × height} values {@code 0xAARRGGBB}, row by row from the top left.
   * @param width the width of the picture, in pixels, positive.
   * @param height the height of the picture, in pixels, positive.
   * @param dpi the resolution, in dots per inch, positive and finite.
   * @param file the file, created or replaced.
   *
   * @throws IOException if the file cannot be written; the previous file, if any, is then unchanged.
   * @throws IllegalArgumentException if the picture is invalid, as {@link PngEncoder#encode(int[], int, int, double)};
   *     no file is then written.
   */
  public static void savePng(final int[] argb, final int width, final int height, final double dpi,
                             final Path file) throws IOException {
    final byte[] png = PngEncoder.encode(argb, width, height, dpi);
    save(file, out -> out.write(png), Files::move);
  }

  /**
   * Saves a picture as a JPEG file, atomically: JPEG has no transparency, so the picture is composed over white.
   *
   * @param argb the pixels, {@code width × height} values {@code 0xAARRGGBB}, row by row from the top left.
   * @param width the width of the picture, in pixels, from 1 to {@value JpegEncoder#MAX_SIZE}.
   * @param height the height of the picture, in pixels, from 1 to {@value JpegEncoder#MAX_SIZE}.
   * @param dpi the resolution, in dots per inch, positive and finite.
   * @param file the file, created or replaced.
   *
   * @throws IOException if the file cannot be written; the previous file, if any, is then unchanged.
   * @throws IllegalArgumentException if the picture is invalid, as
   *     {@link JpegEncoder#encode(int[], int, int, double)}; no file is then written.
   */
  public static void saveJpeg(final int[] argb, final int width, final int height, final double dpi,
                              final Path file) throws IOException {
    final byte[] jpeg = JpegEncoder.encode(argb, width, height, dpi);
    save(file, out -> out.write(jpeg), Files::move);
  }

  /**
   * Saves a content into a file, atomically: into a temporary file of the same folder, then moved over the file, by an
   * atomic move when the file system allows it, by a plain move otherwise.
   *
   * @param file the file, created or replaced.
   * @param content the content.
   * @param mover the move of the files.
   *
   * @throws IOException if the file cannot be written; the previous file, if any, is then unchanged and the temporary
   *     file deleted.
   */
  static void save(final Path file, final Content content, final Mover mover) throws IOException {
    final Path folder = file.toAbsolutePath().getParent();
    final Path temporary = Files.createTempFile(folder, ".slyum-", ".tmp");
    try {
      try (OutputStream out = Files.newOutputStream(temporary)) {
        content.writeTo(out);
      }
      try {
        mover.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
      } catch (AtomicMoveNotSupportedException _) {
        mover.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
      }
    } finally {
      Files.deleteIfExists(temporary);
    }
  }

}
