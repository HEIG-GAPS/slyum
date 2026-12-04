package ch.heig.sipa.slyum.model.uml14;

import java.util.ArrayList;
import java.util.List;

/**
 * An enumeration: a classifier with a stereotype and its literals (§2.1 of AGENTS.md).
 *
 * <p>The stereotype shown is {@value #STEREOTYPE}, as in Slyum 5.x; UML 1.4 names it «enumeration»: the difference
 * is reported to the maintainer (§2 of AGENTS.md) and kept until decided.</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class EnumEntity extends Entity {

  /** The stereotype of an enumeration, as shown by Slyum 5.x. */
  public static final String STEREOTYPE = "enum";

  /** The literals, in order. */
  private final List<EnumValue> values = new ArrayList<>();

  /**
   * Creates an enumeration without literal.
   *
   * @param id the identifier, unique in the model, positive.
   * @param name the name, valid ({@link Names}).
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   */
  public EnumEntity(final int id, final String name) {
    super(id, name);
  }

  /**
   * Returns the stereotype of an enumeration.
   *
   * @return {@value #STEREOTYPE}.
   */
  @Override
  public String getStereotype() {
    return STEREOTYPE;
  }

  /**
   * Returns the name in roman: an enumeration is never abstract.
   *
   * @return {@code false}.
   */
  @Override
  public boolean isNameItalic() {
    return false;
  }

  /**
   * Returns the literals.
   *
   * @return the literals, in order, unmodifiable.
   */
  public List<EnumValue> getValues() {
    return List.copyOf(values);
  }

  /**
   * Returns the literals.
   *
   * @return the literals, in order, unmodifiable.
   */
  @Override
  public List<Member> getMembers() {
    return List.copyOf(values);
  }

  /**
   * Adds a literal at the end.
   *
   * @param value the literal, not attached to a classifier.
   *
   * @throws IllegalArgumentException if the literal belongs to a classifier.
   */
  public void addValue(final EnumValue value) {
    addValue(value, values.size());
  }

  /**
   * Adds a literal at a position.
   *
   * @param value the literal, not attached to a classifier.
   * @param index the position, from 0 to the number of literals.
   *
   * @throws IllegalArgumentException if the literal belongs to a classifier.
   * @throws IndexOutOfBoundsException if the position is outside the list.
   */
  public void addValue(final EnumValue value, final int index) {
    SimpleEntity.checkFree(value);
    values.add(index, value);
    adopt(value);
    changed();
  }

  /**
   * Removes a literal.
   *
   * @param value the literal.
   *
   * @return {@code true} if the literal belonged to this enumeration and is removed.
   */
  public boolean removeValue(final EnumValue value) {
    if (!values.remove(value)) {
      return false;
    }
    value.setOwner(null);
    changed();
    return true;
  }

  /**
   * Moves a literal by an offset in the list, bounded by its ends.
   *
   * @param value the literal.
   * @param offset the offset, negative to move it up.
   */
  public void moveValue(final EnumValue value, final int offset) {
    if (SimpleEntity.move(values, value, offset)) {
      changed();
    }
  }

  /**
   * Returns a copy of this enumeration, with copies of its literals.
   *
   * @param newId the identifier of the copy, positive.
   *
   * @return the copy.
   */
  @Override
  public EnumEntity copy(final int newId) {
    final EnumEntity copy = new EnumEntity(newId, getName());
    values.forEach(value -> copy.addValue(new EnumValue(value.getValue())));
    return copy;
  }

}
