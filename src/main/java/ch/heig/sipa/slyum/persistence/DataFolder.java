package ch.heig.sipa.slyum.persistence;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * The folders of the user where the application keeps its files, following the conventions of each system
 * (DESIGN.md §2.5): the settings and the recent projects, and the cache of the downloaded updates.
 *
 * <table>
 *   <caption>Folders per system</caption>
 *   <tr><th>System</th><th>Settings</th><th>Cache</th></tr>
 *   <tr><td>macOS</td><td>{@code ~/Library/Application Support/Slyum}</td><td>{@code ~/Library/Caches/Slyum}</td></tr>
 *   <tr><td>Windows</td><td>{@code %APPDATA%\Slyum}</td><td>{@code %LOCALAPPDATA%\Slyum}</td></tr>
 *   <tr><td>Linux</td><td>{@code $XDG_CONFIG_HOME/slyum} ({@code ~/.config/slyum})</td>
 *       <td>{@code $XDG_CACHE_HOME/slyum} ({@code ~/.cache/slyum})</td></tr>
 * </table>
 *
 * <p>The tests set the system property {@value #PROPERTY} to a folder of their own, which then holds both.</p>
 *
 * <p>Immutable, safe for concurrent use.</p>
 *
 * @param settings the folder of the settings.
 * @param cache the folder of the cache.
 */
public record DataFolder(Path settings, Path cache) {

  /** The system property naming another folder, for the tests (AGENTS.md §6). */
  public static final String PROPERTY = "ch.heig.sipa.slyum.dataFolder";
  /** The name of the folder of the application on macOS and Windows. */
  private static final String NAME = "Slyum";
  /** The name of the folder of the application on Linux. */
  private static final String LINUX_NAME = "slyum";

  /**
   * Checks the folders.
   *
   * @param settings the folder of the settings.
   * @param cache the folder of the cache.
   *
   * @throws NullPointerException if a folder is {@code null}.
   */
  public DataFolder {
    Objects.requireNonNull(settings, "settings");
    Objects.requireNonNull(cache, "cache");
  }

  /**
   * Returns the folders of the running user.
   *
   * @return the folders, or the folder of the system property {@value #PROPERTY} if it is set.
   */
  public static DataFolder ofCurrentUser() {
    return of(System.getProperty(PROPERTY), System.getProperty("os.name", ""), System.getProperty("user.home", "."),
              System.getenv());
  }

  /**
   * Returns the folders of a system.
   *
   * @param override the folder of the tests, or {@code null}.
   * @param osName the name of the operating system.
   * @param home the folder of the user.
   * @param environment the environment variables.
   *
   * @return the folders.
   */
  static DataFolder of(final String override, final String osName, final String home,
                       final Map<String, String> environment) {
    if (override != null) {
      final Path folder = Path.of(override);
      return new DataFolder(folder, folder.resolve("cache"));
    }
    final String system = osName.toLowerCase(Locale.ROOT);
    final Path user = Path.of(home);
    if (system.startsWith("mac")) {
      return new DataFolder(user.resolve("Library/Application Support").resolve(NAME),
                            user.resolve("Library/Caches").resolve(NAME));
    }
    if (system.startsWith("windows")) {
      final Path roaming = folder(environment, "APPDATA", user.resolve("AppData/Roaming"));
      final Path local = folder(environment, "LOCALAPPDATA", user.resolve("AppData/Local"));
      return new DataFolder(roaming.resolve(NAME), local.resolve(NAME));
    }
    return new DataFolder(folder(environment, "XDG_CONFIG_HOME", user.resolve(".config")).resolve(LINUX_NAME),
                          folder(environment, "XDG_CACHE_HOME", user.resolve(".cache")).resolve(LINUX_NAME));
  }

  /**
   * Returns a folder named by an environment variable.
   *
   * @param environment the environment variables.
   * @param variable the name of the variable.
   * @param fallback the folder when the variable is not set or empty.
   *
   * @return the folder.
   */
  private static Path folder(final Map<String, String> environment, final String variable, final Path fallback) {
    final String value = environment.get(variable);
    return value == null || value.isBlank() ? fallback : Path.of(value);
  }

  /**
   * Returns the folder of the downloaded updates, emptied at each check.
   *
   * @return the folder {@code updates} of the cache.
   */
  public Path updates() {
    return cache.resolve("updates");
  }

  /**
   * Returns the folder of the copies of the old files converted, when their own folder cannot be written.
   *
   * @return the folder {@code backups} of the settings.
   */
  public Path backups() {
    return settings.resolve("backups");
  }

}
