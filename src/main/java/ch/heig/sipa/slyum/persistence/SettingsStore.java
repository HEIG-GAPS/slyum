package ch.heig.sipa.slyum.persistence;

import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.uml14.ClassDisplay;
import ch.heig.sipa.slyum.model.uml14.ParametersView;
import ch.heig.sipa.slyum.model.uml14.ViewEntity;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Properties;

/**
 * Reads and writes the settings ({@link Settings}) in the file {@value #FILE} of the folder of the settings.
 *
 * <p>A missing, unreadable or invalid file, or an invalid value, gives the default settings (or the default value):
 * the settings are never a reason not to start. The file is written atomically.</p>
 *
 * <p>Stateless apart from its folder, safe for concurrent use; the writes are serialized by the caller.</p>
 */
public final class SettingsStore {

  /** The name of the file of the settings. */
  public static final String FILE = "settings.properties";
  /** The key of the appearance. */
  private static final String THEME = "theme";
  /** The key of the update check. */
  private static final String CHECK_UPDATES = "checkUpdates";
  /** The key of the bounds of the window, {@code x,y,width,height}. */
  private static final String WINDOW = "window";
  /** The key of the maximized state. */
  private static final String MAXIMIZED = "maximized";
  /** The key of the width of the tree, in pixels. */
  private static final String TREE_WIDTH = "treeWidth";
  /** The key of the width of the properties panel, in pixels. */
  private static final String PROPERTIES_WIDTH = "propertiesWidth";
  /** The key of the visibility of the tree. */
  private static final String TREE_SHOWN = "treeShown";
  /** The key of the visibility of the properties panel. */
  private static final String PROPERTIES_SHOWN = "propertiesShown";
  /** The largest width of a panel read, in pixels: a larger one is invalid. */
  private static final double MAX_WIDTH = 10_000;
  /** The prefix of the keys of the recent projects, followed by their position. */
  private static final String RECENT = "recent.";
  /** The prefix of the keys of the recent colours, followed by their position. */
  private static final String COLOR = "color.";
  /** The key of the last folder. */
  private static final String LAST_FOLDER = "lastFolder";
  /** The key of the colour of a new classifier. */
  private static final String CLASS_COLOR = "classColor";
  /** The key of the colour of the background of the diagrams. */
  private static final String BACKGROUND = "background";
  /** The key of the colour of the dots of the grid, missing for the automatic colour. */
  private static final String GRID_COLOR = "gridColor";
  /** The key of the opacity of the dots of the grid, in percent. */
  private static final String GRID_OPACITY = "gridOpacity";
  /** The key of the size of the font of the diagrams. */
  private static final String FONT_SIZE = "fontSize";
  /** The key of the size of the jumps of the lines. */
  private static final String JUMPS = "jumps";
  /** The key of the number of recent colours. */
  private static final String RECENT_COLORS = "recentColors";
  /** The key of the automatic route of the new generalizations. */
  private static final String AUTO_ROUTE = "autoRoute";
  /** The key of the messages of a creation refused. */
  private static final String CREATION_ERRORS = "creationErrors";
  /** The key of the display of the attributes and operations of a new project. */
  private static final String DISPLAY_ENTITIES = "display.entities";
  /** The key of the display of the parameters of a new project. */
  private static final String DISPLAY_PARAMETERS = "display.parameters";
  /** The key of the display of the literals of the enumerations of a new project. */
  private static final String DISPLAY_ENUM_VALUES = "display.enumValues";
  /** The key of the display of the types of a new project. */
  private static final String DISPLAY_TYPES = "display.types";
  /** The key of the visibility of the grid. */
  private static final String GRID = "grid";
  /** The number of values of the bounds of the window. */
  private static final int BOUNDS_VALUES = 4;
  /** The index of the width in the bounds of the window. */
  private static final int WIDTH_INDEX = 2;
  /** The index of the height in the bounds of the window. */
  private static final int HEIGHT_INDEX = 3;

  /** The file of the settings. */
  private final Path settingsFile;

  /**
   * Moves a file, as {@link Files#move(Path, Path, CopyOption...)}: the tests replace it to simulate a file system
   * without atomic move.
   */
  @FunctionalInterface
  interface Mover {

