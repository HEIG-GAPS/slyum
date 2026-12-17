package ch.heig.sipa.slyum.geometry;

import java.util.HexFormat;
import java.util.Locale;

/**
 * A colour of a diagram, opaque or not, with 8 bits per channel: the colour of an element, of a link, of the
 * background.
 *
 * <p>The colours of the projects of Slyum 5.x are saved as the signed integer ARGB of {@code java.awt.Color#getRGB()}
 * ({@link #fromArgb(int)}, {@link #argb()}); the project format saves them as {@code #RRGGBB} or {@code #RRGGBBAA}
 * ({@link #toHex()}, {@link #parse(String)}).</p>
 *
 * <p>Immutable, safe for concurrent use.</p>
 *
 * @param red the red channel, 0 to 255.
 * @param green the green channel, 0 to 255.
 * @param blue the blue channel, 0 to 255.
 * @param alpha the opacity, 0 (transparent) to 255 (opaque).
 */
public record Rgb(int red, int green, int blue, int alpha) implements Comparable<Rgb> {

  /** The largest value of a channel. */
  public static final int MAX = 255;
  /** Opaque black. */
  public static final Rgb BLACK = new Rgb(0, 0, 0, MAX);
  /** Opaque white. */
  public static final Rgb WHITE = new Rgb(MAX, MAX, MAX, MAX);
  /** The number of bits of a channel. */
  private static final int BITS = 8;
  /** The shift of the red channel in an integer ARGB. */
  private static final int RED_SHIFT = 2 * BITS;
  /** The shift of the alpha channel in an integer ARGB. */
  private static final int ALPHA_SHIFT = 3 * BITS;
  /** The index of the alpha channel in the bytes of {@code #RRGGBBAA}. */
  private static final int ALPHA_INDEX = 3;
  /** The index of the red byte in {@code #RRGGBBAA}. */
  private static final int RED_INDEX = 0;
  /** The index of the green byte in {@code #RRGGBBAA}. */
  private static final int GREEN_INDEX = 1;
  /** The index of the blue byte in {@code #RRGGBBAA}. */
  private static final int BLUE_INDEX = 2;
  /** The mask of a channel. */
  private static final int MASK = 0xFF;
  /** The length of a colour {@code #RRGGBB}. */
  private static final int SHORT_HEX = 7;
  /** The length of a colour {@code #RRGGBBAA}. */
  private static final int LONG_HEX = 9;
  /** The weight of the red channel in the relative luminance (WCAG 2.1). */
  private static final double RED_WEIGHT = 0.2126;
  /** The weight of the green channel in the relative luminance (WCAG 2.1). */
  private static final double GREEN_WEIGHT = 0.7152;
  /** The weight of the blue channel in the relative luminance (WCAG 2.1). */
  private static final double BLUE_WEIGHT = 0.0722;
  /** The threshold of the linear part of the sRGB transfer function. */
  private static final double LINEAR_THRESHOLD = 0.03928;
  /** The divisor of the linear part of the sRGB transfer function. */
  private static final double LINEAR_DIVISOR = 12.92;
  /** The offset of the power part of the sRGB transfer function. */
  private static final double GAMMA_OFFSET = 0.055;
  /** The divisor of the power part of the sRGB transfer function. */
  private static final double GAMMA_DIVISOR = 1.055;
  /** The exponent of the power part of the sRGB transfer function. */
  private static final double GAMMA = 2.4;
  /** The relative luminance under which a colour is dark: a light text is readable on it. */
  private static final double DARK_LUMINANCE = 0.179;

  /**
   * Checks the channels.
   *
   * @param red the red channel.
   * @param green the green channel.
   * @param blue the blue channel.
   * @param alpha the opacity.
   *
   * @throws IllegalArgumentException if a channel is not between 0 and 255.
   */
  public Rgb {
    if (isOut(red) || isOut(green) || isOut(blue) || isOut(alpha)) {
      throw new IllegalArgumentException("A channel of a colour must be between 0 and 255.");
    }
  }

  /**
   * Compares two colours by their integer ARGB, unsigned: an order consistent with {@code equals}, without meaning for
   * the eye, which lets the maps keyed by a colour stay fast when their keys collide.
   *
   * @param other the other colour.
   *
   * @return a negative number, zero or a positive number if this colour is before, equal to or after the other one.
   */
  @Override
  public int compareTo(final Rgb other) {
    return Integer.compareUnsigned(argb(), other.argb());
  }

