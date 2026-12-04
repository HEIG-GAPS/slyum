package ch.heig.sipa.slyum.model.uml14;

import java.util.Objects;

/**
 * An end of an association: the classifier at this end, the name of its role, its visibility and its multiplicity
 * (§2.1 of AGENTS.md).
 *
 * <p>The changes of a role are reported as changes of its association.</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class Role {

  /** The association of the role, set when the role is added to it. */
  private Association association;
  /** The classifier at this end. */
  private Entity entity;
  /** The name of the role, possibly empty. */
  private String name = "";
  /** The visibility of the role; private by default, as in Slyum 5.x. */
  private Visibility visibility = Visibility.PRIVATE;
  /** The multiplicity; one by default. */
  private Multiplicity multiplicity = Multiplicity.ONE;

  /**
   * Creates an end without name, of multiplicity one.
   *
   * @param entity the classifier at this end.
   *
   * @throws NullPointerException if the classifier is {@code null}.
   */
  public Role(final Entity entity) {
    this.entity = Objects.requireNonNull(entity, "entity");
  }

  /**
   * Returns the association of the role.
   *
   * @return the association, or {@code null} before the role is added to it.
   */
  public Association getAssociation() {
    return association;
  }

  /**
   * Attaches the role to its association.
   *
   * @param newAssociation the association.
   */
  void setAssociation(final Association newAssociation) {
    association = newAssociation;
  }

  /**
   * Returns the classifier at this end.
   *
   * @return the classifier.
   */
  public Entity getEntity() {
    return entity;
  }

  /**
   * Changes the classifier at this end.
   *
   * @param newEntity the classifier.
   *
   * @throws NullPointerException if the classifier is {@code null}.
   */
  public void setEntity(final Entity newEntity) {
    entity = Objects.requireNonNull(newEntity, "entity");
    changed();
  }

  /**
   * Returns the name of the role.
   *
   * @return the name, empty if the role has none.
   */
  public String getName() {
    return name;
  }

  /**
   * Changes the name of the role.
   *
   * @param newName the name: empty for none, otherwise valid ({@link Names}).
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not empty and not valid.
   */
  public void setName(final String newName) {
    name = newName.isEmpty() ? "" : Names.check(newName);
    changed();
  }

  /**
   * Returns the visibility of the role.
   *
   * @return the visibility.
   */
  public Visibility getVisibility() {
    return visibility;
  }

  /**
   * Changes the visibility of the role.
   *
   * @param newVisibility the visibility.
   *
   * @throws NullPointerException if the visibility is {@code null}.
   */
  public void setVisibility(final Visibility newVisibility) {
    visibility = Objects.requireNonNull(newVisibility, "visibility");
    changed();
  }

  /**
   * Returns the multiplicity.
   *
   * @return the multiplicity.
   */
  public Multiplicity getMultiplicity() {
    return multiplicity;
  }

  /**
   * Changes the multiplicity.
   *
   * @param newMultiplicity the multiplicity.
   *
   * @throws NullPointerException if the multiplicity is {@code null}.
   */
  public void setMultiplicity(final Multiplicity newMultiplicity) {
    multiplicity = Objects.requireNonNull(newMultiplicity, "multiplicity");
    changed();
  }

  /**
   * Returns the name of the role in the notation, as Slyum 5.x shows it.
   *
   * @return the visibility symbol followed by the name, e.g. {@code -owner}, or an empty text without name.
   */
  public String toText() {
    return name.isEmpty() ? "" : (visibility.symbol() + name);
  }

  /**
   * Reports a change of the role as a change of its association.
   */
  private void changed() {
    if (association != null) {
      association.changed();
    }
  }

}
