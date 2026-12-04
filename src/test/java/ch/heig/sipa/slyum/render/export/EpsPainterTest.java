package ch.heig.sipa.slyum.render.export;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.render.FontSpec;
import ch.heig.sipa.slyum.render.LineStyle;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the drawing of a diagram as an Encapsulated PostScript file.
 */
final class EpsPainterTest {

  /** The width of the drawing, not whole. */
  private static final double WIDTH = 200.25;
  /** The height of the drawing, not whole. */
  private static final double HEIGHT = 99.5;
  /** A blue. */
  private static final Rgb BLUE = Rgb.parse("#0000ff");
  /** A transparent colour. */
  private static final Rgb TRANSPARENT = Rgb.parse("#ff000000");
  /** A rectangle. */
  private static final Rectangle BOUNDS = new Rectangle(10, 20, 30, 40);
  /** A font. */
  private static final FontSpec FONT = new FontSpec("Ubuntu", 12, false, false);
  /** A width of line. */
  private static final double LINE_WIDTH = 1.5;
  /** The height of a gradient drawn in three strips. */
  private static final double THREE_STRIPS = 2.5;
  /** The number of strips of that gradient. */
  private static final int STRIPS = 3;
  /** The height of a gradient drawn in the largest number of strips. */
  private static final double TALL = 1000;
  /** The middle of a range. */
  private static final double MIDDLE = 0.5;
  /** A grey, the middle of black and white. */
  private static final int GREY = 128;
  /** A scale. */
  private static final double SCALE = 1.25;

  /** The measure of the texts. */
  private final FixedMeasurer measurer = new FixedMeasurer();
  /** The painter tested. */
  private EpsPainter painter;

  /**
   * Creates an empty drawing.
   */
  @BeforeEach
  void setUp() {
    painter = new EpsPainter(measurer, WIDTH, HEIGHT);
  }

  /**
   * Counts the occurrences of a text.
   *
   * @param text the text searched in.
   * @param searched the text searched.
   *
   * @return the number of occurrences.
   */
  private static int count(final String text, final String searched) {
    final Matcher matcher = Pattern.compile(Pattern.quote(searched)).matcher(text);
    int count = 0;
    while (matcher.find()) {
      count++;
    }
    return count;
  }

  /**
   * The header declares an EPS 3.0 file and its bounding box, rounded up and exact, and the page is flipped.
   */
  @Test
  @DisplayName("EPS: the header declares EPSF-3.0 and the bounding box, whole and exact")
  void testHeader() {
    final String document = painter.document();
    final List<String> lines = document.lines().toList();
    assertAll(() -> assertEquals("%!PS-Adobe-3.0 EPSF-3.0", lines.getFirst()),
              () -> assertTrue(lines.contains("%%BoundingBox: 0 0 201 100")),
              () -> assertTrue(lines.contains("%%HiResBoundingBox: 0 0 200.25 99.5")),
              () -> assertTrue(lines.contains("0 99.5 translate 1 -1 scale")),
              () -> assertTrue(lines.contains("/Slyum-Regular /Helvetica ReEncode")),
              () -> assertTrue(lines.contains("/Slyum-BoldItalic /Helvetica-BoldOblique ReEncode")),
              () -> assertEquals("%%EOF", lines.getLast()),
              () -> assertTrue(document.chars().allMatch(character -> character < Byte.MAX_VALUE)),
              () -> assertSame(measurer, painter.measurer()));
  }

