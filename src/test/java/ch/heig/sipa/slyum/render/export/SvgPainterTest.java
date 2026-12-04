package ch.heig.sipa.slyum.render.export;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.render.FontSpec;
import ch.heig.sipa.slyum.render.LineStyle;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the drawing of a diagram as an SVG document.
 */
final class SvgPainterTest {

  /** The width of the document. */
  private static final double WIDTH = 200.5;
  /** The height of the document. */
  private static final double HEIGHT = 100;
  /** The namespace of SVG. */
  private static final String SVG = "http://www.w3.org/2000/svg";
  /** A translucent red. */
  private static final Rgb TRANSLUCENT = Rgb.parse("#ff000080");
  /** A blue. */
  private static final Rgb BLUE = Rgb.parse("#0000ff");
  /** A rectangle. */
  private static final Rectangle BOUNDS = new Rectangle(10, 20, 30, 40);
  /** A font. */
  private static final FontSpec FONT = new FontSpec("Ubuntu", 12, false, false);
  /** A width of line. */
  private static final double LINE_WIDTH = 1.5;
  /** A scale. */
  private static final double SCALE = 1.25;
  /** The number of groups opened by a translation, a scale and a clip. */
  private static final int GROUPS = 3;
  /** An offset. */
  private static final double OFFSET = 5;

  /** The measure of the texts. */
  private final FixedMeasurer measurer = new FixedMeasurer();
  /** The painter tested. */
  private SvgPainter painter;

  /**
   * Creates an empty document.
   */
  @BeforeEach
  void setUp() {
    painter = new SvgPainter(measurer, WIDTH, HEIGHT);
  }

