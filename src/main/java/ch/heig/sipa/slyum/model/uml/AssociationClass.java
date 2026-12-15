package ch.heig.sipa.slyum.model.uml;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * An association class (UML 2.5.1, §11.5.4): one element, both a class and its binary association, with one name;
 * the class is attached by a dashed line to the line of its association (decided by the maintainer on 2026-12-11).
 * Its association ({@link #getAssociation()}) has its identifier and belongs to it: it is not an element of the model
 * of its own, and removing the association class removes both.
 *
 * <p>Rules (UML 2.5.1, §11.8.2.4, AssociationClass {@code cannot_be_defined}: "An AssociationClass cannot be defined
 * between itself and something else"): an association class is never an end of its own association, directly nor
 * through the association of another association class (C, association class of A–B, may be an end of D–C whose
 * association class is E, but E may not be an end of A–B, decided by the maintainer on 2026-12-04); no end of its
 * association specializes it. Removing an end of its association removes the association class
 * ({@link UmlModel#remove(Element)}).</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class AssociationClass extends UmlClass {

  /** The association of the class, of the same identifier. */
  private final Binary association;

  /**
   * Creates an association class without member, its association a plain association between two classifiers; a new
   * class cannot be an end of its association.
   *
   * @param id the identifier, unique in the project, positive, also the one of its association.
   * @param name the name, valid ({@link Names}), the name of the class and of its association.
   * @param first the classifier at the first end of the association.
   * @param second the classifier at the second end.
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   * @throws NullPointerException if a classifier is {@code null}.
   */
  public AssociationClass(final int id, final String name, final Classifier first, final Classifier second) {
    super(id, name);
    this.association = new Binary(id, AggregationKind.NONE, first, second);
  }

  /**
   * Creates an association class whose association takes the ends of a binary association, copied: their classifiers,
   * names, visibilities, multiplicities, aggregations, navigabilities and qualifiers.
   *
   * @param id the identifier, also the one of its association.
   * @param name the name, valid ({@link Names}).
   * @param ends the binary association whose ends are copied.
   */
  AssociationClass(final int id, final String name, final Binary ends) {
    super(id, name);
    this.association = new Binary(id, ends.getFirst().copy(), ends.getSecond().copy());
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
  static boolean reaches(final Classifier from, final Classifier target) {
    final Set<AssociationClass> visited = new HashSet<>();
    final Deque<Classifier> pending = new ArrayDeque<>(List.of(from));
    while (!pending.isEmpty()) {
      final Classifier current = pending.pop();
      if (current == target) {
        return true;
      }
      if (current instanceof AssociationClass associationClass && visited.add(associationClass)) {
        associationClass.getAssociation().getClassifiers().forEach(pending::push);
      }
    }
    return false;
  }

  /**
   * Returns the association of the class: its ends, its kind and its navigability; its name is the one of the
   * class.
   *
   * @return the binary association, of the identifier of the class.
   */
  public Binary getAssociation() {
    return association;
  }

}
