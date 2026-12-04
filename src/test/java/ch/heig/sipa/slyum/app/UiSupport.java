package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.persistence.DataFolder;
import ch.heig.sipa.slyum.update.Updater;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextInputControl;
import javafx.stage.Stage;
import org.testfx.api.FxRobot;
import org.testfx.util.WaitForAsyncUtils;

import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

/**
 * Helpers of the scenarios of the user interface: waiting for the background operations, firing menu items, typing
 * and reading texts, by the identifiers of the controls.
 *
 * <p>Stateless; the methods are called from the test thread.</p>
 */
final class UiSupport {

  /** The longest wait for the background operations, in seconds. */
  static final long WAIT = 20;

  /**
   * Prevents the instantiation of this utility class.
   */
  private UiSupport() {
  }

  /**
   * Returns the environment of a test: the data folder in a temporary folder, English, the replaced windows of the
   * system.
   *
   * @param folder the temporary folder of the test.
   * @param natives the replaced windows of the system.
   * @param system the operating system imitated.
   * @param updater the replaced update.
   *
   * @return the environment.
   */
  static AppContext context(final Path folder, final FakeNatives natives, final AppContext.OsKind system,
                            final Updater updater) {
    return new AppContext(new DataFolder(folder.resolve("settings"), folder.resolve("cache")), Languages.ENGLISH,
                          natives.natives(), system, updater);
  }

  /**
   * Builds and shows a main window on a stage, on the JavaFX Application Thread.
   *
   * @param robot the TestFX robot.
   * @param stage the stage.
   * @param context the environment.
   * @param file the file to open, or {@code null} for an empty project.
   *
   * @return the window.
   */
  static MainWindow window(final FxRobot robot, final Stage stage, final AppContext context, final Path file) {
    final AtomicReference<MainWindow> window = new AtomicReference<>();
    robot.interact(() -> {
      window.set(new MainWindow(stage, new Messages(context.locale()), context, null));
      window.get().start(file);
    });
    WaitForAsyncUtils.waitForFxEvents();
    return window.get();
  }

  /**
   * Waits until a condition holds, then until the events are processed.
   *
   * @param condition the condition.
   *
   * @throws Exception if the condition does not hold in time.
   */
  static void await(final Callable<Boolean> condition) throws Exception {
    WaitForAsyncUtils.waitFor(WAIT, TimeUnit.SECONDS, condition);
    WaitForAsyncUtils.waitForFxEvents();
  }

  /**
   * Fires an item of the menus, at any depth.
   *
   * @param robot the TestFX robot.
   * @param id the identifier of the item.
   */
  static void menu(final FxRobot robot, final String id) {
    final MenuItem item = menuItem(robot, id);
    robot.interact(item::fire);
    WaitForAsyncUtils.waitForFxEvents();
  }

  /**
   * Returns an item of the menus of the window shown last, at any depth.
   *
   * @param robot the TestFX robot.
   * @param id the identifier of the item.
   *
   * @return the item.
   */
  static MenuItem menuItem(final FxRobot robot, final String id) {
    return find(robot, id).orElseThrow(() -> new AssertionError("No menu item " + id));
  }

  /**
   * Finds an item of the menus, at any depth.
   *
   * @param robot the TestFX robot.
   * @param id the identifier of the item.
   *
   * @return the item, or nothing.
   */
  static Optional<MenuItem> find(final FxRobot robot, final String id) {
    return robot.lookup(".menu-bar").queryAllAs(MenuBar.class).stream()
                .flatMap(bar -> bar.getMenus().stream()).flatMap(UiSupport::flatten)
                .filter(candidate -> id.equals(candidate.getId())).findFirst();
  }

  /**
   * Returns an item and all the items of its submenus.
   *
   * @param item the item.
   *
   * @return the items.
   */
  private static Stream<MenuItem> flatten(final MenuItem item) {
    if (item instanceof final Menu menu) {
      return Stream.concat(Stream.of(menu), menu.getItems().stream().flatMap(UiSupport::flatten));
    }
    return Stream.of(item);
  }

  /**
   * Types a text into a field.
   *
   * @param robot the TestFX robot.
   * @param id the identifier of the field.
   * @param value the text.
   */
  static void type(final FxRobot robot, final String id, final String value) {
    final TextInputControl field = robot.lookup("#" + id).queryAs(TextInputControl.class);
    robot.interact(() -> field.setText(value));
    WaitForAsyncUtils.waitForFxEvents();
  }

  /**
   * Returns the text of a label or of a field.
   *
   * @param robot the TestFX robot.
   * @param id the identifier of the control.
   *
   * @return the text.
   */
  static String text(final FxRobot robot, final String id) {
    final Node node = robot.lookup("#" + id).query();
    return node instanceof final Label label ? label.getText() : ((TextInputControl) node).getText();
  }

}
