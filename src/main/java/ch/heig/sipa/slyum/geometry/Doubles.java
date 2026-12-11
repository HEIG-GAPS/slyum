package ch.heig.sipa.slyum.geometry;

/**
 * Comparisons of floating-point values of the geometry of a diagram, written without an equality test on a
 * {@code double}.
 *
 * <p>A value is zero when its magnitude is below the smallest positive {@code double}: exactly the values {@code 0.0}
 * and {@code -0.0}, as {@code value == 0} would tell, {@code NaN} excluded.</p>
 *
 * <p>Stateless, safe for concurrent use.</p>
 */
public final class Doubles {

  // ****************************************************************************************************************
  // Construction & Initialization
  // ****************************************************************************************************************

  /**
   * Prevents the instantiation of this class of static methods.
   */
  private Doubles() {
  }

  // ****************************************************************************************************************
  // Methods
  // ****************************************************************************************************************

  /**
   * Tells whether a value is zero, positive or negative.
   *
   * @param value the value.
   *
   * @return {@code true} if the value is {@code 0.0} or {@code -0.0}, {@code false} otherwise (and for {@code NaN}).
   */
  public static boolean isZero(final double value) {
    return Math.abs(value) < Double.MIN_VALUE;
  }

  /**
   * Rounds a value up to a multiple of the step of a grid, as the sizes of the elements of a diagram.
   *
   * @param value the value.
   * @param step the step of the grid; zero or negative for no grid.
   *
   * @return the smallest multiple of the step not below the value, or the value itself without grid.
   */
  public static double ceil(final double value, final double step) {
    return step > 0 ? (Math.ceil(value / step) * step) : value;
  }

  /**
   * Rounds a value to the nearest multiple of the step of a grid, as a point snapped to the grid.
   *
   * @param value the value.
   * @param step the step of the grid; zero or negative for no grid.
   *
   * @return the nearest multiple of the step, or the value itself without grid.
   */
  public static double round(final double value, final double step) {
    return step > 0 ? (Math.round(value / step) * step) : value;
  }

}
