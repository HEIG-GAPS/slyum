package ch.heig.sipa.slyum.render.export;

import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.render.FontSpec;
import ch.heig.sipa.slyum.render.uml14.ClassDiagramFigures;
import ch.heig.sipa.slyum.render.uml14.DiagramStyle;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the layout of the page of an export: margin, title block, frame, breaking of the values.
 */
final class ExportLayoutTest {

  /** The namespace of SVG. */
  private static final String SVG = "http://www.w3.org/2000/svg";
  /** The font of the tests: each character is six units wide. */
  private static final FontSpec FONT = new FontSpec("Ubuntu", 12, false, false);
  /** The width of a line holding five characters. */
  private static final double FIVE_CHARACTERS = 30;
  /** A width smaller than a character. */
  private static final double TINY = 5;
  /** A margin. */
  private static final double MARGIN = 20;
  /** The precision of the coordinates computed. */
  private static final double PRECISION = 1e-9;
  /** The fields of a title block: short values, one of them empty. */
  private static final List<DiagramExport.Field> FIELDS = List.of(new DiagramExport.Field("Project", "Library"),
                                                                  new DiagramExport.Field("View", "Main"),
                                                                  new DiagramExport.Field("Version", ""));
  /** The width of the longest label of {@link #FIELDS}, "Project": seven characters of six units. */
  private static final double LABEL_WIDTH = 42;
  /** The number of inner margins across the title block: two per column. */
  private static final int PADDINGS = 4;
  /** The rectangles of a page with background and title block: the background, the frame and the block. */
  private static final int RECTANGLES = 3;
  /** The texts drawn for {@link #FIELDS}: the three labels and the two values that are not empty. */
  private static final int TEXTS = 5;
  /** The number of characters of a value longer than the largest width of the values. */
  private static final int LONG_VALUE = 100;

  /** The measure of the texts. */
  private final FixedMeasurer measurer = new FixedMeasurer();

  /**
   * Returns the figures of an empty diagram.
   *
   * @return the figures, without bounds.
   */
  private ClassDiagramFigures empty() {
    return ClassDiagramFigures.layout(new Project("Fictitious"), new Diagram("Empty"), DiagramStyle.DEFAULT,
                                      measurer);
  }

  /**
   * Lays a page of the empty diagram out.
   *
   * @param options the options.
   *
   * @return the layout.
   */
  private ExportLayout layout(final DiagramExport.Options options) {
    return new ExportLayout(empty(), DiagramStyle.DEFAULT, measurer, options);
  }

  /**
   * Lays a page of the empty diagram out with a title block.
   *
   * @param fields the fields of the title block.
   *
   * @return the layout.
   */
  private ExportLayout block(final List<DiagramExport.Field> fields) {
    return layout(new DiagramExport.Options(MARGIN, new DiagramExport.TitleBlock(fields), true));
  }

  /**
   * The page of an empty diagram is its margins, at least one unit, without title block.
   */
  @Test
  @DisplayName("Layout: the page is the drawing grown by the margin, at least one unit")
  void testMargin() {
    assertAll(() -> assertEquals(new Rectangle(-MARGIN, -MARGIN, 2 * MARGIN, 2 * MARGIN),
                                 layout(DiagramExport.Options.DEFAULT).page()),
              () -> assertEquals(new Rectangle(0, 0, 1, 1),
                                 layout(new DiagramExport.Options(0, DiagramExport.TitleBlock.NONE, false)).page()),
              () -> assertEquals(Rectangle.EMPTY.size(), layout(DiagramExport.Options.DEFAULT).block().size()),
              () -> assertTrue(layout(DiagramExport.Options.DEFAULT).rows().isEmpty()));
  }

  /**
   * The title block is below the bottom margin, against the bottom right corner of the page, its values at least
   * {@value ExportLayout#VALUE_MIN_WIDTH} units wide, one line per row, an empty value included.
   */
  @Test
  @DisplayName("Title block: below the drawing, at the bottom right corner, one row per field")
  void testBlock() {
    final ExportLayout layout = block(FIELDS);
    final Rectangle block = layout.block();
    final Rectangle page = layout.page();
    final double rowHeight = measurer.lineHeight(FONT) + 2 * ExportLayout.PADDING;
    final double width = LABEL_WIDTH + ExportLayout.VALUE_MIN_WIDTH + PADDINGS * ExportLayout.PADDING;
    assertAll(() -> assertEquals(width, block.width(), PRECISION),
              () -> assertEquals(FIELDS.size() * rowHeight, block.height(), PRECISION),
              () -> assertEquals(page.maxX(), block.maxX(), PRECISION),
              () -> assertEquals(page.maxY(), block.maxY(), PRECISION),
              () -> assertEquals(MARGIN, block.y(), PRECISION),
              () -> assertEquals(width, page.width(), PRECISION),
              () -> assertEquals(2 * MARGIN + block.height(), page.height(), PRECISION),
              () -> assertEquals(List.of(""), layout.rows().getLast().lines()),
              () -> assertEquals("Project", layout.rows().getFirst().label()));
  }

