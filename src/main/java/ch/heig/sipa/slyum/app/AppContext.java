package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.persistence.DataFolder;
import ch.heig.sipa.slyum.update.GitHubUpdater;
import ch.heig.sipa.slyum.update.Updater;

import java.util.Locale;

/**
 * The environment of the application: its folders, its language, the windows of the system, the kind of system and
 * the automatic update.
 *
 * <p>In production ({@link #fromSystem()}), the folders are the ones of the user ({@link DataFolder}), unless the
 * system property {@value DataFolder#PROPERTY} names another one (the tests); the language follows the one of the
 * system ({@link Languages#resolve(Locale)}); the kind of system comes from {@code os.name} (DESIGN.md §2.1: menus per
 * system); the update looks for the releases of the project on GitHub.</p>
 *
 * <p>Immutable, safe for concurrent use.</p>
 *
 * @param folders the folders of the application.
 * @param locale the locale of the application, one of the {@link Languages}.
 * @param natives the windows of the system.
 * @param system the kind of system.
 * @param updater the automatic update.
 */
record AppContext(DataFolder folders, Locale locale, Dialogs.Natives natives, OsKind system, Updater updater) {

  /**
   * The kinds of system, whose menus and shortcuts differ (DESIGN.md §2).
   */
  enum OsKind {

    /** macOS. */
    MAC,

    /** Windows. */
    WINDOWS,

    /** Linux and the other systems. */
    LINUX;

    /**
     * Returns the kind of a system.
     *
     * @param osName the name of the system, as the system property {@code os.name}.
     *
     * @return the kind.
     */
    static OsKind of(final String osName) {
      if (osName.startsWith("Mac")) {
        return MAC;
      }
      return osName.startsWith("Windows") ? WINDOWS : LINUX;
    }

  }

  /**
   * Returns the environment of the running system.
   *
   * @return the environment.
   */
  static AppContext fromSystem() {
    final DataFolder folders = DataFolder.ofCurrentUser();
    return new AppContext(folders, Languages.resolve(Locale.getDefault()), Dialogs.Natives.SYSTEM,
                          OsKind.of(System.getProperty("os.name", "")), GitHubUpdater.of(folders.updates()));
  }

}
