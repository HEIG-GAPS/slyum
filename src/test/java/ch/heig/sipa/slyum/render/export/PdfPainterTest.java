package ch.heig.sipa.slyum.render.export;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.render.FontSpec;
import ch.heig.sipa.slyum.render.LineStyle;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.contentstream.operator.Operator;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdfparser.PDFStreamParser;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the drawing of a diagram as a PDF document, read back with PDFBox.
 */
final class PdfPainterTest {

  /** The width of the page. */
  private static final double WIDTH = 300;
  /** The height of the page. */
  private static final double HEIGHT = 150.5;
  /** A translucent blue. */
  private static final Rgb TRANSLUCENT = Rgb.parse("#0000ff80");
  /** A rectangle. */
  private static final Rectangle BOUNDS = new Rectangle(10, 20, 30, 40);
  /** A font. */
  private static final FontSpec FONT = new FontSpec("Ubuntu", 12, false, false);
  /** The baseline of a text. */
  private static final Point BASELINE = new Point(20, 50);
  /** A width of line. */
  private static final double LINE_WIDTH = 1.5;
  /** A scale. */
  private static final double SCALE = 1.25;
  /** The distance between the lines of text. */
  private static final double LINE_GAP = 20;
  /** The number of texts drawn by the test of the texts: the empty text draws nothing. */
  private static final long TEXTS = 3;
  /** The precision of the sizes read back. */
  private static final double PRECISION = 1e-3;

  /** The measure of the texts. */
  private final FixedMeasurer measurer = new FixedMeasurer();
  /** The painter tested. */
  private PdfPainter painter;

  /**
   * Creates a document of one empty page.
   *
   * @throws IOException if the document cannot be created.
   */
  @BeforeEach
  void setUp() throws IOException {
    painter = new PdfPainter(measurer, WIDTH, HEIGHT);
  }

  /**
   * Releases the document.
   *
   * @throws IOException if the document cannot be closed.
   */
  @AfterEach
  void tearDown() throws IOException {
    painter.close();
  }

  /**
   * Writes the document drawn.
   *
   * @return the PDF file.
   *
   * @throws IOException if the document cannot be written.
   */
  private byte[] written() throws IOException {
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    painter.write(out);
    return out.toByteArray();
  }

  /**
   * Returns the operators of the content of the first page of a document.
   *
   * @param page the page.
   *
   * @return the names of the operators, in order.
   *
   * @throws IOException if the content cannot be parsed.
   */
  private static List<String> operators(final PDPage page) throws IOException {
    return new PDFStreamParser(page).parse().stream().filter(Operator.class::isInstance)
                                    .map(token -> ((Operator) token).getName()).toList();
  }

  /**
   * The page has the size of the drawing and the measurer is the one given.
   *
   * @throws IOException if the document cannot be written or read.
   */
  @Test
  @DisplayName("PDF: one page of the size of the drawing, flipped by its first transform")
  void testPage() throws IOException {
    try (PDDocument document = Loader.loadPDF(written())) {
      final PDPage page = document.getPage(0);
      assertAll(() -> assertEquals(1, document.getNumberOfPages()),
                () -> assertEquals(WIDTH, page.getMediaBox().getWidth(), PRECISION),
                () -> assertEquals(HEIGHT, page.getMediaBox().getHeight(), PRECISION),
                () -> assertEquals("cm", operators(page).getFirst()),
                () -> assertSame(measurer, painter.measurer()));
    }
  }

