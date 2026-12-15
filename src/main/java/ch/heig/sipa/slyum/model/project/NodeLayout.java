package ch.heig.sipa.slyum.model.project;

import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.uml.ClassifierDisplay;

import java.util.Objects;

/**
 * The place of a node of a diagram: a classifier, or the diamond of an n-ary association.
 *
 * <p>Immutable, safe for concurrent use: a diagram replaces the layout of a node when it moves or changes.</p>
 *
 * @param bounds the bounds of the node in the diagram.
 * @param color the colour of the node.
 * @param display the compartments shown (ignored for a diamond).
 */
public record NodeLayout(Rectangle bounds, Rgb color, ClassifierDisplay display) {

  /**
   * Checks the layout.
   *
   * @param bounds the bounds.
   * @param color the colour.
   * @param display the compartments shown.
   *
   * @throws NullPointerException if a value is {@code null}.
   */
  public NodeLayout {
    Objects.requireNonNull(bounds, "bounds");
    Objects.requireNonNull(color, "color");
    Objects.requireNonNull(display, "display");
  }

  /**
   * Returns this layout with other bounds.
   *
   * @param newBounds the bounds.
   *
   * @return the layout moved or resized.
   */
  public NodeLayout withBounds(final Rectangle newBounds) {
    return new NodeLayout(newBounds, color, display);
  }

  /**
   * Returns this layout with another colour.
   *
   * @param newColor the colour.
   *
   * @return the layout recoloured.
   */
  public NodeLayout withColor(final Rgb newColor) {
    return new NodeLayout(bounds, newColor, display);
  }

  /**
   * Returns this layout with other compartments.
   *
   * @param newDisplay the compartments shown.
   *
   * @return the layout with the new display.
   */
  public NodeLayout withDisplay(final ClassifierDisplay newDisplay) {
    return new NodeLayout(bounds, color, newDisplay);
  }

}
