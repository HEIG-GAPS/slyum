package ch.heig.sipa.slyum.model.uml;

import java.util.Objects;

/**
 * An interface: a classifier with the keyword «interface» (UML 2.5.1, §10.4.4, §2.2 of AGENTS.md).
 *
 * <p>Rules (as Slyum 5.x): an interface is always abstract; its attributes are of class scope (static) and its
 * operations abstract, set when they are added. As in the figures of the specification, its name is in roman and its
 * operations are not marked {@code {abstract}}: «interface» says it (decided by the maintainer on 2026-12-11).</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class Interface extends SimpleClassifier {

  /** The keyword of an interface (UML 2.5.1, §10.4.4). */
  public static final String STEREOTYPE = "interface";

  /**
   * Creates a public interface without member.
   *
   * @param id the identifier, unique in the model, positive.
   * @param name the name, valid ({@link Names}).
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   */
  public Interface(final int id, final String name) {
    super(id, name);
    super.setAbstract(true);
  }

  /**
   * Returns the keyword of an interface.
   *
   * @return {@value #STEREOTYPE}.
   */
  @Override
  public String getStereotype() {
    return STEREOTYPE;
  }

  /**
   * Returns the name in roman: the keyword «interface» says that an interface is abstract.
   *
   * @return {@code false}.
   */
  @Override
  public boolean isNameItalic() {
    return false;
  }

  /**
   * Keeps the interface abstract, whatever the value.
   *
   * @param newAbstract ignored.
   */
  @Override
  public void setAbstract(final boolean newAbstract) {
    super.setAbstract(true);
  }

  /**
   * Adds an attribute, made of class scope once the position is checked: a rejected attribute is left unchanged.
   *
   * @param property the attribute, not attached to a classifier.
   * @param index the position, from 0 to the number of attributes.
   *
   * @throws IllegalArgumentException if the attribute belongs to a classifier.
   * @throws IndexOutOfBoundsException if the position is outside the list.
   */
  @Override
  public void addAttribute(final Property property, final int index) {
    checkFree(property);
    Objects.checkIndex(index, getAttributes().size() + 1);
    property.setStatic(true);
    super.addAttribute(property, index);
  }

  /**
   * Adds an operation, made abstract unless it is a constructor, once the position is checked: a rejected operation
   * is left unchanged.
   *
   * @param operation the operation, not attached to a classifier.
   * @param index the position, from 0 to the number of operations.
   *
   * @throws IllegalArgumentException if the operation belongs to a classifier.
   * @throws IndexOutOfBoundsException if the position is outside the list.
   */
  @Override
  public void addOperation(final Operation operation, final int index) {
    checkFree(operation);
    Objects.checkIndex(index, getOperations().size() + 1);
    operation.forceAbstract(true);
    super.addOperation(operation, index);
  }

  /**
   * Returns a copy of this interface, with copies of its members.
   *
   * @param newId the identifier of the copy, positive.
   *
   * @return the copy.
   */
  @Override
  public Interface copy(final int newId) {
    return copyInto(new Interface(newId, getName()));
  }

}
