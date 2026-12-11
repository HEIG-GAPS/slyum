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
public abstract sealed class SimpleEntity extends Entity permits ClassEntity, InterfaceEntity {

  /** The visibility of the classifier. */
  private Visibility visibility = Visibility.PUBLIC;
  /** {@code true} for an abstract classifier. */
  private boolean isAbstract;
  /** The attributes, in order. */
  private final List<Attribute> attributes = new ArrayList<>();
  /** The operations, in order. */
  private final List<Method> methods = new ArrayList<>();

  /**
   * Creates a public, concrete classifier without member.
   *
   * @param id the identifier, unique in the model, positive.
   * @param name the name, valid ({@link Names}).
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   */
  SimpleEntity(final int id, final String name) {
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
      methods.forEach(method -> method.forceAbstract(false));
    }
    changed();
  }

  /**
   * Tells whether an operation of the classifier is abstract.
   *
   * @return {@code true} if at least one operation is abstract.
   */
  public final boolean hasAbstractMethods() {
    return methods.stream().anyMatch(Method::isAbstract);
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
  public final List<Attribute> getAttributes() {
    return List.copyOf(attributes);
  }

  /**
   * Returns the operations.
   *
   * @return the operations, in order, unmodifiable.
   */
  public final List<Method> getMethods() {
    return List.copyOf(methods);
  }

  /**
   * Returns the attributes then the operations.
   *
   * @return the members, in order, unmodifiable.
   */
  @Override
  public final List<Member> getMembers() {
    final List<Member> members = new ArrayList<>(attributes);
    members.addAll(methods);
    return List.copyOf(members);
  }

  /**
   * Adds an attribute at the end.
   *
   * @param attribute the attribute, not attached to a classifier.
   *
   * @throws IllegalArgumentException if the attribute belongs to a classifier.
   */
  public final void addAttribute(final Attribute attribute) {
    addAttribute(attribute, attributes.size());
  }

  /**
   * Adds an attribute at a position.
   *
   * @param attribute the attribute, not attached to a classifier.
   * @param index the position, from 0 to the number of attributes.
   *
   * @throws IllegalArgumentException if the attribute belongs to a classifier.
   * @throws IndexOutOfBoundsException if the position is outside the list.
   */
  public void addAttribute(final Attribute attribute, final int index) {
    checkFree(attribute);
    attributes.add(index, attribute);
    adopt(attribute);
    changed();
  }

  /**
   * Removes an attribute.
   *
   * @param attribute the attribute.
   *
   * @return {@code true} if the attribute belonged to this classifier and is removed.
   */
  public final boolean removeAttribute(final Attribute attribute) {
    if (!attributes.remove(attribute)) {
      return false;
    }
    attribute.setOwner(null);
    changed();
    return true;
  }

  /**
   * Moves an attribute by an offset in the list, bounded by its ends.
   *
   * @param attribute the attribute.
   * @param offset the offset, negative to move it up.
   */
  public final void moveAttribute(final Attribute attribute, final int offset) {
    if (move(attributes, attribute, offset)) {
      changed();
    }
  }

  /**
   * Adds an operation at the end.
   *
   * @param method the operation, not attached to a classifier.
   *
   * @throws IllegalArgumentException if the operation belongs to a classifier.
   * @throws ModelException with {@link ValidationError#ABSTRACT_METHOD_IN_CONCRETE_CLASS} if the operation is abstract
   *                        and the classifier is not.
   */
  public final void addMethod(final Method method) {
    addMethod(method, methods.size());
  }

  /**
   * Adds an operation at a position.
   *
   * @param method the operation, not attached to a classifier.
   * @param index the position, from 0 to the number of operations.
   *
   * @throws IllegalArgumentException if the operation belongs to a classifier.
   * @throws ModelException with {@link ValidationError#ABSTRACT_METHOD_IN_CONCRETE_CLASS} if the operation is abstract
   *                        and the classifier is not.
   * @throws IndexOutOfBoundsException if the position is outside the list.
   */
  public void addMethod(final Method method, final int index) {
    checkFree(method);
    if (method.isAbstract() && !isAbstract) {
      throw new ModelException(ValidationError.ABSTRACT_METHOD_IN_CONCRETE_CLASS);
    }
    methods.add(index, method);
    adopt(method);
    changed();
  }

  /**
   * Removes an operation.
   *
   * @param method the operation.
   *
   * @return {@code true} if the operation belonged to this classifier and is removed.
   */
  public final boolean removeMethod(final Method method) {
    if (!methods.remove(method)) {
      return false;
    }
    method.setOwner(null);
    changed();
    return true;
  }

  /**
   * Moves an operation by an offset in the list, bounded by its ends.
   *
   * @param method the operation.
   * @param offset the offset, negative to move it up.
   */
  public final void moveMethod(final Method method, final int offset) {
    if (move(methods, method, offset)) {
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
  final <T extends SimpleEntity> T copyInto(final T copy) {
    copy.setVisibility(visibility);
    copy.setAbstract(isAbstract);
    attributes.forEach(attribute -> copy.addAttribute(attribute.copy()));
    methods.forEach(method -> copy.addMethod(method.copy()));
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