  /**
   * Returns an opaque colour.
   *
   * @param red the red channel, 0 to 255.
   * @param green the green channel, 0 to 255.
   * @param blue the blue channel, 0 to 255.
   *
   * @return the colour.
   */
  public static Rgb of(final int red, final int green, final int blue) {
    return new Rgb(red, green, blue, MAX);
  }

  /**
   * Returns the colour of an integer ARGB, as saved by Slyum 5.x.
   *
   * @param argb the alpha in the bits 24-31, the red in 16-23, the green in 8-15, the blue in 0-7.
   *
   * @return the colour.
   */
  public static Rgb fromArgb(final int argb) {
    return new Rgb((argb >> RED_SHIFT) & MASK, (argb >> BITS) & MASK, argb & MASK, argb >>> ALPHA_SHIFT);
  }

  /**
   * Reads a colour {@code #RRGGBB} or {@code #RRGGBBAA}, as written by {@link #toHex()}.
   *
   * @param text the colour.
   *
   * @return the colour.
   *
   * @throws IllegalArgumentException if the text is not such a colour.
   */
  public static Rgb parse(final String text) {
    if ((text.length() != SHORT_HEX && text.length() != LONG_HEX) || text.charAt(0) != '#') {
      throw new IllegalArgumentException("Not a colour: " + text);
    }
    final byte[] channels = HexFormat.of().parseHex(text, 1, text.length());
    final int alpha = (channels.length > ALPHA_INDEX) ? (channels[ALPHA_INDEX] & MASK) : MAX;
    return new Rgb(channels[RED_INDEX] & MASK, channels[GREEN_INDEX] & MASK, channels[BLUE_INDEX] & MASK,
                   alpha);
  }

  /**
   * Tells whether a value is outside the range of a channel.
   *
   * @param channel the value.
   *
   * @return {@code true} if the value is not between 0 and 255.
   */
  private static boolean isOut(final int channel) {
    return channel < 0 || channel > MAX;
  }

  /**
   * Returns the integer ARGB of this colour, as saved by Slyum 5.x.
   *
   * @return the alpha in the bits 24-31, the red in 16-23, the green in 8-15, the blue in 0-7.
   */
  public int argb() {
    return (alpha << ALPHA_SHIFT) | (red << RED_SHIFT) | (green << BITS) | blue;
  }

  /**
   * Returns the colour in hexadecimal notation.
   *
   * @return {@code #rrggbb} for an opaque colour, {@code #rrggbbaa} otherwise, in lower case.
   */
  public String toHex() {
    final String rgb = String.format(Locale.ROOT, "#%02x%02x%02x", red, green, blue);
    return (alpha == MAX) ? rgb : (rgb + String.format(Locale.ROOT, "%02x", alpha));
  }

  /**
   * Returns this colour with another opacity.
   *
   * @param newAlpha the opacity, 0 to 255.
   *
   * @return the colour with the same channels.
   */
  public Rgb withAlpha(final int newAlpha) {
    return new Rgb(red, green, blue, newAlpha);
  }

  /**
   * Returns the relative luminance of this colour, as defined by WCAG 2.1 (opacity ignored).
   *
   * @return the luminance, from 0 (black) to 1 (white).
   */
  public double luminance() {
    return RED_WEIGHT * linear(red) + GREEN_WEIGHT * linear(green) + BLUE_WEIGHT * linear(blue);
  }

  /**
   * Tells whether this colour is dark: a text drawn on it must be light to stay readable.
   *
   * @return {@code true} if the luminance is low.
   */
  public boolean isDark() {
    return luminance() < DARK_LUMINANCE;
  }

  /**
   * Converts a channel into its linear value (sRGB transfer function).
   *
   * @param channel the channel, 0 to 255.
   *
   * @return its linear value, 0 to 1.
   */
  private static double linear(final int channel) {
    final double value = channel / (double) MAX;
    if (value <= LINEAR_THRESHOLD) {
      return value / LINEAR_DIVISOR;
    }
    return Math.pow((value + GAMMA_OFFSET) / GAMMA_DIVISOR, GAMMA);
  }

}
