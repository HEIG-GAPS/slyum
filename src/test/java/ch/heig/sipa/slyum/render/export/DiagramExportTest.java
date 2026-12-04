package ch.heig.sipa.slyum.render.export;

import ch.heig.sipa.slyum.geometry.Dimension;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.persistence.legacy.SlyImporter;
import ch.heig.sipa.slyum.render.uml14.ClassDiagramFigures;
import ch.heig.sipa.slyum.render.uml14.DiagramStyle;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Element;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the exports of a class diagram: the formats, the options and the atomic writing of the files.
 */
final class DiagramExportTest {

  /** A diagram of the resources, written by Slyum 3.x, with classes, relations and notes. */
  private static final String DIAGRAM = "/ch/heig/sipa/slyum/persistence/legacy/"
                                        + "2013-09-09_diagram-test-big_0a00cba.sly";
  /** The name of the view shown in the title block. */
  private static final String TITLE = "Fictitious diagram";
  /** The description shown in the title block. */
  private static final String DESCRIPTION = "Fictitious information\non two lines";
  /** The options with a title block and the background. */
  private static final DiagramExport.Options DECORATED = new DiagramExport.Options(
      DiagramExport.MARGIN, new DiagramExport.TitleBlock(List.of(new DiagramExport.Field("View", TITLE),
                                                                 new DiagramExport.Field("Description", DESCRIPTION))),
      true);
  /** The style of Slyum 5.x with the gradient. */
  private static final DiagramStyle GRADIENT = new DiagramStyle(DiagramStyle.DEFAULT.font(),
                                                                DiagramStyle.DEFAULT.text(),
                                                                DiagramStyle.DEFAULT.border(),
                                                                DiagramStyle.DEFAULT.background(), true);
  /** The precision of the sizes read back. */
  private static final double PRECISION = 1e-2;
  /** The pixels of a small picture. */
  private static final int[] PIXELS = {0xFF000000, 0x80FFFFFF};
  /** A resolution. */
  private static final double DPI = 72;

  /** The measure of the texts. */
  private final FixedMeasurer measurer = new FixedMeasurer();
  /** The figures of the diagram. */
  private ClassDiagramFigures figures;

  /**
   * Lays the diagram of the resources out.
   *
   * @throws IOException if the diagram cannot be read.
   * @throws URISyntaxException if the resource has no valid address.
   */
  @BeforeEach
  void setUp() throws IOException, URISyntaxException {
    final URL url = Objects.requireNonNull(DiagramExportTest.class.getResource(DIAGRAM), DIAGRAM);
    final Project project = SlyImporter.read(Path.of(url.toURI()), "Diagram").project();
    figures = ClassDiagramFigures.layout(project, project.getDiagrams().getFirst(), GRADIENT, measurer);
  }

  /**
   * Writes an export into memory.
   *
   * @param format the format.
   * @param options the options.
   *
   * @return the document.
   *
   * @throws IOException if the document cannot be written.
   */
  private byte[] export(final DiagramExport.Format format, final DiagramExport.Options options) throws IOException {
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    DiagramExport.write(format, figures, GRADIENT, measurer, options, out);
    return out.toByteArray();
  }

  /**
   * Lists the files of a folder.
   *
   * @param folder the folder.
   *
   * @return the names of its files.
   *
   * @throws IOException if the folder cannot be listed.
   */
  private static List<String> files(final Path folder) throws IOException {
    try (Stream<Path> listed = Files.list(folder)) {
      return listed.map(path -> path.getFileName().toString()).toList();
    }
  }

  /**
   * The formats have their usual extensions.
   */
  @Test
  @DisplayName("Export: the formats have their usual extensions")
  void testExtension() {
    assertEquals(List.of("svg", "eps", "pdf"),
                 Arrays.stream(DiagramExport.Format.values()).map(DiagramExport.Format::extension).toList());
  }

