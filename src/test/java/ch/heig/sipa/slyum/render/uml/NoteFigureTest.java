package ch.heig.sipa.slyum.render.uml;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.Note;
import ch.heig.sipa.slyum.render.FixedMeasurer;
import ch.heig.sipa.slyum.render.FontSpec;
import ch.heig.sipa.slyum.render.RecordingPainter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests of {@link NoteFigure}: the folded corner, and the text wrapped at the width of the note, which grows in height
 * to show it.
 */
final class NoteFigureTest {

  /** The width of the note of the tests: room for 11 characters of {@link FixedMeasurer} on a line. */
  private static final double WIDTH = 100;
  /** The height of the note of the tests: room for three lines. */
  private static final double HEIGHT = 50;
  /** The width of a note smaller than the fold. */
  private static final double NARROW = 6;
  /** The step of the grid of the tests. */
  private static final double GRID = 20;
  /** The width of the text of the note of the tests. */
  private static final double TEXT_WIDTH = WIDTH - 2 * NoteFigure.MARGIN - NoteFigure.FOLD;
  /** The width of seven characters of {@link FixedMeasurer}. */
  private static final double SEVEN = 7 * FixedMeasurer.CHAR_WIDTH;
  /** The bounds of the note of the tests. */
  private static final Rectangle BOUNDS = new Rectangle(0, 0, WIDTH, HEIGHT);
  /** A dark colour. */
  private static final Rgb DARK = Rgb.of(0x10, 0x10, 0x40);

  /**
   * Returns the figure of a note.
   *
   * @param text the text.
   * @param bounds the bounds.
   * @param color the colour.
   *
   * @return the figure.
   */
  private static NoteFigure figure(final String text, final Rectangle bounds, final Rgb color) {
    return NoteFigure.layout(new Note(1, text, bounds, color, List.of()), DiagramStyle.DEFAULT, new FixedMeasurer(), 0);
  }

  /**
   * Wraps a text with the measure of the tests.
   *
   * @param text the text.
   * @param width the width available.
   *
   * @return the lines.
   */
  private static List<String> wrap(final String text, final double width) {
    return NoteText.wrap(text, DiagramStyle.DEFAULT.font(), width, new FixedMeasurer()).stream()
                   .map(NoteText.Line::text).toList();
  }

  /**
   * The text is wrapped between its words, keeps the lines broken by the user, and a word wider than the note is cut,
   * never inside a character.
   */
  @Test
  @DisplayName("Note: the text is wrapped at the width of the note, a word too wide is cut")
  void testWrap() {
    assertAll(
        () -> assertEquals(List.of("one two", "three"), wrap("one two three", SEVEN)),
        () -> assertEquals(List.of("a", "", "b"), wrap("a\n\nb", SEVEN)),
        () -> assertEquals(List.of(""), wrap("", SEVEN)),
        () -> assertEquals(List.of("abcdefghijk", "lmnopqrstuv", "wxyz"),
                           wrap("abcdefghijklmnopqrstuvwxyz", TEXT_WIDTH)),
        () -> assertEquals(List.of("x", "abcdefghijk", "lmnop"), wrap("x abcdefghijklmnop", TEXT_WIDTH)),
        () -> assertEquals(List.of("a", "b"), wrap("ab", 0)),
        () -> assertEquals(List.of("\uD83D\uDE00", "\uD83D\uDE00"),
                           wrap("\uD83D\uDE00\uD83D\uDE00", 2 * FixedMeasurer.CHAR_WIDTH)));
  }

  /**
   * The note grows in height to show every line of its text; a note taller than its text keeps its height.
   */
  @Test
  @DisplayName("Note: the note grows in height to show its whole text, never shrinks")
  void testHeight() {
    final String text = "1\n2\n3\n4\n5";
    final double needed = 2 * NoteFigure.MARGIN + 5 * FixedMeasurer.LINE_HEIGHT;
    final NoteFigure grown = figure(text, BOUNDS, Rgb.WHITE);
    final NoteFigure tall = figure(text, new Rectangle(0, 0, WIDTH, 2 * needed), Rgb.WHITE);
    assertAll(
        () -> assertEquals(new Rectangle(0, 0, WIDTH, needed), grown.bounds()),
        () -> assertEquals(List.of("1", "2", "3", "4", "5"),
                           grown.lines().stream().map(NoteText.Line::text).toList()),
        () -> assertEquals(2 * needed, tall.bounds().height()),
        () -> assertEquals(BOUNDS, figure("", BOUNDS, Rgb.WHITE).bounds()));
  }

