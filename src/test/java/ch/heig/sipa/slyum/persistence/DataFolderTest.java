package ch.heig.sipa.slyum.persistence;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests of {@link DataFolder}: the folders of each system, computed from a fictitious system name, home folder and
 * environment, so that neither the real environment nor the files of the user are touched.
 */
final class DataFolderTest {

  /** A fictitious home folder. */
  private static final Path HOME = Path.of("home", "user");
  /** A fictitious folder of the environment. */
  private static final Path CONFIG = Path.of("env", "config");
  /** Another fictitious folder of the environment. */
  private static final Path CACHE = Path.of("env", "cache");

  /**
   * Returns the folders of a fictitious system.
   *
   * @param osName the name of the system.
   * @param environment the environment variables.
   *
   * @return the folders.
   */
  private static DataFolder of(final String osName, final Map<String, String> environment) {
    return DataFolder.of(null, osName, HOME.toString(), environment);
  }

  /**
   * The folder of the tests holds the settings, and the cache in its subfolder.
   */
  @Test
  @DisplayName("Data folder: the folder of the system property holds the settings and the cache")
  void testOverride() {
    final Path folder = Path.of("tests");
    final DataFolder data = DataFolder.of(folder.toString(), "Mac OS X", HOME.toString(), Map.of());
    assertAll(() -> assertEquals(folder, data.settings()),
              () -> assertEquals(folder.resolve("cache"), data.cache()));
  }

  /**
   * The folders of the running user are those of the system property set for the tests.
   */
  @Test
  @DisplayName("Data folder: the running user gets the folder of the system property when it is set")
  void testCurrentUser() {
    final String property = System.getProperty(DataFolder.PROPERTY);
    final DataFolder data = DataFolder.ofCurrentUser();
    final DataFolder expected = DataFolder.of(property, System.getProperty("os.name", ""),
                                              System.getProperty("user.home", "."), System.getenv());
    assertEquals(expected, data);
  }

  /**
   * macOS uses the folders of the library of the user, whatever its environment.
   */
  @Test
  @DisplayName("Data folder: macOS uses Library/Application Support and Library/Caches")
  void testMac() {
    final DataFolder data = of("Mac OS X", Map.of("XDG_CONFIG_HOME", CONFIG.toString()));
    assertAll(() -> assertEquals(HOME.resolve("Library/Application Support/Slyum"), data.settings()),
              () -> assertEquals(HOME.resolve("Library/Caches/Slyum"), data.cache()));
  }

  /**
   * Windows uses the folders named by its environment.
   */
  @Test
  @DisplayName("Data folder: Windows uses %APPDATA% and %LOCALAPPDATA%")
  void testWindows() {
    final DataFolder data = of("Windows 11", Map.of("APPDATA", CONFIG.toString(), "LOCALAPPDATA",
                                                    CACHE.toString()));
    assertAll(() -> assertEquals(CONFIG.resolve("Slyum"), data.settings()),
              () -> assertEquals(CACHE.resolve("Slyum"), data.cache()));
  }

  /**
   * Windows falls back on the folders of the profile when its environment does not name them.
   */
  @Test
  @DisplayName("Data folder: Windows without %APPDATA% nor %LOCALAPPDATA% uses AppData of the profile")
  void testWindowsFallback() {
    final DataFolder data = of("Windows 10", Map.of("APPDATA", " "));
    assertAll(() -> assertEquals(HOME.resolve("AppData/Roaming/Slyum"), data.settings()),
              () -> assertEquals(HOME.resolve("AppData/Local/Slyum"), data.cache()));
  }

  /**
   * Linux, and any other system, uses the folders of XDG named by the environment.
   *
   * @param osName the name of the system.
   */
  @ParameterizedTest
  @ValueSource(strings = {"Linux", "FreeBSD"})
  @DisplayName("Data folder: Linux uses $XDG_CONFIG_HOME and $XDG_CACHE_HOME")
  void testXdg(final String osName) {
    final DataFolder data = of(osName, Map.of("XDG_CONFIG_HOME", CONFIG.toString(), "XDG_CACHE_HOME",
                                              CACHE.toString()));
    assertAll(() -> assertEquals(CONFIG.resolve("slyum"), data.settings()),
              () -> assertEquals(CACHE.resolve("slyum"), data.cache()));
  }

  /**
   * Linux falls back on the default folders of XDG when the environment does not name them.
   */
  @Test
  @DisplayName("Data folder: Linux without XDG variables uses ~/.config and ~/.cache")
  void testXdgFallback() {
    final DataFolder data = of("Linux", Map.of("XDG_CACHE_HOME", ""));
    assertAll(() -> assertEquals(HOME.resolve(".config/slyum"), data.settings()),
              () -> assertEquals(HOME.resolve(".cache/slyum"), data.cache()));
  }

  /**
   * The updates go to the cache, the copies of the converted files to the settings.
   */
  @Test
  @DisplayName("Data folder: the updates are in the cache, the backups in the settings")
  void testSubfolders() {
    final DataFolder data = new DataFolder(CONFIG, CACHE);
    assertAll(() -> assertEquals(CACHE.resolve("updates"), data.updates()),
              () -> assertEquals(CONFIG.resolve("backups"), data.backups()));
  }

  /**
   * Both folders are required.
   */
  @Test
  @DisplayName("Data folder: the settings and the cache cannot be null")
  void testNull() {
    assertAll(() -> assertThrows(NullPointerException.class, () -> new DataFolder(null, CACHE)),
              () -> assertThrows(NullPointerException.class, () -> new DataFolder(CONFIG, null)));
  }

}
