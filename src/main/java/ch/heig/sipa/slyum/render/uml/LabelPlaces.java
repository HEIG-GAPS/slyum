package ch.heig.sipa.slyum.render.uml;

import ch.heig.sipa.slyum.geometry.Doubles;
import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The places of the labels of a link (name, roles, multiplicities) that neither cross its line nor hide behind an
 * element of the diagram, after the link was moved (issue 126 of GitLab).
 *
 * <p><b>Algorithm</b> ({@link #free}): a label is free when its rectangle, shrunk by {@value #TOUCH}, is crossed by
 * no segment of the route of its link (clipping of Liang and Barsky, {@link #crosses}), a label touching its line as
 * placed automatically ({@link LinkFigure}) being free, and when it meets no obstacle (the classifiers, the notes, the
 * diamonds and the labels already placed) with a gap of {@value #GAP}. A label that is not free is moved to the
 * closest free place: the candidates are its rectangle translated by steps of {@value #STEP} in both directions, up to
 * {@value #REACH} steps away, tried from the closest to the farthest; a label without free place nearby stays where it
 * is.</p>
 *
 * <p>Stateless, safe for concurrent use.</p>
 */
public final class LabelPlaces {

  /** The distance kept between a label and an obstacle. */
  public static final double GAP = 2;
  /** The depth under which the line of a link may touch the rectangle of one of its labels. */
  public static final double TOUCH = 1;
  /** The step between two candidate places. */
  public static final double STEP = 4;
  /** The number of steps of the search in each direction. */
  public static final int REACH = 15;
  /** The offsets of the candidate places, in steps, from the closest to the farthest. */
  private static final List<int[]> OFFSETS = offsets();

  /**
   * Not instantiable.
   */
  private LabelPlaces() {
  }

  /**
   * Returns the offsets of the candidate places, in steps: every offset up to {@value #REACH} steps in both
   * directions, sorted by distance, then from top to bottom and from left to right for the same distance.
   *
   * @return the offsets, the first one being none.
   */
  private static List<int[]> offsets() {
    final List<int[]> offsets = new ArrayList<>();
    for (int dy = -REACH; dy <= REACH; dy++) {
      for (int dx = -REACH; dx <= REACH; dx++) {
        offsets.add(new int[] {dx, dy});
      }
    }
    offsets.sort(Comparator.comparingInt((int[] offset) -> offset[0] * offset[0] + offset[1] * offset[1]));
    return List.copyOf(offsets);
  }

  /**
   * Returns the closest free place of a label.
   *
   * @param label the rectangle of the label.
   * @param route the route of its link.
   * @param obstacles the rectangles that the label must not meet.
   *
   * @return the rectangle itself if it is free, otherwise the closest free rectangle of the same size, or the rectangle
   *     itself when no place nearby is free.
   */
  public static Rectangle free(final Rectangle label, final List<Point> route, final List<Rectangle> obstacles) {
    for (final int[] offset : OFFSETS) {
      final Rectangle candidate = label.translate(offset[0] * STEP, offset[1] * STEP);
      if (isFree(candidate, route, obstacles)) {
        return candidate;
      }
    }
    return label;
  }

  /**
   * Tells whether a label is free: crossed by no segment of the route of its link deeper than {@value #TOUCH}, meeting
   * no obstacle, with a gap of {@value #GAP}.
   *
   * @param label the rectangle of the label.
   * @param route the route of its link.
   * @param obstacles the rectangles that the label must not meet.
   *
   * @return {@code true} if the label is free.
   */
  public static boolean isFree(final Rectangle label, final List<Point> route, final List<Rectangle> obstacles) {
    final Rectangle inner = label.grow(-TOUCH);
    for (int index = 1; index < route.size(); index++) {
      if (crosses(inner, route.get(index - 1), route.get(index))) {
        return false;
      }
    }
    final Rectangle grown = label.grow(GAP);
    return obstacles.stream().noneMatch(grown::intersects);
  }

  /**
   * Tells whether a segment crosses a rectangle, with the clipping of Liang and Barsky: the segment is cut by each
   * side of the rectangle in turn; it crosses the rectangle if a part of it remains.
   *
   * @param box the rectangle.
   * @param from the start of the segment.
   * @param to the end of the segment.
   *
   * @return {@code true} if a point of the segment is in the rectangle, sides included.
   */
  static boolean crosses(final Rectangle box, final Point from, final Point to) {
    final double dx = to.x() - from.x();
    final double dy = to.y() - from.y();
    final double[] directions = {-dx, dx, -dy, dy};
    final double[] distances = {from.x() - box.x(), box.maxX() - from.x(), from.y() - box.y(), box.maxY() - from.y()};
    double enter = 0;
    double leave = 1;
    for (int side = 0; side < directions.length; side++) {
      if (Doubles.isZero(directions[side])) {
        if (distances[side] < 0) {
          return false;
        }
        continue;
      }
      final double ratio = distances[side] / directions[side];
      if (directions[side] < 0) {
        enter = Math.max(enter, ratio);
      } else {
        leave = Math.min(leave, ratio);
      }
      if (enter > leave) {
        return false;
      }
    }
    return true;
  }

}
