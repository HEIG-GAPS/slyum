package ch.heig.sipa.slyum.model.uml;

import java.util.List;
import java.util.Objects;

/**
 * An end of an association: the classifier at this end, the name of its role, its visibility and its multiplicity
 * (§2.2 of AGENTS.md).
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
   * @throws ModelException with {@link ValidationError#UNKNOWN_ELEMENT} if the association is in a model that does not
   *     hold the classifier, with {@link ValidationError#DUPLICATE_ELEMENT} if the association is a
   *     multi-association of which the classifier is already another end, with
   *     {@link ValidationError#ASSOCIATION_CLASS_CYCLE} if an association class of the association would be reached
   *     from the classifier ({@link AssociationClass#reaches}), with
   *     {@link ValidationError#ASSOCIATION_CLASS_SPECIALIZED_END} if the classifier specializes an association class
   *     of the association; the role is then unchanged.
   * @throws NullPointerException if the classifier is {@code null}.
   */
  public void setEntity(final Entity newEntity) {
    Objects.requireNonNull(newEntity, "entity");
    if (association != null) {
      check(association, newEntity);
    }
    entity = newEntity;
    changed();
  }

  /**
   * Checks a new classifier of this end against its association and the model of the association.
   *
   * @param owner the association of this role.
   * @param newEntity the classifier.
   *
   * @throws ModelException as {@link #setEntity}.
   */
  private void check(final Association owner, final Entity newEntity) {
    owner.checkKnown(newEntity);
    if (owner instanceof Multi && owner.roleOf(newEntity).filter(role -> role != this).isPresent()) {
      throw new ModelException(ValidationError.DUPLICATE_ELEMENT);
    }
    final ClassModel model = owner.getModel();
    if (model == null) {
      return;
    }
    final List<AssociationClass> classes = model.elementsOf(AssociationClass.class).stream()
        .filter(associationClass -> associationClass.getAssociation() == owner).toList();
    if (classes.stream().anyMatch(associationClass -> AssociationClass.reaches(newEntity, associationClass))) {
      throw new ModelException(ValidationError.ASSOCIATION_CLASS_CYCLE);
    }
    if (classes.stream().anyMatch(associationClass -> model.specializes(newEntity, associationClass))) {
      throw new ModelException(ValidationError.ASSOCIATION_CLASS_SPECIALIZED_END);
    }
  }

  /**
   * Replaces the classifier at this end without check, for the exchange of the ends of an association, whose
   * classifiers stay the same.
   *
   * @param newEntity the classifier, already an end of the association.
   */
  void replaceEntity(final Entity newEntity) {
    entity = newEntity;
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
   * @throws ModelException with {@link ValidationError#COMPOSITE_MULTIPLICITY} if this role is the whole (the first
   *                        end) of a composition and the upper bound is above one; the role is then unchanged.
   * @throws NullPointerException if the multiplicity is {@code null}.
   */
  public void setMultiplicity(final Multiplicity newMultiplicity) {
    Objects.requireNonNull(newMultiplicity, "multiplicity");
    if (association instanceof Binary binary && binary.getKind() == AggregationKind.COMPOSITION
        && binary.getFirst() == this && !Binary.wholeAllowed(newMultiplicity)) {
      throw new ModelException(ValidationError.COMPOSITE_MULTIPLICITY);
    }
    multiplicity = newMultiplicity;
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
