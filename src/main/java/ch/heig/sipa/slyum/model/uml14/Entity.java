package ch.heig.sipa.slyum.model.uml14;

import java.util.List;

/**
 * A classifier of a class diagram: a class, an interface, an enumeration or an association class.
 *
 * <p>The kind of a classifier is given by its class, and shown by its stereotype ({@link #getStereotype()}). Its
 * relations are held by the model ({@link ClassModel#relationsOf(Entity)}), not by the classifier.</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
@SuppressWarnings("java:S118")
public abstract sealed class Entity extends UmlElement permits SimpleEntity, EnumEntity {

  /** The name. */
  private String name;

  /**
   * Creates a classifier.
   *
   * @param id the identifier, unique in the model, positive.
   * @param name the name, valid ({@link Names}).
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   */
  Entity(final int id, final String name) {
    super(id);
    this.name = Names.check(name);
  }

  /**
   * Returns the name.
   *
   * @return the name.
   */
  @Override
  public final String getName() {
    return name;
  }

  /**
   * Changes the name.
   *
   * @param newName the name, valid ({@link Names}).
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   */
  public final void setName(final String newName) {
    name = Names.check(newName);
    changed();
  }

  /**
   * Returns the stereotype shown above the name, without guillemets.
   *
   * @return the keyword of the kind ({@code interface}, {@code enum}), or an empty text for a class.
   */
  public abstract String getStereotype();

  /**
   * Tells whether the name is shown in italics: the name of an abstract classifier (§2.1 of AGENTS.md).
   *
   * @return {@code true} if the classifier is abstract.
   */
  public abstract boolean isNameItalic();

  /**
   * Returns the members of the classifier, in the order of the diagram.
   *
   * @return the attributes then the methods, or the literals, unmodifiable.
   */
  public abstract List<Member> getMembers();

  /**
   * Returns a copy of this classifier, with copies of its members, not attached to a model.
   *
   * @param newId the identifier of the copy, positive.
   *
   * @return the copy; the copy of an association class is a class (its association is not copied).
   */
  public abstract Entity copy(int newId);

  /**
   * Attaches a member to this classifier.
   *
   * @param member the member.
   */
  final void adopt(final Member member) {
    member.setOwner(this);
  }

}
