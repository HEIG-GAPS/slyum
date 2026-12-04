package ch.heig.sipa.slyum.model.uml14;

/**
 * Receives the changes of a class model: the diagrams, the tree of the project and the properties panel follow the
 * model through it.
 *
 * <p>The methods are called on the thread that changes the model, synchronously; they must not change the model.</p>
 */
public interface ModelListener {

  /**
   * Receives an element added to the model.
   *
   * @param element the element added.
   */
  default void elementAdded(final UmlElement element) {
  }

  /**
   * Receives an element removed from the model; the relations of a removed classifier are reported before it.
   *
   * @param element the element removed.
   */
  default void elementRemoved(final UmlElement element) {
  }

  /**
   * Receives a change of an element: of one of its values, of a member, of a role.
   *
   * @param element the element changed.
   */
  default void elementChanged(final UmlElement element) {
  }

}
