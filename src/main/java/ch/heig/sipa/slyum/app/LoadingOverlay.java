package ch.heig.sipa.slyum.app;

import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

/**
 * The state "loading" of the area of the diagrams (DESIGN.md, empty, loading and error states): while a project is
 * opened or converted, a veil over the diagrams shows a progress indicator without end and the name of the file, and
 * keeps the clicks away from the diagrams being replaced.
 *
 * <p><b>Algorithm</b>: the veil lies above the diagrams in a {@link StackPane}; {@link #show(String)} makes it visible
 * with its text, {@link #hide()} hides it. It is shown before the file is read on the background queue, so that it is
 * drawn before the views of the new project are built on the JavaFX Application Thread; the indicator then stops
 * moving until the views are built, but stays visible.</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
final class LoadingOverlay {

  // *******************************************************************************************************************
  // Constants
  // *******************************************************************************************************************

  /** The style class of the veil. */
  public static final String STYLE_CLASS = "loading";
  /** The identifier of the veil, for the tests. */
  public static final String ID = "loading";

  // *******************************************************************************************************************
  // Attributes
  // *******************************************************************************************************************

  /** The text of the veil. */
  private final Label text = new Label();
  /** The veil. */
  private final VBox veil;

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Creates the veil, hidden.
   */
  LoadingOverlay() {
    final ProgressIndicator indicator = new ProgressIndicator();
    indicator.setFocusTraversable(false);
    text.setWrapText(true);
    veil = new VBox(indicator, text);
    veil.setId(ID);
    veil.getStyleClass().add(STYLE_CLASS);
    veil.setAccessibleRole(AccessibleRole.TEXT);
    veil.accessibleTextProperty().bind(text.textProperty());
    veil.setVisible(false);
  }

  // *******************************************************************************************************************
  // Methods
  // *******************************************************************************************************************

  /**
   * Places the veil above the area of the diagrams.
   *
   * @param diagrams the area of the diagrams.
   *
   * @return the area with its veil.
   */
  Node over(final Node diagrams) {
    return new StackPane(diagrams, veil);
  }

  /**
   * Shows the veil.
   *
   * @param message the text shown, e.g. "Opening “Library.slyum”…".
   */
  void show(final String message) {
    text.setText(message);
    veil.setVisible(true);
  }

  /**
   * Hides the veil.
   */
  void hide() {
    veil.setVisible(false);
  }

}
