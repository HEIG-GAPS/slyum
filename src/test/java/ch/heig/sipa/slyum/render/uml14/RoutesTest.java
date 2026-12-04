package ch.heig.sipa.slyum.render.uml14;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests of {@link Routes}.
 */
final class RoutesTest {

  /** The width of the nodes of the tests. */
  private static final double WIDTH = 100;
  /** The height of the nodes of the tests. */
  private static final double HEIGHT = 50;
  /** A distance far from the nodes. */
  private static final double FAR = 300;
  /** A small distance, under the distance of straightening. */
  private static final double NEAR = 10;
  /** A node at the origin. */
  private static final Rectangle ORIGIN_NODE = new Rectangle(0, 0, WIDTH, HEIGHT);
  /** A node far on the right, at the same height. */
  private static final Rectangle FAR_NODE = new Rectangle(FAR, 0, WIDTH, HEIGHT);

  /**
   * A bend dropped on a node of the link is removed.
   */
  @Test
  @DisplayName("Route: a bend dropped on a node of the link is removed")
  void testBendOnNode() {
    final Point start = new Point(WIDTH, HEIGHT / 2);
    final Point end = new Point(FAR, HEIGHT / 2);
    assertAll(
        () -> assertEquals(List.of(start, end),
                           Routes.tidy(List.of(start, new Point(NEAR, NEAR), end), ORIGIN_NODE, FAR_NODE)),
        () -> assertEquals(List.of(start, end),
                           Routes.tidy(List.of(start, new Point(FAR + NEAR, NEAR), end), ORIGIN_NODE, FAR_NODE)));
  }

  /**
   * A segment nearly horizontal or vertical is made exactly so.
   */
  @Test
  @DisplayName("Route: a segment nearly horizontal or vertical is straightened")
  void testStraighten() {
    final Point start = new Point(WIDTH, HEIGHT / 2);
    final Point end = new Point(FAR + WIDTH / 2, FAR);
    assertAll(
        () -> assertEquals(List.of(start, new Point(FAR / 2, start.y()), end),
                           Routes.tidy(List.of(start, new Point(FAR / 2, start.y() + NEAR), end), ORIGIN_NODE,
                                       FAR_NODE)),
        () -> assertEquals(List.of(start, new Point(FAR / 2, start.y()), new Point(FAR / 2, FAR), end),
                           Routes.tidy(List.of(start, new Point(FAR / 2, start.y()), new Point(FAR / 2 + NEAR, FAR),
                                               end), ORIGIN_NODE, FAR_NODE)));
  }

  /**
   * A bend on the straight line between its neighbours is removed.
   */
  @Test
  @DisplayName("Route: a bend that no longer bends the route is removed")
  void testUseless() {
    final Point start = new Point(WIDTH, HEIGHT / 2);
    final Point end = new Point(FAR, HEIGHT / 2);
    assertEquals(List.of(start, end), Routes.tidy(List.of(start, start.middle(end), end), ORIGIN_NODE, FAR_NODE));
  }

  /**
   * A child well below its parent gets a route in Z, turning half way.
   */
  @Test
  @DisplayName("Autopath: a child well below its parent gets a route in Z")
  void testZ() {
    final Rectangle child = new Rectangle(0, FAR, WIDTH, HEIGHT);
    final Rectangle parent = new Rectangle(FAR, 0, WIDTH, HEIGHT);
    final double turn = FAR - (FAR - (HEIGHT + Routes.Z_MARGIN)) / 2;
    assertEquals(List.of(new Point(WIDTH / 2, FAR), new Point(WIDTH / 2, turn), new Point(FAR + WIDTH / 2, turn),
                         new Point(FAR + WIDTH / 2, HEIGHT)), Routes.autopath(child, parent));
  }

  /**
   * A child beside its parent goes up and passes in the gap between them, on either side.
   */
  @Test
  @DisplayName("Autopath: a child beside its parent passes in the gap between them")
  void testBeside() {
    final Rectangle parent = new Rectangle(0, NEAR, WIDTH, HEIGHT);
    final Rectangle right = new Rectangle(FAR, 0, WIDTH, HEIGHT);
    final double up = -Routes.CHILD_OFFSET;
    final double under = NEAR + HEIGHT + Routes.PARENT_OFFSET;
    final double gap = (WIDTH + FAR) / 2;
    assertAll(
        () -> assertEquals(List.of(new Point(FAR + WIDTH / 2, 0), new Point(FAR + WIDTH / 2, up), new Point(gap, up),
                                   new Point(gap, under), new Point(WIDTH / 2, under),
                                   new Point(WIDTH / 2, NEAR + HEIGHT)), Routes.autopath(right, parent)),
        () -> assertEquals(gap, Routes.autopath(new Rectangle(0, 0, WIDTH, HEIGHT),
                                                new Rectangle(FAR, NEAR, WIDTH, HEIGHT)).get(2).x()));
  }

  /**
   * A child just under its parent, overlapping it horizontally, gets one vertical segment in the middle of the
   * overlap.
   */
  @Test
  @DisplayName("Autopath: a child just under its parent gets a vertical segment in the overlap")
  void testUnder() {
    final Rectangle parent = new Rectangle(WIDTH / 2, 0, WIDTH, HEIGHT);
    final Rectangle child = new Rectangle(0, HEIGHT + NEAR, WIDTH, HEIGHT);
    final double x = (WIDTH / 2 + WIDTH) / 2;
    assertEquals(List.of(new Point(x, HEIGHT + NEAR), new Point(x, HEIGHT)), Routes.autopath(child, parent));
  }

  /**
   * A child overlapping its parent goes round the side where both nodes are the most aligned.
   */
  @Test
  @DisplayName("Autopath: a child overlapping its parent goes round the side where they are the most aligned")
  void testRound() {
    final Rectangle child = new Rectangle(0, 0, WIDTH, HEIGHT);
    final Rectangle leftAligned = new Rectangle(NEAR, NEAR, WIDTH, HEIGHT);
    final Rectangle rightAligned = new Rectangle(NEAR * 2, NEAR, WIDTH - NEAR * 2, HEIGHT);
    assertAll(
        () -> assertEquals(-Routes.CHILD_OFFSET, Routes.autopath(child, leftAligned).get(2).x()),
        () -> assertEquals(WIDTH + Routes.CHILD_OFFSET, Routes.autopath(child, rightAligned).get(2).x()));
  }

}
