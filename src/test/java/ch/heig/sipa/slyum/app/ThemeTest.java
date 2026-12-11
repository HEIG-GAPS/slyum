package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.app.icons.Icons;
import ch.heig.sipa.slyum.persistence.Settings;
import javafx.application.ColorScheme;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Theme} (DESIGN.md §2.4, §3): the light or dark appearance follows the system unless the user chose
 * one; the accent of the system colours the selection and the focus.
 */
@ExtendWith(ApplicationExtension.class)
final class ThemeTest {

  /** The number of style sheets of an appearance: the appearance, the base and the diagram. */
  private static final int SHEETS = 3;
  /** The brightness of a grey whose channels round to 128. */
  private static final double HALF = 0.5;

  /**
   * The appearance follows the scheme of the system, then the choice of the user; the style sheets are the
   * appearance, the base and the diagram.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The appearance follows the system unless the user chooses one")
  void testMode(final FxRobot robot) {
    final ObjectProperty<ColorScheme> scheme = new SimpleObjectProperty<>(ColorScheme.LIGHT);
    final ObjectProperty<Color> accent = new SimpleObjectProperty<>(Color.BLUE);
    final List<Boolean> dark = new ArrayList<>();
    final List<String> sheets = new ArrayList<>();
    robot.interact(() -> {
      final Scene scene = new Scene(new StackPane());
      final Theme theme = new Theme(scene, scheme, accent);
      dark.add(theme.isDark());
      sheets.add(scene.getStylesheets().getFirst());
      scheme.set(ColorScheme.DARK);
      dark.add(theme.isDark());
      sheets.add(scene.getStylesheets().getFirst());
      theme.setMode(Settings.Theme.LIGHT);
      dark.add(theme.isDark());
      theme.setMode(Settings.Theme.DARK);
      dark.add(theme.isDark());
      scheme.set(ColorScheme.LIGHT);
      dark.add(theme.isDark());
      theme.setMode(Settings.Theme.SYSTEM);
      dark.add(theme.isDark());
    });
    assertAll(
        () -> assertEquals(List.of(false, true, false, true, true, false), dark),
        () -> assertTrue(sheets.getFirst().endsWith(Theme.LIGHT)),
        () -> assertTrue(sheets.getLast().endsWith(Theme.DARK)),
        () -> assertEquals(SHEETS, Theme.stylesheets(false).size()),
        () -> assertTrue(Theme.stylesheets(true).get(1).endsWith(Theme.BASE)),
        () -> assertTrue(Theme.stylesheets(false).getLast().endsWith(Theme.DIAGRAM)));
  }

  /**
   * The root of the scene has the style class of the dark appearance while it is applied, and the listener is told of
   * each change; the appearance of the system is known whatever the choice of the user.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Dark appearance: the root is marked dark and each change is reported")
  void testDarkClass(final FxRobot robot) {
    final ObjectProperty<ColorScheme> scheme = new SimpleObjectProperty<>(ColorScheme.DARK);
    final List<Boolean> marked = new ArrayList<>();
    final List<Boolean> system = new ArrayList<>();
    final List<String> changes = new ArrayList<>();
    robot.interact(() -> {
      final Scene scene = new Scene(new StackPane());
      final Theme theme = new Theme(scene, scheme, new SimpleObjectProperty<>(Color.BLUE));
      theme.setOnChange(() -> changes.add("changed"));
      marked.add(Icons.appearanceOf(scene) == Icons.Appearance.DARK);
      theme.setMode(Settings.Theme.LIGHT);
      marked.add(Icons.appearanceOf(scene) == Icons.Appearance.DARK);
      system.add(theme.systemAppearance() == Icons.Appearance.DARK);
      scheme.set(ColorScheme.LIGHT);
      system.add(theme.systemAppearance() == Icons.Appearance.DARK);
      theme.setMode(Settings.Theme.DARK);
      theme.setMode(Settings.Theme.DARK);
      marked.add(Icons.appearanceOf(scene) == Icons.Appearance.DARK);
      marked.add(scene.getRoot().getStyleClass().stream().filter(Icons.DARK_STYLE_CLASS::equals).count() == 1);
      marked.add(theme.appearance() == Icons.Appearance.DARK);
    });
    assertAll(
        () -> assertEquals(List.of(true, false, true, true, true), marked),
        () -> assertEquals(List.of(true, false), system),
        () -> assertEquals(List.of("changed", "changed", "changed", "changed"), changes));
  }

  /**
   * The accent of the system is set on the root of the scene, and a change of the accent is applied; without an
   * accent, the root keeps its style.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The accent of the system colours the root of the scene")
  void testAccent(final FxRobot robot) {
    final ObjectProperty<Color> accent = new SimpleObjectProperty<>(Color.rgb(0, 0, 255));
    final ObjectProperty<Color> none = new SimpleObjectProperty<>();
    final List<String> styles = new ArrayList<>();
    robot.interact(() -> {
      final Scene scene = new Scene(new StackPane());
      new Theme(scene, new SimpleObjectProperty<>(ColorScheme.LIGHT), accent);
      styles.add(scene.getRoot().getStyle());
      accent.set(Color.YELLOW);
      styles.add(scene.getRoot().getStyle());
      final Scene plain = new Scene(new StackPane());
      new Theme(plain, new SimpleObjectProperty<>(ColorScheme.DARK), none);
      styles.add(plain.getRoot().getStyle());
    });
    assertAll(
        () -> assertEquals(List.of("-c-accent: #0000ff;", "-c-accent: #ffff00;", ""), styles),
        () -> assertEquals("#808080", Theme.css(Color.gray(HALF))));
  }

  /**
   * The theme built from the preferences of the system applies the style sheets of an appearance.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The theme of the system preferences applies its style sheets")
  void testSystem(final FxRobot robot) {
    final List<Integer> sizes = new ArrayList<>();
    robot.interact(() -> {
      final Scene scene = new Scene(new StackPane());
      new Theme(scene);
      sizes.add(scene.getStylesheets().size());
    });
    assertEquals(List.of(SHEETS), sizes);
  }

}
