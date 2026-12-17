package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.app.diagram.DiagramView;
import javafx.scene.Node;
import javafx.scene.control.TextInputControl;

/**
 * The commands Copy and Paste of the Edit menu (issue 127 of GitLab): they act on the text of the field that has the
 * focus, as everywhere in the system, otherwise on the selection of the current diagram. The shortcuts of the menu bar
 * of macOS reach the menu before the field, which thus keeps them.
 *
 * <p>Stateless; confined to the JavaFX Application Thread.</p>
 */
final class CopyPaste {

  /**
   * Not instantiable.
   */
  private CopyPaste() {
  }

  /**
   * Copies the text selected in the field that has the focus, or the selection of a diagram.
   *
   * @param focused the node that has the focus, or {@code null}.
   * @param view the view of the current diagram, or {@code null}.
   */
  static void copy(final Node focused, final DiagramView view) {
    if (focused instanceof TextInputControl field) {
      field.copy();
      return;
    }
    if (view != null) {
      view.actions().copySelection();
    }
  }

  /**
   * Pastes the text of the clipboard into the field that has the focus, or shows the part of a diagram copied last in
   * a diagram.
   *
   * @param focused the node that has the focus, or {@code null}.
   * @param view the view of the current diagram, or {@code null}.
   */
  static void paste(final Node focused, final DiagramView view) {
    if (focused instanceof TextInputControl field) {
      field.paste();
      return;
    }
    if (view != null) {
      view.actions().paste();
    }
  }

}
