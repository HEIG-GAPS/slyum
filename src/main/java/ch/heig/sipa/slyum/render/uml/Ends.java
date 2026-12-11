package ch.heig.sipa.slyum.render.uml;

import ch.heig.sipa.slyum.geometry.Doubles;
import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.render.LineStyle;
import ch.heig.sipa.slyum.render.Painter;

import java.util.List;

/**
 * The ends of the links of a class diagram, in the UML 2.5.1 notation (§2.2 of AGENTS.md): the hollow triangle of a
 * generalization, the diamonds of an aggregation and of a composition, noticeably smaller than the diamond of an n-ary
 * association (§11.5.4), the open arrow of a navigability and of a dependency, the circled plus of a nested
 * classifier (§7.4.4, §12.2.4).
 *
 * <p>Each end is drawn at the last point of a segment, oriented along the segment: {@code from} gives the direction,
 * {@code tip} the point on the classifier.</p>
 *
 * <p>Stateless, safe for concurrent use.</p>
 */
public enum Ends {

  /** No end: a plain line. */
  NONE,

  /** A hollow triangle: the parent of a generalization. */
  TRIANGLE,

  /** A hollow diamond: the aggregate of an aggregation. */
  HOLLOW_DIAMOND,

  /** A filled diamond: the aggregate of a composition. */
  FILLED_DIAMOND,

  /** An open arrow: a navigable end, the supplier of a dependency. */
  ARROW,

  /** A circled plus: the enclosing classifier of an inner class. */
  ANCHOR;

  /** The length of a triangle or an arrow, from its tip to its base. */
  public static final double ARROW_LENGTH = 20;
  /** The half width of the base of a triangle or an arrow. */
  public static final double ARROW_HALF_WIDTH = 8;
  /** The distance from the tip of a diamond to its widest point. */
  public static final double DIAMOND_HALF_LENGTH = 8;
  /** The half width of a diamond. */
  public static final double DIAMOND_HALF_WIDTH = 5;
  /** The radius of the circle of an anchor. */
  public static final double ANCHOR_RADIUS = 10;
  /** The width of the lines, as Slyum 5.x drew them. */
  public static final double LINE_WIDTH = 1;
  /** The length of a diamond, from its tip to its other tip. */
  private static final double DIAMOND_LENGTH = 2 * DIAMOND_HALF_LENGTH;
  /** The diameter of the circle of an anchor. */
  private static final double ANCHOR_DIAMETER = 2 * ANCHOR_RADIUS;

  /**
   * Draws the end at the tip of a segment.
   *
   * @param painter the surface.
   * @param from the previous point of the route, giving the direction.
   * @param tip the point of the route on the classifier.
   * @param line the colour of the line.
   * @param fill the colour inside a hollow shape (the background of the diagram).
   */
  public void paint(final Painter painter, final Point from, final Point tip, final Rgb line, final Rgb fill) {
    final double length = from.distance(tip);
    if (this == NONE || Doubles.isZero(length)) {
      return;
    }
    final double ux = (tip.x() - from.x()) / length;
    final double uy = (tip.y() - from.y()) / length;
    painter.setStroke(line, LINE_WIDTH, LineStyle.SOLID);
    switch (this) {
      case TRIANGLE -> paintTriangle(painter, tip, ux, uy, fill);
      case HOLLOW_DIAMOND, FILLED_DIAMOND -> paintDiamond(painter, tip, ux, uy, this == FILLED_DIAMOND ? line : fill);
      case ARROW -> painter.strokePolyline(List.of(side(tip, ux, uy, ARROW_LENGTH, ARROW_HALF_WIDTH), tip,
                                                   side(tip, ux, uy, ARROW_LENGTH, -ARROW_HALF_WIDTH)));
      default -> paintAnchor(painter, tip, ux, uy, fill);
    }
  }

  /**
   * Draws a hollow triangle, its tip on the classifier.
   *
   * @param painter the surface, its line already set.
   * @param tip the point of the route on the classifier.
   * @param ux the horizontal component of the unit vector towards the tip.
   * @param uy the vertical component of the unit vector towards the tip.
   * @param fill the colour inside the triangle.
   */
  private static void paintTriangle(final Painter painter, final Point tip, final double ux, final double uy,
                                    final Rgb fill) {
    final List<Point> triangle = List.of(tip, side(tip, ux, uy, ARROW_LENGTH, ARROW_HALF_WIDTH),
                                         side(tip, ux, uy, ARROW_LENGTH, -ARROW_HALF_WIDTH));
    painter.setFill(fill);
    painter.fillPolygon(triangle);
    painter.strokePolygon(triangle);
  }

  /**
   * Draws a diamond, its tip on the classifier.
   *
   * @param painter the surface, its line already set.
   * @param tip the point of the route on the classifier.
   * @param ux the horizontal component of the unit vector towards the tip.
   * @param uy the vertical component of the unit vector towards the tip.
   * @param fill the colour inside the diamond: the background for a hollow one, the line for a filled one.
   */
  private static void paintDiamond(final Painter painter, final Point tip, final double ux, final double uy,
                                   final Rgb fill) {
    final List<Point> diamond = List.of(tip, side(tip, ux, uy, DIAMOND_HALF_LENGTH, DIAMOND_HALF_WIDTH),
                                        side(tip, ux, uy, DIAMOND_LENGTH, 0),
                                        side(tip, ux, uy, DIAMOND_HALF_LENGTH, -DIAMOND_HALF_WIDTH));
    painter.setFill(fill);
    painter.fillPolygon(diamond);
    painter.strokePolygon(diamond);
  }

  /**
   * Draws a circled plus, the circle touching the classifier at the tip.
   *
   * @param painter the surface, its line already set.
   * @param tip the point of the route on the classifier.
   * @param ux the horizontal component of the unit vector towards the tip.
   * @param uy the vertical component of the unit vector towards the tip.
   * @param fill the colour inside the circle.
   */
  private static void paintAnchor(final Painter painter, final Point tip, final double ux, final double uy,
                                  final Rgb fill) {
    final Point centre = side(tip, ux, uy, ANCHOR_RADIUS, 0);
    final Rectangle circle = new Rectangle(centre.x() - ANCHOR_RADIUS, centre.y() - ANCHOR_RADIUS, ANCHOR_DIAMETER,
                                           ANCHOR_DIAMETER);
    painter.setFill(fill);
    painter.fillOval(circle);
    painter.strokeOval(circle);
    painter.strokeLine(side(tip, ux, uy, ANCHOR_DIAMETER, 0), tip);
    painter.strokeLine(side(tip, ux, uy, ANCHOR_RADIUS, ANCHOR_RADIUS),
                       side(tip, ux, uy, ANCHOR_RADIUS, -ANCHOR_RADIUS));
  }

  /**
   * Returns a point at a distance back from the tip along the segment, moved sideways.
   *
   * @param tip the tip.
   * @param ux the horizontal component of the unit vector towards the tip.
   * @param uy the vertical component of the unit vector towards the tip.
   * @param back the distance back from the tip.
   * @param aside the distance sideways, positive to the left of the direction.
   *
   * @return the point.
   */
  static Point side(final Point tip, final double ux, final double uy, final double back, final double aside) {
    return new Point(tip.x() - ux * back - uy * aside, tip.y() - uy * back + ux * aside);
  }

}