    /**
     * Moves a file.
     *
     * @param source the file moved.
     * @param target the file created or replaced.
     * @param options the options of the move.
     *
     * @throws IOException if the file cannot be moved, {@link AtomicMoveNotSupportedException} if an atomic move was
     *     asked and the file system cannot do it.
     */
    void move(Path source, Path target, CopyOption... options) throws IOException;

  }

  /**
   * Creates the store of a folder.
   *
   * @param folder the folder of the settings.
   */
  public SettingsStore(final Path folder) {
    this.settingsFile = folder.resolve(FILE);
  }

  /**
   * Reads the settings.
   *
   * @return the settings, the default ones for what is missing or invalid.
   */
  public Settings load() {
    final Properties properties = new Properties();
    if (Files.isRegularFile(settingsFile)) {
      try (InputStream in = Files.newInputStream(settingsFile)) {
        properties.load(in);
      } catch (IOException | IllegalArgumentException _) {
        return Settings.DEFAULT;
      }
    }
    final Settings defaults = Settings.DEFAULT;
    final List<Path> recent = new ArrayList<>();
    for (int index = 0; index < Settings.MAX_RECENT; index++) {
      final Path value = path(properties.getProperty(RECENT + index));
      if (value != null) {
        recent.add(value);
      }
    }
    final List<Rgb> colors = new ArrayList<>();
    for (int index = 0; index < Settings.MAX_COLORS; index++) {
      final Rgb value = color(properties.getProperty(COLOR + index));
      if (value != null) {
        colors.add(value);
      }
    }
    return new Settings(theme(properties.getProperty(THEME)),
                        bool(properties, CHECK_UPDATES, defaults.checkUpdates()),
                        window(properties.getProperty(WINDOW)), bool(properties, MAXIMIZED, defaults.maximized()),
                        panels(properties), recent, path(properties.getProperty(LAST_FOLDER)),
                        bool(properties, GRID, defaults.grid()), colors, drawing(properties));
  }

  /**
   * Writes the settings, atomically.
   *
   * @param settings the settings.
   *
   * @throws IOException if the file cannot be written.
   */
  public void save(final Settings settings) throws IOException {
    save(settings, Files::move);
  }

