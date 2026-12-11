package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.app.diagram.FxTextMeasurer;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests of {@link ImageTiles}: an image larger than a tile is drawn tile by tile, each pixel at its place.
 */
@ExtendWith(ApplicationExtension.class)
final class ImageTilesTest {

  /** The width of the image of the tests: more than one tile and a part. */
  private static final int WIDTH = ImageTiles.TILE + ImageTiles.TILE / 2;
  /** The height of the image of the tests: one tile and a part. */
  private static final int HEIGHT = ImageTiles.TILE + 100;
  /** The left of the square drawn, across the border of the first column of tiles. */
  private static final int LEFT = ImageTiles.TILE - 10;
  /** The side of the square drawn. */
  private static final int SIDE = 40;
  /** The ARGB value of the opaque red. */
  private static final int RED = 0xFFFF0000;

  /**
   * A square drawn across the borders of the tiles is found at its place in the image, on every tile it covers; the
   * rest of the image is transparent.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("An image larger than the graphics card allows is drawn tile by tile, each pixel at its place")
  void testPixels(final FxRobot robot) {
    final AtomicReference<int[]> pixels = new AtomicReference<>();
    robot.interact(() -> pixels.set(ImageTiles.pixels(WIDTH, HEIGHT, new FxTextMeasurer(), painter -> {
      painter.setFill(Rgb.parse("#ff0000"));
      painter.fillRectangle(new Rectangle(LEFT, LEFT, SIDE, SIDE));
    })));
    final int[] image = pixels.get();
    assertAll(
        () -> assertEquals(WIDTH * HEIGHT, image.length),
        () -> assertEquals(RED, image[(LEFT + 1) * WIDTH + LEFT + 1]),
        () -> assertEquals(RED, image[(LEFT + SIDE - 1) * WIDTH + LEFT + SIDE - 1]),
        () -> assertEquals(0, image[0]),
        () -> assertEquals(0, image[HEIGHT * WIDTH - 1]));
  }

}
