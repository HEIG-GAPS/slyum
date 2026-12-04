package ch.heig.sipa.slyum.render.export;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.render.FontSpec;
import ch.heig.sipa.slyum.render.LineStyle;
import ch.heig.sipa.slyum.render.Painter;
import ch.heig.sipa.slyum.render.TextMeasurer;
import org.apache.pdfbox.cos.COSArray;
import org.apache.pdfbox.cos.COSBoolean;
import org.apache.pdfbox.cos.COSDictionary;
import org.apache.pdfbox.cos.COSFloat;
import org.apache.pdfbox.cos.COSInteger;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.common.function.PDFunctionType2;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.graphics.color.PDDeviceRGB;
import org.apache.pdfbox.pdmodel.graphics.shading.PDShading;
import org.apache.pdfbox.pdmodel.graphics.shading.PDShadingType2;
import org.apache.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;
import org.apache.pdfbox.pdmodel.graphics.state.RenderingMode;
import org.apache.pdfbox.util.Matrix;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Draws a diagram as a PDF document of one page, of the size of the drawing, one unit of the diagram per point, with
 * PDFBox.
 *
 * <p><b>Algorithm</b>: the page is flipped by its first transform ({@code 1 0 0 -1 0 h cm}) so that the coordinates of
 * the diagram, y growing downwards, are used as they are; each text is flipped back by its text matrix. Each operation
 * of the {@link Painter} sets the colour, its opacity (an extended graphics state, shared by the operations of the
 * same opacity) and for a line its width and dashes, before it draws, so that the state of PDF never needs to be
 * tracked; save and restore are {@code q} and {@code Q}. A gradient is an axial shading, clipped to its rectangle,
 * drawn with the opacity of its top colour.</p>
 *
 * <p><b>Texts</b>: the font bundled with the application, Ubuntu regular ({@link #FONT_RESOURCE}, Ubuntu Font Licence
 * 1.0), is embedded as a subset of the glyphs used, whatever the family asked: a PDF document then looks the same on
 * every system. Only the regular face is bundled, so a bold text is simulated by filling and stroking its glyphs, an
 * italic text by slanting its text matrix. Each text is scaled horizontally to the width given by the measurer, so that
 * it stays in its classifier. The characters the font has no glyph for are replaced by {@code ?}.</p>
 *
 * <p><b>Life cycle</b>: create, draw, {@link #write(OutputStream)} once, {@link #close()}. An error of PDFBox while
 * drawing is thrown as an {@link UncheckedIOException}, since the operations of {@link Painter} declare no exception.
 * </p>
 *
 * <p>Not thread-safe: confined to the thread that draws.</p>
 */
public final class PdfPainter implements Painter, AutoCloseable {

  /** The resource of the font embedded: Ubuntu regular, under the Ubuntu Font Licence 1.0 ({@code UFL.txt}). */
  public static final String FONT_RESOURCE = "/ch/heig/sipa/slyum/render/fonts/Ubuntu-R.ttf";
  /** The slant of a simulated italic: the horizontal shift of a glyph per unit of height, as the usual 12 degrees. */
  private static final float ITALIC_SLANT = 0.21F;
  /** The width of the outline of a simulated bold, as a fraction of the size of the font. */
  private static final float BOLD_STROKE = 0.03F;
  /** The text that replaces a character without glyph. */
  private static final String REPLACEMENT = "?";
  /** The scale of the widths of the glyphs of PDF: thousandths of the size of the font. */
  private static final float GLYPH_UNITS = 1000;
  /** The horizontal scaling of PDF that keeps the width of the glyphs, in percent. */
  private static final float FULL_SCALING = 100;
  /** The smallest natural width of a text, so that the horizontal scaling stays finite. */
  private static final float MIN_WIDTH = 1e-3F;
  /** The line cap of PDF that projects the lines by half their width: the square cap of the canvas. */
  private static final int SQUARE_CAP = 2;
  /** The type of PDF function that interpolates exponentially between two colours. */
  private static final int EXPONENTIAL_FUNCTION = 2;
  /** The factor of the half of a size. */
  private static final double HALF = 0.5;
  /** The factor of the control points of the four cubic curves that approximate an ellipse. */
  private static final double KAPPA = 0.5522847498;

  /**
   * An operation of PDFBox on the content of the page.
   */
  @FunctionalInterface
  interface Operation {

    /**
     * Runs the operation.
     *
     * @throws IOException if PDFBox cannot write the content.
     */
    void run() throws IOException;

  }

  /** The measure of the texts. */
  private final TextMeasurer measurer;
  /** The document. */
  private final PDDocument document;
  /** The font embedded. */
  private final PDType0Font embedded;
  /** The content of the page. */
  private final PDPageContentStream content;
  /** The extended graphics states of the opacities used, by alpha. */
  private final Map<Integer, PDExtendedGraphicsState> opacities = new HashMap<>();
  /** Whether each character of the texts has a glyph in the font. */
  private final Map<Integer, Boolean> glyphs = new HashMap<>();
  /** The pens saved, the last saved first. */
  private final Deque<Pen> saved = new ArrayDeque<>();
  /** The current pen. */
  private Pen pen = Pen.INITIAL;

  /**
   * Creates a document of one empty page.
   *
   * @param measurer the measure of the texts, the one used to lay the diagram out.
   * @param width the width of the page, in units of the diagram, positive.
   * @param height the height of the page, in units of the diagram, positive.
   *
   * @throws IOException if the font cannot be read or the page cannot be started.
   * @throws NullPointerException if the measurer is {@code null}.
   */
  public PdfPainter(final TextMeasurer measurer, final double width, final double height) throws IOException {
    this.measurer = Objects.requireNonNull(measurer, "measurer");
    document = new PDDocument();
    final PDPage page = new PDPage(new PDRectangle((float) width, (float) height));
    document.addPage(page);
    try (InputStream in = Objects.requireNonNull(PdfPainter.class.getResourceAsStream(FONT_RESOURCE),
                                                 FONT_RESOURCE)) {
      embedded = PDType0Font.load(document, in, true);
    }
    content = new PDPageContentStream(document, page);
    content.transform(new Matrix(1, 0, 0, -1, 0, (float) height));
    content.setLineCapStyle(SQUARE_CAP);
    content.setLineJoinStyle(0);
  }

  @Override
  public TextMeasurer measurer() {
    return measurer;
  }

  @Override
  public void setStroke(final Rgb color, final double lineWidth, final LineStyle style) {
    pen = pen.withStroke(color, lineWidth, style);
  }

  @Override
  public void setFill(final Rgb color) {
    pen = pen.withFill(color);
  }

  @Override
  public void strokePolyline(final List<Point> points) {
    run(() -> {
      stroking();
      path(points);
      content.stroke();
    });
  }

  @Override
  public void strokePolygon(final List<Point> points) {
    run(() -> {
      stroking();
      path(points);
      content.closePath();
      content.stroke();
    });
  }

  @Override
  public void fillPolygon(final List<Point> points) {
    run(() -> {
      filling(pen.fill());
      path(points);
      content.closePath();
      content.fill();
    });
  }

  @Override
  public void strokeRectangle(final Rectangle bounds) {
    run(() -> {
      stroking();
      rectangle(bounds);
      content.stroke();
    });
  }

  @Override
  public void fillRectangle(final Rectangle bounds) {
    run(() -> {
      filling(pen.fill());
      rectangle(bounds);
      content.fill();
    });
  }

  @Override
  public void fillGradient(final Rectangle bounds, final Rgb top, final Rgb bottom) {
    run(() -> {
      content.saveGraphicsState();
      content.setGraphicsStateParameters(opacity(top.alpha()));
      rectangle(bounds);
      content.clip();
      content.shadingFill(shading(bounds, top, bottom));
      content.restoreGraphicsState();
    });
  }

  @Override
  public void strokeOval(final Rectangle bounds) {
    run(() -> {
      stroking();
      oval(bounds);
      content.stroke();
    });
  }

  @Override
  public void fillOval(final Rectangle bounds) {
    run(() -> {
      filling(pen.fill());
      oval(bounds);
      content.fill();
    });
  }

  @Override
  public void fillText(final String text, final Point baseline, final FontSpec font) {
    if (text.isEmpty()) {
      return;
    }
    run(() -> {
      final String shown = supported(text);
      final float size = (float) font.size();
      final float natural = Math.max(times(divide(embedded.getStringWidth(shown), GLYPH_UNITS), size), MIN_WIDTH);
      filling(pen.fill());
      content.setStrokingColor(red(pen.fill()), green(pen.fill()), blue(pen.fill()));
      content.setLineWidth(times(size, BOLD_STROKE));
      content.beginText();
      content.setFont(embedded, size);
      content.setRenderingMode(font.bold() ? RenderingMode.FILL_STROKE : RenderingMode.FILL);
      content.setHorizontalScaling(times(divide((float) measurer.width(text, font), natural), FULL_SCALING));
      content.setTextMatrix(new Matrix(1, 0, font.italic() ? ITALIC_SLANT : 0, -1, (float) baseline.x(),
                                       (float) baseline.y()));
      content.showText(shown);
      content.endText();
    });
  }

  @Override
  public void save() {
    run(content::saveGraphicsState);
    saved.push(pen);
  }

  /**
   * {@inheritDoc}
   *
   * @throws IllegalStateException if no state is saved.
   */
  @Override
  public void restore() {
    if (saved.isEmpty()) {
      throw new IllegalStateException("No state saved.");
    }
    run(content::restoreGraphicsState);
    pen = saved.pop();
  }

  @Override
  public void translate(final double dx, final double dy) {
    run(() -> content.transform(Matrix.getTranslateInstance((float) dx, (float) dy)));
  }

  @Override
  public void scale(final double factor) {
    run(() -> content.transform(Matrix.getScaleInstance((float) factor, (float) factor)));
  }

  @Override
  public void clip(final Rectangle bounds) {
    run(() -> {
      rectangle(bounds);
      content.clip();
    });
  }

  /**
   * Ends the page and writes the document, its font reduced to the glyphs used. Nothing can be drawn afterwards.
   *
   * @param out the stream, left open.
   *
   * @throws IOException if the document cannot be written.
   */
  public void write(final OutputStream out) throws IOException {
    for (int index = saved.size(); index > 0; index--) {
      content.restoreGraphicsState();
    }
    content.close();
    document.save(out);
  }

  /**
   * Releases the document.
   *
   * @throws IOException if the document cannot be closed.
   */
  @Override
  public void close() throws IOException {
    document.close();
  }

  /**
   * Runs an operation of PDFBox, its error thrown unchecked.
   *
   * @param operation the operation.
   *
   * @throws UncheckedIOException if PDFBox cannot write the content.
   */
  static void run(final Operation operation) {
    try {
      operation.run();
    } catch (final IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  /**
   * Sets the stroke of the current pen: colour, opacity, width and dashes.
   *
   * @throws IOException if the content cannot be written.
   */
  private void stroking() throws IOException {
    final Rgb color = pen.stroke();
    content.setGraphicsStateParameters(opacity(color.alpha()));
    content.setStrokingColor(red(color), green(color), blue(color));
    content.setLineWidth((float) pen.width());
    final float dash = (float) pen.style().dash();
    content.setLineDashPattern(pen.dashed() ? new float[] {dash, dash} : new float[0], 0);
  }

  /**
   * Sets the colour and the opacity of the shapes filled and of the texts.
   *
   * @param color the colour.
   *
   * @throws IOException if the content cannot be written.
   */
  private void filling(final Rgb color) throws IOException {
    content.setGraphicsStateParameters(opacity(color.alpha()));
    content.setNonStrokingColor(red(color), green(color), blue(color));
  }

  /**
   * Returns the extended graphics state of an opacity, created once per document.
   *
   * @param alpha the opacity, between 0 and 255.
   *
   * @return the state, setting the opacity of the lines and of the fills.
   */
  private PDExtendedGraphicsState opacity(final int alpha) {
    return opacities.computeIfAbsent(alpha, key -> {
      final PDExtendedGraphicsState state = new PDExtendedGraphicsState();
      final float value = (float) (key / (double) Rgb.MAX);
      state.setStrokingAlphaConstant(value);
      state.setNonStrokingAlphaConstant(value);
      return state;
    });
  }

  /**
   * Returns the axial shading of a vertical gradient.
   *
   * @param bounds the rectangle of the gradient.
   * @param top the colour of its top side.
   * @param bottom the colour of its bottom side.
   *
   * @return the shading, in the coordinates of the diagram.
   */
  private static PDShading shading(final Rectangle bounds, final Rgb top, final Rgb bottom) {
    final COSDictionary function = new COSDictionary();
    function.setInt(COSName.FUNCTION_TYPE, EXPONENTIAL_FUNCTION);
    function.setItem(COSName.DOMAIN, numbers(0, 1));
    function.setItem(COSName.C0, numbers(red(top), green(top), blue(top)));
    function.setItem(COSName.C1, numbers(red(bottom), green(bottom), blue(bottom)));
    function.setItem(COSName.N, COSInteger.ONE);
    final PDShadingType2 shading = new PDShadingType2(new COSDictionary());
    shading.setShadingType(PDShading.SHADING_TYPE2);
    shading.setColorSpace(PDDeviceRGB.INSTANCE);
    shading.setCoords(numbers((float) bounds.x(), (float) bounds.y(), (float) bounds.x(), (float) bounds.maxY()));
    shading.setFunction(new PDFunctionType2(function));
    final COSArray extend = new COSArray();
    extend.add(COSBoolean.TRUE);
    extend.add(COSBoolean.TRUE);
    shading.setExtend(extend);
    return shading;
  }

  /**
   * Returns an array of numbers of PDF.
   *
   * @param values the numbers.
   *
   * @return the array.
   */
  private static COSArray numbers(final float... values) {
    final COSArray array = new COSArray();
    for (final float value : values) {
      array.add(new COSFloat(value));
    }
    return array;
  }

  /**
   * Adds the path through points.
   *
   * @param points the points, at least one.
   *
   * @throws IOException if the content cannot be written.
   */
  private void path(final List<Point> points) throws IOException {
    final Point first = points.getFirst();
    content.moveTo((float) first.x(), (float) first.y());
    for (final Point point : points.subList(1, points.size())) {
      content.lineTo((float) point.x(), (float) point.y());
    }
  }

  /**
   * Adds a rectangle to the path.
   *
   * @param bounds the rectangle.
   *
   * @throws IOException if the content cannot be written.
   */
  private void rectangle(final Rectangle bounds) throws IOException {
    content.addRect((float) bounds.x(), (float) bounds.y(), (float) bounds.width(), (float) bounds.height());
  }

  /**
   * Adds the ellipse inscribed in a rectangle to the path: four cubic curves, one per quarter.
   *
   * @param bounds the rectangle.
   *
   * @throws IOException if the content cannot be written.
   */
  private void oval(final Rectangle bounds) throws IOException {
    final Point c = bounds.center();
    final double rx = bounds.width() * HALF;
    final double ry = bounds.height() * HALF;
    final double kx = rx * KAPPA;
    final double ky = ry * KAPPA;
    content.moveTo((float) (c.x() + rx), (float) c.y());
    curve(c.x() + rx, c.y() + ky, c.x() + kx, c.y() + ry, c.x(), c.y() + ry);
    curve(c.x() - kx, c.y() + ry, c.x() - rx, c.y() + ky, c.x() - rx, c.y());
    curve(c.x() - rx, c.y() - ky, c.x() - kx, c.y() - ry, c.x(), c.y() - ry);
    curve(c.x() + kx, c.y() - ry, c.x() + rx, c.y() - ky, c.x() + rx, c.y());
    content.closePath();
  }

  /**
   * Adds a cubic curve to the path.
   *
   * @param x1 the abscissa of the first control point.
   * @param y1 the ordinate of the first control point.
   * @param x2 the abscissa of the second control point.
   * @param y2 the ordinate of the second control point.
   * @param x3 the abscissa of the end.
   * @param y3 the ordinate of the end.
   *
   * @throws IOException if the content cannot be written.
   */
  private void curve(final double x1, final double y1, final double x2, final double y2, final double x3,
                     final double y3) throws IOException {
    content.curveTo((float) x1, (float) y1, (float) x2, (float) y2, (float) x3, (float) y3);
  }

  /**
   * Returns a text whose characters without glyph in the font are replaced by {@code ?}.
   *
   * @param text the text.
   *
   * @return the text the font can show.
   */
  private String supported(final String text) {
    final StringBuilder shown = new StringBuilder(text.length());
    text.codePoints().forEach(codePoint -> shown.append(hasGlyph(codePoint) ? Character.toString(codePoint)
                                                                            : REPLACEMENT));
    return shown.toString();
  }

  /**
   * Tells whether the font has a glyph for a character, the answer being kept for the next texts.
   *
   * @param codePoint the character.
   *
   * @return {@code true} if the character can be shown.
   */
  private boolean hasGlyph(final int codePoint) {
    return glyphs.computeIfAbsent(codePoint, key -> embedded.getCmapLookup().getGlyphId(key) != 0);
  }

  /**
   * Returns the red channel of a colour, between 0 and 1.
   *
   * @param color the colour.
   *
   * @return the channel.
   */
  private static float red(final Rgb color) {
    return (float) (color.red() / (double) Rgb.MAX);
  }

  /**
   * Returns the green channel of a colour, between 0 and 1.
   *
   * @param color the colour.
   *
   * @return the channel.
   */
  private static float green(final Rgb color) {
    return (float) (color.green() / (double) Rgb.MAX);
  }

  /**
   * Returns the blue channel of a colour, between 0 and 1.
   *
   * @param color the colour.
   *
   * @return the channel.
   */
  private static float blue(final Rgb color) {
    return (float) (color.blue() / (double) Rgb.MAX);
  }

  /**
   * Multiplies two numbers of PDF: the product is computed in {@code double}, then rounded once to {@code float}, which
   * gives exactly the product in {@code float} (a {@code double} holds more than twice the precision of a
   * {@code float}), so that the document is the same as with an arithmetic on {@code float}.
   *
   * @param a the first factor.
   * @param b the second factor.
   *
   * @return the product, rounded to the nearest {@code float}.
   */
  private static float times(final float a, final float b) {
    return (float) ((double) a * b);
  }

  /**
   * Divides two numbers of PDF: the quotient is computed in {@code double}, then rounded once to {@code float}, which
   * gives exactly the quotient in {@code float}, as {@link #times(float, float)} does for a product.
   *
   * @param a the dividend.
   * @param b the divisor.
   *
   * @return the quotient, rounded to the nearest {@code float}.
   */
  private static float divide(final float a, final float b) {
    return (float) ((double) a / b);
  }

}
