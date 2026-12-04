package ch.heig.sipa.slyum.history;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The history of the changes of a document, for undo and redo: a list of snapshots of the document, each one named
 * after the action that produced it ("Add class"), and the position of the current one.
 *
 * <p><b>Algorithm</b>: the history starts with the snapshot of the document as opened. {@link #push(String, Object)}
 * adds the snapshot taken after an action and drops the snapshots that could have been redone; beyond
 * {@link #capacity()} snapshots, the oldest one is dropped. {@link #undo()} and {@link #redo()} move the current
 * position and return the snapshot to restore. A snapshot is the whole document (for a project: its file in memory),
 * which is simple and the same for every notation; the diagrams of a course hold a few dozens of elements.</p>
 *
 * <p>The history also tells whether the document is modified: whether the current snapshot is the one saved last
 * ({@link #markSaved()}).</p>
 *
 * <p>Not thread-safe: confined to the JavaFX Application Thread.</p>
 *
 * @param <S> the type of the snapshots, immutable.
 */
public final class History<S> {

  /** The number of snapshots kept by default. */
  public static final int DEFAULT_CAPACITY = 200;
  /** The smallest number of snapshots kept: the first one and the last one. */
  private static final int MIN_CAPACITY = 2;

  /**
   * A snapshot and the name of the action that produced it.
   *
   * @param action the name of the action, shown by the commands undo and redo; empty for the first snapshot.
   * @param snapshot the snapshot.
   * @param <S> the type of the snapshot.
   */
  private record Entry<S>(String action, S snapshot) {
  }

  /** The snapshots, the oldest first. */
  private final List<Entry<S>> entries = new ArrayList<>();
  /** The largest number of snapshots kept. */
  private final int capacity;
  /** The position of the current snapshot. */
  private int current;
  /** The position of the snapshot saved last, or -1 if it is not in the history any more. */
  private int saved;

  /**
   * Creates the history of a document.
   *
   * @param initial the snapshot of the document as opened or created.
   * @param capacity the largest number of snapshots kept, at least two.
   *
   * @throws IllegalArgumentException if the capacity is below two.
   * @throws NullPointerException if the snapshot is {@code null}.
   */
  public History(final S initial, final int capacity) {
    if (capacity < MIN_CAPACITY) {
      throw new IllegalArgumentException("A history keeps at least two snapshots.");
    }
    this.capacity = capacity;
    entries.add(new Entry<>("", Objects.requireNonNull(initial, "initial")));
  }

  /**
   * Returns the largest number of snapshots kept.
   *
   * @return the capacity.
   */
  public int capacity() {
    return capacity;
  }

  /**
   * Records the snapshot taken after an action; the actions undone can no longer be redone.
   *
   * @param action the name of the action.
   * @param snapshot the snapshot of the document after the action.
   *
   * @throws NullPointerException if a value is {@code null}.
   */
  public void push(final String action, final S snapshot) {
    final Entry<S> entry = new Entry<>(Objects.requireNonNull(action, "action"),
                                       Objects.requireNonNull(snapshot, "snapshot"));
    while (entries.size() > current + 1) {
      entries.removeLast();
    }
    if (saved > current) {
      saved = -1;
    }
    entries.add(entry);
    current++;
    if (entries.size() > capacity) {
      entries.removeFirst();
      current--;
      saved = (saved > 0) ? (saved - 1) : -1;
    }
  }

  /**
   * Tells whether an action can be undone.
   *
   * @return {@code true} if there is a snapshot before the current one.
   */
  public boolean canUndo() {
    return current > 0;
  }

  /**
   * Tells whether an action can be redone.
   *
   * @return {@code true} if there is a snapshot after the current one.
   */
  public boolean canRedo() {
    return current < entries.size() - 1;
  }

  /**
   * Returns the name of the action that would be undone.
   *
   * @return the name, or nothing if nothing can be undone.
   */
  public Optional<String> undoAction() {
    return canUndo() ? Optional.of(entries.get(current).action()) : Optional.empty();
  }

  /**
   * Returns the name of the action that would be redone.
   *
   * @return the name, or nothing if nothing can be redone.
   */
  public Optional<String> redoAction() {
    return canRedo() ? Optional.of(entries.get(current + 1).action()) : Optional.empty();
  }

  /**
   * Undoes the last action.
   *
   * @return the snapshot to restore, or nothing if nothing can be undone.
   */
  public Optional<S> undo() {
    if (!canUndo()) {
      return Optional.empty();
    }
    current--;
    return Optional.of(entries.get(current).snapshot());
  }

  /**
   * Redoes the last action undone.
   *
   * @return the snapshot to restore, or nothing if nothing can be redone.
   */
  public Optional<S> redo() {
    if (!canRedo()) {
      return Optional.empty();
    }
    current++;
    return Optional.of(entries.get(current).snapshot());
  }

  /**
   * Returns the current snapshot.
   *
   * @return the snapshot of the document as it is.
   */
  public S current() {
    return entries.get(current).snapshot();
  }

  /**
   * Marks the current snapshot as saved.
   */
  public void markSaved() {
    saved = current;
  }

  /**
   * Marks the document as never saved in its format: e.g. a project converted from a file of Slyum 5.x, which must be
   * saved in the new format.
   */
  public void markUnsaved() {
    saved = -1;
  }

  /**
   * Tells whether the document is modified since it was saved last.
   *
   * @return {@code true} if the current snapshot is not the one saved.
   */
  public boolean isModified() {
    return saved != current;
  }

}
