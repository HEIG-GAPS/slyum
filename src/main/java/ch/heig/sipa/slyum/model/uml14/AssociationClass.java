package ch.heig.sipa.slyum.model.uml14;

import java.util.Objects;

/**
 * An association class: a class attached to a binary association by a dashed line (§2.1 of AGENTS.md).
 *
 * <p>Rule (as Slyum 5.x): no end of its association is an association class. The association is an element of the
 * model of its own; removing it removes the association class ({@link ClassModel#remove(UmlElement)}).</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class AssociationClass extends ClassEntity {

  /** The association of the class. */
  private Binary association;

  /**
   * Creates an association class without member.
   *
   * @param id the identifier, unique in the model, positive.
   * @param name the name, valid ({@link Names}).
   * @param association the binary association of the class.
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid, or
   *                        {@link ValidationError#ASSOCIATION_CLASS_OF_ASSOCIATION_CLASS} if an end of the association
   *                        is an association class.
   */
  public AssociationClass(final int id, final String name, final Binary association) {
    super(id, name);
    this.association = check(association);
  }

  /**
   * Checks the association of an association class.
   *
   * @param association the association.
   *
   * @return the association itself.
   *
   * @throws ModelException with {@link ValidationError#ASSOCIATION_CLASS_OF_ASSOCIATION_CLASS} if an end of the
   *                        association is an association class.
   * @throws NullPointerException if the association is {@code null}.
   */
  private static Binary check(final Binary association) {
    Objects.requireNonNull(association, "association");
    if (association.getRoles().stream().anyMatch(role -> role.getEntity() instanceof AssociationClass)) {
      throw new ModelException(ValidationError.ASSOCIATION_CLASS_OF_ASSOCIATION_CLASS);
    }
    return association;
  }

  /**
   * Returns the association of the class.
   *
   * @return the binary association.
   */
  public Binary getAssociation() {
    return association;
  }

  /**
   * Attaches the class to another association.
   *
   * @param newAssociation the binary association.
   *
   * @throws ModelException with {@link ValidationError#ASSOCIATION_CLASS_OF_ASSOCIATION_CLASS} if an end of the
   *                        association is an association class.
   */
  public void setAssociation(final Binary newAssociation) {
    association = check(newAssociation);
    changed();
  }

}
