package ch.heig.sipa.slyum.history;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link History}: undo, redo, capacity and modified state.
 */
final class HistoryTest {

  /** The snapshot of the document as opened. */
  private static final String INITIAL = "initial";
  /** The name of a first action. */
  private static final String ADD = "Add class";
  /** The name of a second action. */
  private static final String MOVE = "Move";
  /** The capacity of a small history. */
  private static final int SMALL = 3;

  /**
   * A new history can neither undo nor redo, and the document is not modified.
   */
  @Test
  @DisplayName("History: a new document can neither undo nor redo and is not modified")
  void testNew() {
    final History<String> history = new History<>(INITIAL, History.DEFAULT_CAPACITY);
    assertAll(
        () -> assertFalse(history.canUndo()),
        () -> assertFalse(history.canRedo()),
        () -> assertEquals(Optional.empty(), history.undoAction()),
        () -> assertEquals(Optional.empty(), history.redoAction()),
        () -> assertEquals(Optional.empty(), history.undo()),
        () -> assertEquals(Optional.empty(), history.redo()),
        () -> assertEquals(INITIAL, history.current()),
        () -> assertFalse(history.isModified()),
        () -> assertEquals(History.DEFAULT_CAPACITY, history.capacity()),
        () -> assertThrows(IllegalArgumentException.class, () -> new History<>(INITIAL, 1)),
        () -> assertThrows(NullPointerException.class, () -> new History<String>(null, SMALL)));
  }

  /**
   * The actions are undone and redone in order, with their names.
   */
  @Test
  @DisplayName("History: the actions are undone and redone in order, with their names")
  void testUndoRedo() {
    final History<String> history = new History<>(INITIAL, History.DEFAULT_CAPACITY);
    history.push(ADD, "a");
    history.push(MOVE, "b");
    assertAll(
        () -> assertEquals(Optional.of(MOVE), history.undoAction()),
        () -> assertEquals(Optional.of("a"), history.undo()),
        () -> assertEquals(Optional.of(MOVE), history.redoAction()),
        () -> assertEquals(Optional.of(ADD), history.undoAction()),
        () -> assertEquals(Optional.of(INITIAL), history.undo()),
        () -> assertEquals(Optional.of("a"), history.redo()),
        () -> assertEquals(Optional.of("b"), history.redo()),
        () -> assertEquals("b", history.current()));
  }

  /**
   * A new action drops the actions that could have been redone.
   */
  @Test
  @DisplayName("History: a new action drops the actions undone")
  void testBranch() {
    final History<String> history = new History<>(INITIAL, History.DEFAULT_CAPACITY);
    history.push(ADD, "a");
    history.push(MOVE, "b");
    history.undo();
    history.push(ADD, "c");
    assertAll(
        () -> assertFalse(history.canRedo()),
        () -> assertEquals(Optional.of("a"), history.undo()));
  }

  /**
   * Beyond its capacity, the oldest snapshot is dropped.
   */
  @Test
  @DisplayName("History: beyond its capacity the oldest snapshot is dropped")
  void testCapacity() {
    final History<String> history = new History<>(INITIAL, SMALL);
    history.markSaved();
    history.push(ADD, "a");
    history.push(ADD, "b");
    history.push(ADD, "c");
    history.undo();
    history.undo();
    assertAll(
        () -> assertFalse(history.canUndo()),
        () -> assertEquals("a", history.current()),
        () -> assertTrue(history.isModified()));
  }

  /**
   * When the capacity drops the oldest snapshot, the snapshot saved, still in the history, keeps its place.
   */
  @Test
  @DisplayName("History: the snapshot saved stays saved when the capacity drops an older one")
  void testSavedShifted() {
    final History<String> history = new History<>(INITIAL, SMALL);
    history.push(ADD, "a");
    history.push(ADD, "b");
    history.markSaved();
    history.push(MOVE, "c");
    assertTrue(history.isModified());
    history.undo();
    assertAll(
        () -> assertEquals("b", history.current()),
        () -> assertFalse(history.isModified()));
  }

  /**
   * The document is modified unless the current snapshot is the one saved, and a saved snapshot dropped by a new
   * action or by the capacity can no longer be reached.
   */
  @Test
  @DisplayName("History: the document is modified unless the current snapshot is the one saved")
  void testModified() {
    final History<String> history = new History<>(INITIAL, SMALL);
    history.push(ADD, "a");
    assertTrue(history.isModified());
    history.markSaved();
    assertFalse(history.isModified());
    history.undo();
    assertTrue(history.isModified());
    history.push(MOVE, "b");
    history.undo();
    assertTrue(history.isModified());
    history.markUnsaved();
    assertTrue(history.isModified());
    history.markSaved();
    history.push(ADD, "c");
    history.push(ADD, "d");
    history.push(ADD, "e");
    history.undo();
    history.undo();
    assertTrue(history.isModified());
  }

}
