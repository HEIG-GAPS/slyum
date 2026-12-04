package ch.heig.sipa.slyum.persistence;

import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.uml14.ClassDisplay;

import java.util.Objects;

/**
 * The preferences of the diagrams, as the settings of Slyum 5.x: the colour of the new classifiers, the background
 * of the diagrams, the colour and the opacity of the dots of the grid, the size of the font, the jumps of the lines,
 * the number of recent colours, the automatic route of the new generalizations, the messages of a creation refused,
 * and the display of the members of a new project.
 *
 * <p>Immutable, safe for concurrent use.</p>
 *
 * @param classColor the colour of a new classifier (and of a classifier given back its default colour).
 * @param background the colour of the background of the diagrams, on the screen.
 * @param gridColor the colour of the dots of the grid, or {@code null} for a colour chosen from the background.
 * @param gridOpacity the opacity of the dots of the grid, in percent, from {@value #MIN_OPACITY} to
 *     {@value #MAX_OPACITY}.
 * @param fontSize the size of the font of the diagrams, from {@value #MIN_FONT_SIZE} to {@value #MAX_FONT_SIZE}.
 * @param jumps the size of the jumps of a line over the lines it crosses.
 * @param recentColors the number of recent colours offered, from 1 to {@value Settings#MAX_COLORS}.
 * @param autoRoute {@code true} to route a new generalization with right angles, as Slyum 5.x.
 * @param creationErrors {@code true} to explain why the creation of a relation is refused, as Slyum 5.x.
 * @param display the display of the members of a new project.
 */
public record Drawing(Rgb classColor, Rgb background, Rgb gridColor, int gridOpacity, double fontSize,
                      Jumps jumps, int recentColors, boolean autoRoute, boolean creationErrors,
                      ClassDisplay display) {

  /** The smallest opacity of the dots of the grid, in percent. */
  public static final int MIN_OPACITY = 10;
  /** The largest opacity of the dots of the grid, in percent. */
  public static final int MAX_OPACITY = 100;
  /** The smallest size of the font of the diagrams. */
  public static final double MIN_FONT_SIZE = 8;
  /** The largest size of the font of the diagrams. */
  public static final double MAX_FONT_SIZE = 24;
  /** The colour of a new classifier in Slyum 5.x. */
  public static final Rgb CLASS_COLOR = Rgb.parse("#fff7e1");
  /** The colour of the background of the diagrams in Slyum 5.x. */
  public static final Rgb DEFAULT_BACKGROUND = Rgb.parse("#f1f1f3");
  /** The size of the font of the diagrams in Slyum 5.x. */
  public static final double FONT_SIZE = 12;
  /** The number of recent colours of Slyum 5.x. */
  public static final int RECENT_COLORS = 3;
  /** The preferences of Slyum 5.x. */
  public static final Drawing DEFAULT = new Drawing(CLASS_COLOR, DEFAULT_BACKGROUND, null, MAX_OPACITY, FONT_SIZE,
                                                    Jumps.MEDIUM, RECENT_COLORS, true, true, ClassDisplay.DEFAULT);

  /**
   * Checks the preferences.
   *
   * @param classColor the colour of a new classifier.
   * @param background the colour of the background.
   * @param gridColor the colour of the grid, or {@code null}.
   * @param gridOpacity the opacity of the grid.
   * @param fontSize the size of the font.
   * @param jumps the jumps.
   * @param recentColors the number of recent colours.
   * @param autoRoute the automatic route.
   * @param creationErrors the messages of a creation refused.
   * @param display the display of a new project.
   *
   * @throws NullPointerException if a value but the colour of the grid is {@code null}.
   * @throws IllegalArgumentException if a number is outside its range.
   */
  public Drawing {
    Objects.requireNonNull(classColor, "classColor");
    Objects.requireNonNull(background, "background");
    Objects.requireNonNull(jumps, "jumps");
    Objects.requireNonNull(display, "display");
    if (gridOpacity < MIN_OPACITY || gridOpacity > MAX_OPACITY) {
      throw new IllegalArgumentException("gridOpacity");
    }
    if (!(fontSize >= MIN_FONT_SIZE && fontSize <= MAX_FONT_SIZE)) {
      throw new IllegalArgumentException("fontSize");
    }
    if (recentColors < 1 || recentColors > Settings.MAX_COLORS) {
      throw new IllegalArgumentException("recentColors");
    }
  }

  /**
   * The size of the jumps of a line over the lines it crosses, the sizes of Slyum 5.x.
   */
  public enum Jumps {

    /** No jump: the lines cross. */
    NONE(0),

    /** Small jumps. */
    SMALL(4),

    /** Medium jumps, the default of Slyum 5.x. */
    MEDIUM(6),

    /** Large jumps. */
    LARGE(8);

    /** The radius of a jump. */
    private final double radius;

    /**
     * Creates a size.
     *
     * @param radius the radius of a jump, zero for none.
     */
    Jumps(final double radius) {
      this.radius = radius;
    }

    /**
     * Returns the radius of a jump.
     *
     * @return the radius, zero for no jump.
     */
    public double radius() {
      return radius;
    }

  }

}
