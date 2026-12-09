package ch.heig.sipa.slyum.app;

import javafx.application.Application;

import java.util.List;
import java.util.concurrent.Callable;

/**
 * Entry point of the application.
 *
 * <p>This class deliberately does not extend {@link Application}: when the main class is an {@link Application}, the
 * Java launcher starts the JavaFX toolkit before {@code main} and requires JavaFX on the module path in a specific way
 * (AGENTS.md §7). {@link #main} launches {@link SlyumApplication} and returns when the application exits; with the
 * argument {@value SmokeTest#ARGUMENT}, it runs the smoke test of the packaged application instead
 * ({@link SmokeTest}). The other arguments are the files to open.</p>
 *
 * <p>Stateless; {@link #main} must be called at most once per JVM.</p>
 */
public final class Launcher {

  /** The message of the failure of the smoke test. */
  private static final String FAILED = "The smoke test failed.";

  /**
   * Prevents the instantiation of this entry point.
   */
  private Launcher() {
  }

  /**
   * Launches the JavaFX application and waits until it exits, or runs the smoke test.
   *
   * @param args the command line: files to open, or {@value SmokeTest#ARGUMENT}.
   *
   * @throws IllegalStateException if the smoke test fails, so that the process ends with an error status.
   */
  public static void main(final String[] args) {
    if (List.of(args).contains(SmokeTest.ARGUMENT)) {
      smokeTest(() -> {
        SmokeTest.run();
        return null;
      });
      return;
    }
    Application.launch(SlyumApplication.class, args);
  }

  /**
   * Runs a smoke test; a failure is wrapped in an unchecked exception, the interruption being restored first.
   *
   * @param check the smoke test: {@link SmokeTest#run()} in production, a failing one in the tests; its result is
   *     ignored.
   *
   * @throws IllegalStateException if the smoke test fails.
   */
  static void smokeTest(final Callable<?> check) {
    try {
      check.call();
    } catch (final InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException(FAILED, e);
    } catch (final Exception e) {
      throw new IllegalStateException(FAILED, e);
    }
  }

}
