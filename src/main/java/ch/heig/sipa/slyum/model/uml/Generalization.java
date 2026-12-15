package ch.heig.sipa.slyum.model.uml;

import java.util.Objects;

/**
 * A generalization: a solid line with a hollow triangle towards the parent (§2.2 of AGENTS.md). Between a class and
 * an interface, it is the realization of the interface (a dashed line with a hollow triangle, UML 2.5.1, §7.7.4).
 *
 * <p>Rules (UML 2.5.1, §9.9.4.8): a classifier specializes only a classifier of a compatible kind, an interface never
 * a class ({@code specialize_type}); a classifier never inherits from itself, directly or through other
 * generalizations ({@code no_cycles_in_generalization}); an end of the association of an association class never
 * specializes it (§11.8.2.4, {@code cannot_be_defined}). The rules involving other generalizations are checked by the
 * model ({@link UmlModel#add}, and the setters once the generalization is in a model).</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class Generalization extends Relationship implements Specialization {

  /** The specialized classifier. */
  private SimpleClassifier child;
  /** The general classifier. */
  private SimpleClassifier parent;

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
  public Generalization(final int id, final SimpleClassifier child, final SimpleClassifier parent) {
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
   *                        class, with {@link ValidationError#CLASS_INHERITS_INTERFACE} if a class would inherit from
   *                        an interface, which it realizes ({@link InterfaceRealization}), with
   *                        {@link ValidationError#GENERALIZATION_KINDS} if they are of other incompatible kinds, with
   *                        {@link ValidationError#INHERITANCE_CYCLE} if the child is the parent.
   * @throws NullPointerException if a classifier is {@code null}.
   */
  private static void check(final SimpleClassifier child, final SimpleClassifier parent) {
    Objects.requireNonNull(child, "child");
    Objects.requireNonNull(parent, "parent");
    if (child instanceof Interface && parent instanceof UmlClass) {
      throw new ModelException(ValidationError.INTERFACE_INHERITS_CLASS);
    }
    if (child instanceof UmlClass && parent instanceof Interface) {
      throw new ModelException(ValidationError.CLASS_INHERITS_INTERFACE);
    }
    if (kind(child) != kind(parent)) {
      throw new ModelException(ValidationError.GENERALIZATION_KINDS);
    }
    if (child == parent) {
      throw new ModelException(ValidationError.INHERITANCE_CYCLE);
    }
  }

  /**
   * Returns the kind of a classifier that a generalization keeps (UML 2.5.1, {@code specialize_type}): a class (an
   * association class included), an interface, a data type (a primitive type included) or a signal.
   *
   * @param classifier the classifier.
   *
   * @return the class of the kind.
   */
  private static Class<? extends SimpleClassifier> kind(final SimpleClassifier classifier) {
    return switch (classifier) {
      case UmlClass _ -> UmlClass.class;
      case Interface _ -> Interface.class;
      case DataType _ -> DataType.class;
      case Signal _ -> Signal.class;
    };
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
   *     inherits from the child through other generalizations, with
   *     {@link ValidationError#ASSOCIATION_CLASS_SPECIALIZED_END} if an end of the association of an association class
   *     would specialize it, with {@link ValidationError#GENERALIZATION_SET} if the generalization would leave the
   *     general classifier of a generalization set it belongs to.
   * @throws NullPointerException if a classifier is {@code null}.
   */
  private void checkInModel(final SimpleClassifier newChild, final SimpleClassifier newParent) {
    check(newChild, newParent);
    checkKnown(newChild);
    checkKnown(newParent);
    final UmlModel model = getModel();
    if (model == null) {
      return;
    }
    if (model.inherits(newParent, newChild, this)) {
      throw new ModelException(ValidationError.INHERITANCE_CYCLE);
    }
    if (model.specializesAssociationClass(newChild, newParent, this)) {
      throw new ModelException(ValidationError.ASSOCIATION_CLASS_SPECIALIZED_END);
    }
    if (model.elementsOf(GeneralizationSet.class).stream()
        .filter(set -> set.getGeneralizations().contains(this))
        .anyMatch(set -> set.getGeneralizations().stream()
            .anyMatch(other -> other != this && other.getGeneral() != newParent))) {
      throw new ModelException(ValidationError.GENERALIZATION_SET);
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
  public SimpleClassifier getSpecific() {
    return child;
  }

  /**
   * Returns the general classifier.
   *
   * @return the parent.
   */
  public SimpleClassifier getGeneral() {
    return parent;
  }

  /**
   * Changes the specialized classifier.
   *
   * @param newChild the child.
   *
   * @throws ModelException with {@link ValidationError#INTERFACE_INHERITS_CLASS} if an interface would inherit from a
   *                        class, with {@link ValidationError#INHERITANCE_CYCLE} if the generalization would close a
   *                        cycle, with {@link ValidationError#ASSOCIATION_CLASS_SPECIALIZED_END} if an end of the
   *                        association of an association class would specialize it, with
   *                        {@link ValidationError#UNKNOWN_ELEMENT} if the generalization is in a model
   *                        that does not hold the child.
   * @throws NullPointerException if the child is {@code null}.
   */
  public void setSpecific(final SimpleClassifier newChild) {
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
   *                        cycle, with {@link ValidationError#ASSOCIATION_CLASS_SPECIALIZED_END} if an end of the
   *                        association of an association class would specialize it, with
   *                        {@link ValidationError#UNKNOWN_ELEMENT} if the generalization is in a model
   *                        that does not hold the parent.
   * @throws NullPointerException if the parent is {@code null}.
   */
  public void setGeneral(final SimpleClassifier newParent) {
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
   *     cycle, with {@link ValidationError#ASSOCIATION_CLASS_SPECIALIZED_END} if an end of the association of an
   *     association class would then specialize it; the generalization is then unchanged.
   */
  public void reverse() {
    checkInModel(parent, child);
    final SimpleClassifier former = child;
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
  public Classifier getSource() {
    return getSpecific();
  }

  /**
   * Returns the parent.
   *
   * @return the general classifier.
   */
  @Override
  public Classifier getTarget() {
    return getGeneral();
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
