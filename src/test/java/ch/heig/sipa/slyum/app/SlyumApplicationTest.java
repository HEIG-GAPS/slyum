package ch.heig.sipa.slyum.app;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

/**
 * Tests of {@link SlyumApplication} without the JavaFX runtime; its start and its stop after a start are tested by
 * {@link LauncherTest}, which launches it.
 */
final class SlyumApplicationTest {

  /** The temporary folder of the test, the data folder. */
  @TempDir
  private Path folder;

  /**
   * An application stopped before it started has no pending operation to wait for.
   */
  @Test
  @DisplayName("An application stopped before its start stops at once")
  void testStopBeforeStart() {
    final SlyumApplication application = new SlyumApplication(
        UiSupport.context(folder, new FakeNatives(), AppContext.OsKind.LINUX, FakeUpdater.NONE));
    assertDoesNotThrow(application::stop);
  }

}
