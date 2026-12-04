package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.history.History;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.persistence.ProjectFormat;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * A project open in a window: the project, its file, and the history of its changes.
 *
 * <p><b>History</b>: each action of the user ends with {@link #recordAction(String)}, which keeps a snapshot of the
 * project (the project format in memory, {@link ProjectFormat#write}); undo and redo read a snapshot back as a new
 * {@link Project}, handed to the listeners ({@link #onReplaced(Consumer)}), which rebuild their views.</p>
 *
 * <p>A project converted from a file of Slyum 5.x has no file yet: it is modified until it is saved in the project
 * format (AGENTS.md §1).</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
final class Session {

  /** The listeners of a replacement of the project. */
  private final List<Consumer<Project>> replaced = new CopyOnWriteArrayList<>();
  /** The listeners of a change of the state: modified, undo, redo, file. */
  private final List<Runnable> stateListeners = new CopyOnWriteArrayList<>();
  /** The history. */
  private final History<byte[]> history;
  /** The project. */
  private Project project;
  /** The file of the project, or {@code null} if it was never saved in the project format. */
  private Path file;
  /** The file of Slyum 5.x the project was converted from, or {@code null}. */
  private final Path legacy;

  /**
   * Opens a session on a project.
   *
   * @param project the project.
   * @param file its file, or {@code null} for a new or converted project.
   * @param legacy the file of Slyum 5.x it was converted from, or {@code null}.
   */
  Session(final Project project, final Path file, final Path legacy) {
    this.project = Objects.requireNonNull(project, "project");
    this.file = file;
    this.legacy = legacy;
    this.history = new History<>(snapshot(project), History.DEFAULT_CAPACITY);
    if (legacy != null) {
      history.markUnsaved();
    }
  }

  /**
   * Returns the project.
   *
   * @return the current project.
   */
  Project project() {
    return project;
  }

  /**
   * Returns the file of the project.
   *
   * @return the file, or {@code null} if never saved in the project format.
   */
  Path file() {
    return file;
  }

  /**
   * Returns the file of Slyum 5.x the project was converted from.
   *
   * @return the file, or {@code null}.
   */
  Path legacy() {
    return legacy;
  }

  /**
   * Returns the history.
   *
   * @return the history.
   */
  History<byte[]> history() {
    return history;
  }

  /**
   * Registers a listener of the replacement of the project by undo or redo.
   *
   * @param listener receives the new project.
   */
  void onReplaced(final Consumer<Project> listener) {
    replaced.add(listener);
  }

  /**
   * Registers a listener of the changes of the state.
   *
   * @param listener the listener.
   */
  void onState(final Runnable listener) {
    stateListeners.add(listener);
  }

  /**
   * Records the end of an action, unless the project did not change.
   *
   * @param action the name of the action, shown by undo and redo.
   */
  void recordAction(final String action) {
    final byte[] snapshot = snapshot(project);
    if (!java.util.Arrays.equals(snapshot, history.current())) {
      history.push(action, snapshot);
    }
    fireState();
  }

  /**
   * Undoes the last action.
   */
  void undo() {
    history.undo().ifPresent(this::restore);
  }

  /**
   * Redoes the last action undone.
   */
  void redo() {
    history.redo().ifPresent(this::restore);
  }

  /**
   * Replaces the project by a snapshot.
   *
   * @param snapshot the snapshot.
   */
  private void restore(final byte[] snapshot) {
    try {
      project = ProjectFormat.read(new ByteArrayInputStream(snapshot));
    } catch (final IOException e) {
      throw new UncheckedIOException(e);
    }
    replaced.forEach(listener -> listener.accept(project));
    fireState();
  }

  /**
   * Marks the project as saved in a file.
   *
   * @param savedFile the file.
   */
  void saved(final Path savedFile) {
    file = savedFile;
    history.markSaved();
    fireState();
  }

  /**
   * Tells whether the project is modified since it was saved.
   *
   * @return {@code true} if it must be saved.
   */
  boolean isModified() {
    return history.isModified();
  }

  /**
   * Returns a snapshot of a project.
   *
   * @param project the project.
   *
   * @return the project format in memory.
   */
  static byte[] snapshot(final Project project) {
    final ByteArrayOutputStream out = new ByteArrayOutputStream();
    try {
      ProjectFormat.write(project, out);
    } catch (final IOException e) {
      throw new UncheckedIOException(e);
    }
    return out.toByteArray();
  }

  /**
   * Notifies the listeners of the state.
   */
  private void fireState() {
    stateListeners.forEach(Runnable::run);
  }

}
