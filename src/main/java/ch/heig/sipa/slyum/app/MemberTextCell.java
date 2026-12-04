package ch.heig.sipa.slyum.app;

import javafx.application.Platform;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

import java.util.function.Predicate;

/**
 * A cell of a name or a type of the {@link MemberTables}, edited in a field: Enter or the loss of the focus validates
 * it, Escape cancels it, Tab validates it and edits the next name or type (Shift+Tab: the previous one). The return
 * type of a constructor is not editable.
 *
 * <p>The cell only edits: the validated text is handed to its {@link Commit}, which applies it to the model and edits
 * the next cell.</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 *
 * @param <S> the type of the rows.
 */
final class MemberTextCell<S> extends TableCell<S, String> {

  // *******************************************************************************************************************
  // Inner types
  // *******************************************************************************************************************

  /**
   * Applies the text of a cell validated in a field.
   *
   * @param <S> the type of the rows.
   */
  @FunctionalInterface
  interface Commit<S> {

    /**
     * Applies the text of a cell if it changed, then edits the next cell if asked.
     *
     * @param table the table of the cell.
     * @param index the index of the row of the cell.
     * @param previous the text of the cell before the edition.
     * @param text the text of the field, stripped.
     * @param step 1 to edit the next cell, -1 the previous one, 0 none.
     */
    void commit(TableView<S> table, int index, String previous, String text, int step);

  }

  // *******************************************************************************************************************
  // Attributes
  // *******************************************************************************************************************

  /** Tells whether the cell of a row can be edited. */
  private final Predicate<Object> editable;
  /** Applies the validated text. */
  private final Commit<S> commit;
  /** The field of the edition, or {@code null}. */
  private TextField field;

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Creates a cell.
   *
   * @param editable tells whether the cell of a row, given by the row, can be edited.
   * @param commit applies the validated text.
   */
  MemberTextCell(final Predicate<Object> editable, final Commit<S> commit) {
    this.editable = editable;
    this.commit = commit;
  }

  // *******************************************************************************************************************
  // Edition
  // *******************************************************************************************************************

  /**
   * Shows the field of the edition, its text selected; the field takes the focus later, if the cell still edits
   * then: the table edits for a moment the cells it creates to measure the width of a column, and these must not
   * take the focus from the cell really edited (whose field would be validated and closed).
   */
  @Override
  public void startEdit() {
    super.startEdit();
    if (!isEditing()) {
      return;
    }
    final TextField edited = new TextField(getItem());
    field = edited;
    edited.setOnAction(event -> validate(0));
    edited.addEventFilter(KeyEvent.KEY_PRESSED, this::keyPressed);
    edited.focusedProperty().addListener((observable, before, focused) -> {
      if (Boolean.FALSE.equals(focused)) {
        validate(0);
      }
    });
    setText(null);
    setGraphic(edited);
    edited.selectAll();
    Platform.runLater(() -> {
      if (isEditing()) {
        edited.requestFocus();
      }
    });
  }

  /**
   * Hides the field of the edition.
   */
  @Override
  public void cancelEdit() {
    super.cancelEdit();
    showItem();
  }

  /**
   * Shows a text; the cell is editable if it is not empty and its row allows it (not the return type of a
   * constructor).
   *
   * @param item the text.
   * @param empty whether the cell is empty.
   */
  @Override
  protected void updateItem(final String item, final boolean empty) {
    super.updateItem(item, empty);
    setEditable(!empty && editable.test(getTableView().getItems().get(getIndex())));
    showItem();
  }

  /**
   * Shows the text of the cell, without field.
   */
  private void showItem() {
    setGraphic(null);
    setText(isEmpty() ? null : getItem());
  }

  /**
   * Handles Escape and Tab in the field.
   *
   * @param event the key pressed.
   */
  private void keyPressed(final KeyEvent event) {
    if (event.getCode() == KeyCode.ESCAPE) {
      event.consume();
      cancelEdit();
      return;
    }
    if (event.getCode() == KeyCode.TAB) {
      event.consume();
      validate(event.isShiftDown() ? -1 : 1);
    }
  }

  /**
   * Validates the field: closes it, then hands its text to the {@link Commit}.
   *
   * @param step 1 to edit the next cell, -1 the previous one, 0 none.
   */
  private void validate(final int step) {
    if (!isEditing()) {
      return;
    }
    final TableView<S> table = getTableView();
    final int index = getIndex();
    final String previous = getItem();
    final String text = field.getText().strip();
    cancelEdit();
    commit.commit(table, index, previous, text, step);
  }

}