  /**
   * Invalid options are rejected.
   */
  @Test
  @DisplayName("Export: a negative or infinite margin, a missing title block or text, is rejected")
  void testOptions() {
    final DiagramExport.TitleBlock none = DiagramExport.TitleBlock.NONE;
    final List<DiagramExport.Field> fields = new ArrayList<>(List.of(new DiagramExport.Field("View", TITLE)));
    final DiagramExport.TitleBlock block = new DiagramExport.TitleBlock(fields);
    fields.clear();
    assertAll(() -> assertThrows(IllegalArgumentException.class, () -> new DiagramExport.Options(-1, none, true)),
              () -> assertThrows(IllegalArgumentException.class,
                                 () -> new DiagramExport.Options(Double.NaN, none, true)),
              () -> assertThrows(IllegalArgumentException.class,
                                 () -> new DiagramExport.Options(Double.POSITIVE_INFINITY, none, true)),
              () -> assertThrows(NullPointerException.class, () -> new DiagramExport.Options(0, null, true)),
              () -> assertThrows(NullPointerException.class, () -> new DiagramExport.Field(null, "")),
              () -> assertThrows(NullPointerException.class, () -> new DiagramExport.Field("", null)),
              () -> assertThrows(NullPointerException.class, () -> new DiagramExport.TitleBlock(null)),
              () -> assertEquals(1, block.fields().size(), "the fields are copied"));
  }

  /**
   * The page is the drawing grown by the margin.
   */
  @Test
  @DisplayName("Export: the page is the bounds of the figures grown by the margin of Slyum 5.x")
  void testSize() {
    final Dimension size = DiagramExport.size(figures, GRADIENT, measurer, DiagramExport.Options.DEFAULT);
    assertAll(() -> assertEquals(figures.bounds().width() + 2 * DiagramExport.MARGIN, size.width(), PRECISION),
              () -> assertEquals(figures.bounds().height() + 2 * DiagramExport.MARGIN, size.height(), PRECISION));
  }

  /**
   * The SVG export is a valid document of the size of the page, with the name and the information.
   *
   * @throws Exception if the document cannot be written or parsed.
   */
  @Test
  @DisplayName("Export: SVG is a well-formed document of the page, with the name and the information")
  void testSvg() throws Exception {
    final String svg = new String(export(DiagramExport.Format.SVG, DECORATED), StandardCharsets.UTF_8);
    final Element root = SvgPainterTest.parse(svg).getDocumentElement();
    final Dimension size = DiagramExport.size(figures, GRADIENT, measurer, DECORATED);
    assertAll(() -> assertEquals(Decimals.format(size.width()), root.getAttribute("width")),
              () -> assertTrue(svg.contains(">" + TITLE + "</text>")),
              () -> assertTrue(svg.contains(">on two lines</text>")),
              () -> assertTrue(svg.contains("linearGradient")));
  }

  /**
   * The SVG export is the page painted on an SVG surface.
   *
   * @throws IOException if the document cannot be written.
   */
  @Test
  @DisplayName("Export: paint draws the same page as the export, for the PNG pictures of the application")
  void testPaint() throws IOException {
    final Dimension size = DiagramExport.size(figures, GRADIENT, measurer, DECORATED);
    final SvgPainter painter = new SvgPainter(measurer, size.width(), size.height());
    DiagramExport.paint(painter, figures, GRADIENT, DECORATED);
    assertEquals(painter.document(), new String(export(DiagramExport.Format.SVG, DECORATED), StandardCharsets.UTF_8));
  }

  /**
   * The EPS export declares the bounding box of the page.
   *
   * @throws IOException if the document cannot be written.
   */
  @Test
  @DisplayName("Export: EPS declares the bounding box of the page")
  void testEps() throws IOException {
    final String eps = new String(export(DiagramExport.Format.EPS, DiagramExport.Options.DEFAULT),
                                  StandardCharsets.US_ASCII);
    final Dimension size = DiagramExport.size(figures, GRADIENT, measurer, DiagramExport.Options.DEFAULT);
    assertAll(() -> assertTrue(eps.startsWith("%!PS-Adobe-3.0 EPSF-3.0\n")),
              () -> assertTrue(eps.contains("%%BoundingBox: 0 0 " + (long) Math.ceil(size.width()) + ' '
                                            + (long) Math.ceil(size.height()) + '\n')));
  }

  /**
   * The PDF export is a page of the size of the page, whose texts are extractable.
   *
   * @throws IOException if the document cannot be written or read.
   */
  @Test
  @DisplayName("Export: PDF is one page of the size of the page, with the name extractable")
  void testPdf() throws IOException {
    final Dimension size = DiagramExport.size(figures, GRADIENT, measurer, DECORATED);
    try (PDDocument document = Loader.loadPDF(export(DiagramExport.Format.PDF, DECORATED))) {
      final PDRectangle page = document.getPage(0).getMediaBox();
      assertAll(() -> assertEquals(size.width(), page.getWidth(), PRECISION),
                () -> assertEquals(size.height(), page.getHeight(), PRECISION),
                () -> assertTrue(new PDFTextStripper().getText(document).contains(TITLE)));
    }
  }