  /**
   * The lines have the colour, the width and the dashes of the stroke.
   */
  @Test
  @DisplayName("EPS: an outline sets the colour, width and dashes of the stroke")
  void testStroke() {
    final List<Point> triangle = List.of(new Point(0, 0), new Point(2, 0), new Point(1, 1));
    painter.setStroke(BLUE, LINE_WIDTH, LineStyle.DASHED);
    painter.strokePolyline(triangle);
    painter.setStroke(Rgb.BLACK, 1, LineStyle.SOLID);
    painter.strokePolygon(triangle);
    painter.strokeRectangle(BOUNDS);
    painter.strokeOval(BOUNDS);
    final String document = painter.document();
    assertAll(() -> assertTrue(document.contains("0 0 1 setrgbcolor 1.5 setlinewidth [4 4] 0 setdash newpath "
                                                 + "0 0 moveto 2 0 lineto 1 1 lineto stroke\n")),
              () -> assertTrue(document.contains("[] 0 setdash newpath 0 0 moveto 2 0 lineto 1 1 lineto closepath "
                                                 + "stroke\n")),
              () -> assertTrue(document.contains("10 20 30 40 rectstroke\n")),
              () -> assertTrue(document.contains("newpath 25 40 15 20 EL stroke\n")));
  }

  /**
   * The shapes filled have the colour of the fill.
   */
  @Test
  @DisplayName("EPS: a shape filled sets the colour of the fill")
  void testFill() {
    painter.setFill(BLUE);
    painter.fillPolygon(List.of(new Point(0, 0), new Point(2, 0), new Point(1, 1)));
    painter.fillRectangle(BOUNDS);
    painter.fillOval(BOUNDS);
    final String document = painter.document();
    assertAll(() -> assertTrue(document.contains("0 0 1 setrgbcolor newpath 0 0 moveto 2 0 lineto 1 1 lineto "
                                                 + "closepath fill\n")),
              () -> assertTrue(document.contains("0 0 1 setrgbcolor 10 20 30 40 rectfill\n")),
              () -> assertTrue(document.contains("0 0 1 setrgbcolor newpath 25 40 15 20 EL fill\n")));
  }

  /**
   * Nothing is drawn in a fully transparent colour, nor a flat ellipse.
   */
  @Test
  @DisplayName("EPS: a transparent colour or a flat ellipse draws nothing")
  void testInvisible() {
    final String empty = painter.document();
    final List<Point> line = List.of(new Point(0, 0), new Point(1, 1));
    painter.setStroke(TRANSPARENT, 1, LineStyle.SOLID);
    painter.setFill(TRANSPARENT);
    painter.strokePolyline(line);
    painter.strokePolygon(line);
    painter.fillPolygon(line);
    painter.strokeRectangle(BOUNDS);
    painter.fillRectangle(BOUNDS);
    painter.strokeOval(BOUNDS);
    painter.fillOval(BOUNDS);
    painter.fillText("hidden", Point.ORIGIN, FONT);
    painter.setStroke(BLUE, 1, LineStyle.SOLID);
    painter.setFill(BLUE);
    painter.strokeOval(new Rectangle(0, 0, 0, 1));
    painter.fillOval(new Rectangle(0, 0, 1, 0));
    painter.fillText("", Point.ORIGIN, FONT);
    final String document = painter.document();
    assertAll(() -> assertFalse(document.contains("rect")), () -> assertFalse(document.contains(" EL ")),
              () -> assertFalse(document.contains("newpath")), () -> assertFalse(document.contains(" ST ")),
              () -> assertTrue(document.length() > empty.length()));
  }

  /**
   * A text is drawn flipped back, in the face of Helvetica of its style, fitted to the width measured.
   */
  @Test
  @DisplayName("EPS: a text is flipped back, in its Helvetica face, fitted to the measure")
  void testText() {
    painter.setFill(BLUE);
    painter.fillText("a(b)", new Point(1, 2), FONT);
    assertTrue(painter.document().contains("0 0 1 setrgbcolor gsave 1 2 translate 1 -1 scale 0 0 moveto "
                                           + "/Slyum-Regular findfont 12 scalefont setfont (a\\(b\\)) 24 ST "
                                           + "grestore\n"));
  }

