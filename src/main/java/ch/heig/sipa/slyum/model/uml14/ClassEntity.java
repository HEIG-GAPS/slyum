package ch.heig.sipa.slyum.model.uml14;

/**
 * A class: a rectangle with its name, its attributes and its operations (§2.1 of AGENTS.md).
 *
 * <p>Not thread-safe, as its model.</p>
 */
public sealed class ClassEntity extends SimpleEntity permits AssociationClass {

  /**
   * Creates a public, concrete class without member.
   *
   * @param id the identifier, unique in the model, positive.
   * @param name the name, valid ({@link Names}).
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   */
  public ClassEntity(final int id, final String name) {
    super(id, name);
  }

  /**
   * Returns no stereotype: a class shows its name only.
   *
   * @return an empty text.
   */
  @Override
  public String getStereotype() {
    return "";
  }

  /**
   * Returns a copy of this class, with copies of its members.
   *
   * @param newId the identifier of the copy, positive.
   *
   * @return the copy, a class.
   */
  @Override
  public ClassEntity copy(final int newId) {
    return copyInto(new ClassEntity(newId, getName()));
  }

}
