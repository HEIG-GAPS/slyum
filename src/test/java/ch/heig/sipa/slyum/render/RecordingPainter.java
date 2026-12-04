package ch.heig.sipa.slyum.render;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;

import java.util.ArrayList;
import java.util.List;

/**
 * A surface that records the drawing operations, each one with the stroke and the fill current when it was called,
 * so that the tests check what the figures draw. It measures the texts with a {@link FixedMeasurer}.
 *
 * <p>Public so that the tests of the figures, in another package, share it. Not thread-safe: each test creates its
 * own.</p>
 */
public final class RecordingPainter implements Painter {

  /** The name of {@link #strokePolyline}. */
  public static final String STROKE_POLYLINE = "strokePolyline";
  /** The name of {@link #strokePolygon}. */
  public static final String STROKE_POLYGON = "strokePolygon";
  /** The name of {@link #fillPolygon}. */
  public static final String FILL_POLYGON = "fillPolygon";
  /** The name of {@link #strokeRectangle}. */
  public static final String STROKE_RECTANGLE = "strokeRectangle";
  /** The name of {@link #fillRectangle}. */
  public static final String FILL_RECTANGLE = "fillRectangle";
  /** The name of {@link #fillGradient}. */
  public static final String FILL_GRADIENT = "fillGradient";
  /** The name of {@link #strokeOval}. */
  public static final String STROKE_OVAL = "strokeOval";
  /** The name of {@link #fillOval}. */
  public static final String FILL_OVAL = "fillOval";
  /** The name of {@link #fillText}. */
  public static final String FILL_TEXT = "fillText";
  /** The name of {@link #save}. */
  public static final String SAVE = "save";
  /** The name of {@link #restore}. */
  public static final String RESTORE = "restore";
  /** The name of {@link #translate}. */
  public static final String TRANSLATE = "translate";
  /** The name of {@link #scale}. */
  public static final String SCALE = "scale";
  /** The name of {@link #clip}. */
  public static final String CLIP = "clip";

  /**
   * A drawing operation.
   *
   * @param name the name of the method called.
   * @param arguments its arguments.
   * @param stroke the colour of the stroke when it was called, or {@code null} if none was set.
   * @param style the style of the stroke when it was called, or {@code null} if none was set.
   * @param fill the colour of the fill when it was called, or {@code null} if none was set.
   */
  public record Call(String name, List<Object> arguments, Rgb stroke, LineStyle style, Rgb fill) {

    /**
     * Returns an argument.
     *
     * @param index the position of the argument.
     * @param type the type of the argument.
     * @param <T> the type of the argument.
     *
     * @return the argument.
     */
    public <T> T argument(final int index, final Class<T> type) {
      return type.cast(arguments.get(index));
    }

  }

  /** The measure of the texts. */
  private final TextMeasurer measurer = new FixedMeasurer();
  /** The operations, in order. */
  private final List<Call> calls = new ArrayList<>();
  /** The current colour of the stroke. */
  private Rgb stroke;
  /** The current style of the stroke. */
  private LineStyle style;
  /** The current colour of the fill. */
  private Rgb fill;

  /**
   * Records an operation.
   *
   * @param name the name of the method.
   * @param arguments the arguments.
   */
  private void log(final String name, final Object... arguments) {
    calls.add(new Call(name, List.of(arguments), stroke, style, fill));
  }

  /**
   * Returns the operations recorded.
   *
   * @return the operations, in order.
   */
  public List<Call> calls() {
    return List.copyOf(calls);
  }

  /**
   * Returns the operations of a name.
   *
   * @param name the name of the method.
   *
   * @return the operations, in order.
   */
  public List<Call> calls(final String name) {
    return calls.stream().filter(call -> call.name().equals(name)).toList();
  }

  /**
   * Returns the texts drawn.
   *
   * @return the texts, in order.
   */
  public List<String> texts() {
    return calls(FILL_TEXT).stream().map(call -> call.argument(0, String.class)).toList();
  }

  /**
   * Returns the measure of the texts.
   *
   * @return a {@link FixedMeasurer}.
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
   * @param lineStyle the style.
   */
  @Override
  public void setStroke(final Rgb color, final double width, final LineStyle lineStyle) {
    stroke = color;
    style = lineStyle;
  }

  /**
   * Sets the fill.
   *
   * @param color the colour.
   */
  @Override
  public void setFill(final Rgb color) {
    fill = color;
  }

  /**
   * Records a broken line.
   *
   * @param points the points.
   */
  @Override
  public void strokePolyline(final List<Point> points) {
    log(STROKE_POLYLINE, List.copyOf(points));
  }

  /**
   * Records the outline of a polygon.
   *
   * @param points the corners.
   */
  @Override
  public void strokePolygon(final List<Point> points) {
    log(STROKE_POLYGON, List.copyOf(points));
  }

  /**
   * Records a filled polygon.
   *
   * @param points the corners.
   */
  @Override
  public void fillPolygon(final List<Point> points) {
    log(FILL_POLYGON, List.copyOf(points));
  }

  /**
   * Records the outline of a rectangle.
   *
   * @param bounds the rectangle.
   */
  @Override
  public void strokeRectangle(final Rectangle bounds) {
    log(STROKE_RECTANGLE, bounds);
  }

  /**
   * Records a filled rectangle.
   *
   * @param bounds the rectangle.
   */
  @Override
  public void fillRectangle(final Rectangle bounds) {
    log(FILL_RECTANGLE, bounds);
  }

  /**
   * Records a gradient.
   *
   * @param bounds the rectangle.
   * @param top the colour at the top.
   * @param bottom the colour at the bottom.
   */
  @Override
  public void fillGradient(final Rectangle bounds, final Rgb top, final Rgb bottom) {
    log(FILL_GRADIENT, bounds, top, bottom);
  }

  /**
   * Records the outline of an ellipse.
   *
   * @param bounds the rectangle.
   */
  @Override
  public void strokeOval(final Rectangle bounds) {
    log(STROKE_OVAL, bounds);
  }

  /**
   * Records a filled ellipse.
   *
   * @param bounds the rectangle.
   */
  @Override
  public void fillOval(final Rectangle bounds) {
    log(FILL_OVAL, bounds);
  }

  /**
   * Records a text.
   *
   * @param text the text.
   * @param baseline the start of its baseline.
   * @param font the font.
   */
  @Override
  public void fillText(final String text, final Point baseline, final FontSpec font) {
    log(FILL_TEXT, text, baseline, font);
  }

  /**
   * Records a save of the state.
   */
  @Override
  public void save() {
    log(SAVE);
  }

  /**
   * Records a restore of the state.
   */
  @Override
  public void restore() {
    log(RESTORE);
  }

  /**
   * Records a translation.
   *
   * @param dx the horizontal offset.
   * @param dy the vertical offset.
   */
  @Override
  public void translate(final double dx, final double dy) {
    log(TRANSLATE, dx, dy);
  }

  /**
   * Records a scale.
   *
   * @param factor the factor.
   */
  @Override
  public void scale(final double factor) {
    log(SCALE, factor);
  }

  /**
   * Records a clip.
   *
   * @param bounds the rectangle.
   */
  @Override
  public void clip(final Rectangle bounds) {
    log(CLIP, bounds);
  }

}
