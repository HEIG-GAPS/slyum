package ch.heig.sipa.slyum.persistence;

import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.uml14.ClassDisplay;
import ch.heig.sipa.slyum.model.uml14.ParametersView;
import ch.heig.sipa.slyum.model.uml14.ViewEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.CopyOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link SettingsStore}: the settings written then read back, and the default values given for a missing,
 * invalid or partly invalid file. Every file is written in a temporary folder.
 */
final class SettingsStoreTest {

  /** Fictitious bounds of the window. */
  private static final Rectangle WINDOW = new Rectangle(10.5, 20, 800, 600);
  /** The largest width of a panel read. */
  private static final double MAX_WIDTH = 10_000;
  /** Fictitious side panels: widths in pixels, the properties hidden. */
  private static final Settings.Panels PANELS = new Settings.Panels(250.5, 320, true, false);
  /** Preferences of the diagrams where every value differs from the default one. */
  private static final Drawing DRAWING = new Drawing(
      Rgb.parse("#102030"), Rgb.parse("#405060"), Rgb.parse("#708090"), Drawing.MIN_OPACITY, 14,
      Drawing.Jumps.SMALL, Settings.MAX_COLORS, false, false,
      new ClassDisplay(ViewEntity.ONLY_METHODS, ParametersView.TYPE, false, false));

  /**
   * Writes the file of the settings of a folder.
   *
   * @param folder the folder.
   * @param lines the lines of the file.
   *
   * @return the store of the folder.
   *
   * @throws IOException if the file cannot be written.
   */
  private static SettingsStore store(final Path folder, final String... lines) throws IOException {
    Files.write(folder.resolve(SettingsStore.FILE), List.of(lines), StandardCharsets.ISO_8859_1);
    return new SettingsStore(folder);
  }

  /**
   * Returns the names of the files of a folder.
   *
   * @param folder the folder.
   *
   * @return the names, sorted.
   *
   * @throws IOException if the folder cannot be listed.
   */
  private static List<String> files(final Path folder) throws IOException {
    try (Stream<Path> listed = Files.list(folder)) {
      return listed.map(path -> path.getFileName().toString()).sorted().toList();
    }
  }

  /**
   * Returns settings where every value differs from the default one.
   *
   * @param folder a folder holding the fictitious projects.
   *
   * @return the settings.
   */
  private static Settings changed(final Path folder) {
    Settings settings = Settings.DEFAULT.withTheme(Settings.Theme.DARK).withCheckUpdates(false).withDrawing(DRAWING)
                                        .withGrid(false)
                                        .withWindow(WINDOW, true, PANELS)
                                        .withColor(Rgb.parse("#112233")).withColor(Rgb.parse("#445566"));
    for (int index = 0; index < Settings.MAX_RECENT; index++) {
      settings = settings.withRecent(folder.resolve("p" + index + ".slyum"));
    }
    return settings;
  }

  /**
   * Without a file, the settings are the default ones.
   *
   * @param folder a temporary folder.
   */
  @Test
  @DisplayName("Settings store: without a file, the default settings are read")
  void testMissing(@TempDir final Path folder) {
    assertEquals(Settings.DEFAULT, new SettingsStore(folder.resolve("missing")).load());
  }

  /**
   * The settings written are read back, in a folder created when missing, without a temporary file left.
   *
   * @param folder a temporary folder.
   *
   * @throws IOException if the file cannot be written.
   */
  @Test
  @DisplayName("Settings store: the settings saved are loaded back unchanged")
  void testRoundTrip(@TempDir final Path folder) throws IOException {
    final Path settingsFolder = folder.resolve("settings");
    final SettingsStore store = new SettingsStore(settingsFolder);
    final Settings settings = changed(folder);
    store.save(settings);
    assertAll(() -> assertEquals(settings, store.load()),
              () -> assertEquals(List.of(SettingsStore.FILE), files(settingsFolder)));
  }

  /**
   * The default settings, without window nor last folder, are read back too, over a previous file.
   *
   * @param folder a temporary folder.
   *
   * @throws IOException if the file cannot be written.
   */
  @Test
  @DisplayName("Settings store: the default settings saved over others are loaded back unchanged")
  void testRoundTripDefault(@TempDir final Path folder) throws IOException {
    final SettingsStore store = new SettingsStore(folder);
    store.save(changed(folder));
    store.save(Settings.DEFAULT);
    assertAll(() -> assertEquals(Settings.DEFAULT, store.load()),
              () -> assertEquals(List.of(SettingsStore.FILE), files(folder)));
  }

  /**
   * A file system without atomic move gets the file moved plainly.
   *
   * @param folder a temporary folder.
   *
   * @throws IOException if the file cannot be written.
   */
  @Test
  @DisplayName("Settings store: without atomic move, the temporary file is moved plainly")
  void testPlainMove(@TempDir final Path folder) throws IOException {
    final SettingsStore store = new SettingsStore(folder);
    final List<List<CopyOption>> moves = new ArrayList<>();
    store.save(Settings.DEFAULT.withGrid(false), (source, target, options) -> {
      moves.add(List.of(options));
      if (List.of(options).contains(StandardCopyOption.ATOMIC_MOVE)) {
        throw new AtomicMoveNotSupportedException(source.toString(), target.toString(), "fictitious");
      }
      Files.move(source, target, options);
    });
    assertAll(() -> assertFalse(store.load().grid()),
              () -> assertEquals(List.of(List.of(StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING),
                                         List.of(StandardCopyOption.REPLACE_EXISTING)), moves),
              () -> assertEquals(List.of(SettingsStore.FILE), files(folder)));
  }

