package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.EdgeLayout;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Tests of {@link EdgeMoves#translated}: a link moved by an offset keeps its shape, its labels following its route.
 */
final class EdgeMovesTest {

  /** The horizontal offset of the tests. */
  private static final double DX = 10;
  /** The vertical offset of the tests. */
  private static final double DY = -5;
  /** The length of the route of the tests. */
  private static final double LENGTH = 100;
  /** A place of a label. */
  private static final Rectangle BOX = new Rectangle(20, 30, 40, 12);

  /**
   * The route, the name, the roles and the multiplicities of a link are moved together by the offset.
   */
  @Test
  @DisplayName("A link moved by an offset moves its route and every placed label")
  void testTranslatedWithLabels() {
    final EdgeLayout edge = new EdgeLayout(Rgb.WHITE, List.of(new Point(0, 0), new Point(LENGTH, 0)), BOX,
                                           List.of(BOX, BOX), List.of(BOX));
    final EdgeLayout moved = EdgeMoves.translated(edge, DX, DY);
    final Rectangle box = BOX.translate(DX, DY);
    assertAll(
        () -> assertEquals(List.of(new Point(DX, DY), new Point(LENGTH + DX, DY)), moved.points()),
        () -> assertEquals(box, moved.label()),
        () -> assertEquals(List.of(box, box), moved.roles()),
        () -> assertEquals(List.of(box), moved.multiplicities()));
  }

  /**
   * A link whose name is placed by the diagram keeps it unplaced when it is moved.
   */
  @Test
  @DisplayName("A link moved by an offset leaves its name to the diagram when it was not placed")
  void testTranslatedWithoutLabel() {
    final EdgeLayout moved = EdgeMoves.translated(EdgeLayout.of(Rgb.WHITE), DX, DY);
    assertAll(
        () -> assertNull(moved.label()),
        () -> assertEquals(List.of(), moved.points()),
        () -> assertEquals(List.of(), moved.roles()));
  }

}
