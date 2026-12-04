package ch.heig.sipa.slyum.model.uml14;

import java.util.Objects;

/**
 * A generalization: a solid line with a hollow triangle towards the parent (§2.1 of AGENTS.md). Between a class and
 * an interface, it is the realization of the interface (same notation in Slyum 5.x).
 *
 * <p>Rule (as Slyum 5.x): an interface never inherits from a class.</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class Inheritance extends Relation {

  /** The specialized classifier. */
  private SimpleEntity child;
  /** The general classifier. */
  private SimpleEntity parent;

  /**
   * Creates a generalization.
   *
   * @param id the identifier, unique in the model, positive.
   * @param child the specialized classifier.
   * @param parent the general classifier.
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   * @throws ModelException with {@link ValidationError#INTERFACE_INHERITS_CLASS} if an interface would inherit from a
   *                        class.
   * @throws NullPointerException if a classifier is {@code null}.
   */
  public Inheritance(final int id, final SimpleEntity child, final SimpleEntity parent) {
    super(id);
    check(child, parent);
    this.child = child;
    this.parent = parent;
  }

  /**
   * Checks the classifiers of a generalization.
   *
   * @param child the specialized classifier.
   * @param parent the general classifier.
   *
   * @throws ModelException with {@link ValidationError#INTERFACE_INHERITS_CLASS} if an interface would inherit from a
   *                        class.
   * @throws NullPointerException if a classifier is {@code null}.
   */
  private static void check(final SimpleEntity child, final SimpleEntity parent) {
    Objects.requireNonNull(child, "child");
    Objects.requireNonNull(parent, "parent");
    if (child instanceof InterfaceEntity && parent instanceof ClassEntity) {
      throw new ModelException(ValidationError.INTERFACE_INHERITS_CLASS);
    }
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
   * Returns the specialized classifier.
   *
   * @return the child.
   */
  public SimpleEntity getChild() {
    return child;
  }

  /**
   * Returns the general classifier.
   *
   * @return the parent.
   */
  public SimpleEntity getParent() {
    return parent;
  }

  /**
   * Changes the specialized classifier.
   *
   * @param newChild the child.
   *
   * @throws ModelException with {@link ValidationError#INTERFACE_INHERITS_CLASS} if an interface would inherit from a
   *                        class.
   */
  public void setChild(final SimpleEntity newChild) {
    check(newChild, parent);
    child = newChild;
    changed();
  }

  /**
   * Changes the general classifier.
   *
   * @param newParent the parent.
   *
   * @throws ModelException with {@link ValidationError#INTERFACE_INHERITS_CLASS} if an interface would inherit from a
   *                        class.
   */
  public void setParent(final SimpleEntity newParent) {
    check(child, newParent);
    parent = newParent;
    changed();
  }

  /**
   * Returns the child.
   *
   * @return the specialized classifier.
   */
  @Override
  public Entity getSource() {
    return getChild();
  }

  /**
   * Returns the parent.
   *
   * @return the general classifier.
   */
  @Override
  public Entity getTarget() {
    return getParent();
  }

}
