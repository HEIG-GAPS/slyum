package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Rgb;

import java.util.Objects;

/**
 * The preferences of the settings that a view of a diagram applies, besides the style of the drawing: the colour of a
 * new classifier, the colour and the opacity of the dots of the grid, and the automatic route of a new
 * generalization, as the settings of Slyum 5.x.
 *
 * <p>Immutable, safe for concurrent use.</p>
 *
 * @param classColor the colour of a new classifier, and of a classifier given back its default colour.
 * @param gridColor the colour of the dots of the grid, or {@code null} for a grey chosen from the background.
 * @param gridOpacity the opacity of the dots of the grid, from 0 (exclusive) to 1.
 * @param autoRoute {@code true} to route a new generalization with right angles.
 */
public record ViewPreferences(Rgb classColor, Rgb gridColor, double gridOpacity, boolean autoRoute) {

  /** The preferences of Slyum 5.x: cream classifiers, automatic grey dots, opaque, generalizations routed. */
  public static final ViewPreferences DEFAULT = new ViewPreferences(Rgb.parse("#fff7e1"), null, 1, true);

  /**
   * Checks the preferences.
   *
   * @param classColor the colour of a new classifier.
   * @param gridColor the colour of the grid, or {@code null}.
   * @param gridOpacity the opacity of the grid.
   * @param autoRoute the automatic route.
   *
   * @throws NullPointerException if the colour of a new classifier is {@code null}.
   * @throws IllegalArgumentException if the opacity is not above 0 and at most 1.
   */
  public ViewPreferences {
    Objects.requireNonNull(classColor, "classColor");
    if (!(gridOpacity > 0 && gridOpacity <= 1)) {
      throw new IllegalArgumentException("gridOpacity");
    }
  }

  /**
   * Returns the colour of the dots of the grid on a background: the colour chosen, or a grey that contrasts with the
   * background, as the automatic colour of Slyum 5.x, with the opacity chosen.
   *
   * @param background the colour of the background.
   * @param onLight the grey on a light background.
   * @param onDark the grey on a dark background.
   *
   * @return the colour of the dots.
   */
  public Rgb dots(final Rgb background, final Rgb onLight, final Rgb onDark) {
    Rgb base = gridColor;
    if (base == null) {
      base = background.isDark() ? onDark : onLight;
    }
    return base.withAlpha((int) Math.round(gridOpacity * Rgb.MAX));
  }

}
