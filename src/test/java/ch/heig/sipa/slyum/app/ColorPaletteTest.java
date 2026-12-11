package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.geometry.Rgb;
import javafx.scene.control.ToggleButton;
import javafx.scene.paint.Color;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link ColorPalette}: the palette shown at once, the default colour first, a single choice among the
 * default colour, the swatches and the picker of another colour.
 */
@ExtendWith(ApplicationExtension.class)
final class ColorPaletteTest {

  /** The texts of the tests. */
  private static final Messages MESSAGES = new Messages(Languages.ENGLISH);
  /** The number of swatches of the palette. */
  private static final int SWATCHES = 50;
  /** A colour that the palette does not hold. */
  private static final Rgb OTHER = Rgb.parse("#336699");
  /** The index of the last row of the palette, its darkest tints. */
  private static final int LAST_ROW = 4;
  /** The index of the swatch of the third row and sixth column, row by row. */
  private static final int THIRD_ROW_SIXTH = 25;

  /**
   * Creates a palette on the JavaFX thread.
   *
   * @param robot the TestFX robot.
   * @param initial the colour selected first.
   *
   * @return the palette.
   */
  private static ColorPalette palette(final FxRobot robot, final Rgb initial) {
    final AtomicReference<ColorPalette> palette = new AtomicReference<>();
    robot.interact(() -> palette.set(new ColorPalette(MESSAGES, initial)));
    return palette.get();
  }

  /**
   * The palette shows the default colour first, then its swatches, the greys in the first column from white to black,
   * each named by its colour, then the picker of another colour.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The colour chooser shows the default colour, the swatches and the picker at once")
  void testContent(final FxRobot robot) {
    final ColorPalette palette = palette(robot, OTHER);
    final List<ToggleButton> swatches = palette.swatches();
    assertAll(
        () -> assertEquals("Default colour", palette.defaultColor().getText()),
        () -> assertSame(palette.defaultColor(), palette.root().lookup(".color-default")),
        () -> assertEquals(SWATCHES, swatches.size()),
        () -> assertEquals(Rgb.parse("#ffffff"), swatches.getFirst().getUserData()),
        () -> assertEquals(Rgb.parse("#000000"), ColorPalette.colorAt(LAST_ROW, 0)),
        () -> assertEquals("Apply the colour #ffffff", swatches.getFirst().getAccessibleText()),
        () -> assertSame(palette.other(), palette.root().lookup(".color-picker")),
        () -> assertEquals(SWATCHES, swatches.stream().map(ToggleButton::getUserData).distinct().count()));
  }

  /**
   * At the opening, the swatch of the initial colour is selected; a colour that the palette does not hold is shown by
   * the picker, no toggle selected.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The colour chooser selects the initial colour in the palette or in the picker")
  void testInitial(final FxRobot robot) {
    final Rgb inPalette = ColorPalette.colorAt(2, 5);
    final ColorPalette fromPalette = palette(robot, inPalette);
    final ColorPalette fromPicker = palette(robot, OTHER);
    assertAll(
        () -> assertEquals(Optional.of(inPalette), fromPalette.chosen()),
        () -> assertTrue(fromPalette.swatches().get(THIRD_ROW_SIXTH).isSelected()),
        () -> assertEquals(Optional.of(OTHER), fromPicker.chosen()),
        () -> assertTrue(fromPicker.swatches().stream().noneMatch(ToggleButton::isSelected)),
        () -> assertFalse(fromPicker.defaultColor().isSelected()));
  }

  /**
   * The default colour is chosen as nothing; clicking it again keeps it selected; a swatch then replaces it; a colour
   * picked deselects the toggles and is the choice.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The colour chooser keeps a single choice: the default colour, a swatch or the picked colour")
  void testChoice(final FxRobot robot) {
    final ColorPalette palette = palette(robot, OTHER);
    robot.interact(palette.defaultColor()::fire);
    robot.interact(palette.defaultColor()::fire);
    final Optional<Rgb> byDefault = palette.chosen();
    final boolean kept = palette.defaultColor().isSelected();
    final ToggleButton swatch = palette.swatches().get(3);
    robot.interact(swatch::fire);
    final Optional<Rgb> fromSwatch = palette.chosen();
    robot.interact(() -> palette.other().setValue(Color.web("#cc3300")));
    assertAll(
        () -> assertEquals(Optional.empty(), byDefault),
        () -> assertTrue(kept),
        () -> assertEquals(Optional.of(swatch.getUserData()), fromSwatch),
        () -> assertFalse(palette.defaultColor().isSelected()),
        () -> assertEquals(Optional.of(Rgb.parse("#cc3300")), palette.chosen()),
        () -> assertTrue(palette.swatches().stream().noneMatch(ToggleButton::isSelected)));
  }

}
