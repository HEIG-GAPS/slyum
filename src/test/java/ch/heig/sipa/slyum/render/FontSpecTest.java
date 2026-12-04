package ch.heig.sipa.slyum.render;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link FontSpec} and {@link LineStyle}.
 */
final class FontSpecTest {

  /** The size of the font of the tests. */
  private static final double SIZE = 12;
  /** Another size. */
  private static final double LARGER = 14;
  /** The short dashes of Slyum 5.x: notes. */
  private static final double DASH = 4;
  /** The medium dashes of Slyum 5.x: association classes. */
  private static final double MEDIUM_DASH = 6.5;
  /** The long dashes of Slyum 5.x: dependencies and realizations. */
  private static final double LONG_DASH = 7;
  /** The font of the tests. */
  private static final FontSpec FONT = new FontSpec("Ubuntu", SIZE, false, false);

  /**
   * Each copy changes a single value.
   */
  @Test
  @DisplayName("Font: each copy changes a single value")
  void testWith() {
    assertAll(
        () -> assertEquals(new FontSpec("Ubuntu", SIZE, false, true), FONT.withItalic(true)),
        () -> assertEquals(new FontSpec("Ubuntu", SIZE, true, false), FONT.withBold(true)),
        () -> assertEquals(new FontSpec("Ubuntu", LARGER, false, false), FONT.withSize(LARGER)));
  }

  /**
   * A font has a family and a positive size.
   */
  @Test
  @DisplayName("Font: a font has a family and a positive size")
  void testInvalid() {
    assertAll(
        () -> assertThrows(NullPointerException.class, () -> new FontSpec(null, SIZE, false, false)),
        () -> assertThrows(IllegalArgumentException.class, () -> FONT.withSize(0)),
        () -> assertThrows(IllegalArgumentException.class, () -> FONT.withSize(-1)));
  }

  /**
   * A dashed line has the dashes of Slyum 5.x: short for the notes, medium for the association classes, long for the
   * dependencies and the realizations.
   */
  @Test
  @DisplayName("Line style: a line is solid or dashed, with the dashes of Slyum 5.x (4, 6.5 and 7 units)")
  void testLineStyle() {
    assertAll(
        () -> assertFalse(LineStyle.SOLID.dashed()),
        () -> assertEquals(0, LineStyle.SOLID.dash()),
        () -> assertTrue(LineStyle.DASHED.dashed()),
        () -> assertEquals(DASH, LineStyle.DASHED.dash()),
        () -> assertEquals(MEDIUM_DASH, LineStyle.MEDIUM_DASHED.dash()),
        () -> assertEquals(LONG_DASH, LineStyle.LONG_DASHED.dash()));
  }

  /**
   * The fonts are ordered by family, size, weight then posture, and equal fonts compare as equal.
   */
  @Test
  @DisplayName("Font: the fonts are ordered by family, size, weight then posture, consistently with equals")
  void testCompareTo() {
    assertAll(
        () -> assertEquals(0, FONT.compareTo(new FontSpec("Ubuntu", SIZE, false, false))),
        () -> assertTrue(FONT.compareTo(new FontSpec("Vera", SIZE, false, false)) < 0),
        () -> assertTrue(FONT.compareTo(FONT.withSize(LARGER)) < 0),
        () -> assertTrue(FONT.withBold(true).compareTo(FONT) > 0),
        () -> assertTrue(FONT.compareTo(FONT.withItalic(true)) < 0));
  }

}