  /**
   * The outline has its top right corner folded, the fold never larger than the note.
   */
  @Test
  @DisplayName("Note: the top right corner is folded, the fold never larger than the note")
  void testOutline() {
    final NoteFigure figure = figure("", BOUNDS, Rgb.WHITE);
    final NoteFigure narrow = figure("", new Rectangle(0, 0, NARROW, HEIGHT), Rgb.WHITE);
    assertAll(
        () -> assertEquals(BOUNDS, figure.bounds()),
        () -> assertEquals(List.of(Point.ORIGIN, new Point(WIDTH - NoteFigure.FOLD, 0),
                                   new Point(WIDTH, NoteFigure.FOLD), new Point(WIDTH, HEIGHT),
                                   new Point(0, HEIGHT)), figure.outline()),
        () -> assertEquals(new Point(0, 0), narrow.outline().get(1)),
        () -> assertEquals(new Point(NARROW, NARROW), narrow.outline().get(2)));
  }

  /**
   * The note is filled with its colour, outlined, its fold drawn, and every line of its wrapped text drawn.
   */
  @Test
  @DisplayName("Note: every line of its wrapped text is drawn")
  void testPaint() {
    final RecordingPainter painter = new RecordingPainter();
    figure("A very long first line\nSecond\nThird\nFourth", BOUNDS, Rgb.WHITE).paint(painter, DiagramStyle.DEFAULT);
    final double foldX = WIDTH - NoteFigure.FOLD;
    assertAll(
        () -> assertEquals(Rgb.WHITE, painter.calls(RecordingPainter.FILL_POLYGON).getFirst().fill()),
        () -> assertEquals(DiagramStyle.DEFAULT.border(),
                           painter.calls(RecordingPainter.STROKE_POLYGON).getFirst().stroke()),
        () -> assertEquals(List.of(new Point(foldX, 0), new Point(foldX, NoteFigure.FOLD),
                                   new Point(WIDTH, NoteFigure.FOLD)),
                           painter.calls(RecordingPainter.STROKE_POLYLINE).getFirst().argument(0, List.class)),
        () -> assertEquals(List.of("A very long", "first line", "Second", "Third", "Fourth"), painter.texts()),
        () -> assertEquals(new Point(NoteFigure.MARGIN, NoteFigure.MARGIN + FixedMeasurer.ASCENT),
                           painter.calls(RecordingPainter.FILL_TEXT).getFirst().argument(1, Point.class)),
        () -> assertEquals(DiagramStyle.DEFAULT.text(), painter.calls(RecordingPainter.FILL_TEXT).getFirst().fill()));
  }

  /**
   * The text of a dark note is white.
   */
  @Test
  @DisplayName("Note: the text of a dark note is white")
  void testDark() {
    final RecordingPainter painter = new RecordingPainter();
    figure("Dark", BOUNDS, DARK).paint(painter, DiagramStyle.DEFAULT);
    assertEquals(Rgb.WHITE, painter.calls(RecordingPainter.FILL_TEXT).getFirst().fill());
  }

  /**
   * The pieces of a line are drawn one after the other, each in its font; an item of a list is drawn after its bullet.
   */
  @Test
  @DisplayName("Note: **bold** and *italic* are drawn in their font, an item of a list after a bullet")
  void testPaintMarkdown() {
    final RecordingPainter painter = new RecordingPainter();
    figure("a **b** *c*\n- d", BOUNDS, Rgb.WHITE).paint(painter, DiagramStyle.DEFAULT);
    final List<RecordingPainter.Call> texts = painter.calls(RecordingPainter.FILL_TEXT);
    final FontSpec font = DiagramStyle.DEFAULT.font();
    final double first = NoteFigure.MARGIN + FixedMeasurer.ASCENT;
    final double item = first + FixedMeasurer.LINE_HEIGHT;
    final double step = FixedMeasurer.CHAR_WIDTH;
    final double left = NoteFigure.MARGIN;
    assertAll(
        () -> assertEquals(List.of("a ", "b ", "c", NoteText.BULLET, "d"), painter.texts()),
        () -> assertEquals(List.of(font, font.withBold(true), font.withItalic(true), font, font),
                           texts.stream().map(call -> call.argument(2, FontSpec.class)).toList()),
        () -> assertEquals(List.of(new Point(left, first), new Point(left + 2 * step, first),
                                   new Point(left + 2 * (2 * step), first),
                                   new Point(left, item), new Point(left + 2 * step, item)),
                           texts.stream().map(call -> call.argument(1, Point.class)).toList()));
  }

  /**
   * With a grid, the width and the height of a note are rounded up to multiples of its step, its text wrapped at the
   * width rounded.
   */
  @Test
  @DisplayName("Figures: the width and the height of a note fill whole steps of the grid")
  void testGrid() {
    final NoteFigure figure = NoteFigure.layout(new Note(1, "Due", new Rectangle(0, 0, WIDTH + 1, HEIGHT + 1),
                                                         Rgb.WHITE, List.of()), DiagramStyle.DEFAULT,
                                                new FixedMeasurer(), GRID);
    assertEquals(new Rectangle(0, 0, WIDTH + GRID, HEIGHT + GRID / 2), figure.bounds());
  }

}
