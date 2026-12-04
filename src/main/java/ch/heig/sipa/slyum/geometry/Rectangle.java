package ch.heig.sipa.slyum.geometry;

import java.util.Collection;

/**
 * A rectangle of a diagram, aligned on the axes, in the coordinates of the diagram: the bounds of an element, of a
 * label, of a selection.
 *
 * <p>Immutable, safe for concurrent use.</p>
 *
 * @param x the abscissa of the left side.
 * @param y the ordinate of the top side.
 * @param width the width, not negative.
 * @param height the height, not negative.
 */
public record Rectangle(double x, double y, double width, double height) {

  /** The empty rectangle at the origin. */
  public static final Rectangle EMPTY = new Rectangle(0, 0, 0, 0);
  /** The factor of the half of a size, from the side to the centre. */
  private static final double HALF = 0.5;
  /** The number of sides of a dimension: a margin is added on each one. */
  private static final double SIDES = 2;

  /**
   * Checks the rectangle.
   *
   * @param x the abscissa of the left side.
   * @param y the ordinate of the top side.
   * @param width the width.
   * @param height the height.
   *
   * @throws IllegalArgumentException if the width or the height is negative.
   */
  public Rectangle {
    if (width < 0 || height < 0) {
      throw new IllegalArgumentException("The size of a rectangle cannot be negative.");
    }
  }

  /**
   * Returns the rectangle of a position and a size.
   *
   * @param location the top left corner.
   * @param size the size.
   *
   * @return the rectangle.
   */
  public static Rectangle of(final Point location, final Dimension size) {
    return new Rectangle(location.x(), location.y(), size.width(), size.height());
  }

  /**
   * Returns the smallest rectangle containing two points, whatever their order.
   *
   * @param a a corner.
   * @param b the opposite corner.
   *
   * @return the rectangle between both points.
   */
  public static Rectangle between(final Point a, final Point b) {
    return new Rectangle(Math.min(a.x(), b.x()), Math.min(a.y(), b.y()), Math.abs(b.x() - a.x()),
                         Math.abs(b.y() - a.y()));
  }

  /**
   * Returns the smallest rectangle containing every rectangle of a collection.
   *
   * @param rectangles the rectangles.
   *
   * @return their union, or {@link #EMPTY} if the collection is empty.
   */
  public static Rectangle union(final Collection<Rectangle> rectangles) {
    return rectangles.stream().reduce(Rectangle::union).orElse(EMPTY);
  }

  /**
   * Returns the top left corner.
   *
   * @return the location of the rectangle.
   */
  public Point location() {
    return new Point(x, y);
  }

  /**
   * Returns the size.
   *
   * @return the size of the rectangle.
   */
  public Dimension size() {
    return new Dimension(width, height);
  }

  /**
   * Returns the abscissa of the right side.
   *
   * @return {@code x + width}.
   */
  public double maxX() {
    return x + width;
  }

  /**
   * Returns the ordinate of the bottom side.
   *
   * @return {@code y + height}.
   */
  public double maxY() {
    return y + height;
  }

  /**
   * Returns the centre.
   *
   * @return the point in the middle of the rectangle.
   */
  public Point center() {
    return new Point(x + width * HALF, y + height * HALF);
  }

  /**
   * Tells whether a point is inside the rectangle, its sides included.
   *
   * @param point the point.
   *
   * @return {@code true} if the point is inside or on a side.
   */
  public boolean contains(final Point point) {
    return point.x() >= x && point.x() <= maxX() && point.y() >= y && point.y() <= maxY();
  }

  /**
   * Tells whether another rectangle is entirely inside this one.
   *
   * @param other the other rectangle.
   *
   * @return {@code true} if every point of the other rectangle is inside this one.
   */
  public boolean contains(final Rectangle other) {
    return other.x >= x && other.y >= y && other.maxX() <= maxX() && other.maxY() <= maxY();
  }

  /**
   * Tells whether this rectangle and another one overlap, sides included.
   *
   * @param other the other rectangle.
   *
   * @return {@code true} if both rectangles have a point in common.
   */
  public boolean intersects(final Rectangle other) {
    return other.x <= maxX() && other.maxX() >= x && other.y <= maxY() && other.maxY() >= y;
  }