  /**
   * Writes the settings into a temporary file of the folder, then moves it over the file of the settings, atomically
   * when the file system allows it, plainly otherwise.
   *
   * @param settings the settings.
   * @param mover the move of the files.
   *
   * @throws IOException if the file cannot be written; the previous file, if any, is then unchanged and the temporary
   *     file deleted.
   */
  void save(final Settings settings, final Mover mover) throws IOException {
    final Properties properties = new Properties();
    properties.setProperty(THEME, settings.theme().name());
    properties.setProperty(CHECK_UPDATES, String.valueOf(settings.checkUpdates()));
    if (settings.window() != null) {
      final Rectangle window = settings.window();
      properties.setProperty(WINDOW, String.format(Locale.ROOT, "%s,%s,%s,%s", window.x(), window.y(),
                                                   window.width(), window.height()));
    }
    properties.setProperty(MAXIMIZED, String.valueOf(settings.maximized()));
    final Settings.Panels panels = settings.panels();
    properties.setProperty(TREE_WIDTH, String.valueOf(panels.treeWidth()));
    properties.setProperty(PROPERTIES_WIDTH, String.valueOf(panels.propertiesWidth()));
    properties.setProperty(TREE_SHOWN, String.valueOf(panels.treeShown()));
    properties.setProperty(PROPERTIES_SHOWN, String.valueOf(panels.propertiesShown()));
    for (int index = 0; index < settings.recent().size(); index++) {
      properties.setProperty(RECENT + index, settings.recent().get(index).toString());
    }
    if (settings.lastFolder() != null) {
      properties.setProperty(LAST_FOLDER, settings.lastFolder().toString());
    }
    properties.setProperty(GRID, String.valueOf(settings.grid()));
    putDrawing(properties, settings.drawing());
    for (int index = 0; index < settings.colors().size(); index++) {
      properties.setProperty(COLOR + index, settings.colors().get(index).toHex());
    }
    Files.createDirectories(settingsFile.getParent());
    final Path temporary = Files.createTempFile(settingsFile.getParent(), ".settings-", ".tmp");
    try {
      try (OutputStream out = Files.newOutputStream(temporary)) {
        properties.store(out, "Settings of Slyum");
      }
      try {
        mover.move(temporary, settingsFile, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
      } catch (AtomicMoveNotSupportedException _) {
        mover.move(temporary, settingsFile, StandardCopyOption.REPLACE_EXISTING);
      }
    } finally {
      Files.deleteIfExists(temporary);
    }
  }

  /**
   * Writes the preferences of the diagrams.
   *
   * @param properties the properties written.
   * @param drawing the preferences.
   */
  private static void putDrawing(final Properties properties, final Drawing drawing) {
    properties.setProperty(CLASS_COLOR, drawing.classColor().toHex());
    properties.setProperty(BACKGROUND, drawing.background().toHex());
    if (drawing.gridColor() != null) {
      properties.setProperty(GRID_COLOR, drawing.gridColor().toHex());
    }
    properties.setProperty(GRID_OPACITY, String.valueOf(drawing.gridOpacity()));
    properties.setProperty(FONT_SIZE, String.valueOf(drawing.fontSize()));
    properties.setProperty(JUMPS, drawing.jumps().name());
    properties.setProperty(RECENT_COLORS, String.valueOf(drawing.recentColors()));
    properties.setProperty(AUTO_ROUTE, String.valueOf(drawing.autoRoute()));
    properties.setProperty(CREATION_ERRORS, String.valueOf(drawing.creationErrors()));
    final ClassDisplay display = drawing.display();
    properties.setProperty(DISPLAY_ENTITIES, display.entities().name());
    properties.setProperty(DISPLAY_PARAMETERS, display.parameters().name());
    properties.setProperty(DISPLAY_ENUM_VALUES, String.valueOf(display.enumValues()));
    properties.setProperty(DISPLAY_TYPES, String.valueOf(display.types()));
  }

  /**
   * Reads the preferences of the diagrams: a missing or invalid value takes its default.
   *
   * @param properties the properties read.
   *
   * @return the preferences.
   */
  private static Drawing drawing(final Properties properties) {
    final Drawing defaults = Drawing.DEFAULT;
    final ClassDisplay display = defaults.display();
    final ParametersView parameters = constant(properties.getProperty(DISPLAY_PARAMETERS), ParametersView.class,
                                               display.parameters());
    return new Drawing(
        Objects.requireNonNullElse(color(properties.getProperty(CLASS_COLOR)), defaults.classColor()),
        Objects.requireNonNullElse(color(properties.getProperty(BACKGROUND)), defaults.background()),
        color(properties.getProperty(GRID_COLOR)),
        (int) number(properties.getProperty(GRID_OPACITY), Drawing.MIN_OPACITY,
                     Drawing.MAX_OPACITY, defaults.gridOpacity()),
        number(properties.getProperty(FONT_SIZE), Drawing.MIN_FONT_SIZE, Drawing.MAX_FONT_SIZE,
               defaults.fontSize()),
        constant(properties.getProperty(JUMPS), Drawing.Jumps.class, defaults.jumps()),
        (int) number(properties.getProperty(RECENT_COLORS), 1, Settings.MAX_COLORS, defaults.recentColors()),
        bool(properties, AUTO_ROUTE, defaults.autoRoute()), bool(properties, CREATION_ERRORS,
                                                                 defaults.creationErrors()),
        new ClassDisplay(constant(properties.getProperty(DISPLAY_ENTITIES), ViewEntity.class, display.entities()),
                         parameters == ParametersView.DEFAULT ? display.parameters() : parameters,
                         bool(properties, DISPLAY_ENUM_VALUES, display.enumValues()),
                         bool(properties, DISPLAY_TYPES, display.types())));
  }

  /**
   * Reads a number in a range: a missing, invalid or out of range value takes the fallback.
   *
   * @param value the value, or {@code null}.
   * @param min the smallest value accepted.
   * @param max the largest value accepted.
   * @param fallback the value when missing or invalid.
   *
   * @return the number.
   */
  private static double number(final String value, final double min, final double max, final double fallback) {
    if (value == null) {
      return fallback;
    }
    try {
      final double number = Double.parseDouble(value);
      return number >= min && number <= max ? number : fallback;
    } catch (NumberFormatException _) {
      return fallback;
    }
  }

  /**
   * Reads a constant of an enumeration: a missing or unknown value takes the fallback.
   *
   * @param value the value, or {@code null}.
   * @param type the enumeration.
   * @param fallback the value when missing or unknown.
   * @param <E> the type of the enumeration.
   *
   * @return the constant.
   */
  private static <E extends Enum<E>> E constant(final String value, final Class<E> type, final E fallback) {
    if (value == null) {
      return fallback;
    }
    try {
      return Enum.valueOf(type, value);
    } catch (IllegalArgumentException _) {
      return fallback;
    }
  }

  /**
   * Reads a colour {@code #rrggbb}: an invalid value is ignored.
   *
   * @param value the value, or {@code null}.
   *
   * @return the colour, or {@code null} if missing or invalid.
   */
  private static Rgb color(final String value) {
    if (value == null) {
      return null;
    }
    try {
      return Rgb.parse(value);
    } catch (IllegalArgumentException _) {
      return null;
    }
  }

  /**
   * Reads a path: a value that is not a valid path of the system (a character it forbids, such as {@code NUL}) is
   * ignored, as any other invalid value.
   *
   * @param value the value, or {@code null}.
   *
   * @return the path, or {@code null} if missing or invalid.
   */
  private static Path path(final String value) {
    if (value == null) {
      return null;
    }
    try {
      return Path.of(value);
    } catch (InvalidPathException _) {
      return null;
    }
  }

  /**
   * Reads the appearance.
   *
   * @param value the value, or {@code null}.
   *
   * @return the appearance, {@link Settings.Theme#SYSTEM} if missing or unknown.
   */
  private static Settings.Theme theme(final String value) {
    return constant(value, Settings.Theme.class, Settings.Theme.SYSTEM);
  }

  /**
   * Reads a boolean.
   *
   * @param properties the properties.
   * @param key the key.
   * @param fallback the value when missing.
   *
   * @return the value.
   */
  private static boolean bool(final Properties properties, final String key, final boolean fallback) {
    final String value = properties.getProperty(key);
    return value == null ? fallback : Boolean.parseBoolean(value);
  }

  /**
   * Reads the side panels: an invalid width is ignored.
   *
   * @param properties the properties read.
   *
   * @return the panels.
   */
  private static Settings.Panels panels(final Properties properties) {
    final Settings.Panels defaults = Settings.Panels.DEFAULT;
    return new Settings.Panels(width(properties.getProperty(TREE_WIDTH), defaults.treeWidth()),
                               width(properties.getProperty(PROPERTIES_WIDTH), defaults.propertiesWidth()),
                               bool(properties, TREE_SHOWN, defaults.treeShown()),
                               bool(properties, PROPERTIES_SHOWN, defaults.propertiesShown()));
  }

  /**
   * Reads the width of a panel: an invalid value is ignored.
   *
   * @param value the value, or {@code null}.
   * @param fallback the value if missing or invalid.
   *
   * @return the width, between 0 and {@value #MAX_WIDTH} pixels.
   */
  private static double width(final String value, final double fallback) {
    try {
      final double width = value == null ? fallback : Double.parseDouble(value);
      return width >= 0 && width <= MAX_WIDTH ? width : fallback;
    } catch (NumberFormatException _) {
      return fallback;
    }
  }

  /**
   * Reads the bounds of the window.
   *
   * @param value the value {@code x,y,width,height}, or {@code null}.
   *
   * @return the bounds, or {@code null} if missing or invalid.
   */
  private static Rectangle window(final String value) {
    if (value == null) {
      return null;
    }
    final String[] parts = value.split(",");
    if (parts.length != BOUNDS_VALUES) {
      return null;
    }
    try {
      return new Rectangle(Double.parseDouble(parts[0]), Double.parseDouble(parts[1]),
                           Double.parseDouble(parts[WIDTH_INDEX]),
                           Double.parseDouble(parts[HEIGHT_INDEX]));
    } catch (IllegalArgumentException _) {
      return null;
    }
  }

}
