package ch.heig.sipa.slyum.app.icons;

import ch.heig.sipa.slyum.geometry.Rgb;
import javafx.scene.image.Image;
import javafx.scene.Scene;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelReader;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The icons of the menus and of the tool bar, those of Slyum 5.x (DESIGN.md §8), found by the key of the text of
 * their command, the swatches of the recent colours, the icon of the windows in every size, and the logo of the
 * HEIG-VD of the window about the application.
 *
 * <p>Every graphic is an {@link ImageView}, the only kind of graphic that the global menu bar of macOS shows. The
 * images are read once from the resources of the module and shared.</p>
 *
 * <p><b>Dark appearance</b> ({@link #of(String, Appearance)}): the icons of Slyum 5.x are drawn in black and grey for a
 * light background, and vanish on a dark menu or tool bar, all the more under the translucency of the menus of macOS.
 * Their variant for the dark appearance is computed once per icon, pixel by pixel ({@link #forDark(int)}), in the
 * space hue, lightness, saturation: a grey pixel (small chroma) gets the opposite lightness, squeezed between
 * {@value #DARK_MIN_LIGHTNESS} and {@value #DARK_MIN_LIGHTNESS} + {@value #DARK_LIGHTNESS_RANGE}, so that black lines
 * become light and white fills dark; a coloured pixel keeps its hue and saturation, its lightness raised to at least
 * {@value #COLOUR_MIN_LIGHTNESS}; the opacity never changes. A window tells its appearance by the style class
 * {@value #DARK_STYLE_CLASS} of the root of its scene ({@link #appearanceOf(Scene)}).</p>
 *
 * <p>Safe for concurrent use; the views it returns are confined to the JavaFX Application Thread.</p>
 */
public final class Icons {

  // *******************************************************************************************************************
  // Constants
  // *******************************************************************************************************************

  /** The size of an icon, in pixels. */
  public static final int SIZE = 16;

  /** The sizes of the icon of the windows, in pixels: the system picks the size it needs (title bar, task bar). */
  private static final List<Integer> WINDOW_SIZES = List.of(16, 32, 48, 64, 128, 256);

  /** The size of the coloured square of a swatch, in pixels. */
  private static final int SWATCH = 12;

  /** The style class of the root of a scene in the dark appearance. */
  public static final String DARK_STYLE_CLASS = "dark";

  /** The chroma under which a pixel is a grey, whose lightness is inverted in the dark appearance. */
  public static final double GREY_CHROMA = 0.12;
  /** The lightness of a white pixel of an icon in the dark appearance. */
  public static final double DARK_MIN_LIGHTNESS = 0.12;
  /** The range of lightness of the greys of an icon in the dark appearance. */
  public static final double DARK_LIGHTNESS_RANGE = 0.83;
  /** The smallest lightness of a coloured pixel of an icon in the dark appearance. */
  public static final double COLOUR_MIN_LIGHTNESS = 0.62;
  /** The suffix of the name of an image in the dark appearance, in the cache of the images. */
  private static final String DARK_SUFFIX = "@dark";
  /** The largest value of a channel of a colour. */
  private static final int CHANNEL = 255;
  /** The bits of a channel. */
  private static final int CHANNEL_BITS = 8;
  /** The shift of the alpha channel of a pixel. */
  private static final int ALPHA_SHIFT = 24;
  /** The shift of the red channel of a pixel. */
  private static final int RED_SHIFT = 16;
  /** The factor of the half of a value. */
  private static final double HALF = 0.5;
  /** The number of sixths of a turn of hue. */
  private static final double SIXTHS = 6;
  /** The hue of green, in sixths of a turn. */
  private static final double GREEN_SIXTHS = 2;
  /** The hue of blue, in sixths of a turn. */
  private static final double BLUE_SIXTHS = 4;
  /** A third of a turn of hue. */
  private static final double THIRD = 1.0 / 3;
  /** Two thirds. */
  private static final double TWO_THIRDS = 2.0 / 3;

  /** The file name of the icon of the exports. */
  private static final String EXPORT = "export";
  /** The file name of the icon of the settings and of the properties. */
  private static final String PROPERTIES = "properties";

  /** The icon of each command, by the key of its text: the file name of the icon, without {@code .png}. */
  private static final Map<String, String> FILES = Map.ofEntries(
      Map.entry("menu.file.new", "new"),
      Map.entry("menu.file.newWindow", "logo16"),
      Map.entry("menu.file.open", "open"),
      Map.entry("menu.file.save", "save"),
      Map.entry("menu.file.saveAs", "save-as"),
      Map.entry("menu.file.export", EXPORT),
      Map.entry("menu.file.export.png", EXPORT),
      Map.entry("menu.file.export.jpg", EXPORT),
      Map.entry("menu.file.export.svg", "svg-16"),
      Map.entry("menu.file.export.eps", "eps-16"),
      Map.entry("menu.file.export.pdf", "pdf-16"),
      Map.entry("menu.file.print", "print"),
      Map.entry("menu.settings.mac", PROPERTIES),
      Map.entry("menu.settings.windows", PROPERTIES),
      Map.entry("menu.settings.linux", PROPERTIES),
      Map.entry("menu.edit.undo", "undo"),
      Map.entry("menu.edit.redo", "redo"),
      Map.entry("menu.edit.selectAll", "select"),
      Map.entry("menu.edit.selectNone", "unselect"),
      Map.entry("menu.edit.color", "color"),
      Map.entry("menu.edit.delete", "delete"),
      Map.entry("menu.edit.duplicate", "duplicate"),
      Map.entry("menu.view.zoomIn", "zoomPlus"),
      Map.entry("menu.view.zoomOut", "zoomMinus"),
      Map.entry("menu.view.zoomReset", "zoom1"),
      Map.entry("menu.view.zoomFit", "zoomAdapt"),
      Map.entry("menu.view.tree", "sidebar-left"),
      Map.entry("menu.view.properties", "sidebar-right"),
      Map.entry("menu.diagram.new", "element-view-add"),
      Map.entry("menu.diagram.rename", "pencil"),
      Map.entry("menu.diagram.delete", "element-view-delete"),
      Map.entry("menu.diagram.adjustWidth", "adjustWidth"),
      Map.entry("menu.help.update", "eggs-16"),
      Map.entry("menu.help.projectPage", "icon_16x16"),
      Map.entry("menu.help.issues", "bug"),
      Map.entry("menu.help.about", "about"),
      Map.entry("menu.add.attribute", "attribute"),
      Map.entry("menu.add.method", "method"),
      Map.entry("menu.add.value", "add-enum-value"),
      Map.entry("menu.adjust.width", "adjustWidth"),
      Map.entry("menu.color", "color"),
      Map.entry("menu.delete", "delete"),
      Map.entry("menu.duplicate", "duplicate"),
      Map.entry("tool.cursor", "pointer-arrow"),
      Map.entry("tool.class", "class"),
      Map.entry("tool.interface", "interface"),
      Map.entry("tool.enumeration", "enum"),
      Map.entry("tool.association_class", "classAssoc"),
      Map.entry("tool.inheritance", "generalize"),
      Map.entry("tool.inner_class", "innerClass"),
      Map.entry("tool.association", "association"),
      Map.entry("tool.aggregation", "aggregation"),
      Map.entry("tool.composition", "composition"),
      Map.entry("tool.multi", "multi"),
      Map.entry("tool.dependency", "dependency"),
      Map.entry("tool.note", "note"),
      Map.entry("tool.note_link", "linkNote"));

  /**
   * The appearance an icon is drawn for.
   */
  public enum Appearance {

    /** The light appearance: the icons of Slyum 5.x. */
    LIGHT,

    /** The dark appearance: the icons converted ({@link #forDark(int)}). */
    DARK

  }

  /** The images read, by file name. */
  private static final Map<String, Image> IMAGES = new ConcurrentHashMap<>();

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * No instance: static helpers only.
   */
  private Icons() {
  }

  // *******************************************************************************************************************
  // Icons
  // *******************************************************************************************************************

  /**
   * Returns the keys of the commands that have an icon.
   *
   * @return the keys, unmodifiable.
   */
  public static java.util.Set<String> keys() {
    return FILES.keySet();
  }

  /**
   * Returns a new view of the icon of a command.
   *
   * @param key the key of the text of the command.
   *
   * @return the view, or nothing if the command has no icon.
   */
  public static Optional<ImageView> of(final String key) {
    return of(key, Appearance.LIGHT);
  }

  /**
   * Returns a new view of the icon of a command, for an appearance.
   *
   * @param key the key of the text of the command.
   * @param appearance the appearance: the icon of Slyum 5.x for the light one, its variant ({@link #forDark(int)})
   *                   for the dark one.
   *
   * @return the view, or nothing if the command has no icon.
   */
  public static Optional<ImageView> of(final String key, final Appearance appearance) {
    return Optional.ofNullable(FILES.get(key)).map(file -> new ImageView(image(file, appearance)));
  }

  /**
   * Returns an icon for an appearance, read or computed once.
   *
   * @param file the file name of the icon, without {@code .png}.
   * @param appearance the appearance.
   *
   * @return the image.
   */
  private static Image image(final String file, final Appearance appearance) {
    return switch (appearance) {
      case LIGHT -> light(file);
      case DARK -> darkImage(file);
    };
  }

  /**
   * Returns the appearance of a scene.
   *
   * @param scene the scene, or {@code null} for a node not shown yet.
   *
   * @return {@link Appearance#DARK} if the root of the scene has the style class {@value #DARK_STYLE_CLASS},
   *         {@link Appearance#LIGHT} otherwise.
   */
  public static Appearance appearanceOf(final Scene scene) {
    return scene != null && scene.getRoot().getStyleClass().contains(DARK_STYLE_CLASS) ? Appearance.DARK
                                                                                         : Appearance.LIGHT;
  }

  /**
   * Returns an icon read from the resources, read once.
   *
   * @param file the file name of the icon, without {@code .png}.
   *
   * @return the image.
   */
  private static Image light(final String file) {
    return IMAGES.computeIfAbsent(file, Icons::read);
  }

  /**
   * Returns the variant of an icon for the dark appearance, computed once.
   *
   * @param file the file name of the icon, without {@code .png}.
   *
   * @return the image, of the size of the icon.
   */
  private static Image darkImage(final String file) {
    final Image light = light(file);
    return IMAGES.computeIfAbsent(file + DARK_SUFFIX, name -> forDark(light));
  }

  /**
   * Computes the variant of an image for the dark appearance, pixel by pixel.
   *
   * @param image the image, loaded.
   *
   * @return the new image.
   */
  static Image forDark(final Image image) {
    final int width = (int) image.getWidth();
    final int height = (int) image.getHeight();
    final WritableImage dark = new WritableImage(width, height);
    final PixelReader reader = image.getPixelReader();
    final PixelWriter writer = dark.getPixelWriter();
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        writer.setArgb(x, y, forDark(reader.getArgb(x, y)));
      }
    }
    return dark;
  }

  /**
   * Computes a pixel of an icon for the dark appearance: a grey gets the opposite lightness, squeezed into the range of
   * the dark appearance; a colour keeps its hue and saturation, its lightness raised to at least
   * {@value #COLOUR_MIN_LIGHTNESS}; the opacity is kept.
   *
   * @param argb the pixel, {@code 0xAARRGGBB}.
   *
   * @return the pixel for the dark appearance, {@code 0xAARRGGBB}.
   */
  static int forDark(final int argb) {
    final double red = channel(argb, RED_SHIFT);
    final double green = channel(argb, CHANNEL_BITS);
    final double blue = channel(argb, 0);
    final double max = Math.max(red, Math.max(green, blue));
    final double min = Math.min(red, Math.min(green, blue));
    final double chroma = max - min;
    final double lightness = (max + min) * HALF;
    if (chroma < GREY_CHROMA) {
      final double inverted = DARK_MIN_LIGHTNESS + DARK_LIGHTNESS_RANGE * (1 - lightness);
      final int grey = (int) Math.round(inverted * CHANNEL);
      return (argb & (CHANNEL << ALPHA_SHIFT)) | (grey << RED_SHIFT) | (grey << CHANNEL_BITS) | grey;
    }
    if (lightness >= COLOUR_MIN_LIGHTNESS) {
      return argb;
    }
    final double saturation = chroma / (1 - Math.abs(2 * lightness - 1));
    final double hue = hue(red, green, blue, chroma);
    return (argb & (CHANNEL << ALPHA_SHIFT)) | hsl(hue, saturation, COLOUR_MIN_LIGHTNESS);
  }

  /**
   * Returns a channel of a pixel.
   *
   * @param argb the pixel, {@code 0xAARRGGBB}.
   * @param shift the shift of the channel.
   *
   * @return the channel, from 0 to 1.
   */
  private static double channel(final int argb, final int shift) {
    return ((argb >> shift) & CHANNEL) / (double) CHANNEL;
  }

  /**
   * Returns the hue of a colour that is not a grey.
   *
   * @param red the red channel, from 0 to 1.
   * @param green the green channel, from 0 to 1.
   * @param blue the blue channel, from 0 to 1.
   * @param chroma the largest channel minus the smallest one, above 0.
   *
   * @return the hue, from 0 to 1 (a turn).
   */
  private static double hue(final double red, final double green, final double blue, final double chroma) {
    final double sixths;
    if (red >= green && red >= blue) {
      sixths = (green - blue) / chroma;
    } else if (green >= blue) {
      sixths = (blue - red) / chroma + GREEN_SIXTHS;
    } else {
      sixths = (red - green) / chroma + BLUE_SIXTHS;
    }
    return ((sixths / SIXTHS) % 1 + 1) % 1;
  }

  /**
   * Returns the channels of a colour given by its hue, its saturation and its lightness.
   *
   * @param hue the hue, from 0 to 1 (a turn).
   * @param saturation the saturation, from 0 to 1.
   * @param lightness the lightness, from 0.5 to 1: the lightness {@value #COLOUR_MIN_LIGHTNESS} of the dark
   *                  appearance.
   *
   * @return the pixel {@code 0x00RRGGBB}.
   */
  private static int hsl(final double hue, final double saturation, final double lightness) {
    final double upper = lightness + saturation - lightness * saturation;
    final double lower = 2 * lightness - upper;
    final int red = (int) Math.round(component(lower, upper, hue + THIRD) * CHANNEL);
    final int green = (int) Math.round(component(lower, upper, hue) * CHANNEL);
    final int blue = (int) Math.round(component(lower, upper, hue - THIRD) * CHANNEL);
    return (red << RED_SHIFT) | (green << CHANNEL_BITS) | blue;
  }

  /**
   * Returns a channel of a colour given by its hue, its saturation and its lightness.
   *
   * @param lower the smallest value of a channel.
   * @param upper the largest value of a channel.
   * @param shifted the hue shifted for the channel, from a third of a turn below 0 to a third above 1.
   *
   * @return the channel, from 0 to 1.
   */
  private static double component(final double lower, final double upper, final double shifted) {
    final double hue = (shifted % 1 + 1) % 1;
    if (hue * SIXTHS < 1) {
      return lower + (upper - lower) * SIXTHS * hue;
    }
    if (hue < HALF) {
      return upper;
    }
    if (hue < TWO_THIRDS) {
      return lower + (upper - lower) * (TWO_THIRDS - hue) * SIXTHS;
    }
    return lower;
  }

  /**
   * Returns a new view of the logo of Slyum, shown by the window about the application as in Slyum 5.x.
   *
   * @return the view of the logo.
   */
  public static ImageView logo() {
    return new ImageView(IMAGES.computeIfAbsent("logo", Icons::read));
  }

  /**
   * Returns the icon of the windows of the application in every size, that of its installers, which the systems that
   * do not take the icon of the application for its windows (Linux, the application run outside of its installer)
   * show in the title bar and the task bar.
   *
   * @return the images, from the smallest to the largest, unmodifiable.
   */
  public static List<Image> window() {
    return WINDOW_SIZES.stream().map(size -> IMAGES.computeIfAbsent("slyum-" + size, Icons::read)).toList();
  }

  /**
   * Returns a new view of the logo of the HEIG-VD, shown by the window about the application as in Slyum 5.x.
   *
   * @return the view of the logo.
   */
  public static ImageView school() {
    return new ImageView(IMAGES.computeIfAbsent("heigvd", Icons::read));
  }

  /**
   * Reads an icon from the resources of the module.
   *
   * @param file the file name of the icon, without {@code .png}.
   *
   * @return the image.
   *
   * @throws NullPointerException if the icon is missing, a defect of the build.
   * @throws UncheckedIOException if the icon cannot be read.
   */
  private static Image read(final String file) {
    return image(Objects.requireNonNull(Icons.class.getResourceAsStream(file + ".png"), file));
  }

  /**
   * Reads an image from a stream, then closes the stream.
   *
   * @param stream the content of the image.
   *
   * @return the image.
   *
   * @throws UncheckedIOException if the stream cannot be read or closed.
   */
  static Image image(final InputStream stream) {
    try (InputStream in = stream) {
      return new Image(in);
    } catch (final IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  /**
   * Returns a new swatch of a colour: a square of the colour with a darker border, centred in an icon.
   *
   * @param color the colour.
   *
   * @return the view of the swatch.
   */
  public static ImageView swatch(final Rgb color) {
    final WritableImage image = new WritableImage(SIZE, SIZE);
    final PixelWriter writer = image.getPixelWriter();
    final Color fill = Color.rgb(color.red(), color.green(), color.blue());
    final Color border = fill.darker();
    final int start = (SIZE - SWATCH) / 2;
    final int end = start + SWATCH - 1;
    for (int y = start; y <= end; y++) {
      for (int x = start; x <= end; x++) {
        final boolean edge = x == start || x == end || y == start || y == end;
        writer.setColor(x, y, edge ? border : fill);
      }
    }
    return new ImageView(image);
  }

}
