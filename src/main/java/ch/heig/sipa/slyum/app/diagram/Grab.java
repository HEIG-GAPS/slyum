package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Doubles;
import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;

import java.util.List;

/**
 * The element grabbed by a move of the selection, and where the pointer grabbed it: the move places that element on
 * the grid of the diagram, the other elements of the selection following it by the same offset.
 *
 * <p><b>Algorithm</b> ({@link #offset}): the corner of the element follows the pointer, at the distance where it was
 * grabbed, snapped to the grid; the offset of the move is the distance from the corner of the element to that place.
 * An element placed off the grid, as by an older version, thus comes onto the grid at its first move, and a slow
 * move of the pointer is not lost: the place is computed from the pointer, not added from its small moves. A move
 * never takes the elements above nor left of the origin of the diagram ({@link #bounded}).</p>
 *
 * <p>Immutable, safe for concurrent use.</p>
 *
 * @param element the element grabbed.
 * @param handle the point grabbed, relative to the top left corner of the element.
 */
record Grab(Selected element, Point handle) {

  /**
   * Returns the grab of an element by the pointer.
   *
   * @param element the element grabbed.
   * @param bounds the bounds of the element.
   * @param pointer the point pressed, in the diagram.
   *
   * @return the grab.
   */
  static Grab of(final Selected element, final Rectangle bounds, final Point pointer) {
    return new Grab(element, new Point(pointer.x() - bounds.x(), pointer.y() - bounds.y()));
  }

  /**
   * Bounds the offset of a move so that the elements moved stay right of and below the origin of the diagram, where
   * the scroll bars reach them; elements already beyond the origin, as by an older version, are not pushed back.
   *
   * @param moved the bounds of the elements moved.
   * @param dx the horizontal offset wanted.
   * @param dy the vertical offset wanted.
   *
   * @return the offset, reduced so that no element goes above or left of the origin.
   */
  static Point bounded(final List<Rectangle> moved, final double dx, final double dy) {
    if (moved.isEmpty()) {
      return new Point(dx, dy);
    }
    final Rectangle held = Rectangle.union(moved);
    return new Point(Math.max(dx, held.x() > 0 ? -held.x() : 0), Math.max(dy, held.y() > 0 ? -held.y() : 0));
  }

  /**
   * Returns the offset that brings the element grabbed under the pointer, on the grid.
   *
   * @param bounds the current bounds of the element grabbed.
   * @param pointer the current point of the pointer, in the diagram.
   * @param grid the step of the grid; zero for none.
   *
   * @return the offset by which to move the selection.
   */
  Point offset(final Rectangle bounds, final Point pointer, final double grid) {
    return new Point(Doubles.round(pointer.x() - handle.x(), grid) - bounds.x(),
                     Doubles.round(pointer.y() - handle.y(), grid) - bounds.y());
  }

}
