package ch.heig.sipa.slyum.app.icons;

import ch.heig.sipa.slyum.geometry.Rgb;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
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
    return Optional.ofNullable(FILES.get(key)).map(file -> new ImageView(IMAGES.computeIfAbsent(file, Icons::read)));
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
