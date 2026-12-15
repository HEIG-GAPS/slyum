package ch.heig.sipa.slyum.model.uml;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * An association: a binary association between two classifiers, or an n-ary association joining several classifiers
 * through a diamond (§2.2 of AGENTS.md). It has a name and one {@link Property} per end.
 *
 * <p>Not thread-safe, as its model.</p>
 */
@SuppressWarnings("java:S118")
public abstract sealed class Association extends Relationship permits Binary, Multi {

  /** The ends, in order. */
  private final List<Property> roles = new ArrayList<>();
  /** The name, possibly empty. */
  private String name = "";

  /**
   * Creates an association with its ends.
   *
   * @param id the identifier, unique in the model, positive.
   * @param ends the roles of the ends, in order, not attached to an association.
   *
   * @throws IllegalArgumentException if the identifier is not positive, or a role belongs to an association.
   */
  Association(final int id, final List<Property> ends) {
    super(id);
    ends.forEach(this::attach);
  }

  /**
   * Returns the name.
   *
   * @return the name, empty if the association has none.
   */
  @Override
  public final String getName() {
    return name;
  }

  /**
   * Changes the name; unlike the other names, the name of an association is free text (it may hold spaces).
   *
   * @param newName the name, empty for none.
   *
   * @throws NullPointerException if the name is {@code null}.
   */
  public final void setName(final String newName) {
    name = Objects.requireNonNull(newName, "name").strip();
    changed();
  }

  /**
   * Returns the ends.
   *
   * @return the roles, in order, unmodifiable.
   */
  public final List<Property> getMemberEnds() {
    return List.copyOf(roles);
  }

  /**
   * Returns the role of a classifier.
   *
   * @param classifier the classifier.
   *
   * @return its first role in this association, or nothing if it is not an end.
   */
  public final Optional<Property> memberEndOf(final Classifier classifier) {
    return roles.stream().filter(role -> role.getEndType() == classifier).findFirst();
  }

  /**
   * Returns the classifier of the first end.
   *
   * @return the source.
   */
  @Override
  public final Classifier getSource() {
    return roles.getFirst().getEndType();
  }

  /**
   * Returns the classifier of the last end.
   *
   * @return the target.
   */
  @Override
  public final Classifier getTarget() {
    return roles.getLast().getEndType();
  }

  /**
   * Returns the classifiers of every end.
   *
   * @return the classifiers, in order, unmodifiable.
   */
  @Override
  public final List<Classifier> getClassifiers() {
    return roles.stream().map(Property::getEndType).toList();
  }

  /**
   * Attaches a role at the end of the list.
   *
   * @param role the role, not attached to an association.
   *
   * @throws IllegalArgumentException if the role belongs to an association.
   */
  final void attach(final Property role) {
    if (role.getAssociation() != null) {
      throw new IllegalArgumentException("The role already belongs to an association.");
    }
    role.setAssociation(this);
    roles.add(role);
  }

  /**
   * Detaches a role.
   *
   * @param role the role.
   *
   * @return {@code true} if the role belonged to this association and is detached.
   */
  final boolean detach(final Property role) {
    if (!roles.remove(role)) {
      return false;
    }
    role.setAssociation(null);
    return true;
  }

  /**
   * Returns the number of ends.
   *
   * @return the number of roles.
   */
  final int size() {
    return roles.size();
  }

  /**
   * Replaces a classifier at the ends of this association, role by role, without check.
   *
   * @param classifier the classifier replaced.
   * @param replacement the classifier that replaces it.
   */
  @Override
  final void replaceClassifier(final Classifier classifier, final SimpleClassifier replacement) {
    getMemberEnds().stream().filter(end -> end.getEndType() == classifier)
                   .forEach(end -> end.replaceEndType(replacement));
  }
}
