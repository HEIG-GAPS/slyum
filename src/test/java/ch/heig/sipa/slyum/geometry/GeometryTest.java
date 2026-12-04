package ch.heig.sipa.slyum.geometry;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Point}, {@link Dimension} and {@link Rectangle}.
 */
final class GeometryTest {

  /** The left side of the rectangle of the tests. */
  private static final double LEFT = 10;
  /** The top side of the rectangle of the tests. */
  private static final double TOP = 20;
  /** The width of the rectangle of the tests. */
  private static final double WIDTH = 100;
  /** The height of the rectangle of the tests. */
  private static final double HEIGHT = 50;
  /** A distance used to move or grow. */
  private static final double STEP = 5;
  /** The rectangle of the tests. */
  private static final Rectangle BOX = new Rectangle(LEFT, TOP, WIDTH, HEIGHT);
  /** The right side of the rectangle of the tests. */
  private static final double RIGHT = LEFT + WIDTH;
  /** The bottom side of the rectangle of the tests. */
  private static final double BOTTOM = TOP + HEIGHT;
  /** The centre of the rectangle of the tests. */
  private static final Point CENTRE = new Point(LEFT + WIDTH / 2, TOP + HEIGHT / 2);
  /** A small rectangle at the origin. */
  private static final Rectangle SMALL = new Rectangle(0, 0, STEP, STEP);

  /**
   * The points move, measure their distance, find their middle and snap to a grid.
   */
  @Test
  @DisplayName("A point moves, measures, finds a middle and snaps to a grid")
  void testPoint() {
    final Point point = new Point(STEP, STEP);
    assertAll(
        () -> assertEquals(new Point(STEP + 1, STEP + 2), point.translate(1, 2)),
        () -> assertEquals(Math.hypot(STEP, STEP), Point.ORIGIN.distance(point)),
        () -> assertEquals(new Point(STEP / 2, STEP / 2), Point.ORIGIN.middle(point)),
        () -> assertEquals(new Point(LEFT, LEFT), new Point(LEFT + 2, LEFT - 2).snap(LEFT)),
        () -> assertThrows(IllegalArgumentException.class, () -> point.snap(0)));
  }

  /**
   * The sizes cannot be negative and their union takes the largest of each.
   */
  @Test
  @DisplayName("A size is not negative and the union takes the largest width and height")
  void testDimension() {
    assertAll(
        () -> assertEquals(new Dimension(STEP, LEFT), new Dimension(STEP, 2).union(new Dimension(1, LEFT))),
        () -> assertEquals(0, Dimension.EMPTY.width()),
        () -> assertThrows(IllegalArgumentException.class, () -> new Dimension(-1, 0)),
        () -> assertThrows(IllegalArgumentException.class, () -> new Dimension(0, -1)));
  }

  /**
   * The rectangles are built from points and sizes and give their sides, centre and size.
   */
  @Test
  @DisplayName("A rectangle is built from points and gives its sides and centre")
  void testRectangle() {
    assertAll(
        () -> assertEquals(BOX, Rectangle.of(new Point(LEFT, TOP), new Dimension(WIDTH, HEIGHT))),
        () -> assertEquals(BOX, Rectangle.between(new Point(RIGHT, BOTTOM), new Point(LEFT, TOP))),
        () -> assertEquals(new Point(LEFT, TOP), BOX.location()),
        () -> assertEquals(new Dimension(WIDTH, HEIGHT), BOX.size()),
        () -> assertEquals(RIGHT, BOX.maxX()),
        () -> assertEquals(BOTTOM, BOX.maxY()),
        () -> assertEquals(CENTRE, BOX.center()),
        () -> assertThrows(IllegalArgumentException.class, () -> new Rectangle(0, 0, -1, 0)),
        () -> assertThrows(IllegalArgumentException.class, () -> new Rectangle(0, 0, 0, -1)));
  }

  /**
   * The containment of a point includes the sides.
   */
  @Test
  @DisplayName("A rectangle contains a point, sides included")
  void testContainsPoint() {
    assertAll(
        () -> assertTrue(BOX.contains(new Point(LEFT, TOP))),
        () -> assertTrue(BOX.contains(new Point(RIGHT, BOTTOM))),
        () -> assertFalse(BOX.contains(new Point(LEFT - 1, TOP))),
        () -> assertFalse(BOX.contains(new Point(RIGHT + 1, TOP))),
        () -> assertFalse(BOX.contains(new Point(LEFT, TOP - 1))),
        () -> assertFalse(BOX.contains(new Point(LEFT, BOTTOM + 1))));
  }

