package ch.heig.sipa.slyum.model.uml;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * An association class: a class attached to a binary association by a dashed line (§2.2 of AGENTS.md).
 *
 * <p>Rules (UML 2.5.1, §11.8.2.4, AssociationClass {@code cannot_be_defined}: "An AssociationClass cannot be defined
 * between itself and something else"): an association class is never an end of its own association, directly nor
 * through the association of another association class (C, association class of A–B, may be an end of D–C whose
 * association class is E, but E may not be an end of A–B, decided by the maintainer on 2026-12-04); no end of its
 * association specializes it. The association is an element of the model of its own; removing it removes the
 * association class ({@link ClassModel#remove(UmlElement)}).</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class AssociationClass extends ClassEntity {

  /** The association of the class. */
  private Binary association;

  /**
   * Creates an association class without member; a new class cannot be an end of its association yet.
   *
   * @param id the identifier, unique in the model, positive.
   * @param name the name, valid ({@link Names}).
   * @param association the binary association of the class.
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   * @throws NullPointerException if the association is {@code null}.
   */
  public AssociationClass(final int id, final String name, final Binary association) {
    super(id, name);
    this.association = Objects.requireNonNull(association, "association");
  }

  /**
   * Tells whether a classifier, an association class or a class about to become one, is reached from a classifier:
   * the classifier is the one looked for, or it is an association class one end of whose association reaches it,
   * walked depth first, each association class visited once.
   *
   * @param from the classifier the walk starts from.
   * @param target the classifier looked for.
   *
   * @return {@code true} if the classifier is reached.
   */
  static boolean reaches(final Entity from, final Entity target) {
    final Set<AssociationClass> visited = new HashSet<>();
    final Deque<Entity> pending = new ArrayDeque<>(List.of(from));
    while (!pending.isEmpty()) {
      final Entity current = pending.pop();
      if (current == target) {
        return true;
      }
      if (current instanceof AssociationClass associationClass && visited.add(associationClass)) {
        associationClass.getAssociation().getEntities().forEach(pending::push);
      }
    }
    return false;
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
   * @throws ModelException with {@link ValidationError#ASSOCIATION_CLASS_CYCLE} if this class would be reached from
   *                        an end of the association ({@link #reaches}), with
   *                        {@link ValidationError#ASSOCIATION_CLASS_SPECIALIZED_END} if an end of the association
   *                        specializes this class, with {@link ValidationError#UNKNOWN_ELEMENT} if the class is in a
   *                        model that does not hold the association; the class is then unchanged.
   * @throws NullPointerException if the association is {@code null}.
   */
  public void setAssociation(final Binary newAssociation) {
    checkKnown(newAssociation);
    if (newAssociation.getEntities().stream().anyMatch(end -> reaches(end, this))) {
      throw new ModelException(ValidationError.ASSOCIATION_CLASS_CYCLE);
    }
    final ClassModel model = getModel();
    if (model != null && newAssociation.getEntities().stream().anyMatch(end -> model.specializes(end, this))) {
      throw new ModelException(ValidationError.ASSOCIATION_CLASS_SPECIALIZED_END);
    }
    association = newAssociation;
    changed();
  }

}
