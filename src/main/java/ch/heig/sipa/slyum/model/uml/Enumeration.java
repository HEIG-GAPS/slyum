package ch.heig.sipa.slyum.model.uml;

import java.util.ArrayList;
import java.util.List;

/**
 * An enumeration: a classifier with the keyword «enumeration» and its literals (UML 2.5.1, §10.2.4, §2.2 of
 * AGENTS.md); the literals are shown under the name, as in Slyum 5.x (decided by the maintainer on 2026-12-10).
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class Enumeration extends Classifier {

  /** The keyword of an enumeration (UML 2.5.1, §10.2.4). */
  public static final String STEREOTYPE = "enumeration";

  /** The literals, in order. */
  private final List<EnumerationLiteral> values = new ArrayList<>();

  /**
   * Creates an enumeration without literal.
   *
   * @param id the identifier, unique in the model, positive.
   * @param name the name, valid ({@link Names}).
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   */
  public Enumeration(final int id, final String name) {
    super(id, name);
  }

  /**
   * Returns the keyword of an enumeration.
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
  public List<EnumerationLiteral> getLiterals() {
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
  public void addLiteral(final EnumerationLiteral value) {
    addLiteral(value, values.size());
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
  public void addLiteral(final EnumerationLiteral value, final int index) {
    SimpleClassifier.checkFree(value);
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
  public boolean removeLiteral(final EnumerationLiteral value) {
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
  public void moveLiteral(final EnumerationLiteral value, final int offset) {
    if (SimpleClassifier.move(values, value, offset)) {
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
  public Enumeration copy(final int newId) {
    final Enumeration copy = new Enumeration(newId, getName());
    copy.setTemplateParameters(getTemplateParameters());
    values.forEach(value -> copy.addLiteral(new EnumerationLiteral(value.getName())));
    return copy;
  }

}
