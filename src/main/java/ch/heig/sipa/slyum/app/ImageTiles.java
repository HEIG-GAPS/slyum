package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.app.diagram.FxPainter;
import ch.heig.sipa.slyum.app.diagram.FxTextMeasurer;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;

import java.util.function.Consumer;

/**
 * The pixels of an image of a diagram, drawn tile by tile, as the export of a diagram as a PNG or a JPEG image.
 *
 * <p><b>Algorithm</b>: a canvas, and so its snapshot, cannot exceed the largest texture of the graphics card; a large
 * diagram at the scale of an image would exceed it, and the renderer would fail. The image is therefore drawn on a
 * canvas of at most {@value #TILE} pixels square, once per tile: the drawing is moved by the corner of the tile, the
 * canvas is snapshot on a transparent background, and its pixels are copied at their place in the image.</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
final class ImageTiles {

  /** The largest side of the canvas of a tile, in pixels, below the largest texture of every graphics card. */
  public static final int TILE = 2048;

  /**
   * Not instantiable.
   */
  private ImageTiles() {
  }

  /**
   * Draws an image tile by tile and returns its pixels.
   *
   * @param width the width of the image, in pixels, positive.
   * @param height the height of the image, in pixels, positive.
   * @param measurer the measure of the texts.
   * @param paint draws the whole image on a painter, from its top left corner.
   *
   * @return the pixels of the image, row by row, in the ARGB format.
   */
  static int[] pixels(final int width, final int height, final FxTextMeasurer measurer,
                      final Consumer<FxPainter> paint) {
    final int[] pixels = new int[width * height];
    final SnapshotParameters parameters = new SnapshotParameters();
    parameters.setFill(Color.TRANSPARENT);
    for (int top = 0; top < height; top += TILE) {
      for (int left = 0; left < width; left += TILE) {
        final int tileWidth = Math.min(TILE, width - left);
        final int tileHeight = Math.min(TILE, height - top);
        final Canvas canvas = new Canvas(tileWidth, tileHeight);
        final FxPainter painter = new FxPainter(canvas.getGraphicsContext2D(), measurer);
        painter.translate(-left, -top);
        paint.accept(painter);
        final WritableImage image = canvas.snapshot(parameters, null);
        image.getPixelReader().getPixels(0, 0, tileWidth, tileHeight, PixelFormat.getIntArgbInstance(), pixels,
                                         top * width + left, width);
      }
    }
    return pixels;
  }

}