  /**
   * Each style of font has its face of Helvetica.
   */
  @Test
  @DisplayName("EPS: regular, bold, italic and bold italic fonts use the four Helvetica faces")
  void testFace() {
    assertAll(() -> assertEquals(EpsPainter.REGULAR, EpsPainter.face(FONT)),
              () -> assertEquals(EpsPainter.BOLD, EpsPainter.face(FONT.withBold(true))),
              () -> assertEquals(EpsPainter.ITALIC, EpsPainter.face(FONT.withItalic(true))),
              () -> assertEquals(EpsPainter.BOLD_ITALIC, EpsPainter.face(FONT.withBold(true).withItalic(true))));
  }

  /**
   * The strings are escaped, in ISO Latin 1, the other characters replaced.
   */
  @Test
  @DisplayName("EPS: strings escape parentheses and backslashes, write Latin-1 in octal, replace the rest by ?")
  void testString() {
    assertAll(() -> assertEquals("(\\(\\)\\\\)", EpsPainter.string("()\\")),
              () -> assertEquals("(\\351\\011\\177 \\253)", EpsPainter.string("é\t\u007F «")),
              () -> assertEquals("(??A)", EpsPainter.string("€\uD83D\uDE00A")));
  }

  /**
   * A gradient is drawn as clipped strips of one unit at most, at least one, at most the largest number.
   */
  @Test
  @DisplayName("EPS: a gradient is drawn as clipped strips, between one and 256")
  void testGradient() {
    painter.fillGradient(new Rectangle(0, 0, 1, THREE_STRIPS), Rgb.BLACK, Rgb.WHITE);
    final String three = painter.document();
    setUp();
    painter.fillGradient(new Rectangle(0, 0, 1, 0), Rgb.BLACK, Rgb.WHITE);
    final String one = painter.document();
    setUp();
    painter.fillGradient(new Rectangle(0, 0, 1, TALL), Rgb.BLACK, Rgb.WHITE);
    final String tall = painter.document();
    assertAll(() -> assertEquals(STRIPS, count(three, "rectfill")),
              () -> assertTrue(three.contains("gsave 0 0 1 2.5 rectclip\n")),
              () -> assertEquals(1, count(one, "rectfill")),
              () -> assertEquals(EpsPainter.MAX_STRIPS, count(tall, "rectfill")));
  }

  /**
   * Two colours are interpolated channel by channel.
   */
  @Test
  @DisplayName("EPS: the colours of a gradient are interpolated")
  void testMix() {
    assertEquals(new Rgb(GREY, GREY, GREY, Rgb.MAX), EpsPainter.mix(Rgb.BLACK, Rgb.WHITE, MIDDLE));
  }

  /**
   * Save and restore are gsave and grestore, the states still saved are restored at the end.
   */
  @Test
  @DisplayName("EPS: save, restore, translate, scale and clip; the states still saved are restored at the end")
  void testState() {
    painter.save();
    painter.translate(1, -1);
    painter.scale(SCALE);
    painter.clip(BOUNDS);
    painter.setFill(BLUE);
    painter.restore();
    painter.fillRectangle(BOUNDS);
    painter.save();
    final String document = painter.document();
    final String expected = """
        gsave
        1 -1 translate
        1.25 1.25 scale
        10 20 30 40 rectclip
        grestore
        0 0 0 setrgbcolor 10 20 30 40 rectfill
        gsave
        """;
    assertAll(() -> assertTrue(document.contains(expected)),
              () -> assertEquals(count(document, "gsave"), count(document, "grestore")));
  }

  /**
   * A restore without save is an error.
   */
  @Test
  @DisplayName("EPS: restore without save is rejected")
  void testRestoreWithoutSave() {
    assertThrows(IllegalStateException.class, painter::restore);
  }

  /**
   * The file is written in ASCII.
   *
   * @throws IOException if the file cannot be written.
   */
  @Test
  @DisplayName("EPS: the file is written in ASCII")
  void testWrite() throws IOException {
    painter.fillText("é", Point.ORIGIN, FONT);
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    painter.write(out);
    assertEquals(painter.document(), out.toString(StandardCharsets.US_ASCII));
  }

}
