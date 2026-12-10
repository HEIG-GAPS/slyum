package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Ghost}: the shadow of the classifier that the tool of a classifier creates (issue 126 of GitLab).
 */
final class GhostTest {

  /** A point of the diagram. */
  private static final Point POINT = new Point(20, 30);

  /**
   * Only the tools of a class, an interface and an enumeration show the shadow, as Slyum 5.x.
   */
  @Test
  @DisplayName("Ghost: only the tools of the classes, interfaces and enumerations show the shadow, as Slyum 5.x")
  void testTools() {
    assertEquals(List.of(Tool.CLASS, Tool.INTERFACE, Tool.ENUMERATION),
                 Arrays.stream(Tool.values()).filter(Ghost::isShown).toList());
  }

  /**
   * The shadow follows the pointer with the tool of a classifier, asks to be painted again when it is shown or was
   * shown, and nothing otherwise.
   */
  @Test
  @DisplayName("Ghost: the shadow follows the pointer and asks to be painted only when it changes")
  void testFollow() {
    final Ghost ghost = new Ghost();
    final boolean hidden = ghost.follow(Tool.CURSOR, POINT);
    final boolean shown = ghost.follow(Tool.ENUMERATION, POINT);
    final Optional<Rectangle> bounds = ghost.bounds();
    final boolean leaving = ghost.follow(Tool.CURSOR, POINT);
    final boolean hiddenAgain = ghost.hide();
    ghost.follow(Tool.CLASS, POINT);
    assertAll(
        () -> assertFalse(hidden),
        () -> assertTrue(shown),
        () -> assertEquals(Optional.of(new Rectangle(POINT.x(), POINT.y(), Ghost.WIDTH, Ghost.HEIGHT)), bounds),
        () -> assertTrue(leaving),
        () -> assertFalse(hiddenAgain),
        () -> assertTrue(ghost.hide()),
        () -> assertTrue(ghost.bounds().isEmpty()));
  }

}
