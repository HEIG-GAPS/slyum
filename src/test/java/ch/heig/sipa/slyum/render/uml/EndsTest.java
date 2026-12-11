package ch.heig.sipa.slyum.render.uml;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.render.LineStyle;
import ch.heig.sipa.slyum.render.RecordingPainter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Ends}: the shapes of the ends of the links, in the UML 1.4 notation, drawn at the tip of a horizontal
 * segment from the origin to {@link #TIP}.
 */
final class EndsTest {

  /** The length of the diamond of an aggregation (decided by the maintainer on 2026-12-11). */
  private static final double AGGREGATION_LENGTH = 16;
  /** The width of the diamond of an aggregation. */
  private static final double AGGREGATION_WIDTH = 10;
  /** The size of the diamond of an n-ary association placed automatically. */
  private static final double NARY_SIZE = 30;
  /** The abscissa of the tip of the segment. */
  private static final double TIP_X = 100;
  /** The tip of the segment, on the classifier. */
  private static final Point TIP = new Point(TIP_X, 0);
  /** The colour of the line. */
  private static final Rgb LINE = Rgb.of(0x40, 0x40, 0x40);
  /** The colour of the background, inside the hollow shapes. */
  private static final Rgb BACKGROUND = Rgb.of(0xf1, 0xf1, 0xf3);

  /**
   * Draws an end at the tip of the segment.
   *
   * @param end the end.
   *
   * @return the surface.
   */
  private static RecordingPainter paint(final Ends end) {
    final RecordingPainter painter = new RecordingPainter();
    end.paint(painter, Point.ORIGIN, TIP, LINE, BACKGROUND);
    return painter;
  }

  /**
   * Returns the points of the first operation of a name.
   *
   * @param painter the surface.
   * @param name the name of the operation.
   *
   * @return its points.
   */
  private static List<?> points(final RecordingPainter painter, final String name) {
    return painter.calls(name).getFirst().argument(0, List.class);
  }

  /**
   * No end and a segment of length zero draw nothing.
   */
  @Test
  @DisplayName("Ends: no end, or a segment of length zero, draws nothing")
  void testNothing() {
    final RecordingPainter zero = new RecordingPainter();
    Ends.TRIANGLE.paint(zero, TIP, TIP, LINE, BACKGROUND);
    assertAll(
        () -> assertTrue(paint(Ends.NONE).calls().isEmpty()),
        () -> assertTrue(zero.calls().isEmpty()));
  }

  /**
   * Generalization: a hollow triangle at the parent, its tip on the classifier.
   */
  @Test
  @DisplayName("Generalization: a hollow triangle at the parent, filled with the background")
  void testTriangle() {
    final RecordingPainter painter = paint(Ends.TRIANGLE);
    final List<Point> triangle = List.of(TIP, new Point(TIP_X - Ends.ARROW_LENGTH, Ends.ARROW_HALF_WIDTH),
                                         new Point(TIP_X - Ends.ARROW_LENGTH, -Ends.ARROW_HALF_WIDTH));
    assertAll(
        () -> assertEquals(triangle, points(painter, RecordingPainter.FILL_POLYGON)),
        () -> assertEquals(BACKGROUND, painter.calls(RecordingPainter.FILL_POLYGON).getFirst().fill()),
        () -> assertEquals(triangle, points(painter, RecordingPainter.STROKE_POLYGON)),
        () -> assertEquals(LINE, painter.calls(RecordingPainter.STROKE_POLYGON).getFirst().stroke()),
        () -> assertEquals(LineStyle.SOLID, painter.calls(RecordingPainter.STROKE_POLYGON).getFirst().style()));
  }

  /**
   * Aggregation: a hollow diamond at the aggregate.
   */
  @Test
  @DisplayName("Aggregation: a hollow diamond at the aggregate, filled with the background")
  void testHollowDiamond() {
    final RecordingPainter painter = paint(Ends.HOLLOW_DIAMOND);
    final List<Point> diamond = List.of(TIP, new Point(TIP_X - Ends.DIAMOND_HALF_LENGTH, Ends.DIAMOND_HALF_WIDTH),
                                        new Point(TIP_X - 2 * Ends.DIAMOND_HALF_LENGTH, 0),
                                        new Point(TIP_X - Ends.DIAMOND_HALF_LENGTH, -Ends.DIAMOND_HALF_WIDTH));
    assertAll(
        () -> assertEquals(diamond, points(painter, RecordingPainter.FILL_POLYGON)),
        () -> assertEquals(BACKGROUND, painter.calls(RecordingPainter.FILL_POLYGON).getFirst().fill()),
        () -> assertEquals(diamond, points(painter, RecordingPainter.STROKE_POLYGON)));
  }

  /**
   * The diamond of an aggregation or of a composition, 16 by 10, is noticeably smaller than the diamond of an n-ary
   * association placed automatically, 30 by 30 (UML 2.5.1, §11.5.4, decided by the maintainer on 2026-12-11).
   */
  @Test
  @DisplayName("Aggregation: its diamond is smaller than the diamond of an n-ary association")
  void testDiamondSmallerThanNary() {
    assertAll(
        () -> assertEquals(AGGREGATION_LENGTH, 2 * Ends.DIAMOND_HALF_LENGTH),
        () -> assertEquals(AGGREGATION_WIDTH, 2 * Ends.DIAMOND_HALF_WIDTH),
        () -> assertEquals(NARY_SIZE, ClassDiagramFigures.DIAMOND));
  }

  /**
   * Composition: a diamond filled with the colour of the line.
   */
  @Test
  @DisplayName("Composition: a diamond filled with the colour of the line")
  void testFilledDiamond() {
    final RecordingPainter painter = paint(Ends.FILLED_DIAMOND);
    assertAll(
        () -> assertEquals(LINE, painter.calls(RecordingPainter.FILL_POLYGON).getFirst().fill()),
        () -> assertEquals(1, painter.calls(RecordingPainter.STROKE_POLYGON).size()));
  }

  /**
   * Navigability and dependency: an open arrow, two strokes meeting at the tip, nothing filled.
   */
  @Test
  @DisplayName("Navigability: an open arrow whose strokes meet at the tip, nothing filled")
  void testArrow() {
    final RecordingPainter painter = paint(Ends.ARROW);
    assertAll(
        () -> assertEquals(List.of(new Point(TIP_X - Ends.ARROW_LENGTH, Ends.ARROW_HALF_WIDTH), TIP,
                                   new Point(TIP_X - Ends.ARROW_LENGTH, -Ends.ARROW_HALF_WIDTH)),
                           points(painter, RecordingPainter.STROKE_POLYLINE)),
        () -> assertTrue(painter.calls(RecordingPainter.FILL_POLYGON).isEmpty()));
  }

  /**
   * Inner class: a circled cross at the enclosing classifier, the circle touching the tip.
   */
  @Test
  @DisplayName("Inner class: a circled cross at the enclosing classifier")
  void testAnchor() {
    final RecordingPainter painter = paint(Ends.ANCHOR);
    final double centre = TIP_X - Ends.ANCHOR_RADIUS;
    final Rectangle circle = new Rectangle(centre - Ends.ANCHOR_RADIUS, -Ends.ANCHOR_RADIUS, 2 * Ends.ANCHOR_RADIUS,
                                           2 * Ends.ANCHOR_RADIUS);
    assertAll(
        () -> assertEquals(circle, painter.calls(RecordingPainter.FILL_OVAL).getFirst().argument(0, Rectangle.class)),
        () -> assertEquals(BACKGROUND, painter.calls(RecordingPainter.FILL_OVAL).getFirst().fill()),
        () -> assertEquals(circle, painter.calls(RecordingPainter.STROKE_OVAL).getFirst()
                                          .argument(0, Rectangle.class)),
        () -> assertEquals(List.of(new Point(TIP_X - 2 * Ends.ANCHOR_RADIUS, 0), TIP),
                           painter.calls(RecordingPainter.STROKE_POLYLINE).getFirst().argument(0, List.class)),
        () -> assertEquals(List.of(new Point(centre, Ends.ANCHOR_RADIUS), new Point(centre, -Ends.ANCHOR_RADIUS)),
                           painter.calls(RecordingPainter.STROKE_POLYLINE).get(1).argument(0, List.class)));
  }

}
