package ch.heig.sipa.slyum.render.uml14;

import ch.heig.sipa.slyum.geometry.Point;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Jumps}: the crossings of two segments and the half circles of a line over the lines under it, as
 * Slyum 5.x drew them.
 */
final class JumpsTest {

  /** The radius of the jumps, the medium size of Slyum 5.x. */
  private static final double RADIUS = DiagramStyle.DEFAULT_JUMPS;

  /** The precision of the comparisons of coordinates. */
  private static final double EPSILON = 1e-9;
  /** The length of the route of the tests. */
  private static final double LENGTH = 100;
  /** The middle of the route; also the half height of the vertical segments. */
  private static final double MIDDLE = LENGTH / 2;
  /** A quarter of the route. */
  private static final double QUARTER = LENGTH / 4;
  /** A small distance from the route. */
  private static final double OFFSET = 10;
  /** A crossing too close to the start of the route. */
  private static final double NEAR_START = 3;
  /** The first crossing drawn. */
  private static final double FIRST = 30;
  /** A crossing too close to the first one. */
  private static final double TOO_CLOSE = 35;
  /** The second crossing drawn. */
  private static final double SECOND = 70;
  /** A crossing too close to the end of the route. */
  private static final double NEAR_END = 97;
  /** A horizontal route, from left to right. */
  private static final List<Point> ROUTE = List.of(Point.ORIGIN, new Point(LENGTH, 0));
  /** The number of points of a half circle. */
  private static final int ARC_POINTS = Jumps.STEPS + 1;

  /**
   * Returns a vertical segment crossing the abscissa axis.
   *
   * @param x its abscissa.
   *
   * @return the segment, from above to below the axis.
   */
  private static List<Point> vertical(final double x) {
    return List.of(new Point(x, -MIDDLE), new Point(x, MIDDLE));
  }

  /**
   * Two segments cross where they meet strictly inside both of them.
   */
  @Test
  @DisplayName("Jumps: two segments cross only strictly inside both of them, never when parallel")
  void testCrossing() {
    final Point end = new Point(LENGTH, 0);
    assertAll(
        () -> assertEquals(QUARTER / LENGTH, Jumps.crossing(Point.ORIGIN, end, new Point(QUARTER, -OFFSET),
                                                            new Point(QUARTER, OFFSET)), EPSILON),
        () -> assertTrue(Double.isNaN(Jumps.crossing(Point.ORIGIN, end, new Point(0, OFFSET),
                                                     new Point(LENGTH, OFFSET))), "parallel"),
        () -> assertTrue(Double.isNaN(Jumps.crossing(Point.ORIGIN, end, new Point(MIDDLE, 0),
                                                     new Point(MIDDLE, OFFSET))), "touching"),
        () -> assertTrue(Double.isNaN(Jumps.crossing(Point.ORIGIN, end, new Point(LENGTH + OFFSET, -OFFSET),
                                                     new Point(LENGTH + OFFSET, OFFSET))), "beyond"),
        () -> assertTrue(Double.isNaN(Jumps.crossing(Point.ORIGIN, end, new Point(MIDDLE, OFFSET),
                                                     new Point(MIDDLE, 2 * OFFSET))), "apart"));
  }

  /**
   * A line without line under it, or crossing none, is its route.
   */
  @Test
  @DisplayName("Jumps: a line crossing no line under it, or without jumps, is drawn as its route")
  void testNoJump() {
    assertAll(
        () -> assertSame(ROUTE, Jumps.path(ROUTE, List.of(vertical(MIDDLE)), 0)),
        () -> assertSame(ROUTE, Jumps.path(ROUTE, List.of(), RADIUS)),
        () -> assertSame(ROUTE, Jumps.path(ROUTE, List.of(List.of(new Point(0, OFFSET), new Point(LENGTH, OFFSET))),
                                           RADIUS)));
  }

  /**
   * At a crossing, the line draws a half circle of the radius of Slyum 5.x above a line drawn from left to right.
   */
  @Test
  @DisplayName("Jumps: a line jumps over a line under it with a half circle of radius 6, above it")
  void testJump() {
    final List<Point> path = Jumps.path(ROUTE, List.of(vertical(MIDDLE)), RADIUS);
    final Point top = path.get(1 + Jumps.STEPS / 2);
    assertAll(
        () -> assertEquals(2 + ARC_POINTS, path.size()),
        () -> assertEquals(ROUTE.getFirst(), path.getFirst()),
        () -> assertEquals(ROUTE.getLast(), path.getLast()),
        () -> assertEquals(MIDDLE - RADIUS, path.get(1).x(), EPSILON),
        () -> assertEquals(0, path.get(1).y(), EPSILON),
        () -> assertEquals(MIDDLE, top.x(), EPSILON),
        () -> assertEquals(-RADIUS, top.y(), EPSILON),
        () -> assertEquals(MIDDLE + RADIUS, path.get(ARC_POINTS).x(), EPSILON));
  }

  /**
   * The jumps follow the order along the segment; a crossing too close to an end of the segment, or to the previous
   * jump, is not drawn; a segment too short has no jump.
   */
  @Test
  @DisplayName("Jumps: in order along the line, none near a bend or overlapping the previous one")
  void testSkipped() {
    final List<Point> path = Jumps.path(ROUTE, List.of(vertical(SECOND), vertical(NEAR_START), vertical(FIRST),
                                                       vertical(TOO_CLOSE), vertical(NEAR_END)), RADIUS);
    final List<Point> shortRoute = List.of(Point.ORIGIN, new Point(OFFSET, 0));
    assertAll(
        () -> assertEquals(2 + 2 * ARC_POINTS, path.size()),
        () -> assertEquals(FIRST - RADIUS, path.get(1).x(), EPSILON),
        () -> assertEquals(SECOND - RADIUS, path.get(1 + ARC_POINTS).x(), EPSILON),
        () -> assertSame(shortRoute, Jumps.path(shortRoute, List.of(vertical(OFFSET / 2)), RADIUS)));
  }

  /**
   * Every segment of a broken line jumps over the lines under it.
   */
  @Test
  @DisplayName("Jumps: every segment of a broken line jumps")
  void testBrokenLine() {
    final List<Point> route = List.of(Point.ORIGIN, new Point(LENGTH, 0), new Point(LENGTH, LENGTH));
    final List<Point> under = List.of(new Point(MIDDLE, -MIDDLE), new Point(MIDDLE, MIDDLE),
                                      new Point(LENGTH + MIDDLE, MIDDLE));
    assertEquals(route.size() + 2 * ARC_POINTS, Jumps.path(route, List.of(under), RADIUS).size());
  }

}
