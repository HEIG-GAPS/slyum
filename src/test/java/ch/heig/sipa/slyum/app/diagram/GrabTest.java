package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests of {@link Grab}: the element grabbed by a move comes onto the grid under the pointer.
 */
final class GrabTest {

  /** The step of the grid of the tests. */
  private static final double GRID = 10;
  /** The offset of the element of the tests from the grid. */
  private static final double OFF = 3;
  /** An element off the grid, {@link #OFF} right of and below a point of the grid. */
  private static final Rectangle OFF_GRID = new Rectangle(GRID + OFF, 2 * GRID + OFF, 10 * GRID, 5 * GRID);
  /** A distance far beyond the elements of the tests. */
  private static final double FAR = 1000;
  /** The element on the grid. */
  private static final Rectangle ON_GRID = new Rectangle(GRID, 2 * GRID, 10 * GRID, 5 * GRID);

  /**
   * The element grabbed follows the pointer at the distance where it was grabbed, its corner snapped to the grid; a
   * small move of the pointer does not move it; without grid, it follows the pointer exactly.
   */
  @Test
  @DisplayName("Grid: an element moved comes onto the grid under the pointer, a small move keeps it in place")
  void testOffset() {
    final Point pressed = new Point(2 * GRID, 3 * GRID);
    final Grab grab = Grab.of(Selected.element(1), OFF_GRID, pressed);
    assertAll(
        () -> assertEquals(new Point(-OFF, -OFF), grab.offset(OFF_GRID, pressed, GRID)),
        () -> assertEquals(Point.ORIGIN, grab.offset(ON_GRID, pressed.translate(1, 1), GRID)),
        () -> assertEquals(new Point(GRID, 0), grab.offset(ON_GRID, pressed.translate(2 * OFF, 1), GRID)),
        () -> assertEquals(new Point(2 * OFF, 1), grab.offset(OFF_GRID, pressed.translate(2 * OFF, 1), 0)));
  }

  /**
   * A move stops at the origin of the diagram: no element goes above nor left of it; an element already beyond it is
   * not pushed back, nor moved further; a move away from the origin or without element is unchanged.
   */
  @Test
  @DisplayName("Origin: a move never takes the elements above nor left of the origin of the diagram")
  void testBounded() {
    final Rectangle beyond = new Rectangle(-GRID, OFF, GRID, GRID);
    assertAll(
        () -> assertEquals(new Point(-ON_GRID.x(), -ON_GRID.y()), Grab.bounded(List.of(OFF_GRID, ON_GRID), -FAR, -FAR)),
        () -> assertEquals(new Point(0, -OFF), Grab.bounded(List.of(beyond), -FAR, -FAR)),
        () -> assertEquals(new Point(FAR, FAR), Grab.bounded(List.of(beyond), FAR, FAR)),
        () -> assertEquals(new Point(-FAR, -FAR), Grab.bounded(List.of(), -FAR, -FAR)));
  }

}
