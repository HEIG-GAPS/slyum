package ch.heig.sipa.slyum.render.uml;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link LabelPlaces}: a label of a link neither crosses its line nor hides behind an element after the link
 * moved (issue 126 of GitLab).
 */
final class LabelPlacesTest {

  /** The length of the route of the tests. */
  private static final double LENGTH = 200;
  /** The width of the labels of the tests. */
  private static final double WIDTH = 30;
  /** The height of the labels of the tests. */
  private static final double HEIGHT = 14;
  /** The ordinate of the route of the tests. */
  private static final double LINE = 100;
  /** A horizontal route, at the ordinate {@link #LINE}. */
  private static final List<Point> ROUTE = List.of(new Point(0, LINE), new Point(LENGTH, LINE));
  /** The abscissa of the labels of the tests. */
  private static final double X = 50;
  /** The side of the box of the tests of the clipping, from its corner at ({@code SIDE}, {@code SIDE}). */
  private static final double SIDE = 10;
  /** A far coordinate, beyond the box of the tests of the clipping. */
  private static final double FAR = 4 * SIDE;
  /** The half of {@link #SIDE}. */
  private static final double HALF = SIDE / 2;
  /** The middle of the box of the tests of the clipping. */
  private static final double MIDDLE = 2 * SIDE;

  /**
   * A label away from the line and from the obstacles stays where it is; one touching its line, as placed
   * automatically, is free too.
   */
  @Test
  @DisplayName("Label: a label away from its line and the elements, or touching its line, stays where it is")
  void testFree() {
    final Rectangle away = new Rectangle(X, X, WIDTH, HEIGHT);
    final Rectangle touching = new Rectangle(X, LINE - HEIGHT, WIDTH, HEIGHT);
    assertAll(
        () -> assertEquals(away, LabelPlaces.free(away, ROUTE, List.of())),
        () -> assertTrue(LabelPlaces.isFree(touching, ROUTE, List.of())),
        () -> assertEquals(touching, LabelPlaces.free(touching, ROUTE, List.of())));
  }

  /**
   * A label crossed by its line moves to the closest place where it is not, by steps of {@link LabelPlaces#STEP}.
   */
  @Test
  @DisplayName("Label: a label crossed by its line moves to the closest free place")
  void testCrossed() {
    final Rectangle crossed = new Rectangle(X, LINE - HEIGHT / 2, WIDTH, HEIGHT);
    final Rectangle placed = LabelPlaces.free(crossed, ROUTE, List.of());
    assertAll(
        () -> assertFalse(LabelPlaces.isFree(crossed, ROUTE, List.of())),
        () -> assertTrue(LabelPlaces.isFree(placed, ROUTE, List.of())),
        () -> assertEquals(crossed.x(), placed.x()),
        () -> assertTrue(Math.abs(placed.y() - crossed.y()) <= 2 * LabelPlaces.STEP));
  }

  /**
   * A label hiding behind an element moves out of it, with a gap; a label with no free place nearby stays where it
   * is.
   */
  @Test
  @DisplayName("Label: a label behind an element moves out of it; without free place nearby it stays")
  void testObstacle() {
    final Rectangle element = new Rectangle(X - SIDE, MIDDLE, X + SIDE, FAR);
    final Rectangle behind = new Rectangle(X, X - MIDDLE, WIDTH, HEIGHT);
    final Rectangle placed = LabelPlaces.free(behind, ROUTE, List.of(element));
    final Rectangle wall = new Rectangle(-LENGTH * SIDE, -LENGTH * SIDE, 2 * LENGTH * SIDE, 2 * LENGTH * SIDE);
    assertAll(
        () -> assertTrue(LabelPlaces.isFree(placed, ROUTE, List.of(element))),
        () -> assertFalse(placed.grow(LabelPlaces.GAP).intersects(element)),
        () -> assertEquals(behind, LabelPlaces.free(behind, ROUTE, List.of(wall))));
  }

  /**
   * The clipping of a segment by a rectangle: a segment inside, through, along a side, beside it, or parallel to a
   * side outside of it.
   */
  @Test
  @DisplayName("Label: a segment crosses a rectangle when a part of it is inside, sides included")
  void testCrosses() {
    final Rectangle box = new Rectangle(SIDE, SIDE, MIDDLE, MIDDLE);
    assertAll(
        () -> assertTrue(LabelPlaces.crosses(box, new Point(SIDE + HALF, SIDE + HALF), new Point(MIDDLE, MIDDLE))),
        () -> assertTrue(LabelPlaces.crosses(box, new Point(0, 0), new Point(FAR, FAR))),
        () -> assertTrue(LabelPlaces.crosses(box, new Point(0, MIDDLE), new Point(FAR, MIDDLE))),
        () -> assertTrue(LabelPlaces.crosses(box, new Point(MIDDLE, 0), new Point(MIDDLE, FAR))),
        () -> assertTrue(LabelPlaces.crosses(box, new Point(0, SIDE), new Point(FAR, SIDE))),
        () -> assertFalse(LabelPlaces.crosses(box, new Point(0, HALF), new Point(FAR, HALF))),
        () -> assertFalse(LabelPlaces.crosses(box, new Point(HALF, 0), new Point(HALF, FAR))),
        () -> assertFalse(LabelPlaces.crosses(box, new Point(0, 0), new Point(HALF, FAR))),
        () -> assertFalse(LabelPlaces.crosses(box, new Point(FAR, 0), new Point(0, -FAR))),
        () -> assertFalse(LabelPlaces.crosses(box, new Point(0, FAR - HALF), new Point(FAR - HALF, FAR + SIDE))));
  }

}
