package ch.heig.sipa.slyum.persistence;

import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.uml14.ClassDisplay;
import ch.heig.sipa.slyum.model.uml14.ParametersView;
import ch.heig.sipa.slyum.model.uml14.ViewEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Settings}: the default settings, the checks of the constructor and the copies with a changed value.
 */
final class SettingsTest {

  /** Fictitious bounds of the window. */
  private static final Rectangle WINDOW = new Rectangle(10, 20, 800, 600);
  /** Fictitious side panels: widths in pixels, the tree hidden. */
  private static final Settings.Panels PANELS = new Settings.Panels(200, 300, false, true);
  /** The radii of the jumps of Slyum 5.x: none, small, medium, large. */
  private static final List<Double> RADII = List.of(0.0, 4.0, 6.0, 8.0);
  /** Preferences of the diagrams other than the default ones. */
  private static final Drawing DRAWING = new Drawing(
      Rgb.WHITE, Rgb.BLACK, Rgb.WHITE, Drawing.MIN_OPACITY, Drawing.MAX_FONT_SIZE,
      Drawing.Jumps.LARGE, 1, false, false, new ClassDisplay(ViewEntity.NOTHING, ParametersView.NAME, false, false));

  /**
   * Returns fictitious project files.
   *
   * @param count the number of files.
   *
   * @return the files {@code p0.slyum}, {@code p1.slyum}…, absolute.
   */
  private static List<Path> projects(final int count) {
    return IntStream.range(0, count).mapToObj(index -> Path.of("p" + index + ".slyum").toAbsolutePath()).toList();
  }

  /**
   * The settings of the first start.
   */
  @Test
  @DisplayName("Settings: the first start uses the system appearance, the update check and no window")
  void testDefault() {
    final Settings settings = Settings.DEFAULT;
    assertAll(() -> assertEquals(Settings.Theme.SYSTEM, settings.theme()),
              () -> assertTrue(settings.checkUpdates()),
              () -> assertNull(settings.window()),
              () -> assertFalse(settings.maximized()),
              () -> assertEquals(Settings.Panels.DEFAULT, settings.panels()),
              () -> assertTrue(settings.recent().isEmpty()),
              () -> assertNull(settings.lastFolder()),
              () -> assertTrue(settings.grid()),
              () -> assertEquals(Drawing.DEFAULT, settings.drawing()));
  }

  /**
   * The recent projects are capped and copied into an unmodifiable list.
   */
  @Test
  @DisplayName("Settings: at most 10 recent projects are kept, in an unmodifiable copy")
  void testRecentCap() {
    final List<Path> recent = new ArrayList<>(projects(Settings.MAX_RECENT + 2));
    final Settings settings = new Settings(Settings.Theme.DARK, false, null, false, PANELS, recent, null,
                                           true, List.of(), Drawing.DEFAULT);
    recent.clear();
    final List<Path> kept = settings.recent();
    assertAll(() -> assertEquals(projects(Settings.MAX_RECENT), kept),
              () -> assertThrows(UnsupportedOperationException.class, kept::clear));
  }

  /**
   * The appearance and the list of the recent projects are required.
   */
  @Test
  @DisplayName("Settings: the theme, the panels and the lists cannot be null")
  void testNull() {
    final List<Path> withNull = new ArrayList<>();
    withNull.add(null);
    assertAll(() -> assertThrows(NullPointerException.class,
                                 () -> Settings.DEFAULT.withTheme(null)),
              () -> assertThrows(NullPointerException.class,
                                 () -> new Settings(Settings.Theme.LIGHT, true, null, false, PANELS, null,
                                                    null, true, List.of(), Drawing.DEFAULT)),
              () -> assertThrows(NullPointerException.class,
                                 () -> new Settings(Settings.Theme.LIGHT, true, null, false, PANELS,
                                                    withNull, null, true, List.of(),
                                                    Drawing.DEFAULT)),
              () -> assertThrows(NullPointerException.class,
                                 () -> new Settings(Settings.Theme.LIGHT, true, null, false, PANELS,
                                                    List.of(), null, true, null, Drawing.DEFAULT)),
              () -> assertThrows(NullPointerException.class,
                                 () -> new Settings(Settings.Theme.LIGHT, true, null, false, PANELS,
                                                    List.of(), null, true, List.of(), null)),
              () -> assertThrows(NullPointerException.class,
                                 () -> new Settings(Settings.Theme.LIGHT, true, null, false, null,
                                                    List.of(), null, true, List.of(), Drawing.DEFAULT)));
  }

