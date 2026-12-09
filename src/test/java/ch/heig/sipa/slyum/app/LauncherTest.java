package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.persistence.DataFolder;
import ch.heig.sipa.slyum.persistence.ProjectFormat;
import ch.heig.sipa.slyum.persistence.Settings;
import ch.heig.sipa.slyum.persistence.SettingsStore;
import javafx.application.Platform;
import javafx.stage.Window;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Launcher} and {@link SlyumApplication}: the application is launched in the environment of the
 * system (the data folder of the tests), shows its window, lets its pending operations finish when it stops, and
 * {@code main} returns when the application exits.
 *
 * <p>{@code Application.launch} can be called only once per JVM: Surefire runs each test class in its own JVM. The
 * update check of the start-up is disabled in the settings of the data folder of the tests, so that the test never
 * reads the network.</p>
 */
final class LauncherTest {

  /** The maximum time to wait for the application to start or to stop. */
  private static final Duration TIMEOUT = Duration.ofSeconds(30);
  /** The delay between two checks of the state of the application, in milliseconds. */
  private static final long POLL_MILLIS = 100;

  /**
   * The launcher opens a window with the project named on the command line, and {@code main} returns once the
   * application exits.
   *
   * @throws Exception if the settings or the project cannot be written or the test is interrupted while waiting.
   */
  @Test
  @DisplayName("The launcher opens the main window with a file and returns when the application exits")
  void testMain() throws Exception {
    final DataFolder data = DataFolder.ofCurrentUser();
    new SettingsStore(data.settings()).save(Settings.DEFAULT.withCheckUpdates(false));
    final Project project = new Project("Bibliothèque");
    project.addDiagram(new Diagram("Prêts"));
    final Path file = Files.createDirectories(data.cache()).resolve("launched." + ProjectFormat.EXTENSION);
    try (OutputStream out = Files.newOutputStream(file)) {
      ProjectFormat.write(project, out);
    }
    final AtomicReference<Throwable> failure = new AtomicReference<>();
    final Thread application = Thread.ofPlatform().start(() -> {
      try {
        Launcher.main(new String[] {file.toString()});
      } catch (final Exception e) {
        failure.set(e);
      }
    });
    final boolean shown = waitForShowingWindow(application);
    Platform.runLater(Platform::exit);
    application.join(TIMEOUT);
    assertAll(
        () -> assertTrue(shown, "No window has been shown"),
        () -> assertFalse(application.isAlive(), "The launcher did not return after the exit of the application"),
        () -> assertNull(failure.get()));
  }

  /**
   * A smoke test that fails with a checked exception makes the launcher fail with an unchecked one, which ends the
   * process with an error status; its cause is kept.
   */
  @Test
  @DisplayName("Smoke test: a checked failure ends the launcher with an unchecked exception holding its cause")
  void testSmokeTestFailure() {
    final IOException unreadable = new IOException("unreadable");
    final TimeoutException late = new TimeoutException("late");
    final IllegalStateException io = assertThrows(IllegalStateException.class, () -> Launcher.smokeTest(() -> {
      throw unreadable;
    }));
    final IllegalStateException timeout = assertThrows(IllegalStateException.class, () -> Launcher.smokeTest(() -> {
      throw late;
    }));
    assertAll(
        () -> assertSame(unreadable, io.getCause()),
        () -> assertSame(late, timeout.getCause()),
        () -> assertFalse(Thread.currentThread().isInterrupted()));
  }

  /**
   * An interrupted smoke test makes the launcher fail, and the interruption of the thread is restored.
   */
  @Test
  @DisplayName("Smoke test: an interruption ends the launcher with a failure and restores the interrupted status")
  void testSmokeTestInterrupted() {
    final IllegalStateException failure = assertThrows(IllegalStateException.class, () -> Launcher.smokeTest(() -> {
      throw new InterruptedException("stopped");
    }));
    final boolean interrupted = Thread.interrupted();
    assertAll(
        () -> assertInstanceOf(InterruptedException.class, failure.getCause()),
        () -> assertTrue(interrupted));
  }

  /**
   * Waits until the JavaFX toolkit is started and a window is showing, until the application ends, or until
   * {@link #TIMEOUT}: between two checks, the test waits for the end of the thread of the application.
   *
   * @param application the thread that runs the launcher.
   *
   * @return {@code true} if a window is showing, {@code false} if the application ended first or after the time-out.
   *
   * @throws InterruptedException if the test is interrupted while waiting.
   */
  private static boolean waitForShowingWindow(final Thread application) throws InterruptedException {
    final long deadline = System.nanoTime() + TIMEOUT.toNanos();
    while (System.nanoTime() < deadline && application.isAlive()) {
      if (isWindowShowing()) {
        return true;
      }
      application.join(Duration.ofMillis(POLL_MILLIS));
    }
    return false;
  }

  /**
   * Asks the JavaFX Application Thread whether a window is showing.
   *
   * @return {@code true} if a window is showing, {@code false} if none is or if the toolkit is not started yet.
   *
   * @throws InterruptedException if the test is interrupted while waiting for the answer.
   */
  private static boolean isWindowShowing() throws InterruptedException {
    final CompletableFuture<Boolean> showing = new CompletableFuture<>();
    try {
      Platform.runLater(() -> showing.complete(Window.getWindows().stream().anyMatch(Window::isShowing)));
      return showing.get(POLL_MILLIS, TimeUnit.MILLISECONDS);
    } catch (IllegalStateException | ExecutionException | TimeoutException _) {
      return false;
    }
  }

}