  /**
   * A long value is broken to fit the largest width of the values.
   */
  @Test
  @DisplayName("Title block: a long value is broken to fit 220 units")
  void testLongValue() {
    final ExportLayout layout = block(List.of(new DiagramExport.Field("Description", "x".repeat(LONG_VALUE))));
    final double labelWidth = measurer.width("Description", FONT);
    assertAll(() -> assertEquals(labelWidth + ExportLayout.VALUE_MAX_WIDTH + PADDINGS * ExportLayout.PADDING,
                                 layout.block().width(), PRECISION),
              () -> assertTrue(layout.rows().getFirst().lines().size() > 1),
              () -> assertEquals(layout.rows().getFirst().lines().size() * measurer.lineHeight(FONT)
                                 + 2 * ExportLayout.PADDING, layout.block().height(), PRECISION));
  }

  /**
   * A text is broken at its line breaks and between its words.
   */
  @Test
  @DisplayName("Layout: the information is broken at line breaks and between words")
  void testWrap() {
    assertAll(() -> assertEquals(List.of(""), ExportLayout.wrap("", FONT, measurer, FIVE_CHARACTERS)),
              () -> assertEquals(List.of("a", "", "b c"),
                                 ExportLayout.wrap("a\n\r\n  b   c ", FONT, measurer, FIVE_CHARACTERS)),
              () -> assertEquals(List.of("abc", "de", "fghij"),
                                 ExportLayout.wrap("abc de fghij", FONT, measurer, FIVE_CHARACTERS)));
  }

  /**
   * A word longer than a line is cut, a single character being kept even if it is wider.
   */
  @Test
  @DisplayName("Layout: a word longer than a line is cut, one character at least per line")
  void testCut() {
    assertAll(() -> assertEquals(List.of("abcde", "fghij", "kl"),
                                 ExportLayout.wrap("abcdefghijkl", FONT, measurer, FIVE_CHARACTERS)),
              () -> assertEquals(List.of("a", "b"), ExportLayout.wrap("ab", FONT, measurer, TINY)));
  }

  /**
   * The page is drawn with its background, its frame and its title block, or without them.
   *
   * @throws Exception if the document cannot be parsed.
   */
  @Test
  @DisplayName("Layout: the background, the frame and the title block are drawn only when asked")
  void testPaint() throws Exception {
    final SvgPainter full = new SvgPainter(measurer, 1, 1);
    block(FIELDS).paint(full, empty(), DiagramStyle.DEFAULT);
    final SvgPainter bare = new SvgPainter(measurer, 1, 1);
    layout(new DiagramExport.Options(MARGIN, DiagramExport.TitleBlock.NONE, false)).paint(bare, empty(),
                                                                                           DiagramStyle.DEFAULT);
    final Document fullDocument = SvgPainterTest.parse(full.document());
    final Document bareDocument = SvgPainterTest.parse(bare.document());
    final NodeList texts = fullDocument.getElementsByTagNameNS(SVG, "text");
    assertAll(() -> assertEquals(TEXTS, texts.getLength()),
              () -> assertEquals("Project", texts.item(0).getTextContent()),
              () -> assertEquals("Library", texts.item(1).getTextContent()),
              () -> assertEquals(RECTANGLES, fullDocument.getElementsByTagNameNS(SVG, "rect").getLength()),
              () -> assertEquals(0, bareDocument.getElementsByTagNameNS(SVG, "rect").getLength()),
              () -> assertEquals(0, bareDocument.getElementsByTagNameNS(SVG, "text").getLength()),
              () -> assertEquals("translate(20 20)", ((Element) bareDocument.getElementsByTagNameNS(SVG, "g")
                                                                                  .item(0)).getAttribute("transform")));
  }

}