  /**
   * A move that fails leaves the previous file unchanged and no temporary file.
   *
   * @param folder a temporary folder.
   *
   * @throws IOException if the file cannot be written.
   */
  @Test
  @DisplayName("Settings store: a failed save keeps the previous file and removes the temporary file")
  void testFailedMove(@TempDir final Path folder) throws IOException {
    final SettingsStore store = new SettingsStore(folder);
    store.save(Settings.DEFAULT.withGrid(false));
    assertThrows(IOException.class, () -> store.save(Settings.DEFAULT, (source, target, options) -> {
      throw new IOException("fictitious");
    }));
    assertAll(() -> assertFalse(store.load().grid()),
              () -> assertEquals(List.of(SettingsStore.FILE), files(folder)));
  }

  /**
   * A file that cannot be parsed gives the default settings.
   *
   * @param folder a temporary folder.
   *
   * @throws IOException if the file cannot be written.
   */
  @Test
  @DisplayName("Settings store: a malformed file gives the default settings")
  void testMalformed(@TempDir final Path folder) throws IOException {
    assertEquals(Settings.DEFAULT, store(folder, "grid=false", "theme=\\uZZZZ").load());
  }

  /**
   * A file whose name is a folder gives the default settings.
   *
   * @param folder a temporary folder.
   *
   * @throws IOException if the folder cannot be created.
   */
  @Test
  @DisplayName("Settings store: a folder in place of the file gives the default settings")
  void testFolder(@TempDir final Path folder) throws IOException {
    Files.createDirectory(folder.resolve(SettingsStore.FILE));
    assertEquals(Settings.DEFAULT, new SettingsStore(folder).load());
  }

  /**
   * Invalid values give their default value, the valid ones being kept.
   *
   * @param folder a temporary folder.
   *
   * @throws IOException if the file cannot be written.
   */
  @Test
  @DisplayName("Settings store: invalid values fall back on their default value")
  void testInvalidValues(@TempDir final Path folder) throws IOException {
    final Settings settings = store(folder, "theme=PURPLE", "checkUpdates=maybe", "maximized=true",
                                    "treeWidth=-1", "propertiesWidth=wide", "window=1,2,3",
                                    "recent.0=\\u0000", "recent.1=valid.slyum", "lastFolder=a\\u0000b",
                                    "grid=FALSE", "color.0=red", "color.1=#abcdef", "classColor=red",
                                    "background=", "gridColor=blue", "gridOpacity=500", "fontSize=big",
                                    "jumps=HUGE", "recentColors=0", "display.entities=SOME",
                                    "display.parameters=DEFAULT").load();
    assertAll(() -> assertEquals(Settings.Theme.SYSTEM, settings.theme()),
              () -> assertFalse(settings.checkUpdates()),
              () -> assertTrue(settings.maximized()),
              () -> assertEquals(Settings.Panels.DEFAULT, settings.panels()),
              () -> assertNull(settings.window()),
              () -> assertEquals(List.of(Path.of("valid.slyum")), settings.recent()),
              () -> assertNull(settings.lastFolder()),
              () -> assertFalse(settings.grid()),
              () -> assertEquals(List.of(Rgb.parse("#abcdef")), settings.colors()),
              () -> assertEquals(Drawing.DEFAULT, settings.drawing()));
  }

  /**
   * Bounds of the window that are not numbers, or of a negative size, are ignored.
   *
   * @param window the value of the bounds.
   * @param folder a temporary folder.
   *
   * @throws IOException if the file cannot be written.
   */
  @ParameterizedTest
  @ValueSource(strings = {"a,b,c,d", "0,0,-1,10", "0,0,10,-1", "1,2,3,4,5"})
  @DisplayName("Settings store: invalid bounds of the window are ignored")
  void testInvalidWindow(final String window, @TempDir final Path folder) throws IOException {
    assertNull(store(folder, "window=" + window).load().window());
  }

  /**
   * The widths of the panels are kept between 0 and 10,000 pixels, both included; their visibility is read.
   *
   * @param folder a temporary folder.
   *
   * @throws IOException if the file cannot be written.
   */
  @Test
  @DisplayName("Settings store: the widths of the panels are kept between 0 and 10,000 pixels")
  void testPanelBounds(@TempDir final Path folder) throws IOException {
    final Settings bounds = store(folder, "treeWidth=0", "propertiesWidth=10000", "treeShown=false").load();
    final Settings outside = store(folder, "treeWidth=10001", "propertiesWidth=NaN", "propertiesShown=false").load();
    assertAll(() -> assertEquals(new Settings.Panels(0, MAX_WIDTH, false, true), bounds.panels()),
              () -> assertEquals(new Settings.Panels(0, 0, true, false), outside.panels()));
  }

  /**
   * Only the ten first positions of the recent projects are read, in their order, gaps skipped.
   *
   * @param folder a temporary folder.
   *
   * @throws IOException if the file cannot be written.
   */
  @Test
  @DisplayName("Settings store: at most 10 recent projects are read, in their order")
  void testRecent(@TempDir final Path folder) throws IOException {
    final String[] lines = IntStream.rangeClosed(1, Settings.MAX_RECENT)
                                    .mapToObj(index -> "recent." + index + "=p" + index).toArray(String[]::new);
    final List<Path> expected = IntStream.range(1, Settings.MAX_RECENT).mapToObj(index -> Path.of("p" + index))
                                         .toList();
    assertEquals(expected, store(folder, lines).load().recent());
  }

}
