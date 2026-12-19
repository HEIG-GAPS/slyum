package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.update.UpdateError;
import ch.heig.sipa.slyum.update.UpdateException;
import ch.heig.sipa.slyum.update.Version;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.Stage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.util.WaitForAsyncUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Scenarios of the automatic update ({@link UpdateController}): offer of a newer release with its notes, postponed or
 * accepted, download with its progress, installation, failure, cancellation, a check of the start-up that fails
 * without showing anything, and the check asked from the Help menu; in English, with a replaced update
 * ({@link FakeUpdater}) that never reads the network.
 */
@ExtendWith(ApplicationExtension.class)
final class UpdateControllerTest {

  /** Half of the download. */
  private static final double HALF = 0.5;
  /** The number of bytes of a megabyte. */
  private static final double MEGABYTE = 1_000_000;
  /** The texts of the user interface, in English. */
  private static final Messages MESSAGES = new Messages(Languages.ENGLISH);

  /** The temporary folder of the test: data folder and installer. */
  @TempDir
  private Path folder;
  /** The replaced windows of the system. */
  private final FakeNatives natives = new FakeNatives();
  /** The stage provided by TestFX. */
  private Stage stage;

  /**
   * Keeps the stage; each test starts a window with its own update.
   *
   * @param primaryStage the stage provided by TestFX.
   */
  @Start
  void start(final Stage primaryStage) {
    stage = primaryStage;
  }

  /**
   * Starts a main window with an update; the window checks for an update at start-up (the default settings).
   *
   * @param robot the TestFX robot.
   * @param updater the update.
   */
  private void start(final FxRobot robot, final FakeUpdater updater) {
    UiSupport.window(robot, stage, UiSupport.context(folder, natives, AppContext.OsKind.LINUX, updater), null);
  }

  /**
   * Returns the box showing the progress of the download.
   *
   * @return the box, once shown.
   *
   * @throws Exception if it is not shown in time.
   */
  private Alert progressBox() throws Exception {
    UiSupport.await(() -> !natives.notices().isEmpty());
    return natives.notices().getFirst();
  }

  /**
   * A newer release is offered with its version and its notes; postponed, nothing is downloaded.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the offer is not shown in time.
   */
  @Test
  @DisplayName("A newer release is offered with its notes, and can be postponed")
  void testPostponed(final FxRobot robot) throws Exception {
    natives.answer(false);
    start(robot, new FakeUpdater(FakeUpdater.release(), null, null));
    UiSupport.await(() -> !natives.questions().isEmpty());
    WaitForAsyncUtils.waitForFxEvents();
    final Alert offer = natives.questions().getFirst();
    final List<String> buttons = offer.getButtonTypes().stream().map(ButtonType::getText).toList();
    final VBox notes = (VBox) ((ScrollPane) offer.getDialogPane().lookup("#details")).getContent();
    assertAll(
        () -> assertEquals("Slyum 1.1.0 is available", offer.getHeaderText()),
        () -> assertEquals("Added", ((Text) ((TextFlow) notes.getChildren().getFirst()).getChildren().getFirst())
                                        .getText()),
        () -> assertTrue(notes.getStyleClass().contains("markdown")),
        () -> assertEquals(List.of("Download and install", "Not now"), buttons),
        () -> assertTrue(natives.notices().isEmpty()),
        () -> assertTrue(natives.opened().isEmpty()),
        () -> assertTrue(stage.isShowing()));
  }

  /**
   * Accepted, the installer is downloaded, then opened by the system, and the window closes.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the installer is not opened in time.
   */
  @Test
  @DisplayName("An accepted update is downloaded, its installer opened, and the window closes")
  void testInstalled(final FxRobot robot) throws Exception {
    final Path installer = Files.writeString(folder.resolve("slyum-1.1.0-macos-aarch64.dmg"), "fictitious");
    natives.answer(true);
    start(robot, new FakeUpdater(FakeUpdater.release(), installer, null));
    UiSupport.await(() -> !natives.opened().isEmpty());
    assertAll(
        () -> assertEquals(List.of(installer.toUri().toString()), natives.opened()),
        () -> assertEquals("Downloading Slyum 1.1.0", natives.notices().getFirst().getHeaderText()),
        () -> assertFalse(stage.isShowing()));
  }

