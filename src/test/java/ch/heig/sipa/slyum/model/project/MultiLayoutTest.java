package ch.heig.sipa.slyum.model.project;

import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests of {@link MultiLayout}.
 */
final class MultiLayoutTest {

  /** The size of the diamond of the tests. */
  private static final double SIZE = 20;
  /** The bounds of the diamond of the tests. */
  private static final Rectangle BOUNDS = new Rectangle(0, 0, SIZE, SIZE);
  /** The layout of the tests, without line. */
  private static final MultiLayout LAYOUT = new MultiLayout(BOUNDS, Rgb.BLACK, Map.of());

  /**
   * Each copy changes a single value, and the lines are copied.
   */
  @Test
  @DisplayName("N-ary layout: each copy changes a single value and the lines are copied")
  void testWith() {
    final Rectangle moved = BOUNDS.translate(SIZE, SIZE);
    final Map<Integer, EdgeLayout> lines = new HashMap<>(Map.of(1, EdgeLayout.of(Rgb.BLACK)));
    final MultiLayout withLines = LAYOUT.withLines(lines);
    lines.clear();
    final Map<Integer, EdgeLayout> copied = withLines.lines();
    assertAll(
        () -> assertEquals(new MultiLayout(moved, Rgb.BLACK, Map.of()), LAYOUT.withBounds(moved)),
        () -> assertEquals(new MultiLayout(BOUNDS, Rgb.WHITE, Map.of()), LAYOUT.withColor(Rgb.WHITE)),
        () -> assertEquals(1, copied.size()),
        () -> assertThrows(UnsupportedOperationException.class, copied::clear));
  }

  /**
   * No value can be missing.
   */
  @Test
  @DisplayName("N-ary layout: no value can be missing")
  void testNull() {
    assertAll(
        () -> assertThrows(NullPointerException.class, () -> LAYOUT.withBounds(null)),
        () -> assertThrows(NullPointerException.class, () -> LAYOUT.withColor(null)),
        () -> assertThrows(NullPointerException.class, () -> LAYOUT.withLines(null)));
  }

}
