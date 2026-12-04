package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Rectangle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

/**
 * The alignment of the selected classifiers and notes, as "Align top", "Align bottom", "Align left" and "Align right"
 * of Slyum 5.x.
 *
 * <p><b>Algorithm</b> ({@link #apply}): with fewer than two rectangles, nothing moves. Aligned on the top (or the
 * bottom), the rectangles take the top of the highest one (or the bottom of the lowest one), and are spread evenly
 * along the horizontal axis, in their order from left to right, between the left of the leftmost and the right of the
 * rightmost, as Slyum 5.x: the space between two of them is the free width divided by their number minus one, or
 * {@value #MIN_SPACE} when they would overlap. Aligned on the left (or the right), the same along the other axis. The
 * sizes never change.</p>
 *
 * <p>Immutable, safe for concurrent use.</p>
 */
public enum Align {

  /** On the top of the highest rectangle, spread horizontally. */
  TOP,

  /** On the bottom of the lowest rectangle, spread horizontally. */
  BOTTOM,

  /** On the left of the leftmost rectangle, spread vertically. */
  LEFT,

  /** On the right of the rightmost rectangle, spread vertically. */
  RIGHT;

  /** The smallest number of rectangles aligned. */
  public static final int MIN_RECTANGLES = 2;
  /** The space between two rectangles spread when they would overlap, as Slyum 5.x. */
  public static final double MIN_SPACE = 10;

  /**
   * Returns the new bounds of rectangles aligned.
   *
   * @param bounds the bounds of the rectangles, by key.
   * @param <K> the type of the keys.
   *
   * @return the new bounds, by key, in the order of the spreading; empty with fewer than two rectangles.
   */
  public <K> Map<K, Rectangle> apply(final Map<K, Rectangle> bounds) {
    final Map<K, Rectangle> result = new LinkedHashMap<>();
    if (bounds.size() < MIN_RECTANGLES) {
      return result;
    }
    final boolean horizontal = (this == TOP) || (this == BOTTOM);
    final ToDoubleFunction<Rectangle> along = horizontal ? Rectangle::x : Rectangle::y;
    final ToDoubleFunction<Rectangle> length = horizontal ? Rectangle::width : Rectangle::height;
    final List<Map.Entry<K, Rectangle>> sorted = new ArrayList<>(bounds.entrySet());
    sorted.sort(Comparator.comparingDouble(entry -> along.applyAsDouble(entry.getValue())));
    final Rectangle limits = Rectangle.union(bounds.values());
    final double total = sorted.stream().mapToDouble(entry -> length.applyAsDouble(entry.getValue())).sum();
    final double free = (horizontal ? limits.width() : limits.height()) - total;
    final double space = (free < 0) ? MIN_SPACE : (free / (sorted.size() - 1));
    double offset = along.applyAsDouble(limits);
    for (final Map.Entry<K, Rectangle> entry : sorted) {
      final Rectangle rectangle = entry.getValue();
      final double x = horizontal ? offset : across(rectangle, limits);
      final double y = horizontal ? across(rectangle, limits) : offset;
      result.put(entry.getKey(), new Rectangle(x, y, rectangle.width(), rectangle.height()));
      offset += length.applyAsDouble(rectangle) + space;
    }
    return result;
  }

  /**
   * Returns the coordinate of a rectangle across the axis of the spreading: the edge of the limits it is aligned on.
   *
   * @param rectangle the rectangle.
   * @param limits the union of the rectangles.
   *
   * @return its new {@code y} (top, bottom) or {@code x} (left, right).
   */
  private double across(final Rectangle rectangle, final Rectangle limits) {
    return switch (this) {
      case TOP -> limits.y();
      case BOTTOM -> limits.maxY() - rectangle.height();
      case LEFT -> limits.x();
      case RIGHT -> limits.maxX() - rectangle.width();
    };
  }

}
