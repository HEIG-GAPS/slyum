package ch.heig.sipa.slyum.model.project;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link EdgeLayout}.
 */
final class EdgeLayoutTest {

  /** A coordinate of the tests. */
  private static final double FAR = 30;
  /** A route of two points. */
  private static final List<Point> ROUTE = List.of(Point.ORIGIN, new Point(FAR, FAR));
  /** The place of a label. */
  private static final Rectangle LABEL = new Rectangle(FAR, 0, FAR, FAR);

  /**
   * A link routed by the diagram has no point and no label placed.
   */
  @Test
  @DisplayName("Edge layout: a link routed by the diagram has no point and no label placed")
  void testOf() {
    final EdgeLayout edge = EdgeLayout.of(Rgb.BLACK);
    assertAll(
        () -> assertEquals(Rgb.BLACK, edge.color()),
        () -> assertTrue(edge.points().isEmpty()),
        () -> assertNull(edge.label()),
        () -> assertTrue(edge.roles().isEmpty()),
        () -> assertTrue(edge.multiplicities().isEmpty()));
  }

  /**
   * Each copy changes the values it names, and the lists are copied.
   */
  @Test
  @DisplayName("Edge layout: each copy changes its values and the lists are copied")
  void testWith() {
    final List<Point> points = new ArrayList<>(ROUTE);
    final EdgeLayout routed = EdgeLayout.of(Rgb.BLACK).withPoints(points);
    points.clear();
    final EdgeLayout labelled = routed.withLabels(LABEL, List.of(LABEL), List.of(LABEL, LABEL));
    final List<Point> route = routed.points();
    assertAll(
        () -> assertEquals(ROUTE, route),
        () -> assertEquals(Rgb.WHITE, routed.withColor(Rgb.WHITE).color()),
        () -> assertEquals(ROUTE, routed.withColor(Rgb.WHITE).points()),
        () -> assertEquals(LABEL, labelled.label()),
        () -> assertEquals(1, labelled.roles().size()),
        () -> assertEquals(2, labelled.multiplicities().size()),
        () -> assertEquals(ROUTE, labelled.points()),
        () -> assertThrows(UnsupportedOperationException.class, route::clear));
  }

  /**
   * A route of a single point, a missing colour or a missing list is rejected.
   */
  @Test
  @DisplayName("Edge layout: a route of a single point, a missing colour or list is rejected")
  void testInvalid() {
    final EdgeLayout edge = EdgeLayout.of(Rgb.BLACK);
    final List<Point> single = List.of(Point.ORIGIN);
    final List<Rectangle> none = List.of();
    assertAll(
        () -> assertThrows(IllegalArgumentException.class, () -> edge.withPoints(single)),
        () -> assertThrows(NullPointerException.class, () -> edge.withColor(null)),
        () -> assertThrows(NullPointerException.class, () -> edge.withPoints(null)),
        () -> assertThrows(NullPointerException.class, () -> edge.withLabels(null, null, none)));
  }

}
