package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.model.uml.ModelException;

import java.io.UncheckedIOException;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;

/**
 * The errors of the actions of the user in a window: an action that fails is explained to the user by a message box
 * ({@link Dialogs#error}) instead of failing the application.
 *
 * <p>An action fails when the model refuses a change ({@link ModelException}) or when a file of the application or a
 * snapshot of the project cannot be read ({@link UncheckedIOException}, explained by its cause). Only the kind of the
 * error is logged, never the content of the project (AGENTS.md §5).</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
final class ActionErrors {

  // *******************************************************************************************************************
  // Constants
  // *******************************************************************************************************************

  /** The logger. */
  private static final Logger LOGGER = System.getLogger(ActionErrors.class.getName());

  // *******************************************************************************************************************
  // Attributes
  // *******************************************************************************************************************

  /** The dialogs of the window, which explain the errors. */
  private final Dialogs dialogs;

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Creates the errors of a window.
   *
   * @param dialogs the dialogs of the window.
   */
  ActionErrors(final Dialogs dialogs) {
    this.dialogs = dialogs;
  }

  // *******************************************************************************************************************
  // Actions
  // *******************************************************************************************************************

  /**
   * Runs an action of the user, explaining its error to the user instead of failing.
   *
   * @param action the action.
   */
  void run(final Runnable action) {
    try {
      action.run();
    } catch (final ModelException | UncheckedIOException e) {
      explain(e);
    }
  }

  /**
   * Explains an error to the user: the cause of an {@link UncheckedIOException}, the error itself otherwise.
   *
   * @param error the error.
   */
  void explain(final Throwable error) {
    LOGGER.log(Level.WARNING, "An operation failed: {0}", error.getClass().getSimpleName());
    dialogs.error(error instanceof UncheckedIOException unchecked ? unchecked.getCause() : error);
  }

}
