package ch.heig.sipa.slyum.model.project;

import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;

import java.util.Map;
import java.util.Objects;

/**
 * The place of an n-ary association in a diagram: its diamond and the line to each of its classifiers.
 *
 * <p>Immutable, safe for concurrent use: a diagram replaces the layout when it changes.</p>
 *
 * @param bounds the bounds of the diamond.
 * @param color the colour of the diamond and of its lines.
 * @param lines the line to each classifier, by identifier of the classifier, from the diamond to the classifier.
 */
public record MultiLayout(Rectangle bounds, Rgb color, Map<Integer, EdgeLayout> lines) {

  /**
   * Checks the layout and copies its lines.
   *
   * @param bounds the bounds of the diamond.
   * @param color the colour.
   * @param lines the lines.
   *
   * @throws NullPointerException if a value or a line is {@code null}.
   */
  public MultiLayout {
    Objects.requireNonNull(bounds, "bounds");
    Objects.requireNonNull(color, "color");
    lines = Map.copyOf(lines);
  }

  /**
   * Returns this layout with the diamond at other bounds.
   *
   * @param newBounds the bounds.
   *
   * @return the layout moved.
   */
  public MultiLayout withBounds(final Rectangle newBounds) {
    return new MultiLayout(newBounds, color, lines);
  }

  /**
   * Returns this layout with another colour.
   *
   * @param newColor the colour.
   *
   * @return the layout recoloured.
   */
  public MultiLayout withColor(final Rgb newColor) {
    return new MultiLayout(bounds, newColor, lines);
  }

  /**
   * Returns this layout with other lines.
   *
   * @param newLines the lines, by identifier of the classifier.
   *
   * @return the layout with the new lines.
   */
  public MultiLayout withLines(final Map<Integer, EdgeLayout> newLines) {
    return new MultiLayout(bounds, color, newLines);
  }

}
