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
import java.util.Objects;

/**
 * Draws a diagram as an SVG 1.1 document, of the size of the drawing, in the units of the diagram (one unit per
 * pixel of SVG).
 *
 * <p><b>Algorithm</b>: each operation of the {@link Painter} appends one element to the body of the document, with
 * the current stroke or fill as presentation attributes (colour, opacity when the colour is translucent, width,
 * dashes). A gradient and a clip add a {@code linearGradient} or a {@code clipPath} to the definitions, referenced by
 * an identifier. A translation, a scale and a clip open a group ({@code <g transform>}, {@code <g clip-path>}); a
 * restore closes the groups opened since the matching save, so that the nesting of the groups follows the stack of the
 * states. The texts keep their spaces ({@code xml:space="preserve"}) and are fitted to the width given by the
 * measurer ({@code textLength}), so that they stay in their classifiers whatever the font of the viewer. Every text and
 * attribute is escaped; the characters that XML 1.0 forbids are replaced by {@code ?}.</p>
 *
 * <p><b>Preconditions</b>: the lists of points hold at least two points (lines) or three (polygons), as the contract
 * of {@link Painter}. <b>Postconditions</b>: {@link #document()} returns a well-formed document at any time, the groups
 * still open being closed in the text returned.</p>
 *
 * <p>Not thread-safe: confined to the thread that draws.</p>
 */
public final class SvgPainter implements Painter {

  /** The prefix of the identifiers of the definitions, unlikely to collide when the document is embedded. */
  private static final String ID_PREFIX = "slyum-";
  /** The text that replaces a character forbidden in XML. */
  private static final String REPLACEMENT = "?";
  /** The first character allowed by XML 1.0 after the controls. */
  private static final int FIRST_PRINTABLE = 0x20;
  /** The last character allowed by XML 1.0 before the surrogates. */
  private static final int LAST_BEFORE_SURROGATES = 0xD7FF;
  /** The first character allowed by XML 1.0 after the surrogates. */
  private static final int FIRST_AFTER_SURROGATES = 0xE000;
  /** The last character allowed by XML 1.0 in the basic multilingual plane. */
  private static final int LAST_IN_PLANE = 0xFFFD;
  /** The first supplementary character, allowed by XML 1.0. */
  private static final int FIRST_SUPPLEMENTARY = 0x10000;
  /** The factor of the half of a size. */
  private static final double HALF = 0.5;

  /** The measure of the texts. */
  private final TextMeasurer measurer;
  /** The width of the document. */
  private final double width;
  /** The height of the document. */
  private final double height;
  /** The definitions: gradients and clips. */
  private final StringBuilder definitions = new StringBuilder();
  /** The elements drawn. */
  private final StringBuilder body = new StringBuilder();
  /** The pens saved, the last saved first. */
  private final Deque<Pen> savedPens = new ArrayDeque<>();
  /** The numbers of groups open at each save, the last saved first. */
  private final Deque<Integer> savedGroups = new ArrayDeque<>();
  /** The current pen. */
  private Pen pen = Pen.INITIAL;
  /** The number of groups opened since the last save. */
  private int groups;
  /** The number of the next definition. */
  private int nextId;

  /**
   * Creates an empty document.
   *
   * @param measurer the measure of the texts, the one used to lay the diagram out.
   * @param width the width of the document, in units of the diagram, not negative.
   * @param height the height of the document, in units of the diagram, not negative.
   *
   * @throws NullPointerException if the measurer is {@code null}.
   */
  public SvgPainter(final TextMeasurer measurer, final double width, final double height) {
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
    body.append("<polyline points=\"").append(points(points)).append('"').append(strokeAttributes()).append("/>\n");
  }

  @Override
  public void strokePolygon(final List<Point> points) {
    body.append("<polygon points=\"").append(points(points)).append('"').append(strokeAttributes()).append("/>\n");
  }

  @Override
  public void fillPolygon(final List<Point> points) {
    body.append("<polygon points=\"").append(points(points)).append('"').append(fillAttributes(pen.fill()))
        .append("/>\n");
  }

  @Override
  public void strokeRectangle(final Rectangle bounds) {
    body.append(rectangle(bounds)).append(strokeAttributes()).append("/>\n");
  }

  @Override
  public void fillRectangle(final Rectangle bounds) {
    body.append(rectangle(bounds)).append(fillAttributes(pen.fill())).append("/>\n");
  }

  @Override
  public void fillGradient(final Rectangle bounds, final Rgb top, final Rgb bottom) {
    final String id = ID_PREFIX + "gradient-" + newId();
    definitions.append("<linearGradient id=\"").append(id).append("\" x1=\"0\" y1=\"0\" x2=\"0\" y2=\"1\">")
               .append(stop("0", top)).append(stop("1", bottom)).append("</linearGradient>\n");
    body.append(rectangle(bounds)).append(" fill=\"url(#").append(id).append(")\"/>\n");
  }

  @Override
  public void strokeOval(final Rectangle bounds) {
    body.append(ellipse(bounds)).append(strokeAttributes()).append("/>\n");
  }

