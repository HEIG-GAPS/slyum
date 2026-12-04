package ch.heig.sipa.slyum.geometry;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Doubles}.
 */
final class DoublesTest {

  /** The negative zero. */
  private static final double NEGATIVE_ZERO = -0.0;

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

}