  /**
   * The texts are extracted back, in the bundled font embedded as a subset, the characters without glyph replaced.
   *
   * @throws IOException if the document cannot be written or read.
   */
  @Test
  @DisplayName("PDF: texts are extractable, in the embedded subset of Ubuntu, unknown characters replaced by ?")
  void testText() throws IOException {
    painter.fillText("Hello «world»", BASELINE, FONT);
    painter.fillText("Bold", BASELINE.translate(0, LINE_GAP), FONT.withBold(true));
    painter.fillText("Slanted\u4E2D", BASELINE.translate(0, 2 * LINE_GAP),
                     FONT.withItalic(true));
    painter.fillText("", BASELINE, FONT);
    try (PDDocument document = Loader.loadPDF(written())) {
      final String text = new PDFTextStripper().getText(document);
      final PDPage page = document.getPage(0);
      final PDResources resources = page.getResources();
      final List<COSName> fonts = StreamSupport.stream(resources.getFontNames().spliterator(), false).toList();
      final PDFont font = resources.getFont(fonts.getFirst());
      final List<String> operators = operators(page);
      assertAll(() -> assertTrue(text.contains("Hello «world»"), text),
                () -> assertTrue(text.contains("Bold"), text),
                () -> assertTrue(text.contains("Slanted?"), text),
                () -> assertEquals(1, fonts.size()),
                () -> assertTrue(font.getName().matches("[A-Z]{6}\\+Ubuntu.*"), font.getName()),
                () -> assertTrue(font.isEmbedded()),
                () -> assertTrue(operators.contains("Tz")), () -> assertTrue(operators.contains("Tr")),
                () -> assertEquals(TEXTS, operators.stream().filter("Tj"::equals).count()));
    }
  }

  /**
   * The shapes, the transparency, the dashes, the gradients, the transforms and the clips are written.
   *
   * @throws IOException if the document cannot be written or read.
   */
  @Test
  @DisplayName("PDF: shapes, dashes, opacity, gradient, transforms and clip are written")
  void testShapes() throws IOException {
    final List<Point> triangle = List.of(new Point(0, 0), new Point(2, 0), new Point(1, 1));
    painter.save();
    painter.translate(1, 2);
    painter.scale(SCALE);
    painter.clip(BOUNDS);
    painter.setStroke(TRANSLUCENT, LINE_WIDTH, LineStyle.DASHED);
    painter.strokePolyline(triangle);
    painter.restore();
    painter.setFill(TRANSLUCENT);
    painter.strokePolygon(triangle);
    painter.fillPolygon(triangle);
    painter.strokeRectangle(BOUNDS);
    painter.fillRectangle(BOUNDS);
    painter.strokeOval(BOUNDS);
    painter.fillOval(BOUNDS);
    painter.fillGradient(BOUNDS, Rgb.WHITE, TRANSLUCENT);
    try (PDDocument document = Loader.loadPDF(written())) {
      final PDPage page = document.getPage(0);
      final PDResources resources = page.getResources();
      final List<String> operators = operators(page);
      assertAll(() -> assertTrue(resources.getExtGStateNames().iterator().hasNext()),
                () -> assertTrue(resources.getShadingNames().iterator().hasNext()),
                () -> assertTrue(operators.contains("sh")), () -> assertTrue(operators.contains("W")),
                () -> assertTrue(operators.contains("d")), () -> assertTrue(operators.contains("c")),
                () -> assertTrue(operators.contains("re")), () -> assertTrue(operators.contains("gs")),
                () -> assertEquals(operators.stream().filter("q"::equals).count(),
                                   operators.stream().filter("Q"::equals).count()));
    }
  }

  /**
   * The states still saved are restored before the page is ended.
   *
   * @throws IOException if the document cannot be written or read.
   */
  @Test
  @DisplayName("PDF: the states still saved are restored at the end of the page")
  void testOpenStates() throws IOException {
    painter.save();
    painter.save();
    try (PDDocument document = Loader.loadPDF(written())) {
      final List<String> operators = operators(document.getPage(0));
      assertAll(() -> assertEquals(2, operators.stream().filter("q"::equals).count()),
                () -> assertEquals(2, operators.stream().filter("Q"::equals).count()));
    }
  }

  /**
   * A restore without save is an error.
   */
  @Test
  @DisplayName("PDF: restore without save is rejected")
  void testRestoreWithoutSave() {
    assertThrows(IllegalStateException.class, painter::restore);
  }

  /**
   * An error of PDFBox is thrown unchecked.
   */
  @Test
  @DisplayName("PDF: an error of PDFBox while drawing is thrown as an UncheckedIOException")
  void testError() {
    final IOException error = new IOException("fictitious");
    final UncheckedIOException thrown = assertThrows(UncheckedIOException.class, () -> PdfPainter.run(() -> {
      throw error;
    }));
    assertAll(() -> assertSame(error, thrown.getCause()), () -> assertFalse(thrown.getMessage().isEmpty()));
  }

}
