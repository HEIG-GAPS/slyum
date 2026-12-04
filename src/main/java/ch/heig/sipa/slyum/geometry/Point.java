package ch.heig.sipa.slyum.geometry;

/**
 * A point of a diagram, in the coordinates of the diagram (unit: the pixel of a diagram drawn at 100 %).
 *
 * <p>Immutable, safe for concurrent use.</p>
 *
 * @param x the abscissa, growing to the right.
 * @param y the ordinate, growing downwards.
 */
public record Point(double x, double y) {

  /** The origin of the diagram. */
  public static final Point ORIGIN = new Point(0, 0);
  /** The factor of the middle of two values: the half of their sum. */
  private static final double HALF = 0.5;

  /**
   * Returns this point moved by an offset.
   *
   * @param dx the horizontal offset.
   * @param dy the vertical offset.
   *
   * @return the moved point.
   */
  public Point translate(final double dx, final double dy) {
    return new Point(x + dx, y + dy);
  }

  /**
   * Returns the distance between this point and another one.
   *
   * @param other the other point.
   *
   * @return the Euclidean distance, not negative.
   */
  public double distance(final Point other) {
    return Math.hypot(other.x - x, other.y - y);
  }

  /**
   * Returns the point in the middle of this point and another one.
   *
   * @param other the other point.
   *
   * @return the middle point.
   */
  public Point middle(final Point other) {
    return new Point((x + other.x) * HALF, (y + other.y) * HALF);
  }

  /**
   * Returns this point snapped to a grid: each coordinate rounded to the nearest multiple of the step.
   *
   * @param step the step of the grid, positive.
   *
   * @return the snapped point.
   *
   * @throws IllegalArgumentException if the step is not positive.
   */
  public Point snap(final double step) {
    if (step <= 0) {
      throw new IllegalArgumentException("The step of a grid must be positive.");
    }
    return new Point(Math.round(x / step) * step, Math.round(y / step) * step);
  }

}
