package ch.heig.sipa.slyum.render.export;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Writes the numbers of the vector documents: rounded to the thousandth, without exponent, without trailing zero and
 * independently of the locale ({@code 1.5}, {@code -3}, {@code 0.125}).
 *
 * <p>Stateless, safe for concurrent use.</p>
 */
final class Decimals {

  /** The number of decimals kept: a thousandth of a unit is far below what a printer or a screen shows. */
  private static final int SCALE = 3;

  /**
   * Prevents the instantiation of this utility class.
   */
  private Decimals() {
  }

  /**
   * Writes a number.
   *
   * @param value the number, finite.
   *
   * @return its text, {@code 0} for a negative zero.
   *
   * @throws NumberFormatException if the number is infinite or not a number.
   */
  static String format(final double value) {
    return BigDecimal.valueOf(value).setScale(SCALE, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
  }

}
