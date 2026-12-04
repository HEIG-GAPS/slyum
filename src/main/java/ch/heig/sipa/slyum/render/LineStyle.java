package ch.heig.sipa.slyum.render;

/**
 * The style of a line of a diagram: solid, or dashed with the dashes of Slyum 5.x, whose length (of a dash and of a
 * gap, in units of the diagram) depends on what the line shows.
 *
 * <p>Immutable, safe for concurrent use.</p>
 */
public enum LineStyle {

  /** A solid line. */
  SOLID(0),

  /** Short dashes, of 4 units: the lines of the notes, the line drawn while linking two elements. */
  DASHED(4),

  /** Medium dashes, of 6.5 units: the line of an association class. */
  MEDIUM_DASHED(6.5),

  /** Long dashes, of 7 units: dependencies and realizations. */
  LONG_DASHED(7);

  // *******************************************************************************************************************
  // Attributes
  // *******************************************************************************************************************

  /** The length of a dash and of a gap, 0 for a solid line. */
  private final double dash;

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Creates a style.
   *
   * @param dash the length of a dash and of a gap, 0 for a solid line.
   */
  LineStyle(final double dash) {
    this.dash = dash;
  }

  // *******************************************************************************************************************
  // Getters & Setters
  // *******************************************************************************************************************

  /**
   * Returns the length of a dash and of a gap.
   *
   * @return the length, in units of the diagram, 0 for a solid line.
   */
  public double dash() {
    return dash;
  }

  /**
   * Tells whether the line is dashed.
   *
   * @return {@code true} for dashes.
   */
  public boolean dashed() {
    return dash > 0;
  }

}
