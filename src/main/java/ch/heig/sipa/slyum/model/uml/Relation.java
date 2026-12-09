package ch.heig.sipa.slyum.model.uml;

import java.util.List;

/**
 * A relation of a class diagram between classifiers: an association, a generalization, an inner class or a
 * dependency (§2.1 of AGENTS.md).
 *
 * <p>Every relation has a source and a target (for an n-ary association, its first and last ends) and the list of the
 * classifiers it joins, which must belong to the same model as the relation.</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
@SuppressWarnings("java:S118")
public abstract sealed class Relation extends UmlElement permits Association, Inheritance, InnerClass, Dependency {

  /**
   * Creates a relation.
   *
   * @param id the identifier, unique in the model, positive.
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   */
  Relation(final int id) {
    super(id);
  }

  /**
   * Returns the source of the relation.
   *
   * @return the source: the first end, the child, or the client.
   */
  public abstract Entity getSource();

  /**
   * Returns the target of the relation.
   *
   * @return the target: the last end, the parent, or the supplier.
   */
  public abstract Entity getTarget();

  /**
   * Returns the classifiers joined by the relation.
   *
   * @return the classifiers, in order, unmodifiable.
   */
  public List<Entity> getEntities() {
    return List.of(getSource(), getTarget());
  }

  /**
   * Tells whether the relation joins a classifier.
   *
   * @param entity the classifier.
   *
   * @return {@code true} if the classifier is one of the ends.
   */
  public final boolean involves(final Entity entity) {
    return getEntities().contains(entity);
  }

  /**
   * Replaces a classifier at the ends of this relation by another one with the same relations, without check, when a
   * class becomes an association class ({@link ClassModel#attach}).
   *
   * @param entity the classifier replaced, an end of this relation.
   * @param replacement the classifier that replaces it, in the model.
   */
  abstract void replaceEntity(Entity entity, SimpleEntity replacement);
}