  /**
   * The progress of the download is shown; cancelled, the download stops and nothing else is shown.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the download does not start or end in time.
   */
  @Test
  @DisplayName("The download shows its progress and can be cancelled")
  void testCancelled(final FxRobot robot) throws Exception {
    final FakeUpdater updater = new FakeUpdater(FakeUpdater.release(), null, null);
    natives.answer(true);
    start(robot, updater);
    updater.awaitDownload();
    final Alert box = progressBox();
    final ProgressBar bar = (ProgressBar) ((VBox) box.getDialogPane().getContent()).getChildren().getFirst();
    final Label done = (Label) ((VBox) box.getDialogPane().getContent()).getChildren().getLast();
    final String half = MESSAGES.get("update.download.progress", FakeUpdater.SIZE / 2 / MEGABYTE);
    UiSupport.await(() -> half.equals(done.getText()));
    final double progress = bar.getProgress();
    robot.interact(() -> box.setResult(box.getButtonTypes().stream()
        .filter(button -> button.getButtonData() == ButtonBar.ButtonData.CANCEL_CLOSE).findFirst().orElseThrow()));
    updater.awaitEnd();
    WaitForAsyncUtils.waitForFxEvents();
    assertAll(
        () -> assertEquals("2.5 MB downloaded", half),
        () -> assertEquals(HALF, progress),
        () -> assertEquals(1, natives.notices().size()),
        () -> assertTrue(natives.opened().isEmpty()),
        () -> assertTrue(stage.isShowing()));
  }

  /**
   * A download that fails is explained; nothing is installed.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the error is not shown in time.
   */
  @Test
  @DisplayName("A damaged download is explained, and nothing is installed")
  void testFailed(final FxRobot robot) throws Exception {
    natives.answer(true);
    start(robot, new FakeUpdater(FakeUpdater.release(), null, new UpdateException(UpdateError.DAMAGED)));
    UiSupport.await(() -> natives.notices().size() == 2);
    final Alert error = natives.notices().getLast();
    assertAll(
        () -> assertEquals(MESSAGES.get("error.title"), error.getHeaderText()),
        () -> assertEquals(MESSAGES.get("error.update.DAMAGED"), error.getContentText()),
        () -> assertTrue(natives.opened().isEmpty()),
        () -> assertTrue(stage.isShowing()));
  }

  /**
   * At start-up, without network or without a newer release, nothing is shown.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the check does not end in time.
   */
  @Test
  @DisplayName("At start-up, without network or without a newer release, nothing is shown")
  void testSilent(final FxRobot robot) throws Exception {
    final FakeUpdater offline = new FakeUpdater(null, null, new IOException("offline"));
    start(robot, offline);
    offline.awaitCheck();
    WaitForAsyncUtils.waitForFxEvents();
    final FakeUpdater none = new FakeUpdater(null, null, null);
    start(robot, none);
    none.awaitCheck();
    WaitForAsyncUtils.waitForFxEvents();
    assertAll(
        () -> assertTrue(natives.questions().isEmpty()),
        () -> assertTrue(natives.notices().isEmpty()));
  }

  /**
   * Starts a window, waits for the check of the start-up, then checks for updates from the Help menu and waits until
   * a box or an offer is shown.
   *
   * @param robot the TestFX robot.
   * @param updater the update.
   *
   * @throws Exception if nothing is shown in time.
   */
  private void checkNow(final FxRobot robot, final FakeUpdater updater) throws Exception {
    start(robot, updater);
    updater.awaitCheck();
    WaitForAsyncUtils.waitForFxEvents();
    final int before = natives.notices().size() + natives.questions().size();
    UiSupport.menu(robot, "menu.help.update");
    UiSupport.await(() -> natives.notices().size() + natives.questions().size() > before);
  }

  /**
   * Asked from the Help menu, the check offers a newer release, or says that the application is up to date, that it
   * is a development version, or that the check failed.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if nothing is shown in time.
   */
  @Test
  @DisplayName("Help › Check for updates offers a release or tells why there is none, a pre-release included")
  void testCheckNow(final FxRobot robot) throws Exception {
    checkNow(robot, new FakeUpdater(null, null, null));
    final Alert latest = natives.notices().getLast();
    checkNow(robot, new FakeUpdater(Version.parse("1.1.0-SNAPSHOT"), null, null, null));
    final Alert development = natives.notices().getLast();
    checkNow(robot, new FakeUpdater(Version.parse("1.1.0-beta.1"), null, null, null));
    final Alert prerelease = natives.notices().getLast();
    checkNow(robot, new FakeUpdater(null, null, new IOException("offline")));
    final String failed = natives.notices().getLast().getHeaderText();
    final int offers = natives.questions().size();
    checkNow(robot, new FakeUpdater(FakeUpdater.release(), null, null));
    UiSupport.await(() -> natives.questions().size() == offers + 2);
    assertAll(
        () -> assertEquals("Slyum 6 is up to date", latest.getHeaderText()),
        () -> assertEquals("Version 1.0.0 is the latest one.", latest.getContentText()),
        () -> assertEquals("Development version", development.getHeaderText()),
        () -> assertTrue(development.getContentText().startsWith("Version 1.1.0-SNAPSHOT is a development"),
                         development.getContentText()),
        () -> assertEquals("Version 1.1.0-beta.1 is the latest one.", prerelease.getContentText()),
        () -> assertEquals("Cannot check for updates", failed),
        () -> assertEquals("Slyum 1.1.0 is available", natives.questions().getLast().getHeaderText()));
  }

}
