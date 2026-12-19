package ch.heig.sipa.slyum.model.uml;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A classifier with attributes and operations: a class, an association class or an interface.
 *
 * <p>Rules: only an abstract classifier holds abstract operations; making it concrete makes its operations concrete
 * (the user interface asks first, as Slyum 5.x did).</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
@SuppressWarnings("java:S118")
public abstract sealed class SimpleClassifier extends Classifier permits UmlClass, Interface, DataType, Signal {

  /** The visibility of the classifier. */
  private Visibility visibility = Visibility.PUBLIC;
  /** {@code true} for an abstract classifier. */
  private boolean isAbstract;
  /** The attributes, in order. */
  private final List<Property> properties = new ArrayList<>();
  /** The operations, in order. */
  private final List<Operation> operations = new ArrayList<>();

  /**
   * Creates a public, concrete classifier without member.
   *
   * @param id the identifier, unique in the model, positive.
   * @param name the name, valid ({@link Names}).
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   */
  SimpleClassifier(final int id, final String name) {
    super(id, name);
  }

  /**
   * Returns the visibility.
   *
   * @return the visibility.
   */
  public final Visibility getVisibility() {
    return visibility;
  }

  /**
   * Changes the visibility.
   *
   * @param newVisibility the visibility.
   *
   * @throws NullPointerException if the visibility is {@code null}.
   */
  public final void setVisibility(final Visibility newVisibility) {
    visibility = Objects.requireNonNull(newVisibility, "visibility");
    changed();
  }

  /**
   * Tells whether the classifier is abstract.
   *
   * @return {@code true} for an abstract classifier.
   */
  public final boolean isAbstract() {
    return isAbstract;
  }

  /**
   * Changes whether the classifier is abstract; a concrete classifier gets concrete operations.
   *
   * @param newAbstract {@code true} for an abstract classifier.
   */
  public void setAbstract(final boolean newAbstract) {
    isAbstract = newAbstract;
    if (!newAbstract) {
      operations.forEach(method -> method.forceAbstract(false));
    }
    changed();
  }

  /**
   * Tells whether an operation of the classifier is abstract.
   *
   * @return {@code true} if at least one operation is abstract.
   */
  public final boolean hasAbstractOperations() {
    return operations.stream().anyMatch(Operation::isAbstract);
  }

  /**
   * Returns the name in italics: the name of an abstract class (UML 2.5.1, §9.2.4).
   *
   * @return {@code true} if the classifier is abstract.
   */
  @Override
  public boolean isNameItalic() {
    return isAbstract();
  }

  /**
   * Returns the attributes.
   *
   * @return the attributes, in order, unmodifiable.
   */
  public final List<Property> getAttributes() {
    return List.copyOf(properties);
  }

  /**
   * Returns the operations.
   *
   * @return the operations, in order, unmodifiable.
   */
  public final List<Operation> getOperations() {
    return List.copyOf(operations);
  }

  /**
   * Returns the attributes, the operations, then the other members of the classifier ({@link #otherMembers()}): the
   * order of their compartments in the diagram.
   *
   * @return the members, in order, unmodifiable.
   */
  @Override
  public final List<Member> getMembers() {
    final List<Member> members = new ArrayList<>(properties);
    members.addAll(operations);
    members.addAll(otherMembers());
    return List.copyOf(members);
  }

  /**
   * Returns the members of the classifier shown below its operations: none, but the receptions of a class.
   *
   * @return the members, in order.
   */
  List<Member> otherMembers() {
    return List.of();
  }

  /**
   * Adds an attribute at the end.
   *
   * @param property the attribute, not attached to a classifier.
   *
   * @throws IllegalArgumentException if the attribute belongs to a classifier.
   */
  public final void addAttribute(final Property property) {
    addAttribute(property, properties.size());
  }

  /**
   * Adds an attribute at a position.
   *
   * @param property the attribute, not attached to a classifier.
   * @param index the position, from 0 to the number of attributes.
   *
   * @throws IllegalArgumentException if the attribute belongs to a classifier.
   * @throws IndexOutOfBoundsException if the position is outside the list.
   */
  public void addAttribute(final Property property, final int index) {
    checkFree(property);
    properties.add(index, property);
    adopt(property);
    changed();
  }

