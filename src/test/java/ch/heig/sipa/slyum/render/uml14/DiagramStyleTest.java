package ch.heig.sipa.slyum.render.uml14;

import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.render.FontSpec;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests of {@link DiagramStyle}.
 */
final class DiagramStyleTest {

  /** The size of the font of the stereotypes of the default style. */
  private static final double STEREOTYPE_SIZE = 11;
  /** A size of font smaller than one point. */
  private static final double TINY = 0.5;
  /** A dark colour chosen by the user. */
  private static final Rgb DARK = Rgb.of(0x10, 0x10, 0x40);
  /** The default style. */
  private static final DiagramStyle STYLE = DiagramStyle.DEFAULT;

  /**
   * The default style is the one of Slyum 5.x: Ubuntu 12, plain, without gradient.
   */
  @Test
  @DisplayName("Style: the default style is Ubuntu 12, plain, without gradient")
  void testDefault() {
    assertAll(
        () -> assertEquals(new FontSpec(DiagramStyle.FONT_FAMILY, DiagramStyle.FONT_SIZE, false, false),
                           STYLE.font()),
        () -> assertEquals(Rgb.parse("#f1f1f3"), STYLE.background()),
        () -> assertFalse(STYLE.gradient()));
  }

  /**
   * The stereotypes are one point smaller than the members, but never below one point.
   */
  @Test
  @DisplayName("Style: the stereotypes are one point smaller, but at least one point")
  void testStereotypeFont() {
    final DiagramStyle tiny = new DiagramStyle(new FontSpec("Ubuntu", TINY, false, false), STYLE.text(),
                                               STYLE.border(), STYLE.background(), true);
    assertAll(
        () -> assertEquals(STEREOTYPE_SIZE, STYLE.stereotypeFont().size()),
        () -> assertEquals(1, tiny.stereotypeFont().size()));
  }

  /**
   * The texts are white on a dark colour, of the colour of the style otherwise.
   */
  @Test
  @DisplayName("Style: the texts are white on a dark colour, of the style's colour otherwise")
  void testTextOn() {
    assertAll(
        () -> assertEquals(Rgb.WHITE, STYLE.textOn(DARK)),
        () -> assertEquals(STYLE.text(), STYLE.textOn(Rgb.WHITE)));
  }

  /**
   * No value can be missing.
   */
  @Test
  @DisplayName("Style: no value can be missing")
  void testNull() {
    final FontSpec font = STYLE.font();
    assertAll(
        () -> assertThrows(NullPointerException.class, () -> new DiagramStyle(null, Rgb.BLACK, Rgb.BLACK, Rgb.WHITE,
                                                                               false)),
        () -> assertThrows(NullPointerException.class, () -> new DiagramStyle(font, null, Rgb.BLACK, Rgb.WHITE,
                                                                               false)),
        () -> assertThrows(NullPointerException.class, () -> new DiagramStyle(font, Rgb.BLACK, null, Rgb.WHITE,
                                                                               false)),
        () -> assertThrows(NullPointerException.class, () -> new DiagramStyle(font, Rgb.BLACK, Rgb.BLACK, null,
                                                                               false)));
  }

}
