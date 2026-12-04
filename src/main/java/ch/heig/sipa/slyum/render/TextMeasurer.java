package ch.heig.sipa.slyum.render;

/**
 * Measures the texts of a diagram, so that the figures lay them out the same way on the screen and in the exports:
 * the application measures them with JavaFX, the tests with a fixed measure.
 *
 * <p>The implementations are safe for concurrent use, or confined to the thread that draws.</p>
 */
public interface TextMeasurer {

  /** The ellipsis that ends a truncated text. */
  String ELLIPSIS = "…";

  /**
   * Returns the width of a text.
   *
   * @param text the text, on a single line.
   * @param font the font.
   *
   * @return the advance of the text, in the units of the diagram.
   */
  double width(String text, FontSpec font);

  /**
   * Returns the distance from the top of a line of text to its baseline.
   *
   * @param font the font.
   *
   * @return the ascent, in the units of the diagram.
   */
  double ascent(FontSpec font);

  /**
   * Returns the height of a line of text: ascent, descent and leading.
   *
   * @param font the font.
   *
   * @return the height of a line, in the units of the diagram.
   */
  double lineHeight(FontSpec font);

  /**
   * Shortens a text to a width, with an ellipsis, as Slyum 5.x did when a text did not fit in its classifier.
   *
   * @param text the text.
   * @param font the font.
   * @param maxWidth the largest width.
   *
   * @return the text itself if it fits, otherwise its beginning followed by an ellipsis, possibly the ellipsis only.
   */
  default String truncate(final String text, final FontSpec font, final double maxWidth) {
    if (width(text, font) <= maxWidth) {
      return text;
    }
    int end = text.length();
    while (end > 0 && width(text.substring(0, end) + ELLIPSIS, font) > maxWidth) {
      end--;
    }
    return text.substring(0, end) + ELLIPSIS;
  }

}
