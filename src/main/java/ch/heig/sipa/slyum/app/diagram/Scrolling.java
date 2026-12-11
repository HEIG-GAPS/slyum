package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Point;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.control.ScrollPane;
import javafx.util.Duration;

/**
 * Scrolls a scroll pane so that a point of its content is at the centre of its viewport, at once or by a smooth scroll
 * (DESIGN.md §9: 200 ms, {@code SPLINE(0.2, 0, 0, 1)}, replaced by an immediate change when the system asks to reduce
 * the motion).
 *
 * <p><b>Algorithm</b>: the scroll value of an axis is the offset that puts the point at the middle of the viewport,
 * divided by the room the content has to scroll ({@code content - viewport}), clamped between 0 and 1; a content not
 * larger than the viewport does not scroll.</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
final class Scrolling {

  // *******************************************************************************************************************
  // Constants
  // *******************************************************************************************************************

  /** The duration of a smooth scroll, in milliseconds (DESIGN.md §9). */
  private static final double SMOOTH_MILLIS = 200;
  /** The factor giving the half of a length. */
  private static final double HALF = 0.5;

  /** The curve of a smooth scroll (DESIGN.md §9). */
  private static final Interpolator CURVE = Interpolator.SPLINE(0.2, 0, 0, 1);

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Not instantiable.
   */
  private Scrolling() {
  }

  // *******************************************************************************************************************
  // Scrolling
  // *******************************************************************************************************************

  /**
   * Scrolls a pane to centre a point of its content.
   *
   * @param pane the scroll pane.
   * @param width the width of its content, in pixels.
   * @param height the height of its content, in pixels.
   * @param center the point to centre, in pixels of the content.
   * @param smooth {@code true} for a smooth scroll, unless the pane is not shown or the preferences of its scene (those
   *               of the system, unless overridden) reduce the motion; {@code false} at once.
   */
  static void center(final ScrollPane pane, final double width, final double height, final Point center,
                     final boolean smooth) {
    final double h = value(center.x(), width, pane.getViewportBounds().getWidth());
    final double v = value(center.y(), height, pane.getViewportBounds().getHeight());
    if (!smooth || pane.getScene() == null || pane.getScene().getPreferences().isReducedMotion()) {
      pane.setHvalue(h);
      pane.setVvalue(v);
      return;
    }
    new Timeline(new KeyFrame(Duration.millis(SMOOTH_MILLIS), new KeyValue(pane.hvalueProperty(), h, CURVE),
                              new KeyValue(pane.vvalueProperty(), v, CURVE))).play();
  }

  /**
   * Returns the offset of the visible part of a content on an axis: the inverse of {@link #value}.
   *
   * @param value the scroll value, between 0 and 1.
   * @param content the size of the content on the axis.
   * @param viewport the size of the viewport on the axis.
   *
   * @return the offset, in pixels of the content; 0 when the content does not scroll.
   */
  static double offset(final double value, final double content, final double viewport) {
    return value * Math.max(0, content - viewport);
  }

  /**
   * Returns the scroll value that centres a coordinate.
   *
   * @param coordinate the coordinate, in the content.
   * @param content the size of the content on the axis.
   * @param viewport the size of the viewport on the axis.
   *
   * @return the value, between 0 and 1; 0 when the content does not scroll.
   */
  static double value(final double coordinate, final double content, final double viewport) {
    if (content <= viewport) {
      return 0;
    }
    return Math.clamp((coordinate - viewport * HALF) / (content - viewport), 0, 1);
  }

}