  /**
   * A file is saved through a temporary file, replacing the previous file, without leaving the temporary file.
   *
   * @param folder a temporary folder.
   *
   * @throws IOException if a file cannot be written or read.
   */
  @Test
  @DisplayName("Export: a file is saved atomically, replacing the previous one, without temporary file left")
  void testSave(@TempDir final Path folder) throws IOException {
    final Path file = folder.resolve("diagram.svg");
    Files.writeString(file, "previous");
    DiagramExport.save(DiagramExport.Format.SVG, figures, GRADIENT, measurer, DECORATED, file);
    assertAll(() -> assertArrayEquals(export(DiagramExport.Format.SVG, DECORATED), Files.readAllBytes(file)),
              () -> assertEquals(List.of("diagram.svg"), files(folder)));
  }

  /**
   * A file is moved without atomicity when the file system cannot move it atomically.
   *
   * @param folder a temporary folder.
   *
   * @throws IOException if a file cannot be written or read.
   */
  @Test
  @DisplayName("Export: without atomic move, the temporary file is moved plainly")
  void testPlainMove(@TempDir final Path folder) throws IOException {
    final Path file = folder.resolve("diagram.eps");
    final List<List<CopyOption>> moves = new ArrayList<>();
    DiagramExport.save(file, out -> out.write(PIXELS.length), (source, target, options) -> {
      moves.add(List.of(options));
      if (List.of(options).contains(StandardCopyOption.ATOMIC_MOVE)) {
        throw new AtomicMoveNotSupportedException(source.toString(), target.toString(), "fictitious");
      }
      Files.move(source, target, options);
    });
    assertAll(() -> assertArrayEquals(new byte[] {(byte) PIXELS.length}, Files.readAllBytes(file)),
              () -> assertEquals(List.of(List.of(StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING),
                                         List.of(StandardCopyOption.REPLACE_EXISTING)), moves),
              () -> assertEquals(List.of("diagram.eps"), files(folder)));
  }

  /**
   * A failure leaves the previous file as it was and deletes the temporary file.
   *
   * @param folder a temporary folder.
   *
   * @throws IOException if a file cannot be written or read.
   */
  @Test
  @DisplayName("Export: a failure leaves the previous file unchanged and no temporary file")
  void testFailure(@TempDir final Path folder) throws IOException {
    final Path file = folder.resolve("diagram.pdf");
    Files.writeString(file, "previous");
    final IOException error = new IOException("fictitious");
    final IOException thrown = assertThrows(IOException.class, () -> DiagramExport.save(file, out -> {
      throw error;
    }, Files::move));
    assertAll(() -> assertSame(error, thrown), () -> assertEquals("previous", Files.readString(file)),
              () -> assertEquals(List.of("diagram.pdf"), files(folder)));
  }

  /**
   * A picture is saved as a PNG file.
   *
   * @param folder a temporary folder.
   *
   * @throws IOException if a file cannot be written or read.
   */
  @Test
  @DisplayName("Export: a picture is saved atomically as a PNG file")
  void testPng(@TempDir final Path folder) throws IOException {
    final Path file = folder.resolve("diagram.png");
    DiagramExport.savePng(PIXELS, PIXELS.length, 1, DPI, file);
    final Path invalid = folder.resolve("invalid.png");
    assertAll(() -> assertArrayEquals(PngEncoder.encode(PIXELS, PIXELS.length, 1, DPI), Files.readAllBytes(file)),
              () -> assertThrows(IllegalArgumentException.class,
                                 () -> DiagramExport.savePng(PIXELS, 1, 1, DPI, invalid)),
              () -> assertEquals(List.of("diagram.png"), files(folder)));
  }

  /**
   * A picture is saved atomically as a JPEG file; an invalid picture writes nothing.
   *
   * @param folder a temporary folder.
   *
   * @throws IOException if the file cannot be written.
   */
  @Test
  @DisplayName("Export: a picture is saved atomically as a JPEG file")
  void testJpeg(@TempDir final Path folder) throws IOException {
    final Path file = folder.resolve("diagram.jpg");
    DiagramExport.saveJpeg(PIXELS, PIXELS.length, 1, DPI, file);
    final Path invalid = folder.resolve("invalid.jpg");
    assertAll(() -> assertArrayEquals(JpegEncoder.encode(PIXELS, PIXELS.length, 1, DPI), Files.readAllBytes(file)),
              () -> assertThrows(IllegalArgumentException.class,
                                 () -> DiagramExport.saveJpeg(PIXELS, 1, 1, DPI, invalid)),
              () -> assertEquals(List.of("diagram.jpg"), files(folder)));
  }

}
