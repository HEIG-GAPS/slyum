package ch.heig.sipa.slyum.model.uml;

import java.util.Objects;

/**
 * An inner classifier: a line with a circled cross (anchor) at the end of the enclosing classifier
 * (§2.2 of AGENTS.md).
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class InnerClass extends Relation {

  /** The inner classifier. */
  private Entity child;
  /** The enclosing classifier. */
  private Entity parent;

  /**
   * Creates an inner classifier.
   *
   * @param id the identifier, unique in the model, positive.
   * @param child the inner classifier.
   * @param parent the enclosing classifier.
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   * @throws NullPointerException if a classifier is {@code null}.
   */
  public InnerClass(final int id, final Entity child, final Entity parent) {
    super(id);
    this.child = Objects.requireNonNull(child, "child");
    this.parent = Objects.requireNonNull(parent, "parent");
  }

  /**
   * Returns the name shown in the tree of the project.
   *
   * @return {@code child - parent}, as in Slyum 5.x.
   */
  @Override
  public String getName() {
    return child.getName() + " - " + parent.getName();
  }

  /**
   * Returns the inner classifier.
   *
   * @return the child.
   */
  public Entity getChild() {
    return child;
  }

  /**
   * Returns the enclosing classifier.
   *
   * @return the parent.
   */
  public Entity getParent() {
    return parent;
  }

  /**
   * Changes the inner classifier.
   *
   * @param newChild the child.
   *
   * @throws ModelException with {@link ValidationError#UNKNOWN_ELEMENT} if the relation is in a model that does not
   *     hold the classifier; the relation is then unchanged.
   * @throws NullPointerException if the classifier is {@code null}.
   */
  public void setChild(final Entity newChild) {
    checkKnown(newChild);
    child = newChild;
    changed();
  }

  /**
   * Changes the enclosing classifier.
   *
   * @param newParent the parent.
   *
   * @throws ModelException with {@link ValidationError#UNKNOWN_ELEMENT} if the relation is in a model that does not
   *     hold the classifier; the relation is then unchanged.
   * @throws NullPointerException if the classifier is {@code null}.
   */
  public void setParent(final Entity newParent) {
    checkKnown(newParent);
    parent = newParent;
    changed();
  }

  /**
   * Returns the inner classifier.
   *
   * @return the child.
   */
  @Override
  public Entity getSource() {
    return getChild();
  }

  /**
   * Returns the enclosing classifier.
   *
   * @return the parent.
   */
  @Override
  public Entity getTarget() {
    return getParent();
  }

  /**
   * Reverses the relation, as "Change orientation" of Slyum 5.x: the enclosing classifier becomes the inner one and
   * the inner one the enclosing one.
   */
  public void reverse() {
    final Entity former = child;
    child = parent;
    parent = former;
    changed();
  }

  /**
   * Replaces the child or the parent of this relation, without check.
   *
   * @param entity the classifier replaced.
   * @param replacement the classifier that replaces it.
   */
  @Override
  void replaceEntity(final Entity entity, final SimpleEntity replacement) {
    if (child == entity) {
      child = replacement;
    }
    if (parent == entity) {
      parent = replacement;
    }
  }
}
