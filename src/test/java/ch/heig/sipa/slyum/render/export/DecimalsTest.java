package ch.heig.sipa.slyum.render.export;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests the writing of the numbers of the vector documents.
 */
final class DecimalsTest {

  /** A number with one decimal. */
  private static final double ONE_AND_A_HALF = 1.5;
  /** A negative whole number. */
  private static final double MINUS_THREE = -3;
  /** A number with three decimals. */
  private static final double EIGHTH = 0.125;
  /** A number with more than three decimals. */
  private static final double THIRD = 1.0 / 3;
  /** A number rounded up at the fourth decimal. */
  private static final double ROUNDED_UP = 2.0005;
  /** The negative zero, written as zero. */
  private static final double NEGATIVE_ZERO = -0.0;
  /** A large number, written without exponent. */
  private static final double LARGE = 1e7;

  /**
   * The numbers are written without trailing zero, without exponent and rounded to the thousandth.
   */
  @Test
  @DisplayName("Numbers: written without trailing zero nor exponent, rounded to the thousandth")
  void testFormat() {
    assertAll(() -> assertEquals("1.5", Decimals.format(ONE_AND_A_HALF)),
              () -> assertEquals("-3", Decimals.format(MINUS_THREE)),
              () -> assertEquals("0.125", Decimals.format(EIGHTH)),
              () -> assertEquals("0.333", Decimals.format(THIRD)),
              () -> assertEquals("2.001", Decimals.format(ROUNDED_UP)),
              () -> assertEquals("10000000", Decimals.format(LARGE)),
              () -> assertEquals("0", Decimals.format(NEGATIVE_ZERO)));
  }

  /**
   * A number that is not finite cannot be written.
   */
  @Test
  @DisplayName("Numbers: an infinite number or NaN is rejected")
  void testNotFinite() {
    assertAll(() -> assertThrows(NumberFormatException.class, () -> Decimals.format(Double.NaN)),
              () -> assertThrows(NumberFormatException.class, () -> Decimals.format(Double.POSITIVE_INFINITY)));
  }

}
