package ch.heig.sipa.slyum.render.uml14;

import ch.heig.sipa.slyum.geometry.Doubles;
import ch.heig.sipa.slyum.geometry.Point;

import java.util.ArrayList;
import java.util.List;

/**
 * The jumps of a link over the links drawn before it, as Slyum 5.x drew the crossings of its lines: where a segment of
 * the route crosses a segment of a link under it, the line leaves the segment and draws a half circle of the radius
 * chosen in the settings ({@link DiagramStyle#jumps()}) on its left side (above a line drawn from left to right), then
 * comes back on the segment; a radius of zero draws no jump.
 *
 * <p><b>Algorithm</b> ({@link #path}): for each segment of the route, the crossings with every segment of the routes
 * under it are computed (proper intersections only: parallel or touching segments do not jump), sorted along the
 * segment; a crossing closer than the radius to an end of the segment is skipped (a bend or the border of a node, as
 * Slyum 5.x), and so is a crossing whose half circle would overlap the previous one. The half circle is a polyline of
 * {@value #STEPS} segments, so that every surface of the {@code Painter} (screen and exports) draws it the same way
 * and a dashed line keeps its dashes.</p>
 *
 * <p>Stateless, safe for concurrent use.</p>
 */
final class Jumps {

  // *******************************************************************************************************************
  // Constants
  // *******************************************************************************************************************

  /** The number of segments of the half circle of a jump. */
  public static final int STEPS = 8;

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Not instantiable.
   */
  private Jumps() {
  }

  // *******************************************************************************************************************
  // Jumps
  // *******************************************************************************************************************

  /**
   * Returns the line drawn for a route, with a jump at each crossing with the routes under it.
   *
   * @param route the route of the link, at least two points.
   * @param under the routes of the links drawn before it, over which it jumps.
   * @param radius the radius of a jump, positive, or zero for no jump.
   *
   * @return the points of the line: the route itself when it crosses nothing or the radius is zero.
   */
  static List<Point> path(final List<Point> route, final List<List<Point>> under, final double radius) {
    if (under.isEmpty() || radius <= 0) {
      return route;
    }
    final List<Point> path = new ArrayList<>();
    path.add(route.getFirst());
    for (int index = 1; index < route.size(); index++) {
      final Point from = route.get(index - 1);
      final Point to = route.get(index);
      jumpsOn(from, to, under, radius, path);
      path.add(to);
    }
    return path.size() == route.size() ? route : List.copyOf(path);
  }

  /**
   * Adds the jumps of a segment of the route to the line: the crossings far enough from its ends and from each other,
   * in their order along the segment.
   *
   * @param from the start of the segment.
   * @param to the end of the segment.
   * @param under the routes under the link.
   * @param radius the radius of a jump, positive.
   * @param path receives the points of the half circles.
   */
  private static void jumpsOn(final Point from, final Point to, final List<List<Point>> under, final double radius,
                              final List<Point> path) {
    final double length = from.distance(to);
    if (length <= radius + radius) {
      return;
    }
    final List<Double> crossings = new ArrayList<>();
    for (final List<Point> other : under) {
      for (int index = 1; index < other.size(); index++) {
        final double ratio = crossing(from, to, other.get(index - 1), other.get(index));
        if (!Double.isNaN(ratio)) {
          crossings.add(ratio * length);
        }
      }
    }
    crossings.sort(null);
    double last = radius;
    for (final double at : crossings) {
      if (at - radius >= last && at + radius <= length - radius) {
        halfCircle(from, to, at, length, radius, path);
        last = at + radius;
      }
    }
  }

  /**
   * Adds the points of a half circle centred on a point of a segment, from the segment back to the segment, on its
   * left side.
   *
   * @param from the start of the segment.
   * @param to the end of the segment.
   * @param at the distance of the centre from the start of the segment.
   * @param length the length of the segment, positive.
   * @param radius the radius of the half circle, positive.
   * @param path receives the points.
   */
  private static void halfCircle(final Point from, final Point to, final double at, final double length,
                                 final double radius, final List<Point> path) {
    final double ux = (to.x() - from.x()) / length;
    final double uy = (to.y() - from.y()) / length;
    final double cx = from.x() + ux * at;
    final double cy = from.y() + uy * at;
    for (int step = 0; step <= STEPS; step++) {
      final double angle = Math.PI * step / STEPS;
      final double along = -Math.cos(angle) * radius;
      final double aside = Math.sin(angle) * radius;
      path.add(new Point(cx + ux * along + uy * aside, cy + uy * along - ux * aside));
    }
  }

  /**
   * Returns where a segment properly crosses another one.
   *
   * @param a the start of the first segment.
   * @param b the end of the first segment.
   * @param c the start of the second segment.
   * @param d the end of the second segment.
   *
   * @return the position of the crossing along the first segment, strictly between 0 and 1; {@code NaN} when the
   *     segments are parallel, do not meet, or meet at an end of one of them.
   */
  static double crossing(final Point a, final Point b, final Point c, final Point d) {
    final double rx = b.x() - a.x();
    final double ry = b.y() - a.y();
    final double sx = d.x() - c.x();
    final double sy = d.y() - c.y();
    final double denominator = rx * sy - ry * sx;
    if (Doubles.isZero(denominator)) {
      return Double.NaN;
    }
    final double qx = c.x() - a.x();
    final double qy = c.y() - a.y();
    final double t = (qx * sy - qy * sx) / denominator;
    final double u = (qx * ry - qy * rx) / denominator;
    final boolean inside = t > 0 && t < 1 && u > 0 && u < 1;
    return inside ? t : Double.NaN;
  }

}
