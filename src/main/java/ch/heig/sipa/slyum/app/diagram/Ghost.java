package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.render.LineStyle;
import ch.heig.sipa.slyum.render.Painter;

import java.util.Optional;

/**
 * The shadow of the classifier that the tool of a classifier is about to create, as in Slyum 5.x
 * ({@code EntityFactory}, issue 126 of GitLab): while the tool of a class, an interface or an enumeration is chosen,
 * a translucent rectangle of the size of a new classifier follows the pointer, where a click creates it.
 *
 * <p><b>Drawing</b> ({@link #paint}): the rectangle, {@value #WIDTH} by {@value #HEIGHT}, at the point snapped to the
 * grid (the top left corner of the new classifier), filled with the colour of the new classifiers at the opacity
 * {@value #ALPHA} of Slyum 5.x, its border a darker shade of that colour.</p>
 *
 * <p>Not thread-safe: confined to the JavaFX Application Thread.</p>
 */
final class Ghost {

  /** The width of the shadow: that of a new classifier. */
  public static final double WIDTH = AddToDiagram.NEW_WIDTH;
  /** The height of the shadow, that of Slyum 5.x. */
  public static final double HEIGHT = 61;
  /** The opacity of the inside of the shadow, as Slyum 5.x. */
  public static final int ALPHA = 100;
  /** The factor of each component of the colour of the border: five times darker, as Slyum 5.x. */
  private static final double DARKER = Math.pow(0.7, 5);

  /** The top left corner of the shadow, in the diagram, or {@code null} when it is hidden. */
  private Point corner;

  /**
   * Creates the shadow, hidden until the pointer moves with the tool of a classifier.
   */
  Ghost() {
    // Hidden: no corner yet.
  }

  /**
   * Moves the shadow, or hides it.
   *
   * @param tool the tool chosen.
   * @param point the point of the pointer, snapped to the grid, in the diagram.
   *
   * @return {@code true} if the shadow is shown or was shown, so that the view is painted again.
   */
  boolean follow(final Tool tool, final Point point) {
    final boolean shown = isShown(tool);
    final boolean changed = shown || corner != null;
    corner = shown ? point : null;
    return changed;
  }

  /**
   * Hides the shadow.
   *
   * @return {@code true} if it was shown.
   */
  boolean hide() {
    final boolean shown = corner != null;
    corner = null;
    return shown;
  }

  /**
   * Returns the rectangle of the shadow.
   *
   * @return the rectangle, or nothing when it is hidden.
   */
  Optional<Rectangle> bounds() {
    return Optional.ofNullable(corner).map(point -> new Rectangle(point.x(), point.y(), WIDTH, HEIGHT));
  }

  /**
   * Draws the shadow, if it is shown.
   *
   * @param painter the surface, in the coordinates of the diagram.
   * @param color the colour of the new classifiers.
   * @param width the width of the border, one pixel of the screen.
   */
  void paint(final Painter painter, final Rgb color, final double width) {
    bounds().ifPresent(rectangle -> {
      painter.setFill(color.withAlpha(ALPHA));
      painter.fillRectangle(rectangle);
      painter.setStroke(Rgb.of((int) (color.red() * DARKER), (int) (color.green() * DARKER),
                               (int) (color.blue() * DARKER)), width, LineStyle.SOLID);
      painter.strokeRectangle(rectangle);
    });
  }

  /**
   * Tells whether a tool shows the shadow: the tools of the classifiers, which create one by a click.
   *
   * @param tool the tool.
   *
   * @return {@code true} for a class, an interface or an enumeration.
   */
  static boolean isShown(final Tool tool) {
    return tool == Tool.CLASS || tool == Tool.INTERFACE || tool == Tool.ENUMERATION;
  }

}
