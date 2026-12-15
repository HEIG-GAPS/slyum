package ch.heig.sipa.slyum.model.uml;

import java.util.Objects;

/**
 * The nesting of a classifier in a class or an interface (UML 2.5.1, §9.2, Class and Interface
 * {@code nestedClassifier}): the line with a circled plus (⊕) at the end of the enclosing classifier, the notation of
 * the members of a namespace that a tool may use for the nested classifiers (§7.4.4, §2.2 of AGENTS.md).
 *
 * <p>UML 2.5.1 has no metaclass for this line: the nested classifier is owned by its class. The line is an element of
 * its own (decided by the maintainer on 2026-12-11) so that the diagrams keep its route, and it gives the ownership
 * ({@link UmlModel#nestingOf}); the model keeps the ownership a tree: a classifier is nested in one class or interface
 * only ({@link ValidationError#NESTING_OWNER}), and never in itself, directly or through other classifiers
 * ({@link ValidationError#NESTING_CYCLE}). These rules involve the other nestings, so the model checks them
 * ({@link UmlModel#add}, and the setters once the nesting is in a model).</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class Nesting extends Relationship {

  /** The inner classifier. */
  private Classifier child;
  /** The enclosing classifier. */
  private Classifier parent;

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
  public Nesting(final int id, final Classifier child, final Classifier parent) {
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
  public Classifier getNestedClassifier() {
    return child;
  }

  /**
   * Returns the enclosing classifier.
   *
   * @return the parent.
   */
  public Classifier getNestingClassifier() {
    return parent;
  }

  /**
   * Changes the inner classifier.
   *
   * @param newChild the child.
   *
   * @throws ModelException with {@link ValidationError#UNKNOWN_ELEMENT} if the relation is in a model that does not
   *     hold the classifier, or as {@link UmlModel#checkNesting}; the relation is then unchanged.
   * @throws NullPointerException if the classifier is {@code null}.
   */
  public void setNestedClassifier(final Classifier newChild) {
    checkInModel(newChild, parent);
    child = newChild;
    changed();
  }

  /**
   * Changes the enclosing classifier.
   *
   * @param newParent the parent.
   *
   * @throws ModelException with {@link ValidationError#UNKNOWN_ELEMENT} if the relation is in a model that does not
   *     hold the classifier, or as {@link UmlModel#checkNesting}; the relation is then unchanged.
   * @throws NullPointerException if the classifier is {@code null}.
   */
  public void setNestingClassifier(final Classifier newParent) {
    checkInModel(child, newParent);
    parent = newParent;
    changed();
  }

  /**
   * Checks new classifiers of this nesting: both in the model of the nesting, and the rules of the ownership.
   *
   * @param nested the nested classifier.
   * @param nesting the enclosing classifier.
   *
   * @throws ModelException with {@link ValidationError#UNKNOWN_ELEMENT} if a classifier is not in the model, or as
   *     {@link UmlModel#checkNesting}.
   * @throws NullPointerException if a classifier is {@code null}.
   */
  private void checkInModel(final Classifier nested, final Classifier nesting) {
    checkKnown(nested);
    checkKnown(nesting);
    final UmlModel model = getModel();
    if (model != null) {
      model.checkNesting(nested, nesting, this);
    }
  }

  /**
   * Returns the inner classifier.
   *
   * @return the child.
   */
  @Override
  public Classifier getSource() {
    return getNestedClassifier();
  }

  /**
   * Returns the enclosing classifier.
   *
   * @return the parent.
   */
  @Override
  public Classifier getTarget() {
    return getNestingClassifier();
  }

  /**
   * Reverses the relation, as "Change orientation" of Slyum 5.x: the enclosing classifier becomes the inner one and
   * the inner one the enclosing one.
   *
   * @throws ModelException as {@link UmlModel#checkNesting} if the nesting is in a model and the exchanged classifiers
   *     break its rules; the relation is then unchanged.
   */
  public void reverse() {
    checkInModel(parent, child);
    final Classifier former = child;
    child = parent;
    parent = former;
    changed();
  }

  /**
   * Replaces the child or the parent of this relation, without check.
   *
   * @param classifier the classifier replaced.
   * @param replacement the classifier that replaces it.
   */
  @Override
  void replaceClassifier(final Classifier classifier, final SimpleClassifier replacement) {
    if (child == classifier) {
      child = replacement;
    }
    if (parent == classifier) {
      parent = replacement;
    }
  }
}
