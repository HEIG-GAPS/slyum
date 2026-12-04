package ch.heig.sipa.slyum.render;

/**
 * A measure of the texts that does not depend on the fonts installed: every character is {@value #CHAR_WIDTH} units
 * wide, a line {@value #LINE_HEIGHT} units high with an ascent of {@value #ASCENT}, whatever the font.
 *
 * <p>Public so that the tests of the figures, in another package, share it. Stateless, safe for concurrent use.</p>
 */
public final class FixedMeasurer implements TextMeasurer {

  /** The width of a character. */
  public static final double CHAR_WIDTH = 7;
  /** The ascent of a line. */
  public static final double ASCENT = 10;
  /** The height of a line. */
  public static final double LINE_HEIGHT = 14;

  /**
   * Returns the width of a text: {@value #CHAR_WIDTH} per character.
   *
   * @param text the text.
   * @param font the font, ignored.
   *
   * @return the width.
   */
  @Override
  public double width(final String text, final FontSpec font) {
    return CHAR_WIDTH * text.length();
  }

  /**
   * Returns the ascent.
   *
   * @param font the font, ignored.
   *
   * @return {@value #ASCENT}.
   */
  @Override
  public double ascent(final FontSpec font) {
    return ASCENT;
  }

  /**
   * Returns the height of a line.
   *
   * @param font the font, ignored.
   *
   * @return {@value #LINE_HEIGHT}.
   */
  @Override
  public double lineHeight(final FontSpec font) {
    return LINE_HEIGHT;
  }

}
