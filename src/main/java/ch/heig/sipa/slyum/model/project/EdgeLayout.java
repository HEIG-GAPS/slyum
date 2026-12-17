package ch.heig.sipa.slyum.model.project;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;

import java.util.List;
import java.util.Objects;

/**
 * The route of a link of a diagram and the places of its labels: a relation, the dashed line of an association
 * class, a line of an n-ary association or of a note.
 *
 * <p>The route goes from the source to the target: its first point is the anchor on the source, its last point the
 * anchor on the target, the points in between are the grips added by the user. The labels are placed where the user
 * left them; an empty list of labels lets the diagram place them.</p>
 *
 * <p>Immutable, safe for concurrent use: a diagram replaces the layout of a link when it changes.</p>
 *
 * @param color the colour of the link.
 * @param points the route, at least two points, or empty to let the diagram route the link.
 * @param label the place of the name of the relation, or {@code null} to let the diagram place it.
 * @param roles the places of the names of the roles, one per end in order, or empty.
 * @param multiplicities the places of the multiplicities, one per end in order, or empty.
 */
public record EdgeLayout(Rgb color, List<Point> points, Rectangle label, List<Rectangle> roles,
                         List<Rectangle> multiplicities) {

  /**
   * Checks the layout and copies its lists.
   *
   * @param color the colour.
   * @param points the route.
   * @param label the place of the name, possibly {@code null}.
   * @param roles the places of the roles.
   * @param multiplicities the places of the multiplicities.
   *
   * @throws NullPointerException if the colour, a list or an element of a list is {@code null}.
   * @throws IllegalArgumentException if the route has a single point.
   */
  public EdgeLayout {
    Objects.requireNonNull(color, "color");
    points = List.copyOf(points);
    roles = List.copyOf(roles);
    multiplicities = List.copyOf(multiplicities);
    if (points.size() == 1) {
      throw new IllegalArgumentException("A route has at least two points.");
    }
  }

  /**
   * Returns the layout of a link routed by the diagram, without placed label.
   *
   * @param color the colour of the link.
   *
   * @return the layout.
   */
  public static EdgeLayout of(final Rgb color) {
    return new EdgeLayout(color, List.of(), null, List.of(), List.of());
  }

  /**
   * Returns this layout with another route.
   *
   * @param newPoints the route, at least two points, or empty.
   *
   * @return the layout rerouted.
   */
  public EdgeLayout withPoints(final List<Point> newPoints) {
    return new EdgeLayout(color, newPoints, label, roles, multiplicities);
  }

  /**
   * Returns this layout with another colour.
   *
   * @param newColor the colour.
   *
   * @return the layout recoloured.
   */
  public EdgeLayout withColor(final Rgb newColor) {
    return new EdgeLayout(newColor, points, label, roles, multiplicities);
  }

  /**
   * Returns this layout with other places of the labels.
   *
   * @param newLabel the place of the name, or {@code null}.
   * @param newRoles the places of the roles.
   * @param newMultiplicities the places of the multiplicities.
   *
   * @return the layout with the labels moved.
   */
  public EdgeLayout withLabels(final Rectangle newLabel, final List<Rectangle> newRoles,
                               final List<Rectangle> newMultiplicities) {
    return new EdgeLayout(color, points, newLabel, newRoles, newMultiplicities);
  }

  /**
   * Returns this route moved, with its labels.
   *
   * @param dx the horizontal offset.
   * @param dy the vertical offset.
   *
   * @return the route moved.
   */
  public EdgeLayout translate(final double dx, final double dy) {
    return new EdgeLayout(color, points.stream().map(point -> point.translate(dx, dy)).toList(),
                          label == null ? null : label.translate(dx, dy),
                          roles.stream().map(role -> role.translate(dx, dy)).toList(),
                          multiplicities.stream().map(multiplicity -> multiplicity.translate(dx, dy)).toList());
  }

}
