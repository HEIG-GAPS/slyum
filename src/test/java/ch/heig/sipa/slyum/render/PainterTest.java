package ch.heig.sipa.slyum.render;

import ch.heig.sipa.slyum.geometry.Point;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests of the default methods of {@link Painter}.
 */
final class PainterTest {

  /** A coordinate of the tests. */
  private static final double FAR = 10;

  /**
   * A segment is drawn as a broken line of two points.
   */
  @Test
  @DisplayName("Painter: a segment is drawn as a broken line of its two points")
  void testStrokeLine() {
    final RecordingPainter painter = new RecordingPainter();
    final Point to = new Point(FAR, FAR);
    painter.strokeLine(Point.ORIGIN, to);
    assertEquals(List.of(List.of(Point.ORIGIN, to)),
                 painter.calls().stream().map(call -> call.argument(0, List.class)).toList());
  }

}
