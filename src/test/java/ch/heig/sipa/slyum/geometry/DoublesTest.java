package ch.heig.sipa.slyum.geometry;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Doubles}.
 */
final class DoublesTest {

  /** The negative zero. */
  private static final double NEGATIVE_ZERO = -0.0;
  /** The step of the grid of the tests. */
  private static final double GRID = 10;

  /**
   * Only the positive and the negative zero are zero.
   */
  @Test
  @DisplayName("Doubles: only 0.0 and -0.0 are zero, not the smallest value, an infinity nor NaN")
  void testIsZero() {
    assertAll(() -> assertTrue(Doubles.isZero(0.0)),
              () -> assertTrue(Doubles.isZero(NEGATIVE_ZERO)),
              () -> assertFalse(Doubles.isZero(Double.MIN_VALUE)),
              () -> assertFalse(Doubles.isZero(-Double.MIN_VALUE)),
              () -> assertFalse(Doubles.isZero(Double.NaN)),
              () -> assertFalse(Doubles.isZero(Double.POSITIVE_INFINITY)));
  }

  /**
   * A value rounded to the grid: up to the next multiple for a size, to the nearest one for a position; unchanged
   * without grid.
   */
  @Test
  @DisplayName("Doubles: a value is rounded up or to the nearest multiple of the grid, unchanged without grid")
  void testGrid() {
    final double step = GRID;
    assertAll(() -> assertEquals(2 * step, Doubles.ceil(step + 1, step)),
              () -> assertEquals(step, Doubles.ceil(step, step)),
              () -> assertEquals(step + 1, Doubles.ceil(step + 1, 0)),
              () -> assertEquals(step, Doubles.round(step + step / 2 - 1, step)),
              () -> assertEquals(2 * step, Doubles.round(step + step / 2, step)),
              () -> assertEquals(step + 1, Doubles.round(step + 1, -1)));
  }

}
