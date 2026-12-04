package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.update.Release;
import ch.heig.sipa.slyum.update.Updater;
import ch.heig.sipa.slyum.update.Version;
import javafx.concurrent.Task;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.VBox;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.nio.file.Path;
import java.util.Optional;

/**
 * The automatic update of the application, as seen by the user.
 *
 * <ol>
 *   <li>At start-up, a background task asks the {@link Updater} whether a newer release is published; the start is
 *       never blocked, and without network or on any error nothing is shown (the kind of the error is logged). The
 *       user can also ask for the check (Help › Check for updates, {@link #checkNow()}): it then says when the
 *       application is up to date, is a development version, or when the check fails.</li>
 *   <li>If one is, the user is offered to install it, with its notes; the offer can be postponed until the next
 *       start.</li>
 *   <li>Once accepted, its installer is downloaded by a background task, whose progress is shown in a box with a
 *       Cancel button; the download is checked against its published digest, and a failure is shown.</li>
 *   <li>The installer is then launched once the project of every window is saved or abandoned, and every window
 *       closes, so that the application quits and the installer can replace it ({@link MainWindow#install(Path)}).
 *       </li>
 * </ol>
 *
 * <p>Confined to the JavaFX Application Thread, except the tasks.</p>
 */
final class UpdateController {

  // *******************************************************************************************************************
  // Constants
  // *******************************************************************************************************************

  /** The logger of the update; it logs the kinds of the errors only. */
  private static final Logger LOGGER = System.getLogger(UpdateController.class.getName());
  /** The number of bytes of a megabyte, as the systems show the sizes of the files. */
  private static final double MEGABYTE = 1_000_000;

  // *******************************************************************************************************************
  // Attributes
  // *******************************************************************************************************************

  /** The main window. */
  private final MainWindow main;
  /** The automatic update. */
  private final Updater updater;

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Creates the update of a window.
   *
   * @param main the main window.
   * @param updater the automatic update.
   */
  UpdateController(final MainWindow main, final Updater updater) {
    this.main = main;
    this.updater = updater;
  }

  // *******************************************************************************************************************
  // Methods
  // *******************************************************************************************************************

  /**
   * Looks for a newer release in the background, then offers it to the user; nothing is shown if there is none or if
   * it cannot be known.
   */
  void check() {
    search(false);
  }

  /**
   * Looks for a newer release in the background because the user asked for it: offers it, or says that the
   * application is up to date, that it is a development version (which never looks for an update), or that the check
   * failed (e.g. without network).
   */
  void checkNow() {
    search(true);
  }

  /**
   * Looks for a newer release in the background, and offers it when there is one.
   *
   * @param asked {@code true} when the user asked for the check: the absence of release and the failure are then
   *              shown; at start-up they are not.
   */
  private void search(final boolean asked) {
    final Task<Optional<Release>> task = new Task<>() {

      /**
       * Asks for the latest release, on the background thread.
       *
       * @return the newer release, or nothing.
       *
       * @throws Exception if the releases cannot be read.
       */
      @Override
      protected Optional<Release> call() throws Exception {
        return updater.check();
      }

    };
    task.setOnSucceeded(event -> task.getValue().ifPresentOrElse(this::offer, () -> {
      if (asked) {
        final Version current = updater.current();
        main.dialogs().information(current.development() ? "update.development" : "update.latest",
                                   current.toString());
      }
    }));
    task.setOnFailed(event -> {
      LOGGER.log(Level.INFO, "No update found: {0}", task.getException().getClass().getSimpleName());
      if (asked) {
        main.dialogs().information("update.failed");
      }
    });
    Thread.ofPlatform().daemon().name("slyum-update").start(task);
  }

  /**
   * Offers a release to the user, with its notes, and downloads it if the user accepts.
   *
   * @param release the release.
   */
  private void offer(final Release release) {
    if (main.dialogs().offer("update.offer", Markdown.render(release.notes()), release.version().toString(),
                             updater.current().toString())) {
      download(release);
    }
  }

  /**
   * Downloads the installer of a release in the background, with its progress and a Cancel button, then installs it;
   * a failure is shown, a cancellation is not.
   *
   * @param release the release.
   */
  private void download(final Release release) {
    final Messages messages = main.messages();
    final Task<Path> task = new Task<>() {

      /**
       * Downloads the installer, on the background thread, and reports its progress.
       *
       * @return the installer, checked.
       *
       * @throws Exception if the installer cannot be downloaded or is damaged.
       */
      @Override
      protected Path call() throws Exception {
        return updater.download(release, (done, total) -> {
          updateProgress(done, total);
          updateMessage(messages.get("update.download.progress", done / MEGABYTE));
        }, this::isCancelled);
      }

    };
    final ProgressBar bar = new ProgressBar();
    bar.setMaxWidth(Double.MAX_VALUE);
    bar.progressProperty().bind(task.progressProperty());
    final Label done = new Label();
    done.getStyleClass().add("caption");
    done.textProperty().bind(task.messageProperty());
    final VBox content = new VBox(bar, done);
    content.getStyleClass().add("download");
    final Alert box = main.dialogs().progress("update.download.title", content, release.version().toString());
    box.resultProperty().addListener((property, before, after) -> task.cancel());
    task.setOnSucceeded(event -> {
      box.close();
      main.install(task.getValue());
    });
    task.setOnFailed(event -> {
      box.close();
      main.dialogs().error(task.getException());
    });
    Thread.ofPlatform().daemon().name("slyum-update").start(task);
  }

}
