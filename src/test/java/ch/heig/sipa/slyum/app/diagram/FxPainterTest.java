package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import javafx.scene.canvas.Canvas;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests of {@link FxPainter}: the drawing restricted to a rectangle.
 */
@ExtendWith(ApplicationExtension.class)
final class FxPainterTest {

  /** The size of the canvas of the tests, in pixels. */
  private static final int SIZE = 40;
  /** The side of the clipping rectangle, in pixels. */
  private static final int CLIP = 10;

  /**
   * Starts the toolkit, needed by the canvas.
   *
   * @param stage the stage provided by TestFX.
   */
  @Start
  void start(final Stage stage) {
    stage.hide();
  }

  /**
   * A filling of the whole canvas after a clip only paints inside the clipping rectangle.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A clip restricts the drawing to its rectangle")
  void testClip(final FxRobot robot) {
    final AtomicReference<WritableImage> image = new AtomicReference<>();
    robot.interact(() -> {
      final Canvas canvas = new Canvas(SIZE, SIZE);
      final FxPainter painter = new FxPainter(canvas.getGraphicsContext2D(), new FxTextMeasurer());
      painter.clip(new Rectangle(0, 0, CLIP, CLIP));
      painter.setFill(Rgb.BLACK);
      painter.fillRectangle(new Rectangle(0, 0, SIZE, SIZE));
      image.set(canvas.snapshot(null, null));
    });
    assertAll(
        () -> assertEquals(Color.BLACK, image.get().getPixelReader().getColor(CLIP / 2, CLIP / 2)),
        () -> assertEquals(Color.WHITE, image.get().getPixelReader().getColor(SIZE - CLIP / 2, SIZE - CLIP / 2)));
  }

}