  /**
   * Returns the smallest rectangle containing this rectangle and another one.
   *
   * @param other the other rectangle.
   *
   * @return the union of both rectangles.
   */
  public Rectangle union(final Rectangle other) {
    final double left = Math.min(x, other.x);
    final double top = Math.min(y, other.y);
    return new Rectangle(left, top, Math.max(maxX(), other.maxX()) - left, Math.max(maxY(), other.maxY()) - top);
  }

  /**
   * Returns this rectangle moved by an offset.
   *
   * @param dx the horizontal offset.
   * @param dy the vertical offset.
   *
   * @return the moved rectangle, of the same size.
   */
  public Rectangle translate(final double dx, final double dy) {
    return new Rectangle(x + dx, y + dy, width, height);
  }

  /**
   * Returns this rectangle moved to a location.
   *
   * @param location the new top left corner.
   *
   * @return the moved rectangle, of the same size.
   */
  public Rectangle moveTo(final Point location) {
    return new Rectangle(location.x(), location.y(), width, height);
  }

  /**
   * Returns this rectangle with another size, at the same location.
   *
   * @param size the new size.
   *
   * @return the resized rectangle.
   */
  public Rectangle resize(final Dimension size) {
    return new Rectangle(x, y, size.width(), size.height());
  }

  /**
   * Returns this rectangle grown on every side by a margin; a negative margin shrinks it, down to an empty size.
   *
   * @param margin the margin added on each side.
   *
   * @return the grown rectangle, with the same centre.
   */
  public Rectangle grow(final double margin) {
    final double newWidth = Math.max(0, width + SIDES * margin);
    final double newHeight = Math.max(0, height + SIDES * margin);
    final Point centre = center();
    return new Rectangle(centre.x() - newWidth * HALF, centre.y() - newHeight * HALF, newWidth, newHeight);
  }

  /**
   * Returns the point of the border of this rectangle where the segment from its centre to an outside point leaves
   * it: the anchor of a link drawn towards that point.
   *
   * @param towards a point, normally outside the rectangle.
   *
   * @return the point of the border on the way to the point, or the centre if the point is the centre itself.
   */
  public Point borderTowards(final Point towards) {
    final Point centre = center();
    final double dx = towards.x() - centre.x();
    final double dy = towards.y() - centre.y();
    if (Doubles.isZero(dx) && Doubles.isZero(dy)) {
      return centre;
    }
    final double scaleX = Doubles.isZero(dx) ? Double.POSITIVE_INFINITY : ((width * HALF) / Math.abs(dx));
    final double scaleY = Doubles.isZero(dy) ? Double.POSITIVE_INFINITY : ((height * HALF) / Math.abs(dy));
    final double scale = Math.min(scaleX, scaleY);
    return new Point(centre.x() + (dx * scale), centre.y() + (dy * scale));
  }

  /**
   * Returns the point of this rectangle closest to a point.
   *
   * @param point a point.
   *
   * @return the point itself when it is inside, otherwise the closest point of the border.
   */
  public Point clamp(final Point point) {
    return new Point(Math.clamp(point.x(), x, Math.max(x, maxX())), Math.clamp(point.y(), y, Math.max(y, maxY())));
  }

  /**
   * Returns the point where a segment, from a point outside this rectangle to a point inside, enters it (clipping of
   * Liang and Barsky: the largest parameter of entry over the four sides).
   *
   * @param outside the start of the segment, outside the rectangle.
   * @param inside the end of the segment, inside the rectangle or on its border.
   *
   * @return the point of the border where the segment enters, or {@code outside} when it is not outside.
   */
  public Point entry(final Point outside, final Point inside) {
    final double dx = inside.x() - outside.x();
    final double dy = inside.y() - outside.y();
    double enter = 0;
    enter = entering(enter, -dx, outside.x() - x);
    enter = entering(enter, dx, maxX() - outside.x());
    enter = entering(enter, -dy, outside.y() - y);
    enter = entering(enter, dy, maxY() - outside.y());
    return new Point(outside.x() + dx * enter, outside.y() + dy * enter);
  }

  /**
   * Updates the parameter of entry of a segment with one side of the rectangle.
   *
   * @param enter the largest parameter of entry found so far.
   * @param direction the component of the segment towards the outside of the side, negative when the segment goes
   *                  inwards.
   * @param distance the distance from the start of the segment to the side, positive inside.
   *
   * @return the new largest parameter of entry, at most 1.
   */
  private static double entering(final double enter, final double direction, final double distance) {
    if (direction >= 0) {
      return enter;
    }
    return Math.clamp(Math.max(enter, distance / direction), 0, 1);
  }

}
