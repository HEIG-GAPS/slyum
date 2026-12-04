package ch.heig.sipa.slyum.render.export;

import ch.heig.sipa.slyum.render.FontSpec;
import ch.heig.sipa.slyum.render.TextMeasurer;

/**
 * A measure of the texts that does not depend on any font: each character is half as wide as the size of the font,
 * the ascent is four fifths of the size and a line five fourths of it.
 *
 * <p>Immutable, safe for concurrent use.</p>
 */
final class FixedMeasurer implements TextMeasurer {

  /** The width of a character, as a fraction of the size of the font. */
  static final double CHARACTER = 0.5;
  /** The ascent, as a fraction of the size of the font. */
  static final double ASCENT = 0.8;
  /** The height of a line, as a fraction of the size of the font. */
  static final double LINE = 1.25;

  @Override
  public double width(final String text, final FontSpec font) {
    return text.length() * font.size() * CHARACTER;
  }

  @Override
  public double ascent(final FontSpec font) {
    return font.size() * ASCENT;
  }

  @Override
  public double lineHeight(final FontSpec font) {
    return font.size() * LINE;
  }

}
