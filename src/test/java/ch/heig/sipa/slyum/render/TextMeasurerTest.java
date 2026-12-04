package ch.heig.sipa.slyum.render;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests of the default methods of {@link TextMeasurer}: the shortening of the texts with an ellipsis.
 */
final class TextMeasurerTest {

  /** The size of the font of the tests. */
  private static final double SIZE = 12;
  /** The number of characters that fit in the room of the tests. */
  private static final int ROOM = 4;
  /** The font of the tests. */
  private static final FontSpec FONT = new FontSpec("Ubuntu", SIZE, false, false);
  /** The measure of the tests: seven units per character. */
  private static final TextMeasurer MEASURER = new FixedMeasurer();
  /** The width of four characters. */
  private static final double FOUR_CHARACTERS = ROOM * FixedMeasurer.CHAR_WIDTH;

  /**
   * A text that fits is kept as it is, even exactly.
   */
  @Test
  @DisplayName("Truncate: a text that fits is kept, even when exactly as wide as the room")
  void testFits() {
    assertAll(
        () -> assertEquals("Book", MEASURER.truncate("Book", FONT, FOUR_CHARACTERS)),
        () -> assertEquals("Bo", MEASURER.truncate("Bo", FONT, FOUR_CHARACTERS)));
  }

  /**
   * A text too wide is shortened to its longest beginning that fits with an ellipsis.
   */
  @Test
  @DisplayName("Truncate: a text too wide keeps its longest beginning that fits with an ellipsis")
  void testShortened() {
    assertEquals("Lib…", MEASURER.truncate("Library", FONT, FOUR_CHARACTERS));
  }

  /**
   * A room narrower than the ellipsis leaves the ellipsis only.
   */
  @Test
  @DisplayName("Truncate: a room narrower than the ellipsis leaves the ellipsis only")
  void testEllipsisOnly() {
    assertEquals("…", MEASURER.truncate("Library", FONT, 1));
  }

}
