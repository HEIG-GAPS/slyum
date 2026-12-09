package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.uml.ClassDisplay;
import ch.heig.sipa.slyum.model.uml.ParametersView;
import ch.heig.sipa.slyum.model.uml.ViewEntity;
import ch.heig.sipa.slyum.persistence.Drawing;
import ch.heig.sipa.slyum.persistence.Settings;
import javafx.scene.control.CheckBox;
import javafx.scene.Node;
import javafx.scene.control.TabPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Tests of {@link SettingsForm}: the colour of the dots of the grid, chosen or automatic, shown and applied.
 */
@ExtendWith(ApplicationExtension.class)
final class SettingsFormTest {

  /** The colour of the dots of the grid chosen by the user. */
  private static final Rgb GRID = Rgb.parse("#336699");
  /** The settings of the tests, whose grid has a chosen colour. */
  private static final Settings SETTINGS = Settings.DEFAULT.withDrawing(new Drawing(
      Drawing.CLASS_COLOR, Drawing.DEFAULT_BACKGROUND, GRID, Drawing.MAX_OPACITY, Drawing.FONT_SIZE,
      Drawing.Jumps.NONE, Drawing.RECENT_COLORS, true, true,
      new ClassDisplay(ViewEntity.NOTHING, ParametersView.NAME, false, false)));

  /**
   * Starts the toolkit; the forms are not shown.
   *
   * @param stage the stage provided by TestFX.
   */
  @Start
  void start(final Stage stage) {
    stage.hide();
  }

  /**
   * A chosen colour of the grid is shown, its automatic colour unchecked, and kept when the settings are applied;
   * checking the automatic colour applies none.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Settings: a chosen colour of the grid is shown and applied; the automatic colour applies none")
  void testGridColor(final FxRobot robot) {
    final AtomicReference<SettingsForm> form = new AtomicReference<>();
    final AtomicReference<Settings> chosen = new AtomicReference<>();
    final AtomicReference<Settings> automatic = new AtomicReference<>();
    robot.interact(() -> {
      form.set(SettingsForm.load(new Messages(Languages.ENGLISH), SETTINGS));
      chosen.set(form.get().apply(Settings.DEFAULT));
      ((CheckBox) control(form.get(), "#gridAutomatic")).setSelected(true);
      automatic.set(form.get().apply(Settings.DEFAULT));
    });
    assertAll(() -> assertEquals(GRID, chosen.get().drawing().gridColor()),
              () -> assertEquals(SETTINGS.drawing(), chosen.get().drawing()),
              () -> assertNull(automatic.get().drawing().gridColor()));
  }

  /**
   * Returns a control of a form, in the content of its tabs.
   *
   * @param form the form.
   * @param selector the selector of the control.
   *
   * @return the control.
   */
  private static Node control(final SettingsForm form, final String selector) {
    return ((TabPane) form.root()).getTabs().stream().map(tab -> tab.getContent().lookup(selector))
                                  .filter(Objects::nonNull).findFirst().orElseThrow();
  }

}
