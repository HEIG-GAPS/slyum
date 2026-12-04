package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.app.diagram.FxTextMeasurer;
import javafx.application.Application;
import javafx.stage.Stage;

import java.nio.file.Path;

/**
 * The JavaFX application Slyum: it loads the font of the diagrams, then opens the main window in the language of the
 * system, with the files given on the command line (or an empty project), and lets the pending saves finish when it
 * stops.
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
public final class SlyumApplication extends Application {

  /** The environment of the application. */
  private final AppContext context;
  /** The main window, or {@code null} before the start. */
  private MainWindow main;

  /**
   * Creates the application in the environment of the system; called by the JavaFX runtime.
   */
  public SlyumApplication() {
    this(AppContext.fromSystem());
  }

  /**
   * Creates the application in a given environment, e.g. for the tests.
   *
   * @param context the environment.
   */
  SlyumApplication(final AppContext context) {
    this.context = context;
  }

  /**
   * Opens the main window.
   *
   * @param stage the primary stage.
   */
  @Override
  public void start(final Stage stage) {
    FxTextMeasurer.loadBundledFont();
    main = new MainWindow(stage, new Messages(context.locale()), context, getHostServices());
    final Path file = getParameters().getUnnamed().stream().map(Path::of).findFirst().orElse(null);
    main.start(file);
  }

  /**
   * Lets the pending operations on the files finish before the application exits.
   *
   * @throws InterruptedException if the wait is interrupted.
   */
  @Override
  public void stop() throws InterruptedException {
    if (main != null) {
      main.shutdown();
    }
  }

}
