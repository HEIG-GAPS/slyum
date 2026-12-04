package ch.heig.sipa.slyum.geometry;

/**
 * A size in a diagram, in the coordinates of the diagram.
 *
 * <p>Immutable, safe for concurrent use.</p>
 *
 * @param width the width, not negative.
 * @param height the height, not negative.
 */
public record Dimension(double width, double height) {

  /** The empty size. */
  public static final Dimension EMPTY = new Dimension(0, 0);

  /**
   * Checks the size.
   *
   * @param width the width.
   * @param height the height.
   *
   * @throws IllegalArgumentException if the width or the height is negative.
   */
  public Dimension {
    if (width < 0 || height < 0) {
      throw new IllegalArgumentException("A size cannot be negative.");
    }
  }

  /**
   * Returns the size that contains this size and another one: the largest width and the largest height.
   *
   * @param other the other size.
   *
   * @return the union of both sizes.
   */
  public Dimension union(final Dimension other) {
    return new Dimension(Math.max(width, other.width), Math.max(height, other.height));
  }

}
