package ch.heig.sipa.slyum.model.uml14;

import java.util.Collection;

/**
 * An n-ary association: a diamond joining at least three classifiers, each by a line holding its role
 * (§2.1 of AGENTS.md).
 *
 * <p>Rule: at least {@value #MIN_ENDS} ends, and a classifier is joined once at most.</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class Multi extends Association {

  /** The smallest number of ends of an n-ary association. */
  public static final int MIN_ENDS = 3;

  /**
   * Creates an n-ary association with an end without name, of multiplicity one, per classifier.
   *
   * @param id the identifier, unique in the model, positive.
   * @param entities the classifiers joined, at least {@value #MIN_ENDS}, each once.
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   * @throws ModelException with {@link ValidationError#TOO_FEW_CLASSIFIERS} if fewer than {@value #MIN_ENDS}
   *                        different classifiers are given.
   */
  public Multi(final int id, final Collection<? extends Entity> entities) {
    super(id, checked(entities).stream().map(Role::new).toList());
  }

  /**
   * Checks the classifiers of a new n-ary association.
   *
   * @param entities the classifiers.
   *
   * @return the classifiers themselves.
   *
   * @throws ModelException with {@link ValidationError#TOO_FEW_CLASSIFIERS} if fewer than {@value #MIN_ENDS}
   *                        different classifiers are given.
   */
  private static Collection<? extends Entity> checked(final Collection<? extends Entity> entities) {
    if (entities.size() < MIN_ENDS || entities.stream().distinct().count() != entities.size()) {
      throw new ModelException(ValidationError.TOO_FEW_CLASSIFIERS);
    }
    return entities;
  }

  /**
   * Joins another classifier, with an end without name, of multiplicity one.
   *
   * @param entity the classifier.
   *
   * @return the new role, or the existing one if the classifier is already joined.
   *
   * @throws ModelException with {@link ValidationError#UNKNOWN_ELEMENT} if the association is in a model that does not
   *     hold the classifier; the association is then unchanged.
   * @throws NullPointerException if the classifier is {@code null}.
   */
  public Role addEntity(final Entity entity) {
    checkKnown(entity);
    return roleOf(entity).orElseGet(() -> {
      final Role role = new Role(entity);
      attach(role);
      changed();
      return role;
    });
  }

  /**
   * Removes the end of a classifier, unless the association would join fewer than {@value #MIN_ENDS} classifiers.
   *
   * @param entity the classifier.
   *
   * @return {@code true} if the end is removed.
   *
   * @throws ModelException with {@link ValidationError#TOO_FEW_CLASSIFIERS} if the association joins
   *                        {@value #MIN_ENDS} classifiers only.
   */
  public boolean removeEntity(final Entity entity) {
    final var role = roleOf(entity);
    if (role.isEmpty()) {
      return false;
    }
    if (size() <= MIN_ENDS) {
      throw new ModelException(ValidationError.TOO_FEW_CLASSIFIERS);
    }
    detach(role.get());
    changed();
    return true;
  }

}
