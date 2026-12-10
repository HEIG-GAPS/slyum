package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.model.uml.ModelException;
import ch.heig.sipa.slyum.model.uml.Multiplicity;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;

import java.util.function.Consumer;
import java.util.function.Function;

/**
 * The fields of the properties panel that edit a value of the model: a text, or a cardinality chosen among the usual
 * ones or typed (issue 126 of GitLab).
 *
 * <p><b>Algorithm</b>: a field applies its text when it is validated (Enter, a choice of its list, or the loss of the
 * focus), only if it changed since it was last applied; a text rejected by the model ({@link ModelException}) gives
 * the field the style class {@value #ERROR} and a tooltip with the reason (never a colour alone, DESIGN.md §7), which
 * stay until a text is accepted.</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
public final class EditFields {

  /** The style class of a field whose value is rejected. */
  public static final String ERROR = "error";

  /**
   * Not instantiable.
   */
  private EditFields() {
  }

  /**
   * Creates the field of a cardinality: an editable list of the usual cardinalities ({@link Multiplicity#COMMON}),
   * where any other one can be typed.
   *
   * @param value the current cardinality, as written.
   *
   * @return the field, holding the value.
   */
  public static ComboBox<String> cardinality(final String value) {
    final ComboBox<String> box = new ComboBox<>();
    box.setEditable(true);
    box.getItems().setAll(Multiplicity.COMMON.stream().map(Multiplicity::toString).toList());
    box.setValue(value);
    return box;
  }

  /**
   * Applies the text of a field of text when it is validated: Enter or the loss of the focus.
   *
   * @param field the field, holding the current text.
   * @param apply applies a text; throws a {@link ModelException} to reject it.
   * @param explain gives the reason of a refusal, shown by the tooltip of the field.
   * @param applied runs after a text is applied.
   */
  public static void applyOnCommit(final TextField field, final Consumer<String> apply,
                                   final Function<ModelException, String> explain, final Runnable applied) {
    final FieldCommitter committer = new FieldCommitter(field, field.getText(), apply, explain, applied);
    field.setOnAction(event -> committer.commit(field.getText()));
    field.focusedProperty().addListener((observable, before, focused) -> {
      if (Boolean.FALSE.equals(focused)) {
        committer.commit(field.getText());
      }
    });
  }

  /**
   * Applies the value of an editable list when it is validated: a choice of the list, Enter or the loss of the focus.
   *
   * @param box the list, holding the current value.
   * @param apply applies a value; throws a {@link ModelException} to reject it.
   * @param explain gives the reason of a refusal, shown by the tooltip of the list.
   * @param applied runs after a value is applied.
   */
  public static void applyOnCommit(final ComboBox<String> box, final Consumer<String> apply,
                                   final Function<ModelException, String> explain, final Runnable applied) {
    final FieldCommitter committer = new FieldCommitter(box, box.getValue(), apply, explain, applied);
    box.valueProperty().addListener((observable, before, after) -> committer.commit(after));
    box.focusedProperty().addListener((observable, before, focused) -> {
      if (Boolean.FALSE.equals(focused)) {
        box.commitValue();
      }
    });
  }

}
