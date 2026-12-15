package ch.heig.sipa.slyum.model.uml;

import java.util.Objects;

/**
 * An element of a class model with an identity: a classifier ({@link Classifier}), a relationship
 * ({@link Relationship}) or a package ({@link UmlPackage}). The diagrams refer to the elements by their identifier,
 * which is unique in the project ({@link Identifiers}) and saved in the files.
 *
 * <p><b>Namespace</b> (UML 2.5.1, §7.4): every element is owned by a package of its model, or by the model itself
 * ({@link #getNamespace()} is then {@code null}); a package never owns itself, directly or through other
 * packages.</p>
 *
 * <p>Every change of an element is reported to the listeners of its model ({@link ModelListener#elementChanged}),
 * once the element belongs to a model; an element not added yet reports nothing.</p>
 *
 * <p>Not thread-safe: a model is confined to the JavaFX Application Thread, or to the thread that reads or writes
 * it.</p>
 */
@SuppressWarnings("java:S118")
public abstract sealed class Element permits Classifier, Relationship, UmlPackage, Constraint, GeneralizationSet,
    TemplateBinding {

  /** The identifier of the element, unique in its model. */
  private final int id;
  /** The model holding the element, or {@code null} while it is not added. */
  private UmlModel model;
  /** The package owning the element, or {@code null} when the model owns it. */
  private UmlPackage namespace;

  /**
   * Creates an element.
   *
   * @param id the identifier of the element, unique in its model, positive.
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   */
  Element(final int id) {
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
  public final UmlModel getModel() {
    return model;
  }

  /**
   * Attaches the element to its model, or detaches it.
   *
   * @param newModel the model, or {@code null} when the element is removed.
   */
  final void setModel(final UmlModel newModel) {
    this.model = newModel;
  }

  /**
   * Returns the package owning the element (UML 2.5.1, §7.4, NamedElement {@code namespace}).
   *
   * @return the package, or {@code null} when the model itself owns the element.
   */
  public final UmlPackage getNamespace() {
    return namespace;
  }

  /**
   * Moves the element into a package, or to the model itself.
   *
   * @param newNamespace the package, of the model of the element, or {@code null} for the model itself.
   *
   * @throws ModelException with {@link ValidationError#UNKNOWN_ELEMENT} if the element is in a model that does not
   *     hold the package, with {@link ValidationError#PACKAGE_CYCLE} if this element is a package that would own
   *     itself, directly or through other packages.
   */
  public final void setNamespace(final UmlPackage newNamespace) {
    if (newNamespace != null) {
      checkKnown(newNamespace);
      if (this instanceof UmlPackage owner && newNamespace.isWithin(owner)) {
        throw new ModelException(ValidationError.PACKAGE_CYCLE);
      }
    }
    namespace = newNamespace;
    changed();
  }

  /**
   * Checks that an element referred to by this one is in the model of this one, as {@link UmlModel#add} does: an
   * element not yet added to a model may refer to any element.
   *
   * @param other the element referred to.
   *
   * @throws ModelException with {@link ValidationError#UNKNOWN_ELEMENT} if this element is in a model that does not
   *     hold the other one.
   * @throws NullPointerException if the other element is {@code null}.
   */
  final void checkKnown(final Element other) {
    Objects.requireNonNull(other, "element");
    if (model != null && !model.contains(other)) {
      throw new ModelException(ValidationError.UNKNOWN_ELEMENT);
    }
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
