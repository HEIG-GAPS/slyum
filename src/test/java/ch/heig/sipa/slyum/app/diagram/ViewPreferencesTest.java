package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Rgb;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link ViewPreferences}.
 */
final class ViewPreferencesTest {

  /** The grey of the grid on a light background. */
  private static final Rgb LIGHT = Rgb.of(100, 100, 100);
  /** Half an opacity. */
  private static final double HALF = 0.5;
  /** The alpha of half an opacity. */
  private static final int HALF_ALPHA = 128;
  /** The grey of the grid on a dark background. */
  private static final Rgb DARK = Rgb.of(200, 200, 200);

  /**
   * The preferences of Slyum 5.x: cream classifiers, automatic grid, generalizations routed.
   */
  @Test
  @DisplayName("Preferences: the defaults are those of Slyum 5.x")
  void testDefault() {
    final ViewPreferences defaults = ViewPreferences.DEFAULT;
    assertAll(
        () -> assertEquals(Rgb.parse("#fff7e1"), defaults.classColor()),
        () -> assertEquals(LIGHT, defaults.dots(Rgb.WHITE, LIGHT, DARK)),
        () -> assertEquals(DARK, defaults.dots(Rgb.BLACK, LIGHT, DARK)),
        () -> assertTrue(defaults.autoRoute()));
  }

  /**
   * A colour of the grid chosen replaces the automatic one, with the opacity chosen.
   */
  @Test
  @DisplayName("Preferences: the dots of the grid take the colour and the opacity chosen")
  void testDots() {
    final ViewPreferences preferences = new ViewPreferences(Rgb.WHITE, Rgb.BLACK, HALF, false);
    assertEquals(Rgb.BLACK.withAlpha(HALF_ALPHA), preferences.dots(Rgb.WHITE, LIGHT, DARK));
  }

  /**
   * The colour of the classifiers is required, the opacity is above zero and at most one.
   */
  @Test
  @DisplayName("Preferences: the colour of the classifiers is required, the opacity between 0 (excluded) and 1")
  void testChecks() {
    assertAll(
        () -> assertThrows(NullPointerException.class, () -> new ViewPreferences(null, null, 1, true)),
        () -> assertThrows(IllegalArgumentException.class, () -> new ViewPreferences(Rgb.WHITE, null, 0, true)),
        () -> assertThrows(IllegalArgumentException.class, () -> new ViewPreferences(Rgb.WHITE, null, 2, true)),
        () -> assertThrows(IllegalArgumentException.class,
                           () -> new ViewPreferences(Rgb.WHITE, null, Double.NaN, true)));
  }

}
