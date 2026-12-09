package ch.heig.sipa.slyum.model.uml;

import java.util.Objects;

/**
 * A generalization: a solid line with a hollow triangle towards the parent (§2.1 of AGENTS.md). Between a class and
 * an interface, it is the realization of the interface (same notation in Slyum 5.x).
 *
 * <p>Rules: an interface never inherits from a class (as Slyum 5.x); a classifier never inherits from itself, directly
 * or through other generalizations (UML 1.4, GeneralizableElement: "circular inheritance is not allowed"). The cycles
 * through other generalizations are checked by the model ({@link ClassModel#add}, and the setters once the
 * generalization is in a model).</p>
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
   *                        class, with {@link ValidationError#INHERITANCE_CYCLE} if the child is the parent.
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
   *                        class, with {@link ValidationError#INHERITANCE_CYCLE} if the child is the parent.
   * @throws NullPointerException if a classifier is {@code null}.
   */
  private static void check(final SimpleEntity child, final SimpleEntity parent) {
    Objects.requireNonNull(child, "child");
    Objects.requireNonNull(parent, "parent");
    if (child instanceof InterfaceEntity && parent instanceof ClassEntity) {
      throw new ModelException(ValidationError.INTERFACE_INHERITS_CLASS);
    }
    if (child == parent) {
      throw new ModelException(ValidationError.INHERITANCE_CYCLE);
    }
  }

  /**
   * Checks new classifiers of this generalization against its model, before they replace the current ones: both are
   * in the model, and the generalization closes no cycle with the other generalizations of the model.
   *
   * @param newChild the specialized classifier.
   * @param newParent the general classifier.
   *
   * @throws ModelException with {@link ValidationError#INTERFACE_INHERITS_CLASS} or
   *     {@link ValidationError#INHERITANCE_CYCLE} as {@link #check}, with {@link ValidationError#UNKNOWN_ELEMENT} if
   *     a classifier is not in the model, with {@link ValidationError#INHERITANCE_CYCLE} if the parent already
   *     inherits from the child through other generalizations.
   * @throws NullPointerException if a classifier is {@code null}.
   */
  private void checkInModel(final SimpleEntity newChild, final SimpleEntity newParent) {
    check(newChild, newParent);
    checkKnown(newChild);
    checkKnown(newParent);
    if (getModel() != null && getModel().inherits(newParent, newChild, this)) {
      throw new ModelException(ValidationError.INHERITANCE_CYCLE);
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
   *                        class, with {@link ValidationError#INHERITANCE_CYCLE} if the generalization would close a
   *                        cycle, with {@link ValidationError#UNKNOWN_ELEMENT} if the generalization is in a model
   *                        that does not hold the child.
   * @throws NullPointerException if the child is {@code null}.
   */
  public void setChild(final SimpleEntity newChild) {
    checkInModel(newChild, parent);
    child = newChild;
    changed();
  }

  /**
   * Changes the general classifier.
   *
   * @param newParent the parent.
   *
   * @throws ModelException with {@link ValidationError#INTERFACE_INHERITS_CLASS} if an interface would inherit from a
   *                        class, with {@link ValidationError#INHERITANCE_CYCLE} if the generalization would close a
   *                        cycle, with {@link ValidationError#UNKNOWN_ELEMENT} if the generalization is in a model
   *                        that does not hold the parent.
   * @throws NullPointerException if the parent is {@code null}.
   */
  public void setParent(final SimpleEntity newParent) {
    checkInModel(child, newParent);
    parent = newParent;
    changed();
  }

  /**
   * Reverses the generalization, as "Change orientation" of Slyum 5.x: the parent becomes the child and the child the
   * parent.
   *
   * @throws ModelException with {@link ValidationError#INTERFACE_INHERITS_CLASS} if an interface would then inherit
   *     from a class, with {@link ValidationError#INHERITANCE_CYCLE} if the reversed generalization would close a
   *     cycle; the generalization is then unchanged.
   */
  public void reverse() {
    checkInModel(parent, child);
    final SimpleEntity former = child;
    child = parent;
    parent = former;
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
