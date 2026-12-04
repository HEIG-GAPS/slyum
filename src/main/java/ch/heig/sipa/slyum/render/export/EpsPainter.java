package ch.heig.sipa.slyum.render.export;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.render.FontSpec;
import ch.heig.sipa.slyum.render.LineStyle;
import ch.heig.sipa.slyum.render.Painter;
import ch.heig.sipa.slyum.render.TextMeasurer;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Draws a diagram as an Encapsulated PostScript 3.0 file ({@code EPSF-3.0}), of the size of the drawing, one unit of
 * the diagram per point.
 *
 * <p><b>Algorithm</b>: the header gives the bounding box in whole points ({@code %%BoundingBox}, rounded up) and
 * exactly ({@code %%HiResBoundingBox}). The prolog defines, in a dictionary of its own, the four faces of the standard
 * family Helvetica (regular, bold, oblique, bold oblique) re-encoded in ISO Latin 1, a procedure that draws a text
 * scaled horizontally to the width given by the measurer (so that it stays in its classifier although Helvetica is not
 * the font of the screen) and a procedure that builds the path of an ellipse. The page is flipped ({@code 0 h
 * translate 1 -1 scale}) so that the coordinates of the diagram, y growing downwards, are used as they are; each text
 * is flipped back. Each operation of the {@link Painter} sets the colour, and for a line its width and dashes, before
 * it draws, so that the state of PostScript never needs to be tracked; save and restore are {@code gsave} and
 * {@code grestore}, a clip {@code rectclip}.</p>
 *
 * <p><b>Limits of PostScript</b>: it has no transparency, so a translucent colour is drawn opaque and a fully
 * transparent one is not drawn. A gradient is drawn as thin horizontal strips of one unit at most (and 256 at most),
 * each of the colour interpolated at its middle, clipped to the rectangle: the strips work with every interpreter of
 * level 2, whereas the smooth shadings need level 3. The characters outside ISO Latin 1 are replaced by {@code ?};
 * the strings are written in 7-bit ASCII, the other bytes as octal escapes.</p>
 *
 * <p><b>Preconditions</b>: the lists of points hold at least two points (lines) or three (polygons). <b>Postconditions
 * </b>: {@link #document()} returns a complete file at any time, the states still saved being restored in the text
 * returned.</p>
 *
 * <p>Not thread-safe: confined to the thread that draws.</p>
 */
public final class EpsPainter implements Painter {

  /** The name of the regular face, Helvetica re-encoded. */
  public static final String REGULAR = "/Slyum-Regular";
  /** The name of the bold face, Helvetica-Bold re-encoded. */
  public static final String BOLD = "/Slyum-Bold";
  /** The name of the italic face, Helvetica-Oblique re-encoded. */
  public static final String ITALIC = "/Slyum-Italic";
  /** The name of the bold italic face, Helvetica-BoldOblique re-encoded. */
  public static final String BOLD_ITALIC = "/Slyum-BoldItalic";
  /** The greatest number of strips of a gradient. */
  public static final int MAX_STRIPS = 256;
  /** The operator that starts a new path, followed by a space. */
  private static final String NEWPATH = "newpath ";
  /** The operator that restores the saved graphics state, on its own line. */
  private static final String GRESTORE = "grestore\n";
  /** The overlap of a strip of a gradient on the next one, so that no gap shows between them. */
  private static final double STRIP_OVERLAP = 0.5;
  /** The position of the middle of a strip, as a fraction of the strip. */
  private static final double HALF = 0.5;
  /** The last character written as it is in a string, the following ones being escaped. */
  private static final int LAST_ASCII = 0x7E;
  /** The last character of ISO Latin 1. */
  private static final int LAST_LATIN_1 = 0xFF;
  /** The prolog: the dictionary of the procedures and of the fonts, opened by the page. */
  private static final String PROLOG = """
      %%BeginProlog
      /SlyumDict 16 dict def
      SlyumDict begin
      /ReEncode { findfont dup length dict begin { 1 index /FID ne { def } { pop pop } ifelse } forall
        /Encoding ISOLatin1Encoding def currentdict end definefont pop } bind def
      /Slyum-Regular /Helvetica ReEncode
      /Slyum-Bold /Helvetica-Bold ReEncode
      /Slyum-Italic /Helvetica-Oblique ReEncode
      /Slyum-BoldItalic /Helvetica-BoldOblique ReEncode
      /ST { 1 index stringwidth pop dup 0 gt { div 1 scale } { pop pop } ifelse show } bind def
      /EL { matrix currentmatrix 5 1 roll 4 2 roll translate scale 0 0 1 0 360 arc closepath setmatrix } bind def
      end
      %%EndProlog
      """;

  /** The measure of the texts. */
  private final TextMeasurer measurer;
  /** The width of the drawing. */
  private final double width;
  /** The height of the drawing. */
  private final double height;
  /** The operations drawn. */
  private final StringBuilder body = new StringBuilder();
  /** The pens saved, the last saved first. */
  private final Deque<Pen> saved = new ArrayDeque<>();
  /** The current pen. */
  private Pen pen = Pen.INITIAL;

  /**
   * Creates an empty drawing.
   *
   * @param measurer the measure of the texts, the one used to lay the diagram out.
   * @param width the width of the drawing, in units of the diagram, not negative.
   * @param height the height of the drawing, in units of the diagram, not negative.
   *
   * @throws NullPointerException if the measurer is {@code null}.
   */
  public EpsPainter(final TextMeasurer measurer, final double width, final double height) {
    this.measurer = Objects.requireNonNull(measurer, "measurer");
    this.width = width;
    this.height = height;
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
    if (stroking()) {
      body.append(NEWPATH).append(path(points)).append("stroke\n");
    }
  }

  @Override
  public void strokePolygon(final List<Point> points) {
    if (stroking()) {
      body.append(NEWPATH).append(path(points)).append("closepath stroke\n");
    }
  }

  @Override
  public void fillPolygon(final List<Point> points) {
    if (filling()) {
      body.append(NEWPATH).append(path(points)).append("closepath fill\n");
    }
  }

  @Override
  public void strokeRectangle(final Rectangle bounds) {
    if (stroking()) {
      body.append(rectangle(bounds)).append("rectstroke\n");
    }
  }

  @Override
  public void fillRectangle(final Rectangle bounds) {
    if (filling()) {
      body.append(rectangle(bounds)).append("rectfill\n");
    }
  }

  @Override
  public void fillGradient(final Rectangle bounds, final Rgb top, final Rgb bottom) {
    final int strips = Math.clamp((long) Math.ceil(bounds.height()), 1, MAX_STRIPS);
    final double strip = bounds.height() / strips;
    body.append("gsave ").append(rectangle(bounds)).append("rectclip\n");
    for (int index = 0; index < strips; index++) {
      final double middle = (index + HALF) / strips;
      body.append(color(mix(top, bottom, middle)))
          .append(rectangle(new Rectangle(bounds.x(), bounds.y() + index * strip, bounds.width(),
                                          strip + STRIP_OVERLAP)))
          .append("rectfill\n");
    }
    body.append(GRESTORE);
  }

  @Override
  public void strokeOval(final Rectangle bounds) {
    if (stroking() && isOval(bounds)) {
      body.append(NEWPATH).append(oval(bounds)).append("stroke\n");
    }
  }

  @Override
  public void fillOval(final Rectangle bounds) {
    if (filling() && isOval(bounds)) {
      body.append(NEWPATH).append(oval(bounds)).append("fill\n");
    }
  }

  @Override
  public void fillText(final String text, final Point baseline, final FontSpec font) {
    if (text.isEmpty() || !filling()) {
      return;
    }
    body.append("gsave ").append(Decimals.format(baseline.x())).append(' ').append(Decimals.format(baseline.y()))
        .append(" translate 1 -1 scale 0 0 moveto ").append(face(font)).append(" findfont ")
        .append(Decimals.format(font.size())).append(" scalefont setfont ").append(string(text)).append(' ')
        .append(Decimals.format(measurer.width(text, font))).append(" ST grestore\n");
  }

  @Override
  public void save() {
    saved.push(pen);
    body.append("gsave\n");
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
    pen = saved.pop();
    body.append(GRESTORE);
  }

  @Override
  public void translate(final double dx, final double dy) {
    body.append(Decimals.format(dx)).append(' ').append(Decimals.format(dy)).append(" translate\n");
  }

  @Override
  public void scale(final double factor) {
    final String text = Decimals.format(factor);
    body.append(text).append(' ').append(text).append(" scale\n");
  }

  @Override
  public void clip(final Rectangle bounds) {
    body.append(rectangle(bounds)).append("rectclip\n");
  }

  /**
   * Returns the file drawn so far, the states still saved being restored.
   *
   * @return the text of the EPS file, in 7-bit ASCII.
   */
  public String document() {
    final String exactWidth = Decimals.format(width);
    final String exactHeight = Decimals.format(height);
    return "%!PS-Adobe-3.0 EPSF-3.0\n"
           + "%%Creator: Slyum\n"
           + "%%BoundingBox: 0 0 " + (long) Math.ceil(width) + ' ' + (long) Math.ceil(height) + '\n'
           + "%%HiResBoundingBox: 0 0 " + exactWidth + ' ' + exactHeight + '\n'
           + "%%LanguageLevel: 2\n"
           + "%%DocumentData: Clean7Bit\n"
           + "%%EndComments\n"
           + PROLOG
           + "SlyumDict begin\n"
           + "gsave\n"
           + "0 " + exactHeight + " translate 1 -1 scale\n"
           + "2 setlinecap 0 setlinejoin\n"
           + body
           + GRESTORE.repeat(saved.size())
           + GRESTORE
           + "end\n"
           + "showpage\n"
           + "%%EOF\n";
  }

  /**
   * Writes the file drawn so far.
   *
   * @param out the stream, left open.
   *
   * @throws IOException if the stream cannot be written.
   */
  public void write(final OutputStream out) throws IOException {
    out.write(document().getBytes(StandardCharsets.US_ASCII));
  }

  /**
   * Sets the stroke of the current pen, if it is visible.
   *
   * @return {@code false} if the colour of the lines is fully transparent: nothing is drawn.
   */
  private boolean stroking() {
    if (pen.stroke().alpha() == 0) {
      return false;
    }
    final String length = Decimals.format(pen.style().dash());
    final String dash = pen.dashed() ? (length + ' ' + length) : "";
    body.append(color(pen.stroke())).append(Decimals.format(pen.width())).append(" setlinewidth [").append(dash)
        .append("] 0 setdash ");
    return true;
  }

  /**
   * Sets the fill of the current pen, if it is visible.
   *
   * @return {@code false} if the colour of the fill is fully transparent: nothing is drawn.
   */
  private boolean filling() {
    if (pen.fill().alpha() == 0) {
      return false;
    }
    body.append(color(pen.fill()));
    return true;
  }

  /**
   * Tells whether a rectangle holds an ellipse that PostScript can draw: a flat one would make the matrix of the
   * ellipse singular.
   *
   * @param bounds the rectangle.
   *
   * @return {@code true} if the rectangle has a width and a height.
   */
  private static boolean isOval(final Rectangle bounds) {
    return bounds.width() > 0 && bounds.height() > 0;
  }

  /**
   * Returns the operation that sets a colour, its opacity ignored.
   *
   * @param color the colour.
   *
   * @return the operation, followed by a space.
   */
  private static String color(final Rgb color) {
    return channel(color.red()) + ' ' + channel(color.green()) + ' ' + channel(color.blue()) + " setrgbcolor ";
  }

  /**
   * Returns a channel of a colour between 0 and 1.
   *
   * @param value the channel, between 0 and 255.
   *
   * @return its text.
   */
  private static String channel(final int value) {
    return Decimals.format(value / (double) Rgb.MAX);
  }

  /**
   * Interpolates two colours.
   *
   * @param from the colour at 0.
   * @param to the colour at 1.
   * @param ratio the position, between 0 and 1.
   *
   * @return the colour at the position.
   */
  static Rgb mix(final Rgb from, final Rgb to, final double ratio) {
    return new Rgb(mix(from.red(), to.red(), ratio), mix(from.green(), to.green(), ratio),
                   mix(from.blue(), to.blue(), ratio), mix(from.alpha(), to.alpha(), ratio));
  }

  /**
   * Interpolates two channels.
   *
   * @param from the channel at 0.
   * @param to the channel at 1.
   * @param ratio the position, between 0 and 1.
   *
   * @return the channel at the position, rounded.
   */
  private static int mix(final int from, final int to, final double ratio) {
    return (int) Math.round(from + (to - from) * ratio);
  }

  /**
   * Returns the path through points.
   *
   * @param points the points.
   *
   * @return the operations {@code moveto} then {@code lineto}, followed by a space.
   */
  private static String path(final List<Point> points) {
    final StringBuilder path = new StringBuilder();
    String operator = " moveto ";
    for (final Point point : points) {
      path.append(Decimals.format(point.x())).append(' ').append(Decimals.format(point.y())).append(operator);
      operator = " lineto ";
    }
    return path.toString();
  }

  /**
   * Returns the operands of a rectangle.
   *
   * @param bounds the rectangle.
   *
   * @return its position and size, followed by a space.
   */
  private static String rectangle(final Rectangle bounds) {
    return Decimals.format(bounds.x()) + ' ' + Decimals.format(bounds.y()) + ' ' + Decimals.format(bounds.width())
           + ' ' + Decimals.format(bounds.height()) + ' ';
  }

  /**
   * Returns the path of the ellipse inscribed in a rectangle.
   *
   * @param bounds the rectangle, not flat.
   *
   * @return the call of the procedure of the prolog, followed by a space.
   */
  private static String oval(final Rectangle bounds) {
    final Point centre = bounds.center();
    return Decimals.format(centre.x()) + ' ' + Decimals.format(centre.y()) + ' '
           + Decimals.format(bounds.width() * HALF) + ' ' + Decimals.format(bounds.height() * HALF) + " EL ";
  }

  /**
   * Returns the face of Helvetica of a font, whatever its family: PostScript only has its standard fonts.
   *
   * @param font the font.
   *
   * @return the name of the face re-encoded by the prolog.
   */
  static String face(final FontSpec font) {
    if (font.bold()) {
      return font.italic() ? BOLD_ITALIC : BOLD;
    }
    return font.italic() ? ITALIC : REGULAR;
  }

  /**
   * Returns a string of PostScript: the parentheses and the backslashes escaped, the characters outside the printable
   * ASCII written as octal escapes of their byte in ISO Latin 1, the characters outside ISO Latin 1 replaced by
   * {@code ?}.
   *
   * @param text the text.
   *
   * @return the string, between parentheses.
   */
  static String string(final String text) {
    final StringBuilder string = new StringBuilder("(");
    text.codePoints().forEach(codePoint -> {
      if (codePoint == '(' || codePoint == ')' || codePoint == '\\') {
        string.append('\\').append((char) codePoint);
      } else if (codePoint > LAST_LATIN_1) {
        string.append('?');
      } else if (codePoint < ' ' || codePoint > LAST_ASCII) {
        string.append('\\').append(String.format(Locale.ROOT, "%03o", codePoint));
      } else {
        string.append((char) codePoint);
      }
    });
    return string.append(')').toString();
  }

}
