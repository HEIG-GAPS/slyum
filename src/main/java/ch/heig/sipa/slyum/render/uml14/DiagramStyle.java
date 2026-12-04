package ch.heig.sipa.slyum.render.uml14;

import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.render.FontSpec;

import java.util.Objects;

/**
 * The style of the drawing of a class diagram: its font and the colours that are not data of the project (the text,
 * the borders, the background), with the values of Slyum 5.x by default. The colours of the elements are data of the
 * project ({@code NodeLayout}, {@code EdgeLayout}).
 *
 * <p>Immutable, safe for concurrent use.</p>
 *
 * @param font the font of the names and of the members.
 * @param text the colour of the texts.
 * @param border the colour of the borders of the classifiers.
 * @param background the colour of the background of the diagram, and inside the hollow ends.
 * @param gradient {@code true} to fill the classifiers with a gradient, as the option of Slyum 5.x.
 */
public record DiagramStyle(FontSpec font, Rgb text, Rgb border, Rgb background, boolean gradient) {

  /** The family of the font of the diagrams: Ubuntu, bundled with the application under the Ubuntu Font Licence. */
  public static final String FONT_FAMILY = "Ubuntu";
  /** The size of the font of the diagrams, as Slyum 5.x. */
  public static final double FONT_SIZE = 12;
  /** The style of Slyum 5.x. */
  public static final DiagramStyle DEFAULT = new DiagramStyle(new FontSpec(FONT_FAMILY, FONT_SIZE, false, false),
                                                              Rgb.parse("#282828"), Rgb.parse("#414141"),
                                                              Rgb.parse("#f1f1f3"), false);
  /** The difference of size between the font of the members and the font of the stereotypes. */
  private static final double STEREOTYPE_SIZE_DIFFERENCE = 1;

  /**
   * Checks the style.
   *
   * @param font the font.
   * @param text the colour of the texts.
   * @param border the colour of the borders.
   * @param background the colour of the background.
   * @param gradient {@code true} for a gradient.
   *
   * @throws NullPointerException if a value is {@code null}.
   */
  public DiagramStyle {
    Objects.requireNonNull(font, "font");
    Objects.requireNonNull(text, "text");
    Objects.requireNonNull(border, "border");
    Objects.requireNonNull(background, "background");
  }

  /**
   * Returns the font of the stereotypes: one point smaller than the font of the members, as Slyum 5.x.
   *
   * @return the font.
   */
  public FontSpec stereotypeFont() {
    return font.withSize(Math.max(1, font.size() - STEREOTYPE_SIZE_DIFFERENCE));
  }

  /**
   * Returns the colour of the texts drawn on a background colour: the colour of the style, or white on a dark colour
   * chosen by the user (DESIGN.md §3).
   *
   * @param fill the colour behind the text.
   *
   * @return the colour of the text.
   */
  public Rgb textOn(final Rgb fill) {
    return fill.isDark() ? Rgb.WHITE : text;
  }

}
