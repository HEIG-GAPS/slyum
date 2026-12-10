package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.model.uml.ModelException;
import javafx.scene.control.Control;
import javafx.scene.control.Tooltip;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Applies the texts of a field of {@link EditFields}, remembering the last one applied: a text is applied only if it
 * changed since; a text rejected by the model gives the field the style class {@value EditFields#ERROR} and a tooltip
 * with the reason, which stay until a text is accepted.
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
final class FieldCommitter {

  /** The field. */
  private final Control field;
  /** Applies a text. */
  private final Consumer<String> apply;
  /** Gives the reason of a refusal. */
  private final Function<ModelException, String> explain;
  /** Runs after a text is applied. */
  private final Runnable applied;
  /** The text applied last, or the initial one. */
  private String last;

  /**
   * Creates the committer of a field.
   *
   * @param field the field.
   * @param initial its initial text.
   * @param apply applies a text.
   * @param explain gives the reason of a refusal.
   * @param applied runs after a text is applied.
   */
  FieldCommitter(final Control field, final String initial, final Consumer<String> apply,
                    final Function<ModelException, String> explain, final Runnable applied) {
    this.field = field;
    this.last = initial;
    this.apply = apply;
    this.explain = explain;
    this.applied = applied;
  }

  /**
   * Applies a text, unless it is the one applied last or none: clears the error of the field when it is accepted,
   * shows it when it is rejected.
   *
   * @param text the text, or {@code null} when a list has no value.
   */
  void commit(final String text) {
    if (text == null || Objects.equals(text, last)) {
      return;
    }
    try {
      apply.accept(text);
    } catch (final ModelException e) {
      if (!field.getStyleClass().contains(EditFields.ERROR)) {
        field.getStyleClass().add(EditFields.ERROR);
      }
      field.setTooltip(new Tooltip(explain.apply(e)));
      return;
    }
    last = text;
    field.getStyleClass().remove(EditFields.ERROR);
    field.setTooltip(null);
    applied.run();
  }

}
