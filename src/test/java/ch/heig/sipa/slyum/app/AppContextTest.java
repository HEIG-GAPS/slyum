package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.persistence.DataFolder;
import ch.heig.sipa.slyum.update.GitHubUpdater;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Tests of {@link AppContext}: the kind of system, and the environment of the running system.
 */
final class AppContextTest {

  /**
   * The kind of system comes from the name of the system: macOS, Windows, and Linux for any other.
   */
  @Test
  @DisplayName("The kind of system follows os.name: Mac, Windows, anything else is Linux")
  void testOsKind() {
    assertAll(
        () -> assertEquals(AppContext.OsKind.MAC, AppContext.OsKind.of("Mac OS X")),
        () -> assertEquals(AppContext.OsKind.WINDOWS, AppContext.OsKind.of("Windows 11")),
        () -> assertEquals(AppContext.OsKind.LINUX, AppContext.OsKind.of("Linux")),
        () -> assertEquals(AppContext.OsKind.LINUX, AppContext.OsKind.of("FreeBSD")),
        () -> assertEquals(AppContext.OsKind.LINUX, AppContext.OsKind.of("")));
  }

  /**
   * The environment of the system uses the data folder of the tests (system property), the language and the kind of
   * the system, the windows of JavaFX and the update from GitHub.
   */
  @Test
  @DisplayName("The environment of the system follows the system and the data folder property")
  void testFromSystem() {
    final AppContext context = AppContext.fromSystem();
    assertAll(
        () -> assertEquals(DataFolder.ofCurrentUser(), context.folders()),
        () -> assertEquals(Languages.resolve(Locale.getDefault()), context.locale()),
        () -> assertSame(Dialogs.Natives.SYSTEM, context.natives()),
        () -> assertEquals(AppContext.OsKind.of(System.getProperty("os.name", "")), context.system()),
        () -> assertInstanceOf(GitHubUpdater.class, context.updater()));
  }

}