  @Override
  public void fillOval(final Rectangle bounds) {
    body.append(ellipse(bounds)).append(fillAttributes(pen.fill())).append("/>\n");
  }

  @Override
  public void fillText(final String text, final Point baseline, final FontSpec font) {
    if (text.isEmpty()) {
      return;
    }
    body.append("<text x=\"").append(Decimals.format(baseline.x())).append("\" y=\"")
        .append(Decimals.format(baseline.y())).append("\" font-family=\"").append(family(font.family()))
        .append("\" font-size=\"").append(Decimals.format(font.size())).append('"');
    if (font.bold()) {
      body.append(" font-weight=\"bold\"");
    }
    if (font.italic()) {
      body.append(" font-style=\"italic\"");
    }
    body.append(" textLength=\"").append(Decimals.format(measurer.width(text, font)))
        .append("\" lengthAdjust=\"spacingAndGlyphs\" xml:space=\"preserve\"").append(fillAttributes(pen.fill()))
        .append('>').append(escape(text)).append("</text>\n");
  }

  @Override
  public void save() {
    savedPens.push(pen);
    savedGroups.push(groups);
    groups = 0;
  }

  /**
   * {@inheritDoc}
   *
   * @throws IllegalStateException if no state is saved.
   */
  @Override
  public void restore() {
    if (savedPens.isEmpty()) {
      throw new IllegalStateException("No state saved.");
    }
    body.append("</g>\n".repeat(groups));
    pen = savedPens.pop();
    groups = savedGroups.pop();
  }

  @Override
  public void translate(final double dx, final double dy) {
    openGroup("transform=\"translate(" + Decimals.format(dx) + ' ' + Decimals.format(dy) + ")\"");
  }

  @Override
  public void scale(final double factor) {
    openGroup("transform=\"scale(" + Decimals.format(factor) + ")\"");
  }

  @Override
  public void clip(final Rectangle bounds) {
    final String id = ID_PREFIX + "clip-" + newId();
    definitions.append("<clipPath id=\"").append(id).append("\" clipPathUnits=\"userSpaceOnUse\">")
               .append(rectangle(bounds)).append("/></clipPath>\n");
    openGroup("clip-path=\"url(#" + id + ")\"");
  }

  /**
   * Returns the document drawn so far, the groups still open being closed.
   *
   * @return the text of the SVG document.
   */
  public String document() {
    final int open = groups + savedGroups.stream().mapToInt(Integer::intValue).sum();
    return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"no\"?>\n"
           + "<svg xmlns=\"http://www.w3.org/2000/svg\" version=\"1.1\" width=\"" + Decimals.format(width)
           + "\" height=\"" + Decimals.format(height) + "\" viewBox=\"0 0 " + Decimals.format(width) + ' '
           + Decimals.format(height) + "\" stroke-linecap=\"square\" stroke-linejoin=\"miter\">\n"
           + "<defs>\n" + definitions + "</defs>\n" + body + "</g>\n".repeat(open) + "</svg>\n";
  }

  /**
   * Writes the document drawn so far, in UTF-8.
   *
   * @param out the stream, left open.
   *
   * @throws IOException if the stream cannot be written.
   */
  public void write(final OutputStream out) throws IOException {
    out.write(document().getBytes(StandardCharsets.UTF_8));
  }

  /**
   * Opens a group with an attribute, closed by the next restore or at the end of the document.
   *
   * @param attribute the attribute of the group, escaped.
   */
  private void openGroup(final String attribute) {
    body.append("<g ").append(attribute).append(">\n");
    groups++;
  }

  /**
   * Returns the attributes of an outline drawn with the current pen: no fill, the colour, its opacity when it is
   * translucent, the width and the dashes when the line is dashed.
   *
   * @return the attributes, each one preceded by a space.
   */
  private String strokeAttributes() {
    final StringBuilder attributes = new StringBuilder(" fill=\"none\"").append(paint("stroke", pen.stroke()))
                                                                         .append(" stroke-width=\"")
                                                                         .append(Decimals.format(pen.width()))
                                                                         .append('"');
    if (pen.dashed()) {
      final String dash = Decimals.format(pen.style().dash());
      attributes.append(" stroke-dasharray=\"").append(dash).append(' ').append(dash).append('"');
    }
    return attributes.toString();
  }

  /**
   * Returns the attributes of a shape filled with a colour.
   *
   * @param color the colour.
   *
   * @return the attributes, each one preceded by a space.
   */
  private static String fillAttributes(final Rgb color) {
    return paint("fill", color);
  }

  /**
   * Returns the attribute of a colour, and the attribute of its opacity when it is translucent.
   *
   * @param name the name of the attribute: {@code fill} or {@code stroke}.
   * @param color the colour.
   *
   * @return the attributes, each one preceded by a space.
   */
  private static String paint(final String name, final Rgb color) {
    final String paint = " " + name + "=\"" + opaque(color) + '"';
    if (color.alpha() == Rgb.MAX) {
      return paint;
    }
    return paint + " " + name + "-opacity=\"" + opacity(color) + '"';
  }

