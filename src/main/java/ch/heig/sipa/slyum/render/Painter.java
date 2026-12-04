package ch.heig.sipa.slyum.render;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;

import java.util.List;

/**
 * The surface on which a diagram is drawn, in the coordinates of the diagram: the canvas of JavaFX on the screen, a
 * document in the exports (SVG, EPS, PDF). The figures of the diagram draw through it only, so that an export looks
 * exactly like the screen (AGENTS.md §3).
 *
 * <p>The surface has a current stroke (colour, width, style) and a current fill colour, and a stack of states (saved
 * and restored with the transforms and the clip).</p>
 *
 * <p>Not thread-safe: confined to the thread that draws.</p>
 */
public interface Painter {

  /**
   * Returns the measure of the texts of this surface.
   *
   * @return the measurer.
   */
  TextMeasurer measurer();

  /**
   * Sets the stroke of the lines and outlines drawn next.
   *
   * @param color the colour.
   * @param width the width, positive.
   * @param style solid or dashed.
   */
  void setStroke(Rgb color, double width, LineStyle style);

  /**
   * Sets the colour of the shapes filled and of the texts drawn next.
   *
   * @param color the colour.
   */
  void setFill(Rgb color);

  /**
   * Draws a broken line through points.
   *
   * @param points the points, at least two.
   */
  void strokePolyline(List<Point> points);

  /**
   * Draws the outline of a polygon.
   *
   * @param points the corners, at least three.
   */
  void strokePolygon(List<Point> points);

  /**
   * Fills a polygon.
   *
   * @param points the corners, at least three.
   */
  void fillPolygon(List<Point> points);

  /**
   * Draws the outline of a rectangle.
   *
   * @param bounds the rectangle.
   */
  void strokeRectangle(Rectangle bounds);

  /**
   * Fills a rectangle.
   *
   * @param bounds the rectangle.
   */
  void fillRectangle(Rectangle bounds);

  /**
   * Fills a rectangle with a vertical gradient, from a colour at the top to another at the bottom.
   *
   * @param bounds the rectangle.
   * @param top the colour of the top side.
   * @param bottom the colour of the bottom side.
   */
  void fillGradient(Rectangle bounds, Rgb top, Rgb bottom);

  /**
   * Draws the outline of the ellipse inscribed in a rectangle.
   *
   * @param bounds the rectangle.
   */
  void strokeOval(Rectangle bounds);

  /**
   * Fills the ellipse inscribed in a rectangle.
   *
   * @param bounds the rectangle.
   */
  void fillOval(Rectangle bounds);

  /**
   * Draws a text in the fill colour.
   *
   * @param text the text, on a single line.
   * @param baseline the start of the baseline of the text.
   * @param font the font.
   */
  void fillText(String text, Point baseline, FontSpec font);

  /**
   * Saves the state: stroke, fill, transform and clip.
   */
  void save();

  /**
   * Restores the state saved last.
   */
  void restore();

  /**
   * Moves the origin of the coordinates.
   *
   * @param dx the horizontal offset.
   * @param dy the vertical offset.
   */
  void translate(double dx, double dy);

  /**
   * Scales the coordinates.
   *
   * @param factor the factor, positive.
   */
  void scale(double factor);

  /**
   * Restricts the drawing to a rectangle, intersected with the current clip.
   *
   * @param bounds the rectangle.
   */
  void clip(Rectangle bounds);

  /**
   * Draws a segment.
   *
   * @param from the start.
   * @param to the end.
   */
  default void strokeLine(final Point from, final Point to) {
    strokePolyline(List.of(from, to));
  }

}
