package ch.heig.sipa.slyum.model.project;

import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.uml.ClassifierDisplay;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests of {@link NodeLayout}.
 */
final class NodeLayoutTest {

  /** The size of the node of the tests. */
  private static final double SIZE = 40;
  /** The bounds of the node of the tests. */
  private static final Rectangle BOUNDS = new Rectangle(0, 0, SIZE, SIZE);
  /** The layout of the tests. */
  private static final NodeLayout LAYOUT = new NodeLayout(BOUNDS, Rgb.WHITE, ClassifierDisplay.DEFAULT);

  /**
   * Each copy changes a single value.
   */
  @Test
  @DisplayName("Node layout: each copy changes a single value")
  void testWith() {
    final Rectangle moved = BOUNDS.translate(SIZE, SIZE);
    final ClassifierDisplay hidden = new ClassifierDisplay(false, false, false, ClassifierDisplay.EnumValues.HIDE);
    assertAll(
        () -> assertEquals(new NodeLayout(moved, Rgb.WHITE, ClassifierDisplay.DEFAULT), LAYOUT.withBounds(moved)),
        () -> assertEquals(new NodeLayout(BOUNDS, Rgb.BLACK, ClassifierDisplay.DEFAULT), LAYOUT.withColor(Rgb.BLACK)),
        () -> assertEquals(new NodeLayout(BOUNDS, Rgb.WHITE, hidden), LAYOUT.withDisplay(hidden)));
  }

  /**
   * No value can be missing.
   */
  @Test
  @DisplayName("Node layout: no value can be missing")
  void testNull() {
    assertAll(
        () -> assertThrows(NullPointerException.class, () -> LAYOUT.withBounds(null)),
        () -> assertThrows(NullPointerException.class, () -> LAYOUT.withColor(null)),
        () -> assertThrows(NullPointerException.class, () -> LAYOUT.withDisplay(null)));
  }

}