  /**
   * Parses a document with a parser that refuses the DTDs and the external entities.
   *
   * @param text the document.
   *
   * @return the document parsed.
   *
   * @throws ParserConfigurationException if the parser cannot be configured.
   * @throws SAXException if the document is not well-formed.
   * @throws IOException if the document cannot be read.
   */
  static Document parse(final String text) throws ParserConfigurationException, SAXException, IOException {
    final DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
    factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
    factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
    factory.setExpandEntityReferences(false);
    factory.setNamespaceAware(true);
    return factory.newDocumentBuilder().parse(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));
  }

  /**
   * Returns the only element of a name.
   *
   * @param document the document.
   * @param name the local name of the element.
   *
   * @return the element.
   */
  private static Element single(final Document document, final String name) {
    final NodeList elements = document.getElementsByTagNameNS(SVG, name);
    assertEquals(1, elements.getLength(), name);
    return (Element) elements.item(0);
  }

  /**
   * An empty document is a valid SVG 1.1 document of the size given.
   *
   * @throws Exception if the document cannot be parsed.
   */
  @Test
  @DisplayName("SVG: an empty document has the size of the drawing and the measurer given")
  void testEmpty() throws Exception {
    final Element root = parse(painter.document()).getDocumentElement();
    assertAll(() -> assertEquals("svg", root.getLocalName()), () -> assertEquals(SVG, root.getNamespaceURI()),
              () -> assertEquals("1.1", root.getAttribute("version")),
              () -> assertEquals("200.5", root.getAttribute("width")),
              () -> assertEquals("100", root.getAttribute("height")),
              () -> assertEquals("0 0 200.5 100", root.getAttribute("viewBox")),
              () -> assertSame(measurer, painter.measurer()));
  }

  /**
   * The outlines have the colour, the opacity, the width and the dashes of the stroke, and no fill.
   *
   * @throws Exception if the document cannot be parsed.
   */
  @Test
  @DisplayName("SVG: an outline has the colour, opacity, width and dashes of the stroke")
  void testStroke() throws Exception {
    painter.setStroke(TRANSLUCENT, LINE_WIDTH, LineStyle.DASHED);
    painter.strokePolyline(List.of(new Point(0, 0), new Point(1, 2)));
    painter.setStroke(BLUE, 1, LineStyle.SOLID);
    painter.strokeRectangle(BOUNDS);
    final Document document = parse(painter.document());
    final Element line = single(document, "polyline");
    final Element rectangle = single(document, "rect");
    assertAll(() -> assertEquals("0,0 1,2", line.getAttribute("points")),
              () -> assertEquals("none", line.getAttribute("fill")),
              () -> assertEquals("#ff0000", line.getAttribute("stroke")),
              () -> assertEquals("0.502", line.getAttribute("stroke-opacity")),
              () -> assertEquals("1.5", line.getAttribute("stroke-width")),
              () -> assertEquals("4 4", line.getAttribute("stroke-dasharray")),
              () -> assertEquals("#0000ff", rectangle.getAttribute("stroke")),
              () -> assertFalse(rectangle.hasAttribute("stroke-opacity")),
              () -> assertFalse(rectangle.hasAttribute("stroke-dasharray")),
              () -> assertEquals("10", rectangle.getAttribute("x")),
              () -> assertEquals("40", rectangle.getAttribute("height")));
  }

  /**
   * Each shape of the painter is an element of SVG.
   *
   * @throws Exception if the document cannot be parsed.
   */
  @Test
  @DisplayName("SVG: polygons, rectangles and ellipses are drawn as elements, filled or outlined")
  void testShapes() throws Exception {
    final List<Point> triangle = List.of(new Point(0, 0), new Point(2, 0), new Point(1, 1));
    painter.setFill(TRANSLUCENT);
    painter.fillPolygon(triangle);
    painter.strokePolygon(triangle);
    painter.setFill(BLUE);
    painter.fillRectangle(BOUNDS);
    painter.fillOval(BOUNDS);
    painter.strokeOval(BOUNDS);
    final Document document = parse(painter.document());
    final NodeList polygons = document.getElementsByTagNameNS(SVG, "polygon");
    final NodeList ellipses = document.getElementsByTagNameNS(SVG, "ellipse");
    final Element filled = (Element) polygons.item(0);
    final Element ellipse = (Element) ellipses.item(0);
    assertAll(() -> assertEquals(2, polygons.getLength()), () -> assertEquals(2, ellipses.getLength()),
              () -> assertEquals("#ff0000", filled.getAttribute("fill")),
              () -> assertEquals("0.502", filled.getAttribute("fill-opacity")),
              () -> assertEquals("none", ((Element) polygons.item(1)).getAttribute("fill")),
              () -> assertEquals("#0000ff", single(document, "rect").getAttribute("fill")),
              () -> assertEquals("25", ellipse.getAttribute("cx")),
              () -> assertEquals("40", ellipse.getAttribute("cy")),
              () -> assertEquals("15", ellipse.getAttribute("rx")),
              () -> assertEquals("20", ellipse.getAttribute("ry")));
  }

  /**
   * A gradient is a vertical linear gradient defined once and referenced by a rectangle.
   *
   * @throws Exception if the document cannot be parsed.
   */
  @Test
  @DisplayName("SVG: a gradient is a vertical linearGradient of the defs, with the opacity of its colours")
  void testGradient() throws Exception {
    painter.fillGradient(BOUNDS, BLUE, TRANSLUCENT);
    final Document document = parse(painter.document());
    final Element gradient = single(document, "linearGradient");
    final NodeList stops = gradient.getElementsByTagNameNS(SVG, "stop");
    final Element bottom = (Element) stops.item(1);
    assertAll(() -> assertEquals("defs", gradient.getParentNode().getLocalName()),
              () -> assertEquals("0", gradient.getAttribute("x2")),
              () -> assertEquals("1", gradient.getAttribute("y2")),
              () -> assertEquals("#0000ff", ((Element) stops.item(0)).getAttribute("stop-color")),
              () -> assertEquals("1", ((Element) stops.item(0)).getAttribute("stop-opacity")),
              () -> assertEquals("#ff0000", bottom.getAttribute("stop-color")),
              () -> assertEquals("0.502", bottom.getAttribute("stop-opacity")),
              () -> assertEquals("url(#" + gradient.getAttribute("id") + ")",
                                 single(document, "rect").getAttribute("fill")));
  }

  /**
   * A text keeps its spaces, is fitted to the width measured and has the font asked, its markup escaped.
   *
   * @throws Exception if the document cannot be parsed.
   */
  @Test
  @DisplayName("SVG: a text has its font, keeps its spaces, is fitted to the measure and escaped")
  void testText() throws Exception {
    final String text = " a<b> & \"c\" 'd' ";
    final FontSpec font = new FontSpec("My 'Font\\", FONT.size(), true, true);
    painter.setFill(BLUE);
    painter.fillText(text, new Point(OFFSET, HEIGHT / 2), font);
    painter.fillText("plain", Point.ORIGIN, FONT);
    painter.fillText("", Point.ORIGIN, FONT);
    final Document document = parse(painter.document());
    final NodeList texts = document.getElementsByTagNameNS(SVG, "text");
    final Element styled = (Element) texts.item(0);
    final Element plain = (Element) texts.item(1);
    assertAll(() -> assertEquals(2, texts.getLength()), () -> assertEquals(text, styled.getTextContent()),
              () -> assertEquals("preserve", styled.getAttributeNS(XMLConstants.XML_NS_URI, "space")),
              () -> assertEquals("'My Font', sans-serif", styled.getAttribute("font-family")),
              () -> assertEquals("12", styled.getAttribute("font-size")),
              () -> assertEquals("bold", styled.getAttribute("font-weight")),
              () -> assertEquals("italic", styled.getAttribute("font-style")),
              () -> assertEquals(Decimals.format(measurer.width(text, font)), styled.getAttribute("textLength")),
              () -> assertEquals("spacingAndGlyphs", styled.getAttribute("lengthAdjust")),
              () -> assertEquals("#0000ff", styled.getAttribute("fill")),
              () -> assertEquals("5", styled.getAttribute("x")), () -> assertEquals("50", styled.getAttribute("y")),
              () -> assertFalse(plain.hasAttribute("font-weight")),
              () -> assertFalse(plain.hasAttribute("font-style")));
  }

  /**
   * The characters that XML 1.0 forbids are replaced, the others kept.
   */
  @Test
  @DisplayName("SVG: the characters forbidden by XML 1.0 are replaced by ?")
  void testEscape() {
    final String allowed = "\t\n\rA\uD7FF\uE000\uFFFD\uD83D\uDE00";
    assertAll(() -> assertEquals(allowed, SvgPainter.escape(allowed)),
              () -> assertEquals("?", SvgPainter.escape("\u0001")),
              () -> assertEquals("?", SvgPainter.escape("\uD800")),
              () -> assertEquals("?", SvgPainter.escape("\uFFFE")),
              () -> assertEquals("&amp;&lt;&gt;&quot;&apos;", SvgPainter.escape("&<>\"'")));
  }

  /**
   * The transforms and the clips open groups, closed by the restore of their state.
   *
   * @throws Exception if the document cannot be parsed.
   */
  @Test
  @DisplayName("SVG: translate, scale and clip open nested groups, closed by restore")
  void testGroups() throws Exception {
    painter.save();
    painter.translate(OFFSET, -OFFSET);
    painter.scale(SCALE);
    painter.clip(BOUNDS);
    painter.setFill(BLUE);
    painter.restore();
    painter.fillRectangle(BOUNDS);
    final Document document = parse(painter.document());
    final NodeList groups = document.getElementsByTagNameNS(SVG, "g");
    final Element clip = single(document, "clipPath");
    final Element third = (Element) groups.item(2);
    final Element drawn = (Element) document.getElementsByTagNameNS(SVG, "rect").item(1);
    assertAll(() -> assertEquals(GROUPS, groups.getLength()),
              () -> assertEquals("translate(5 -5)", ((Element) groups.item(0)).getAttribute("transform")),
              () -> assertEquals("scale(1.25)", ((Element) groups.item(1)).getAttribute("transform")),
              () -> assertEquals("url(#" + clip.getAttribute("id") + ")", third.getAttribute("clip-path")),
              () -> assertEquals("userSpaceOnUse", clip.getAttribute("clipPathUnits")),
              () -> assertEquals("rect", clip.getFirstChild().getLocalName()),
              () -> assertEquals("svg", drawn.getParentNode().getLocalName()),
              () -> assertEquals("#000000", drawn.getAttribute("fill")));
  }

  /**
   * The groups still open are closed in the document, which stays well-formed.
   *
   * @throws Exception if the document cannot be parsed.
   */
  @Test
  @DisplayName("SVG: the groups still open are closed at the end of the document")
  void testOpenGroups() throws Exception {
    painter.translate(OFFSET, OFFSET);
    painter.save();
    painter.scale(SCALE);
    painter.save();
    painter.fillRectangle(BOUNDS);
    final Document document = parse(painter.document());
    assertAll(() -> assertEquals(2, document.getElementsByTagNameNS(SVG, "g").getLength()),
              () -> assertEquals("g", single(document, "rect").getParentNode().getLocalName()));
  }

  /**
   * A restore without save is an error.
   */
  @Test
  @DisplayName("SVG: restore without save is rejected")
  void testRestoreWithoutSave() {
    assertThrows(IllegalStateException.class, painter::restore);
  }

  /**
   * The document is written in UTF-8.
   *
   * @throws IOException if the document cannot be written.
   */
  @Test
  @DisplayName("SVG: the document is written in UTF-8")
  void testWrite() throws IOException {
    painter.fillText("é«»", Point.ORIGIN, FONT);
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    painter.write(out);
    final String written = out.toString(StandardCharsets.UTF_8);
    assertAll(() -> assertEquals(painter.document(), written), () -> assertTrue(written.contains("é«»")));
  }

}
