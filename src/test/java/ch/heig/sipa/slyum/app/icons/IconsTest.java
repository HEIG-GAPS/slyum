package ch.heig.sipa.slyum.app.icons;

import ch.heig.sipa.slyum.geometry.Rgb;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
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
  /** The radix of the pixels written in hexadecimal. */
  private static final int HEX = 16;
  /** The shift of the opacity of a pixel. */
  private static final int ALPHA_SHIFT = 24;
  /** The shift of the red channel of a pixel. */
  private static final int RED_SHIFT = 16;
  /** The shift of the green channel of a pixel. */
  private static final int GREEN_SHIFT = 8;
  /** The mask of a channel. */
  private static final int CHANNEL = 255;
  /** The largest difference of hue accepted after a conversion, in degrees. */
  private static final double HUE_TOLERANCE = 1.5;
  /** The largest difference of lightness accepted after a conversion. */
  private static final double LIGHTNESS_TOLERANCE = 0.01;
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

  /**
   * In the dark appearance, a grey pixel gets the opposite lightness, squeezed into the range of the dark appearance:
   * black lines become light and white fills dark; the opacity is kept.
   */
  @Test
  @DisplayName("Dark appearance: the greys of an icon get the opposite lightness, the opacity kept")
  void testDarkGreys() {
    assertAll(
        () -> assertEquals(argb("fff2f2f2"), Icons.forDark(argb("ff000000"))),
        () -> assertEquals(argb("801f1f1f"), Icons.forDark(argb("80ffffff"))),
        () -> assertEquals(argb("00f2f2f2"), Icons.forDark(argb("00000000"))));
  }

  /**
   * In the dark appearance, a dark colour keeps its hue and saturation, its lightness raised; a light colour is kept.
   */
  @Test
  @DisplayName("Dark appearance: the dark colours of an icon are lightened, their hue kept")
  void testDarkColours() {
    final List<String> dark = List.of("ff800000", "ff800040", "ff006400", "ff000080", "ff004080", "ff408000",
                                      "ff600080", "ff008060");
    for (final String hex : dark) {
      final int pixel = argb(hex);
      final Color before = color(pixel);
      final int converted = Icons.forDark(pixel);
      final Color after = color(converted);
      final double lightness = (Math.max(after.getRed(), Math.max(after.getGreen(), after.getBlue()))
                                + Math.min(after.getRed(), Math.min(after.getGreen(), after.getBlue()))) / 2;
      assertAll(
          () -> assertEquals(before.getHue(), after.getHue(), HUE_TOLERANCE),
          () -> assertEquals(Icons.COLOUR_MIN_LIGHTNESS, lightness, LIGHTNESS_TOLERANCE),
          () -> assertEquals(pixel >>> ALPHA_SHIFT, converted >>> ALPHA_SHIFT));
    }
    assertEquals(argb("ff66ccff"), Icons.forDark(argb("ff66ccff")));
  }

  /**
   * Reads a pixel written in hexadecimal.
   *
   * @param hex the pixel, {@code aarrggbb}.
   *
   * @return the pixel.
   */
  private static int argb(final String hex) {
    return Integer.parseUnsignedInt(hex, HEX);
  }

  /**
   * Returns the colour of a pixel, without its opacity.
   *
   * @param argb the pixel, {@code 0xAARRGGBB}.
   *
   * @return the opaque colour.
   */
  private static Color color(final int argb) {
    return Color.rgb(argb >> RED_SHIFT & CHANNEL, argb >> GREEN_SHIFT & CHANNEL, argb & CHANNEL);
  }

  /**
   * The icon of a command for the dark appearance is its icon, each pixel converted (the opaque ones compared: the
   * others are stored premultiplied by their opacity, rounded), computed once and shared.
   */
  @Test
  @DisplayName("Dark appearance: the icon of a command is converted once and shared")
  void testDarkIcon() {
    final Image light = Icons.of("menu.file.save").orElseThrow().getImage();
    final Image dark = Icons.of("menu.file.save", Icons.Appearance.DARK).orElseThrow().getImage();
    boolean converted = true;
    for (int y = 0; y < (int) light.getHeight(); y++) {
      for (int x = 0; x < (int) light.getWidth(); x++) {
        final int pixel = light.getPixelReader().getArgb(x, y);
        converted &= pixel >>> ALPHA_SHIFT != CHANNEL
                     || Icons.forDark(pixel) == dark.getPixelReader().getArgb(x, y);
      }
    }
    final boolean all = converted;
    assertAll(
        () -> assertTrue(all),
        () -> assertSame(dark, Icons.of("menu.file.save", Icons.Appearance.DARK).orElseThrow().getImage()),
        () -> assertSame(light, Icons.of("menu.file.save", Icons.Appearance.LIGHT).orElseThrow().getImage()),
        () -> assertTrue(Icons.of("unknown", Icons.Appearance.DARK).isEmpty()));
  }

  /**
   * A scene shows the dark appearance when its root has the style class {@value Icons#DARK_STYLE_CLASS}; a node not
   * shown yet has no scene.
   */
  @Test
  @DisplayName("Dark appearance: a scene is dark when its root has the style class dark")
  void testIsDark() {
    final Pane root = new Pane();
    final Scene scene = new Scene(root);
    final Icons.Appearance before = Icons.appearanceOf(scene);
    root.getStyleClass().add(Icons.DARK_STYLE_CLASS);
    assertAll(
        () -> assertEquals(Icons.Appearance.LIGHT, Icons.appearanceOf(null)),
        () -> assertEquals(Icons.Appearance.LIGHT, before),
        () -> assertEquals(Icons.Appearance.DARK, Icons.appearanceOf(scene)));
  }

}
