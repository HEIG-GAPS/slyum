package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.EdgeLayout;
import ch.heig.sipa.slyum.model.uml.AssociationClass;
import ch.heig.sipa.slyum.model.uml.Multi;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link EdgeMoves}: a link moved or reshaped keeps its labels with its route, and its ends follow the
 * classifiers moved.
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

  /**
   * When a route is reshaped, the labels of an end follow that end, the name follows the middle of the route, and the
   * labels placed automatically stay so (issue 126 of GitLab).
   */
  @Test
  @DisplayName("A route reshaped moves the labels of each end with it and the name with its middle")
  void testLabelsFollowing() {
    final List<Point> before = List.of(new Point(0, 0), new Point(LENGTH, 0));
    final List<Point> after = List.of(new Point(0, DX), new Point(LENGTH, DX + DX));
    final EdgeLayout edge = new EdgeLayout(Rgb.WHITE, after, BOX, List.of(Rectangle.EMPTY, BOX), List.of(BOX, BOX));
    final EdgeLayout moved = EdgeMoves.labelsFollowing(edge, before, after);
    final EdgeLayout automatic = EdgeMoves.labelsFollowing(new EdgeLayout(Rgb.WHITE, after, null, List.of(),
                                                                          List.of()), before, after);
    assertAll(
        () -> assertEquals(after, moved.points()),
        () -> assertEquals(BOX.translate(0, (DX + DX + DX) / 2), moved.label()),
        () -> assertEquals(0, moved.roles().getFirst().width()),
        () -> assertEquals(List.of(BOX.translate(0, DX), BOX.translate(0, DX + DX)), moved.multiplicities()),
        () -> assertEquals(BOX.translate(0, DX + DX), moved.roles().getLast()),
        () -> assertNull(automatic.label()),
        () -> assertEquals(List.of(), automatic.roles()));
  }

  /**
   * The segment of a route closest to a point is found whatever its position in the route.
   */
  @Test
  @DisplayName("The segment of a route closest to a point is found, the first one or a later one")
  void testSegmentAt() {
    final List<Point> route = List.of(new Point(0, 0), new Point(LENGTH, 0), new Point(LENGTH, LENGTH),
                                      new Point(0, LENGTH));
    assertAll(
        () -> assertEquals(1, EdgeMoves.segmentAt(route, new Point(DX, -DX))),
        () -> assertEquals(2, EdgeMoves.segmentAt(route, new Point(LENGTH + DX, LENGTH / 2))),
        () -> assertEquals(route.size() - 1, EdgeMoves.segmentAt(route, new Point(LENGTH / 2, LENGTH + DX))));
  }

  /**
   * The ends of a link follow the moved classifiers: the source and the target of a relation or of the association of
   * an association class; the dashed line of an association class follows its association when both its ends move,
   * and its class; a note line follows an association whose two ends move, never an n-ary association.
   */
  @Test
  @DisplayName("The ends of a link, of the line of an association class and of a note line follow the moves")
  void testEndsMoved() {
    final UmlModel model = new UmlModel();
    final UmlClass a = model.add(new UmlClass(model.nextId(), "A"));
    final UmlClass b = model.add(new UmlClass(model.nextId(), "B"));
    final UmlClass c = model.add(new UmlClass(model.nextId(), "C"));
    final AssociationClass job = model.add(new AssociationClass(model.nextId(), "Job", a, b));
    final Multi multi = model.add(new Multi(model.nextId(), List.of(a, b, c)));
    final int line = Diagram.classLineKey(job.getId());
    final Set<Integer> ends = Set.of(a.getId(), b.getId());
    assertAll(
        () -> assertTrue(EdgeMoves.firstEndMoved(model, job.getId(), Set.of(a.getId()))),
        () -> assertFalse(EdgeMoves.lastEndMoved(model, job.getId(), Set.of(a.getId()))),
        () -> assertTrue(EdgeMoves.lastEndMoved(model, job.getId(), Set.of(b.getId()))),
        () -> assertFalse(EdgeMoves.firstEndMoved(model, line, Set.of(a.getId()))),
        () -> assertTrue(EdgeMoves.firstEndMoved(model, line, ends)),
        () -> assertTrue(EdgeMoves.lastEndMoved(model, line, Set.of(job.getId()))),
        () -> assertFalse(EdgeMoves.firstEndMoved(model, c.getId(), ends)),
        () -> assertFalse(EdgeMoves.lastEndMoved(model, c.getId(), ends)),
        () -> assertTrue(EdgeMoves.followsMoved(model, job.getId(), ends)),
        () -> assertFalse(EdgeMoves.followsMoved(model, multi.getId(), Set.of(a.getId(), b.getId(), c.getId()))),
        () -> assertEquals(job.getAssociation(), EdgeMoves.relationOf(model, job.getId()).orElseThrow()),
        () -> assertTrue(EdgeMoves.relationOf(model, c.getId()).isEmpty()));
  }

}
