package ch.heig.sipa.slyum.render.uml;

import ch.heig.sipa.slyum.geometry.Doubles;
import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;

import java.util.ArrayList;
import java.util.List;

/**
 * The routes of the links that the user shapes, as Slyum 5.x did: the tidying of a route after a bend was moved, and
 * the automatic route of a generalization ("autopath").
 *
 * <p><b>Tidying</b> ({@link #tidy}): a bend dropped on one of the nodes of the link is removed; each segment nearly
 * horizontal or vertical (less than {@value #STRAIGHTEN} apart) is made exactly so, by moving its second point; a
 * bend that no longer bends the route (the detour through it is shorter than {@value #USELESS}) is removed.</p>
 *
 * <p><b>Autopath</b> ({@link #autopath}): from the middle of the top of the child to the middle of the bottom of the
 * parent, with right angles only. A child well below its parent gets a route in Z, turning half way between them; a
 * child beside its parent goes up, passes in the gap between them, and comes under the parent; a child under its
 * parent, overlapping it horizontally, gets a single vertical segment in the middle of the overlap; otherwise the
 * route goes round the side where both nodes are the most aligned. Every abscissa and the ordinates of the bends are
 * then rounded to the grid of the diagram, the ordinates of the ends staying on the borders: the segments stay
 * horizontal or vertical, the shared coordinates being rounded alike.</p>
 *
 * <p>Stateless, safe for concurrent use.</p>
 */
public final class Routes {

  /** The distance under which a segment is made horizontal or vertical. */
  private static final double STRAIGHTEN = 15;
  /** The length of the detour under which a bend is useless. */
  private static final double USELESS = 2;
  /** The distance of the first bend above the child, for a route that goes up. */
  public static final double CHILD_OFFSET = 10;
  /** The distance of the last bend under the parent. */
  public static final double PARENT_OFFSET = 30;
  /** The distance from the parent under which a child is not well below its parent. */
  private static final double BELOW = 40;
  /** The space kept under the parent by a route in Z. */
  public static final double Z_MARGIN = 20;
  /** The offset from the size of a route to the index of its last bend. */
  private static final int BEFORE_LAST = 2;
  /** The factor of the half of a length. */
  private static final double HALF = 0.5;

  /**
   * Prevents the creation of an instance.
   */
  private Routes() {
  }

  /**
   * Tidies a route after one of its points was moved.
   *
   * @param route the route, at least two points.
   * @param source the bounds of the node of the first point.
   * @param target the bounds of the node of the last point.
   *
   * @return the route tidied, with the same ends unless a segment was straightened.
   */
  public static List<Point> tidy(final List<Point> route, final Rectangle source, final Rectangle target) {
    final List<Point> points = new ArrayList<>(route);
    for (int index = points.size() - BEFORE_LAST; index > 0; index--) {
      if (source.contains(points.get(index)) || target.contains(points.get(index))) {
        points.remove(index);
      }
    }
    for (int index = 0; index < points.size() - 1; index++) {
      points.set(index + 1, straightened(points.get(index), points.get(index + 1)));
    }
    return withoutUselessBends(points);
  }

  /**
   * Straightens a segment nearly vertical or horizontal (less than {@value #STRAIGHTEN} apart) by moving its second
   * point; a vertical alignment is tried first.
   *
   * @param from the first point of the segment.
   * @param to the second point of the segment.
   *
   * @return the second point moved to make the segment vertical or horizontal, or {@code to} itself.
   */
  private static Point straightened(final Point from, final Point to) {
    if (Math.abs(to.x() - from.x()) < STRAIGHTEN) {
      return new Point(from.x(), to.y());
    }
    if (Math.abs(to.y() - from.y()) < STRAIGHTEN) {
      return new Point(to.x(), from.y());
    }
    return to;
  }

  /**
   * Removes the bends that do not bend the route.
   *
   * @param route the route.
   *
   * @return the route without the bends whose detour is shorter than {@value #USELESS}.
   */
  static List<Point> withoutUselessBends(final List<Point> route) {
    final List<Point> points = new ArrayList<>(route);
    int index = 1;
    while (index < points.size() - 1) {
      final Point before = points.get(index - 1);
      final Point bend = points.get(index);
      final Point after = points.get(index + 1);
      if (before.distance(bend) + bend.distance(after) - before.distance(after) < USELESS) {
        points.remove(index);
      } else {
        index++;
      }
    }
    return List.copyOf(points);
  }

  /**
   * Returns the automatic route of a generalization.
   *
   * @param child the bounds of the child, at the first point.
   * @param parent the bounds of the parent, at the last point.
   * @param grid the step of the grid of the diagram, zero for none.
   *
   * @return the route, from the top of the child to the bottom of the parent, its bends on the grid.
   */
  public static List<Point> autopath(final Rectangle child, final Rectangle parent, final double grid) {
    final List<Point> route = autopath(child, parent);
    final List<Point> points = new ArrayList<>();
    for (int index = 0; index < route.size(); index++) {
      final Point point = route.get(index);
      final boolean end = index == 0 || index == route.size() - 1;
      points.add(new Point(Doubles.round(point.x(), grid), end ? point.y() : Doubles.round(point.y(), grid)));
    }
    return withoutUselessBends(points);
  }

  /**
   * Returns the automatic route of a generalization, without grid.
   *
   * @param child the bounds of the child, at the first point.
   * @param parent the bounds of the parent, at the last point.
   *
   * @return the route, from the top of the child to the bottom of the parent.
   */
  private static List<Point> autopath(final Rectangle child, final Rectangle parent) {
    final Point top = new Point(child.center().x(), child.y());
    final Point bottom = new Point(parent.center().x(), parent.maxY());
    final List<Point> points = new ArrayList<>();
    points.add(top);
    if (bottom.y() <= top.y() - BELOW) {
      final double turn = top.y() - ((top.y() - (bottom.y() + Z_MARGIN)) * HALF);
      points.add(new Point(top.x(), turn));
      points.add(new Point(bottom.x(), turn));
    } else {
      final double overlapLeft = Math.max(child.x(), parent.x());
      final double overlapRight = Math.min(child.maxX(), parent.maxX());
      if (overlapLeft <= overlapRight && parent.maxY() <= child.y()) {
        final double x = (overlapLeft + overlapRight) * HALF;
        return List.of(new Point(x, child.y()), new Point(x, parent.maxY()));
      }
      final double side = side(child, parent);
      final double up = top.y() - CHILD_OFFSET;
      final double under = parent.maxY() + PARENT_OFFSET;
      points.add(new Point(top.x(), up));
      points.add(new Point(side, up));
      points.add(new Point(side, under));
      points.add(new Point(bottom.x(), under));
    }
    points.add(bottom);
    return withoutUselessBends(points);
  }

  /**
   * Returns the abscissa of the vertical segment of a route that goes up: in the gap between the nodes, or round the
   * side where they are the most aligned.
   *
   * @param child the bounds of the child.
   * @param parent the bounds of the parent.
   *
   * @return the abscissa.
   */
  private static double side(final Rectangle child, final Rectangle parent) {
    if (child.x() > parent.maxX()) {
      return (parent.maxX() + child.x()) * HALF;
    }
    if (child.maxX() < parent.x()) {
      return (child.maxX() + parent.x()) * HALF;
    }
    if (Math.abs(child.x() - parent.x()) <= Math.abs(child.maxX() - parent.maxX())) {
      return Math.min(child.x(), parent.x()) - CHILD_OFFSET;
    }
    return Math.max(child.maxX(), parent.maxX()) + CHILD_OFFSET;
  }

}