  /**
   * The widths of the panels are positive or zero, and finite.
   *
   * @param width an invalid width.
   */
  @ParameterizedTest
  @ValueSource(doubles = {-1, Double.NaN, Double.POSITIVE_INFINITY})
  @DisplayName("Settings: the width of a panel is positive or zero, and finite")
  void testPanelWidth(final double width) {
    assertAll(() -> assertThrows(IllegalArgumentException.class, () -> new Settings.Panels(width, 0, true, true)),
              () -> assertThrows(IllegalArgumentException.class, () -> new Settings.Panels(0, width, true, true)));
  }

  /**
   * Each copy changes its value only.
   */
  @Test
  @DisplayName("Settings: each copy changes only its own value")
  void testWith() {
    final Settings base = Settings.DEFAULT.withRecent(projects(1).getFirst());
    final Settings window = base.withWindow(WINDOW, true, PANELS);
    assertAll(() -> assertEquals(Settings.Theme.DARK, base.withTheme(Settings.Theme.DARK).theme()),
              () -> assertEquals(base, base.withTheme(Settings.Theme.DARK).withTheme(Settings.Theme.SYSTEM)),
              () -> assertFalse(base.withCheckUpdates(false).checkUpdates()),
              () -> assertEquals(base, base.withCheckUpdates(false).withCheckUpdates(true)),
              () -> assertEquals(DRAWING, base.withDrawing(DRAWING).drawing()),
              () -> assertEquals(base, base.withDrawing(DRAWING).withDrawing(Drawing.DEFAULT)),
              () -> assertFalse(base.withGrid(false).grid()),
              () -> assertEquals(base, base.withGrid(false).withGrid(true)),
              () -> assertEquals(WINDOW, window.window()),
              () -> assertTrue(window.maximized()),
              () -> assertEquals(PANELS, window.panels()),
              () -> assertEquals(base.recent(), window.recent()),
              () -> assertEquals(base.lastFolder(), window.lastFolder()));
  }

  /**
   * A colour chosen goes first, once; beyond three colours, the oldest one is dropped, as Slyum 5.x.
   */
  @Test
  @DisplayName("Settings: a colour chosen becomes the first of at most 3 recent colours, once")
  void testWithColor() {
    final List<Rgb> colors = IntStream.range(0, Drawing.RECENT_COLORS + 1)
                                      .mapToObj(index -> Rgb.of(index, 0, 0))
                                      .toList();
    final Settings settings = colors.stream().reduce(Settings.DEFAULT, Settings::withColor, (first, second) -> second);
    final Settings again = settings.withColor(colors.get(1));
    final Rgb last = colors.getLast();
    assertAll(() -> assertEquals(List.of(last, colors.get(2), colors.get(1)), settings.colors()),
              () -> assertEquals(List.of(colors.get(1), last, colors.get(2)), again.colors()),
              () -> assertEquals(settings.recent(), again.recent()),
              () -> assertEquals(List.of(), Settings.DEFAULT.colors()));
  }

  /**
   * A project opened goes first, once, absolute and normalized, and its folder becomes the last folder.
   */
  @Test
  @DisplayName("Settings: a project opened becomes the first recent project, once, and its folder the last one")
  void testWithRecent() {
    final List<Path> files = projects(2);
    final Settings settings = Settings.DEFAULT.withRecent(files.get(0)).withRecent(files.get(1))
                                              .withRecent(Path.of(".", "p0.slyum"));
    assertAll(() -> assertEquals(List.of(files.get(0), files.get(1)), settings.recent()),
              () -> assertEquals(files.get(0).getParent(), settings.lastFolder()));
  }

  /**
   * More than ten projects opened keep the ten most recent ones.
   */
  @Test
  @DisplayName("Settings: the oldest recent project is dropped beyond 10")
  void testWithRecentCap() {
    final List<Path> files = projects(Settings.MAX_RECENT + 1);
    Settings settings = Settings.DEFAULT;
    for (final Path file : files) {
      settings = settings.withRecent(file);
    }
    final List<Path> expected = new ArrayList<>(files.subList(1, files.size()));
    assertEquals(expected.reversed(), settings.recent());
  }

  /**
   * Clearing the recent projects keeps the last folder.
   */
  @Test
  @DisplayName("Settings: clearing the recent projects keeps the last folder")
  void testWithoutRecent() {
    final Settings settings = Settings.DEFAULT.withRecent(projects(1).getFirst());
    final Settings cleared = settings.withoutRecent();
    assertAll(() -> assertTrue(cleared.recent().isEmpty()),
              () -> assertEquals(settings.lastFolder(), cleared.lastFolder()));
  }

