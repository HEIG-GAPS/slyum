package ch.heig.sipa.slyum.render.export;

import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.render.LineStyle;

/**
 * The current stroke and fill of a document being drawn: what {@code Painter.setStroke} and {@code Painter.setFill}
 * set, saved and restored with the state of the surface.
 *
 * <p>Immutable, safe for concurrent use.</p>
 *
 * @param stroke the colour of the lines.
 * @param width the width of the lines.
 * @param style solid or dashed lines.
 * @param fill the colour of the shapes filled and of the texts.
 */
record Pen(Rgb stroke, double width, LineStyle style, Rgb fill) {

  /** The pen of a new surface: black lines of one unit, black fill, as a canvas of JavaFX. */
  static final Pen INITIAL = new Pen(Rgb.BLACK, 1, LineStyle.SOLID, Rgb.BLACK);

  /**
   * Returns this pen with another stroke.
   *
   * @param newStroke the colour of the lines.
   * @param newWidth the width of the lines.
   * @param newStyle solid or dashed lines.
   *
   * @return the pen.
   */
  Pen withStroke(final Rgb newStroke, final double newWidth, final LineStyle newStyle) {
    return new Pen(newStroke, newWidth, newStyle, fill);
  }

  /**
   * Returns this pen with another fill.
   *
   * @param newFill the colour of the shapes and of the texts.
   *
   * @return the pen.
   */
  Pen withFill(final Rgb newFill) {
    return new Pen(stroke, width, style, newFill);
  }

  /**
   * Tells whether the lines are dashed.
   *
   * @return {@code true} for dashed lines.
   */
  boolean dashed() {
    return style.dashed();
  }

}
