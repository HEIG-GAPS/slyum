package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.model.project.Diagram;

import java.util.Optional;

/**
 * The part of a diagram copied last in a window (issue 127 of GitLab), pasted into the diagrams of the same project:
 * a diagram shows the elements of its project, never copies of them, so that nothing is pasted into another project.
 *
 * <p>It holds the places, colours and routes as they were when they were copied ({@link DiagramCopy#part}), by
 * identifier of their element, hence it outlives an undo, which rebuilds the project.</p>
 *
 * <p>Not thread-safe: confined to the JavaFX Application Thread.</p>
 */
public final class DiagramClipboard {

  /** The part copied, or {@code null}. */
  private Diagram part;

  /**
   * Creates an empty clipboard.
   */
  public DiagramClipboard() {
    // Nothing is copied yet.
  }

  /**
   * Keeps a part of a diagram, in place of the previous one.
   *
   * @param newPart the part, not changed afterwards.
   */
  void put(final Diagram newPart) {
    part = newPart;
  }

  /**
   * Returns the part of a diagram copied last.
   *
   * @return the part, or nothing.
   */
  Optional<Diagram> get() {
    return Optional.ofNullable(part);
  }

  /**
   * Forgets the part copied, whose identifiers mean nothing in another project.
   */
  public void clear() {
    part = null;
  }

}