  /**
   * The preferences of the diagrams of the first start are those of Slyum 5.x.
   */
  @Test
  @DisplayName("Settings: the diagrams use the colours, the font, the jumps and the displays of Slyum 5.x")
  void testDrawingDefault() {
    final Drawing drawing = Drawing.DEFAULT;
    assertAll(() -> assertEquals(Rgb.parse("#fff7e1"), drawing.classColor()),
              () -> assertEquals(Rgb.parse("#f1f1f3"), drawing.background()),
              () -> assertNull(drawing.gridColor()),
              () -> assertEquals(Drawing.MAX_OPACITY, drawing.gridOpacity()),
              () -> assertEquals(Drawing.FONT_SIZE, drawing.fontSize()),
              () -> assertEquals(Drawing.Jumps.MEDIUM, drawing.jumps()),
              () -> assertEquals(Drawing.RECENT_COLORS, drawing.recentColors()),
              () -> assertTrue(drawing.autoRoute()),
              () -> assertTrue(drawing.creationErrors()),
              () -> assertEquals(ClassDisplay.DEFAULT, drawing.display()));
  }

  /**
   * The numbers of the preferences stay in their ranges, the values but the colour of the grid are required.
   */
  @Test
  @DisplayName("Settings: the preferences of the diagrams stay in their ranges")
  void testDrawingChecks() {
    final Drawing d = Drawing.DEFAULT;
    final Rgb color = d.classColor();
    final Rgb background = d.background();
    final int opacity = d.gridOpacity();
    final double size = d.fontSize();
    final Drawing.Jumps jumps = d.jumps();
    final int recent = d.recentColors();
    final ClassDisplay display = d.display();
    assertAll(
        () -> assertThrows(IllegalArgumentException.class, () -> new Drawing(
            color, background, null, Drawing.MIN_OPACITY - 1, size, jumps, recent, true, true, display)),
        () -> assertThrows(IllegalArgumentException.class, () -> new Drawing(
            color, background, null, Drawing.MAX_OPACITY + 1, size, jumps, recent, true, true, display)),
        () -> assertThrows(IllegalArgumentException.class, () -> new Drawing(
            color, background, null, opacity, Drawing.MIN_FONT_SIZE - 1, jumps, recent, true, true, display)),
        () -> assertThrows(IllegalArgumentException.class, () -> new Drawing(
            color, background, null, opacity, Drawing.MAX_FONT_SIZE + 1, jumps, recent, true, true, display)),
        () -> assertThrows(IllegalArgumentException.class, () -> new Drawing(
            color, background, null, opacity, Double.NaN, jumps, recent, true, true, display)),
        () -> assertThrows(IllegalArgumentException.class, () -> new Drawing(
            color, background, null, opacity, size, jumps, 0, true, true, display)),
        () -> assertThrows(IllegalArgumentException.class, () -> new Drawing(
            color, background, null, opacity, size, jumps, Settings.MAX_COLORS + 1, true, true, display)),
        () -> assertThrows(NullPointerException.class, () -> new Drawing(
            null, background, null, opacity, size, jumps, 1, true, true, display)),
        () -> assertThrows(NullPointerException.class, () -> new Drawing(
            color, null, null, opacity, size, jumps, 1, true, true, display)),
        () -> assertThrows(NullPointerException.class, () -> new Drawing(
            color, background, null, opacity, size, null, 1, true, true, display)),
        () -> assertThrows(NullPointerException.class, () -> new Drawing(
            color, background, null, opacity, size, jumps, 1, true, true, null)));
  }

  /**
   * Fewer recent colours drop the oldest ones; the jumps have the sizes of Slyum 5.x.
   */
  @Test
  @DisplayName("Settings: fewer recent colours drop the oldest ones, the jumps have the sizes of Slyum 5.x")
  void testRecentColorsAndJumps() {
    final Settings settings = Settings.DEFAULT.withColor(Rgb.BLACK).withColor(Rgb.WHITE);
    final Settings fewer = settings.withDrawing(DRAWING);
    assertAll(() -> assertEquals(List.of(Rgb.WHITE), fewer.colors()),
              () -> assertEquals(RADII, Arrays.stream(Drawing.Jumps.values()).map(Drawing.Jumps::radius).toList()));
  }

}
