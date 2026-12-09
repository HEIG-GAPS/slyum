package ch.heig.sipa.slyum.app.icons;

import ch.heig.sipa.slyum.geometry.Rgb;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Icons}: every command with an icon finds it in the resources, at most 16 pixels; the swatch of a
 * colour.
 */
@ExtendWith(ApplicationExtension.class)
final class IconsTest {

  /** The colour of the swatch of the tests. */
  private static final Rgb COLOR = Rgb.parse("#336699");
  /** A point inside the square of a swatch. */
  private static final int INSIDE = 8;
  /** The sizes of the icon of the windows, in pixels. */
  private static final List<Double> WINDOW_SIZES = List.of(16.0, 32.0, 48.0, 64.0, 128.0, 256.0);
  /** A point of the border of the square of a swatch. */
  private static final int BORDER = 2;

  /**
   * Starts the toolkit, needed by the images.
   *
   * @param stage the stage provided by TestFX.
   */
  @Start
  void start(final Stage stage) {
    stage.hide();
  }

  /**
   * Every icon of a command is read, at most 16 pixels, and shared between its views; a command without icon has none.
   */
  @Test
  @DisplayName("DESIGN.md §8: every icon of a command exists, at most 16 pixels")
  void testIcons() {
    final List<Image> images = Icons.keys().stream().map(Icons::of).map(Optional::orElseThrow)
                                    .map(ImageView::getImage).toList();
    assertAll(
        () -> assertFalse(images.isEmpty()),
        () -> assertTrue(images.stream().allMatch(image -> image.getWidth() <= Icons.SIZE
                                                           && image.getHeight() <= Icons.SIZE)),
        () -> assertEquals(List.of(false), images.stream().map(Image::isError).distinct().toList()),
        () -> assertSame(Icons.of("menu.edit.undo").orElseThrow().getImage(),
                         Icons.of("menu.edit.undo").orElseThrow().getImage()),
        () -> assertEquals(Optional.empty(), Icons.of("menu.file")));
  }

  /**
   * The icon of the windows is read in every size, from 16 to 256 pixels, square, and shared between the calls.
   */
  @Test
  @DisplayName("The icon of the windows exists in every size, from 16 to 256 pixels")
  void testWindow() {
    final List<Image> images = Icons.window();
    assertAll(
        () -> assertEquals(WINDOW_SIZES, images.stream().map(Image::getWidth).toList()),
        () -> assertTrue(images.stream().allMatch(image -> image.getWidth() == image.getHeight())),
        () -> assertEquals(List.of(false), images.stream().map(Image::isError).distinct().toList()),
        () -> assertSame(images.getFirst(), Icons.window().getFirst()));
  }

  /**
   * A swatch is a square of the colour with a darker border, on a transparent icon.
   */
  @Test
  @DisplayName("A swatch shows its colour with a darker border")
  void testSwatch() {
    final Image image = Icons.swatch(COLOR).getImage();
    final Color fill = Color.web(COLOR.toHex());
    assertAll(
        () -> assertEquals(fill, image.getPixelReader().getColor(INSIDE, INSIDE)),
        () -> assertEquals(fill.darker().toString(), image.getPixelReader().getColor(BORDER, INSIDE).toString()),
        () -> assertEquals(Color.TRANSPARENT, image.getPixelReader().getColor(0, 0)));
  }

  /**
   * An icon whose stream fails is reported as an unchecked failure of reading.
   */
  @Test
  @DisplayName("An icon that cannot be read is reported")
  void testUnreadable() {
    final InputStream content = new ByteArrayInputStream(new byte[0]) {
      @Override
      public void close() throws IOException {
        throw new IOException("closed");
      }
    };
    assertThrows(UncheckedIOException.class, () -> Icons.image(content));
  }

}
