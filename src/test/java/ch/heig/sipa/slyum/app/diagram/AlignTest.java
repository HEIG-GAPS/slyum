package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Rectangle;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Align}.
 */
final class AlignTest {

  /** Three rectangles, apart, of different sizes. */
  private static final Map<String, Rectangle> APART = bounds(new Rectangle(200, 50, 50, 30),
                                                            new Rectangle(0, 10, 100, 40),
                                                            new Rectangle(400, 0, 100, 20));
  /** The left rectangle after the alignment on the top. */
  private static final Rectangle TOP_LEFT = new Rectangle(0, 0, 100, 40);
  /** The middle rectangle after the alignment on the top: after a free space of 125. */
  private static final Rectangle TOP_MIDDLE = new Rectangle(225, 0, 50, 30);
  /** The right rectangle after the alignment on the top: in place. */
  private static final Rectangle TOP_RIGHT = new Rectangle(400, 0, 100, 20);
  /** The bottom of the lowest of the rectangles apart. */
  private static final double LOWEST = 80;
  /** The upper of the rectangles overlapping, aligned on the left. */
  private static final Rectangle LEFT_UPPER = new Rectangle(0, 0, 100, 100);
  /** The lower of the rectangles overlapping, aligned on the left, after the space of Slyum 5.x. */
  private static final Rectangle LEFT_LOWER = new Rectangle(0, 100 + Align.MIN_SPACE, 100, 100);
  /** The left of the rectangles overlapping, aligned on the right. */
  private static final double RIGHT_X = 50;
  /** Two rectangles overlapping. */
  private static final Map<String, Rectangle> OVERLAPPING = bounds(new Rectangle(0, 0, 100, 100),
                                                                   new Rectangle(50, 50, 100, 100));

  /**
   * Returns rectangles by key, named a, b, c… in their order.
   *
   * @param rectangles the rectangles.
   *
   * @return the rectangles by key.
   */
  private static Map<String, Rectangle> bounds(final Rectangle... rectangles) {
    final Map<String, Rectangle> map = new LinkedHashMap<>();
    for (int index = 0; index < rectangles.length; index++) {
      map.put(String.valueOf((char) ('a' + index)), rectangles[index]);
    }
    return map;
  }

  /**
   * Aligned on the top, the rectangles take the top of the highest one and are spread evenly from left to right.
   */
  @Test
  @DisplayName("Align: on the top, the rectangles take the highest top and are spread evenly from left to right")
  void testTop() {
    final Map<String, Rectangle> aligned = Align.TOP.apply(APART);
    assertAll(
        () -> assertEquals(List.of("b", "a", "c"), List.copyOf(aligned.keySet())),
        () -> assertEquals(TOP_LEFT, aligned.get("b")),
        () -> assertEquals(TOP_MIDDLE, aligned.get("a")),
        () -> assertEquals(TOP_RIGHT, aligned.get("c")));
  }

  /**
   * Aligned on the bottom, the rectangles take the bottom of the lowest one.
   */
  @Test
  @DisplayName("Align: on the bottom, the rectangles take the lowest bottom")
  void testBottom() {
    final Map<String, Rectangle> aligned = Align.BOTTOM.apply(APART);
    assertTrue(aligned.values().stream().allMatch(rectangle -> rectangle.maxY() == LOWEST));
  }

  /**
   * Aligned on the left or the right, the rectangles are spread from top to bottom; overlapping ones are spread with
   * the space of Slyum 5.x.
   */
  @Test
  @DisplayName("Align: on the left or the right, spread vertically; overlapping rectangles keep a space of 10")
  void testLeftRight() {
    final Map<String, Rectangle> left = Align.LEFT.apply(OVERLAPPING);
    final Map<String, Rectangle> right = Align.RIGHT.apply(OVERLAPPING);
    assertAll(
        () -> assertEquals(LEFT_UPPER, left.get("a")),
        () -> assertEquals(LEFT_LOWER, left.get("b")),
        () -> assertEquals(RIGHT_X, right.get("a").x()),
        () -> assertEquals(RIGHT_X, right.get("b").x()));
  }

  /**
   * Fewer than two rectangles are not aligned.
   */
  @Test
  @DisplayName("Align: fewer than two rectangles are not aligned")
  void testAlone() {
    assertAll(
        () -> assertTrue(Align.TOP.apply(Map.of()).isEmpty()),
        () -> assertTrue(Align.LEFT.apply(Map.of("a", new Rectangle(0, 0, 1, 1))).isEmpty()));
  }

}
