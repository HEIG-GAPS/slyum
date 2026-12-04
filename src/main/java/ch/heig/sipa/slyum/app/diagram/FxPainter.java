package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.render.FontSpec;
import ch.heig.sipa.slyum.render.LineStyle;
import ch.heig.sipa.slyum.render.Painter;
import ch.heig.sipa.slyum.render.TextMeasurer;
import javafx.geometry.VPos;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

import java.util.List;

/**
 * The drawing surface of a diagram on a JavaFX {@code Canvas} ({@link Painter} on a {@link GraphicsContext}).
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
public final class FxPainter implements Painter {

  /** The largest value of a channel of a colour, as a double. */
  private static final double CHANNEL = 255.0;

  /** The context of the canvas. */
  private final GraphicsContext gc;
  /** The measure of the texts, which also creates the fonts. */
  private final FxTextMeasurer measurer;

  /**
   * Creates the surface of a canvas.
   *
   * @param gc the context of the canvas.
   * @param measurer the measure of the texts.
   */
  public FxPainter(final GraphicsContext gc, final FxTextMeasurer measurer) {
    this.gc = gc;
    this.measurer = measurer;
    gc.setLineCap(StrokeLineCap.BUTT);
    gc.setLineJoin(StrokeLineJoin.MITER);
    gc.setTextBaseline(VPos.BASELINE);
  }

  /**
   * Converts a colour of a diagram into a JavaFX colour.
   *
   * @param color the colour.
   *
   * @return the JavaFX colour.
   */
  public static Color fx(final Rgb color) {
    return Color.rgb(color.red(), color.green(), color.blue(), color.alpha() / CHANNEL);
  }

  /**
   * Converts a JavaFX colour into a colour of a diagram.
   *
   * @param color the JavaFX colour.
   *
   * @return the colour.
   */
  public static Rgb rgb(final Color color) {
    return new Rgb((int) Math.round(color.getRed() * CHANNEL), (int) Math.round(color.getGreen() * CHANNEL),
                   (int) Math.round(color.getBlue() * CHANNEL), (int) Math.round(color.getOpacity() * CHANNEL));
  }

  /**
   * Returns the measure of the texts.
   *
   * @return the JavaFX measurer.
   */
  @Override
  public TextMeasurer measurer() {
    return measurer;
  }

  /**
   * Sets the stroke.
   *
   * @param color the colour.
   * @param width the width.
   * @param style solid or dashed.
   */
  @Override
  public void setStroke(final Rgb color, final double width, final LineStyle style) {
    gc.setStroke(fx(color));
    gc.setLineWidth(width);
    if (style.dashed()) {
      gc.setLineDashes(style.dash(), style.dash());
    } else {
      gc.setLineDashes((double[]) null);
    }
  }

  /**
   * Sets the fill.
   *
   * @param color the colour.
   */
  @Override
  public void setFill(final Rgb color) {
    gc.setFill(fx(color));
  }

  /**
   * Draws a broken line.
   *
   * @param points the points.
   */
  @Override
  public void strokePolyline(final List<Point> points) {
    gc.strokePolyline(xs(points), ys(points), points.size());
  }

  /**
   * Draws the outline of a polygon.
   *
   * @param points the corners.
   */
  @Override
  public void strokePolygon(final List<Point> points) {
    gc.strokePolygon(xs(points), ys(points), points.size());
  }

  /**
   * Fills a polygon.
   *
   * @param points the corners.
   */
  @Override
  public void fillPolygon(final List<Point> points) {
    gc.fillPolygon(xs(points), ys(points), points.size());
  }

  /**
   * Draws the outline of a rectangle.
   *
   * @param bounds the rectangle.
   */
  @Override
  public void strokeRectangle(final Rectangle bounds) {
    gc.strokeRect(bounds.x(), bounds.y(), bounds.width(), bounds.height());
  }

  /**
   * Fills a rectangle.
   *
   * @param bounds the rectangle.
   */
  @Override
  public void fillRectangle(final Rectangle bounds) {
    gc.fillRect(bounds.x(), bounds.y(), bounds.width(), bounds.height());
  }

  /**
   * Fills a rectangle with a vertical gradient.
   *
   * @param bounds the rectangle.
   * @param top the colour at the top.
   * @param bottom the colour at the bottom.
   */
  @Override
  public void fillGradient(final Rectangle bounds, final Rgb top, final Rgb bottom) {
    gc.setFill(new LinearGradient(0, bounds.y(), 0, bounds.maxY(), false, CycleMethod.NO_CYCLE,
                                  new Stop(0, fx(top)), new Stop(1, fx(bottom))));
    gc.fillRect(bounds.x(), bounds.y(), bounds.width(), bounds.height());
  }

  /**
   * Draws the outline of an ellipse.
   *
   * @param bounds the rectangle of the ellipse.
   */
  @Override
  public void strokeOval(final Rectangle bounds) {
    gc.strokeOval(bounds.x(), bounds.y(), bounds.width(), bounds.height());
  }

  /**
   * Fills an ellipse.
   *
   * @param bounds the rectangle of the ellipse.
   */
  @Override
  public void fillOval(final Rectangle bounds) {
    gc.fillOval(bounds.x(), bounds.y(), bounds.width(), bounds.height());
  }

  /**
   * Draws a text.
   *
   * @param text the text.
   * @param baseline the start of its baseline.
   * @param font the font.
   */
  @Override
  public void fillText(final String text, final Point baseline, final FontSpec font) {
    gc.setFont(measurer.font(font));
    gc.fillText(text, baseline.x(), baseline.y());
  }

  /**
   * Saves the state.
   */
  @Override
  public void save() {
    gc.save();
  }

  /**
   * Restores the state.
   */
  @Override
  public void restore() {
    gc.restore();
  }

  /**
   * Moves the origin.
   *
   * @param dx the horizontal offset.
   * @param dy the vertical offset.
   */
  @Override
  public void translate(final double dx, final double dy) {
    gc.translate(dx, dy);
  }

  /**
   * Scales the coordinates.
   *
   * @param factor the factor.
   */
  @Override
  public void scale(final double factor) {
    gc.scale(factor, factor);
  }

  /**
   * Restricts the drawing to a rectangle.
   *
   * @param bounds the rectangle.
   */
  @Override
  public void clip(final Rectangle bounds) {
    gc.beginPath();
    gc.rect(bounds.x(), bounds.y(), bounds.width(), bounds.height());
    gc.clip();
  }

  /**
   * Returns the abscissas of points.
   *
   * @param points the points.
   *
   * @return their abscissas.
   */
  private static double[] xs(final List<Point> points) {
    return points.stream().mapToDouble(Point::x).toArray();
  }

  /**
   * Returns the ordinates of points.
   *
   * @param points the points.
   *
   * @return their ordinates.
   */
  private static double[] ys(final List<Point> points) {
    return points.stream().mapToDouble(Point::y).toArray();
  }

}
