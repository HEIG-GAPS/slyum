package ch.heig.sipa.slyum.model.uml14;

/**
 * An element of a class model with an identity: a classifier ({@link Entity}) or a relation ({@link Relation}). The
 * diagrams refer to the elements by their identifier, which is unique in the model and saved in the files.
 *
 * <p>Every change of an element is reported to the listeners of its model ({@link ModelListener#elementChanged}),
 * once the element belongs to a model; an element not added yet reports nothing.</p>
 *
 * <p>Not thread-safe: a model is confined to the JavaFX Application Thread, or to the thread that reads or writes
 * it.</p>
 */
@SuppressWarnings("java:S118")
public abstract sealed class UmlElement permits Entity, Relation {

  /** The identifier of the element, unique in its model. */
  private final int id;
  /** The model holding the element, or {@code null} while it is not added. */
  private ClassModel model;

  /**
   * Creates an element.
   *
   * @param id the identifier of the element, unique in its model, positive.
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   */
  UmlElement(final int id) {
    this.id = positive(id);
  }

  /**
   * Checks an identifier before the creation of an element.
   *
   * @param id the identifier.
   *
   * @return the identifier, positive.
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   */
  private static int positive(final int id) {
    if (id <= 0) {
      throw new IllegalArgumentException("The identifier of an element must be positive.");
    }
    return id;
  }

  /**
   * Returns the identifier of the element.
   *
   * @return the identifier, unique in the model.
   */
  public final int getId() {
    return id;
  }

  /**
   * Returns the model holding the element.
   *
   * @return the model, or {@code null} while the element is not added to a model.
   */
  public final ClassModel getModel() {
    return model;
  }

  /**
   * Attaches the element to its model, or detaches it.
   *
   * @param newModel the model, or {@code null} when the element is removed.
   */
  final void setModel(final ClassModel newModel) {
    this.model = newModel;
  }

  /**
   * Reports a change of the element to the listeners of its model.
   */
  final void changed() {
    if (model != null) {
      model.fireChanged(this);
    }
  }

  /**
   * Returns the name shown for the element in the tree of the project and in the messages.
   *
   * @return the name, possibly empty.
   */
  public abstract String getName();

}