  /**
   * Returns a stop of a gradient.
   *
   * @param offset the offset of the stop, {@code 0} or {@code 1}.
   * @param color its colour.
   *
   * @return the element.
   */
  private static String stop(final String offset, final Rgb color) {
    return "<stop offset=\"" + offset + "\" stop-color=\"" + opaque(color) + "\" stop-opacity=\"" + opacity(color)
           + "\"/>";
  }

  /**
   * Returns the hexadecimal notation of a colour without its opacity.
   *
   * @param color the colour.
   *
   * @return the notation {@code #rrggbb}.
   */
  private static String opaque(final Rgb color) {
    return color.withAlpha(Rgb.MAX).toHex();
  }

  /**
   * Returns the opacity of a colour, between 0 and 1.
   *
   * @param color the colour.
   *
   * @return the opacity.
   */
  private static String opacity(final Rgb color) {
    return Decimals.format(color.alpha() / (double) Rgb.MAX);
  }

  /**
   * Returns the beginning of a {@code rect} element: its position and size.
   *
   * @param bounds the rectangle.
   *
   * @return the element, not closed.
   */
  private static String rectangle(final Rectangle bounds) {
    return "<rect x=\"" + Decimals.format(bounds.x()) + "\" y=\"" + Decimals.format(bounds.y()) + "\" width=\""
           + Decimals.format(bounds.width()) + "\" height=\"" + Decimals.format(bounds.height()) + '"';
  }

  /**
   * Returns the beginning of an {@code ellipse} element inscribed in a rectangle.
   *
   * @param bounds the rectangle.
   *
   * @return the element, not closed.
   */
  private static String ellipse(final Rectangle bounds) {
    final Point centre = bounds.center();
    return "<ellipse cx=\"" + Decimals.format(centre.x()) + "\" cy=\"" + Decimals.format(centre.y()) + "\" rx=\""
           + Decimals.format(bounds.width() * HALF) + "\" ry=\"" + Decimals.format(bounds.height() * HALF) + '"';
  }

  /**
   * Returns the points of a polyline or of a polygon.
   *
   * @param points the points.
   *
   * @return the coordinates, {@code x,y} separated by spaces.
   */
  private static String points(final List<Point> points) {
    final StringBuilder text = new StringBuilder();
    for (final Point point : points) {
      if (!text.isEmpty()) {
        text.append(' ');
      }
      text.append(Decimals.format(point.x())).append(',').append(Decimals.format(point.y()));
    }
    return text.toString();
  }

  /**
   * Returns the value of the attribute {@code font-family}: the family quoted, followed by a generic family for the
   * viewers that do not have it. The quotes and the backslashes of the family are removed, so that it stays one name
   * of CSS.
   *
   * @param family the family of the font.
   *
   * @return the value, escaped for an attribute.
   */
  private static String family(final String family) {
    return escape("'" + family.replace("'", "").replace("\\", "") + "', sans-serif");
  }

  /**
   * Escapes a text for the content of an element or the value of an attribute: the markup characters become
   * references, the characters forbidden by XML 1.0 (controls, lone surrogates, non-characters) become {@code ?}.
   *
   * @param text the text.
   *
   * @return the text escaped.
   */
  static String escape(final String text) {
    final StringBuilder escaped = new StringBuilder(text.length());
    text.codePoints().forEach(codePoint -> escaped.append(switch (codePoint) {
      case '&' -> "&amp;";
      case '<' -> "&lt;";
      case '>' -> "&gt;";
      case '"' -> "&quot;";
      case '\'' -> "&apos;";
      default -> isAllowed(codePoint) ? Character.toString(codePoint) : REPLACEMENT;
    }));
    return escaped.toString();
  }

  /**
   * Tells whether XML 1.0 allows a character.
   *
   * @param codePoint the character.
   *
   * @return {@code true} for a tab, a line feed, a carriage return or a character of the ranges allowed.
   */
  private static boolean isAllowed(final int codePoint) {
    return isLineControl(codePoint) || isBetween(codePoint, FIRST_PRINTABLE, LAST_BEFORE_SURROGATES)
           || isBetween(codePoint, FIRST_AFTER_SURROGATES, LAST_IN_PLANE) || codePoint >= FIRST_SUPPLEMENTARY;
  }

  /**
   * Tells whether a character is one of the control characters that XML 1.0 allows.
   *
   * @param codePoint the character.
   *
   * @return {@code true} for a tab, a line feed or a carriage return.
   */
  private static boolean isLineControl(final int codePoint) {
    return codePoint == '\t' || codePoint == '\n' || codePoint == '\r';
  }

  /**
   * Tells whether a character is in a range.
   *
   * @param codePoint the character.
   * @param first the first character of the range.
   * @param last the last character of the range, included.
   *
   * @return {@code true} if the character is between the first and the last one, both included.
   */
  private static boolean isBetween(final int codePoint, final int first, final int last) {
    return codePoint >= first && codePoint <= last;
  }

  /**
   * Returns a new identifier of a definition, unique in the document.
   *
   * @return the next number, starting from 0.
   */
  private int newId() {
    final int id = nextId;
    nextId++;
    return id;
  }

}
