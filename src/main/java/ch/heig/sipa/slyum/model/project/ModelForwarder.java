package ch.heig.sipa.slyum.model.project;

import ch.heig.sipa.slyum.model.uml.Element;
import ch.heig.sipa.slyum.model.uml.ModelListener;

import java.util.Objects;
import java.util.function.IntConsumer;

/**
 * Forwards the changes of the models of a project to the project: an element removed is forgotten (its layouts in
 * the diagrams and the lines of the notes attached to it), every other change is reported to the listeners of the
 * project.
 *
 * <p>Immutable; its actions run on the thread that changes the models, the one of the project.</p>
 */
final class ModelForwarder implements ModelListener {

  /** Reports a change of the project to its listeners. */
  private final Runnable changed;
  /** Forgets an element removed, by its identifier, and reports the change. */
  private final IntConsumer removed;

  /**
   * Creates the forwarder of a project.
   *
   * @param changed reports a change of the project to its listeners.
   * @param removed forgets an element removed, by its identifier, and reports the change.
   *
   * @throws NullPointerException if an action is {@code null}.
   */
  ModelForwarder(final Runnable changed, final IntConsumer removed) {
    this.changed = Objects.requireNonNull(changed, "changed");
    this.removed = Objects.requireNonNull(removed, "removed");
  }

  /**
   * Reports an element added.
   *
   * @param element the element added.
   */
  @Override
  public void elementAdded(final Element element) {
    changed.run();
  }

  /**
   * Forgets an element removed.
   *
   * @param element the element removed.
   */
  @Override
  public void elementRemoved(final Element element) {
    removed.accept(element.getId());
  }

  /**
   * Reports an element changed.
   *
   * @param element the element changed.
   */
  @Override
  public void elementChanged(final Element element) {
    changed.run();
  }

  /**
   * Reports a change of a model.
   */
  @Override
  public void modelChanged() {
    changed.run();
  }

}
