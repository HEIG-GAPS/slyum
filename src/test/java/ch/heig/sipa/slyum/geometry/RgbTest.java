package ch.heig.sipa.slyum.geometry;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Rgb}.
 */
final class RgbTest {

  /** The colour of the links in the files of Slyum 5.x: dark grey {@code #404040}, as a signed ARGB. */
  private static final int LEGACY_GREY = -12566464;
  /** The channels of the grey of the tests. */
  private static final int GREY_CHANNEL = 0x40;
  /** A half opacity. */
  private static final int HALF = 0x80;
  /** A colour used by the tests. */
  private static final Rgb GREY = Rgb.of(GREY_CHANNEL, GREY_CHANNEL, GREY_CHANNEL);
  /** A colour with every channel different. */
  private static final Rgb MIXED = new Rgb(1, 2, GREY_CHANNEL, HALF);

  /**
   * The colours of the files of Slyum 5.x are read and written as signed ARGB integers.
   */
  @Test
  @DisplayName("Format 5.x: a colour is read and written as the signed ARGB of AWT")
  void testArgb() {
    assertAll(
        () -> assertEquals(GREY, Rgb.fromArgb(LEGACY_GREY)),
        () -> assertEquals(LEGACY_GREY, GREY.argb()),
        () -> assertEquals(MIXED, Rgb.fromArgb(MIXED.argb())));
  }

  /**
   * The colours are written in hexadecimal, with the opacity only when not opaque, and read back.
   */
  @Test
  @DisplayName("A colour is written and read in hexadecimal notation")
  void testHex() {
    assertAll(
        () -> assertEquals("#404040", GREY.toHex()),
        () -> assertEquals("#40404080", GREY.withAlpha(HALF).toHex()),
        () -> assertEquals(GREY, Rgb.parse("#404040")),
        () -> assertEquals(GREY.withAlpha(HALF), Rgb.parse("#40404080")),
        () -> assertThrows(IllegalArgumentException.class, () -> Rgb.parse("404040")),
        () -> assertThrows(IllegalArgumentException.class, () -> Rgb.parse("#4040")),
        () -> assertThrows(IllegalArgumentException.class, () -> Rgb.parse("x4040400")),
        () -> assertThrows(IllegalArgumentException.class, () -> Rgb.parse("x404040")),
        () -> assertThrows(IllegalArgumentException.class, () -> Rgb.parse("#zz4040")));
  }

  /**
   * The colours are ordered by their unsigned ARGB, in agreement with their equality.
   */
  @Test
  @DisplayName("The order of the colours agrees with their equality")
  void testCompareTo() {
    assertAll(
        () -> assertEquals(0, GREY.compareTo(Rgb.parse("#404040"))),
        () -> assertTrue(Rgb.BLACK.compareTo(Rgb.WHITE) < 0),
        () -> assertTrue(Rgb.WHITE.compareTo(Rgb.BLACK) > 0),
        () -> assertTrue(MIXED.compareTo(Rgb.BLACK) < 0));
  }

  /**
   * The channels must be between 0 and 255.
   */
  @Test
  @DisplayName("A channel of a colour is between 0 and 255")
  void testRange() {
    final int over = Rgb.MAX + 1;
    assertAll(
        () -> assertThrows(IllegalArgumentException.class, () -> new Rgb(-1, 0, 0, 0)),
        () -> assertThrows(IllegalArgumentException.class, () -> new Rgb(0, over, 0, 0)),
        () -> assertThrows(IllegalArgumentException.class, () -> new Rgb(0, 0, -1, 0)),
        () -> assertThrows(IllegalArgumentException.class, () -> new Rgb(0, 0, 0, over)));
  }

  /**
   * The luminance follows WCAG 2.1 and tells whether a light text is needed.
   */
  @Test
  @DisplayName("WCAG 2.1: the luminance tells whether a colour is dark")
  void testLuminance() {
    final double precision = 1e-9;
    assertAll(
        () -> assertEquals(0, Rgb.BLACK.luminance()),
        () -> assertEquals(1, Rgb.WHITE.luminance(), precision),
        () -> assertTrue(Rgb.BLACK.isDark()),
        () -> assertTrue(GREY.isDark()),
        () -> assertFalse(Rgb.WHITE.isDark()),
        () -> assertTrue(Rgb.of(1, 1, 1).luminance() < Rgb.of(2, 2, 2).luminance()));
  }

}