  /**
   * Removes an attribute.
   *
   * @param property the attribute.
   *
   * @return {@code true} if the attribute belonged to this classifier and is removed.
   */
  public final boolean removeAttribute(final Property property) {
    if (!properties.remove(property)) {
      return false;
    }
    property.setOwner(null);
    changed();
    return true;
  }

  /**
   * Moves an attribute by an offset in the list, bounded by its ends.
   *
   * @param property the attribute.
   * @param offset the offset, negative to move it up.
   */
  public final void moveAttribute(final Property property, final int offset) {
    if (move(properties, property, offset)) {
      changed();
    }
  }

  /**
   * Adds an operation at the end.
   *
   * @param operation the operation, not attached to a classifier.
   *
   * @throws IllegalArgumentException if the operation belongs to a classifier.
   * @throws ModelException with {@link ValidationError#ABSTRACT_METHOD_IN_CONCRETE_CLASS} if the operation is abstract
   *                        and the classifier is not.
   */
  public final void addOperation(final Operation operation) {
    addOperation(operation, operations.size());
  }

  /**
   * Adds an operation at a position.
   *
   * @param operation the operation, not attached to a classifier.
   * @param index the position, from 0 to the number of operations.
   *
   * @throws IllegalArgumentException if the operation belongs to a classifier.
   * @throws ModelException with {@link ValidationError#ABSTRACT_METHOD_IN_CONCRETE_CLASS} if the operation is abstract
   *                        and the classifier is not.
   * @throws IndexOutOfBoundsException if the position is outside the list.
   */
  public void addOperation(final Operation operation, final int index) {
    checkFree(operation);
    if (operation.isAbstract() && !isAbstract) {
      throw new ModelException(ValidationError.ABSTRACT_METHOD_IN_CONCRETE_CLASS);
    }
    operations.add(index, operation);
    adopt(operation);
    changed();
  }

  /**
   * Removes an operation.
   *
   * @param operation the operation.
   *
   * @return {@code true} if the operation belonged to this classifier and is removed.
   */
  public final boolean removeOperation(final Operation operation) {
    if (!operations.remove(operation)) {
      return false;
    }
    operation.setOwner(null);
    changed();
    return true;
  }

  /**
   * Moves an operation by an offset in the list, bounded by its ends.
   *
   * @param operation the operation.
   * @param offset the offset, negative to move it up.
   */
  public final void moveOperation(final Operation operation, final int offset) {
    if (move(operations, operation, offset)) {
      changed();
    }
  }

  /**
   * Copies the visibility, the abstract state and copies of the members of this classifier into another one.
   *
   * @param copy the copy, without member.
   * @param <T> the kind of the copy.
   *
   * @return the copy.
   */
  final <T extends SimpleClassifier> T copyInto(final T copy) {
    copy.setVisibility(visibility);
    copy.setAbstract(isAbstract);
    copy.setTemplateParameters(getTemplateParameters());
    properties.forEach(attribute -> copy.addAttribute(attribute.copy()));
    operations.forEach(method -> copy.addOperation(method.copy()));
    return copy;
  }

  /**
   * Checks that a member belongs to no classifier.
   *
   * @param member the member.
   *
   * @throws IllegalArgumentException if the member belongs to a classifier.
   */
  static void checkFree(final Member member) {
    if (member.getOwner() != null) {
      throw new IllegalArgumentException("The member already belongs to a classifier.");
    }
  }

  /**
   * Moves an element of a list by an offset, bounded by the ends of the list.
   *
   * @param list the list.
   * @param element the element.
   * @param offset the offset.
   * @param <T> the type of the elements.
   *
   * @return {@code true} if the element is in the list and moved.
   */
  static <T> boolean move(final List<T> list, final T element, final int offset) {
    final int index = list.indexOf(element);
    if (index < 0) {
      return false;
    }
    final int target = Math.clamp((long) index + offset, 0, list.size() - 1);
    if (target == index) {
      return false;
    }
    list.remove(index);
    list.add(target, element);
    return true;
  }

}