  /**
   * The containment of a rectangle and the intersection include the sides.
   */
  @Test
  @DisplayName("A rectangle contains rectangles, sides included, and detects overlaps")
  void testContainsRectangle() {
    assertAll(
        () -> assertTrue(BOX.contains(SMALL.moveTo(CENTRE))),
        () -> assertFalse(BOX.contains(SMALL.moveTo(new Point(LEFT - 1, TOP)))),
        () -> assertFalse(BOX.contains(SMALL.moveTo(new Point(LEFT, TOP - 1)))),
        () -> assertFalse(BOX.contains(SMALL.moveTo(new Point(RIGHT - 1, TOP)))),
        () -> assertFalse(BOX.contains(SMALL.moveTo(new Point(LEFT, BOTTOM - 1)))),
        () -> assertTrue(BOX.intersects(SMALL.moveTo(new Point(RIGHT, BOTTOM)))),
        () -> assertFalse(BOX.intersects(SMALL.moveTo(new Point(RIGHT + 1, TOP)))),
        () -> assertFalse(BOX.intersects(SMALL.moveTo(new Point(LEFT - STEP - 1, TOP)))),
        () -> assertFalse(BOX.intersects(SMALL.moveTo(new Point(LEFT, BOTTOM + 1)))),
        () -> assertFalse(BOX.intersects(SMALL.moveTo(new Point(LEFT, TOP - STEP - 1)))));
  }

  /**
   * The rectangles are combined, moved, resized and grown.
   */
  @Test
  @DisplayName("A rectangle is united, moved, resized and grown")
  void testTransform() {
    final Rectangle united = new Rectangle(0, 0, RIGHT, BOTTOM);
    assertAll(
        () -> assertEquals(united, BOX.union(SMALL)),
        () -> assertEquals(united, Rectangle.union(List.of(BOX, SMALL))),
        () -> assertEquals(Rectangle.EMPTY, Rectangle.union(List.of())),
        () -> assertEquals(new Rectangle(LEFT + 1, TOP + 2, WIDTH, HEIGHT), BOX.translate(1, 2)),
        () -> assertEquals(new Rectangle(0, 0, WIDTH, HEIGHT), BOX.moveTo(Point.ORIGIN)),
        () -> assertEquals(new Rectangle(LEFT, TOP, 1, 2), BOX.resize(new Dimension(1, 2))),
        () -> assertEquals(new Rectangle(LEFT - STEP, TOP - STEP, WIDTH + 2 * STEP, HEIGHT + 2 * STEP),
                           BOX.grow(STEP)),
        () -> assertEquals(new Rectangle(CENTRE.x(), CENTRE.y(), 0, 0), BOX.grow(-WIDTH)));
  }

  /**
   * The anchor of a link is on the border, on the way from the centre to the target.
   */
  @Test
  @DisplayName("The anchor of a link is the point of the border towards its target")
  void testBorderTowards() {
    assertAll(
        () -> assertEquals(new Point(RIGHT, CENTRE.y()), BOX.borderTowards(new Point(RIGHT + WIDTH, CENTRE.y()))),
        () -> assertEquals(new Point(CENTRE.x(), TOP), BOX.borderTowards(new Point(CENTRE.x(), 0))),
        () -> assertEquals(new Point(CENTRE.x() + HEIGHT / 2, BOTTOM),
                           BOX.borderTowards(new Point(CENTRE.x() + HEIGHT, BOTTOM + HEIGHT / 2))),
        () -> assertEquals(CENTRE, BOX.borderTowards(CENTRE)));
  }

  /**
   * A point is brought inside the rectangle by its closest point.
   */
  @Test
  @DisplayName("The closest point of a rectangle is the point itself inside, a point of the border outside")
  void testClamp() {
    assertAll(
        () -> assertEquals(CENTRE, BOX.clamp(CENTRE)),
        () -> assertEquals(new Point(LEFT, TOP), BOX.clamp(Point.ORIGIN)),
        () -> assertEquals(new Point(RIGHT, CENTRE.y()), BOX.clamp(new Point(RIGHT + WIDTH, CENTRE.y()))));
  }

  /**
   * A segment from outside to inside enters the rectangle on its border.
   */
  @Test
  @DisplayName("A segment entering a rectangle crosses its border at the point of entry")
  void testEntry() {
    assertAll(
        () -> assertEquals(new Point(CENTRE.x(), TOP), BOX.entry(new Point(CENTRE.x(), 0), CENTRE)),
        () -> assertEquals(new Point(CENTRE.x(), BOTTOM), BOX.entry(new Point(CENTRE.x(), BOTTOM + HEIGHT), CENTRE)),
        () -> assertEquals(new Point(LEFT, CENTRE.y()), BOX.entry(new Point(0, CENTRE.y()), CENTRE)),
        () -> assertEquals(new Point(RIGHT, CENTRE.y()), BOX.entry(new Point(RIGHT + WIDTH, CENTRE.y()), CENTRE)),
        () -> assertEquals(CENTRE, BOX.entry(CENTRE, new Point(LEFT, TOP))));
  }

}
