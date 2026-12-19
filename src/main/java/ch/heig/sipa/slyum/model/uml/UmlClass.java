package ch.heig.sipa.slyum.model.uml;

import java.util.ArrayList;
import java.util.List;

/**
 * A class: a rectangle with its name, its attributes and its operations (§2.2 of AGENTS.md).
 *
 * <p>The model holds also what the lots of the features and of the classifiers draw (UML 2.5.1, §11.4.4, §10.3.4,
 * §11.3.4): whether the class is active (a vertical bar on each side), its receptions ({@link Reception}) and its
 * ports ({@link Port}).</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
public sealed class UmlClass extends SimpleClassifier permits AssociationClass {

  /** {@code true} for an active class, whose instances have their own thread of control. */
  private boolean active;
  /** The receptions, in order. */
  private final List<Reception> receptions = new ArrayList<>();
  /** The ports, in order. */
  private final List<Port> ports = new ArrayList<>();

  /**
   * Creates a public, concrete class without member.
   *
   * @param id the identifier, unique in the model, positive.
   * @param name the name, valid ({@link Names}).
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   */
  public UmlClass(final int id, final String name) {
    super(id, name);
  }

  /**
   * Returns no stereotype: a class shows its name only.
   *
   * @return an empty text.
   */
  @Override
  public String getStereotype() {
    return "";
  }

  /**
   * Returns a copy of this class, with copies of its members.
   *
   * @param newId the identifier of the copy, positive.
   *
   * @return the copy, a class.
   */
  @Override
  public UmlClass copy(final int newId) {
    return copyClassInto(new UmlClass(newId, getName()));
  }

  /**
   * Copies the values and the members of this class into another one: those of a classifier, then whether it is
   * active, its receptions and its ports.
   *
   * @param copy the class that receives them, without member.
   * @param <T> the type of the copy.
   *
   * @return the copy.
   */
  final <T extends UmlClass> T copyClassInto(final T copy) {
    copyInto(copy);
    copy.setActive(active);
    receptions.forEach(reception -> copy.addReception(reception.copy()));
    ports.forEach(port -> copy.addPort(port.copy()));
    return copy;
  }

  /**
   * Tells whether the class is active (UML 2.5.1, §11.4.4): its instances have their own thread of control.
   *
   * @return {@code true} for an active class.
   */
  public final boolean isActive() {
    return active;
  }

  /**
   * Changes whether the class is active.
   *
   * @param newActive {@code true} for an active class.
   */
  public final void setActive(final boolean newActive) {
    active = newActive;
    changed();
  }

  /**
   * Returns the receptions.
   *
   * @return the receptions, in order, unmodifiable.
   */
  public final List<Reception> getReceptions() {
    return List.copyOf(receptions);
  }

  /**
   * Returns the receptions, the members of the class shown below its operations.
   *
   * @return the receptions, in order.
   */
  @Override
  final List<Member> otherMembers() {
    return List.copyOf(receptions);
  }

  /**
   * Adds a reception at the end.
   *
   * @param reception the reception, not attached to a classifier.
   *
   * @throws IllegalArgumentException if the reception belongs to a classifier.
   */
  public final void addReception(final Reception reception) {
    addReception(reception, receptions.size());
  }

  /**
   * Adds a reception at a position.
   *
   * @param reception the reception, not attached to a classifier.
   * @param index the position, from 0 to the number of receptions.
   *
   * @throws IllegalArgumentException if the reception belongs to a classifier.
   * @throws IndexOutOfBoundsException if the position is outside the list.
   */
  public final void addReception(final Reception reception, final int index) {
    if (reception.getOwner() != null) {
      throw new IllegalArgumentException("The reception already belongs to a class.");
    }
    receptions.add(index, reception);
    reception.setOwner(this);
    changed();
  }

  /**
   * Moves a reception up or down among the receptions.
   *
   * @param reception the reception.
   * @param offset {@code -1} up, {@code 1} down; a move out of the list is ignored.
   */
  public final void moveReception(final Reception reception, final int offset) {
    if (move(receptions, reception, offset)) {
      changed();
    }
  }

  /**
   * Removes a reception.
   *
   * @param reception the reception.
   *
   * @return {@code true} if the reception belonged to this class and is removed.
   */
  public final boolean removeReception(final Reception reception) {
    if (!receptions.remove(reception)) {
      return false;
    }
    reception.setOwner(null);
    changed();
    return true;
  }

  /**
   * Returns the ports.
   *
   * @return the ports, in order, unmodifiable.
   */
  public final List<Port> getPorts() {
    return List.copyOf(ports);
  }

  /**
   * Adds a port at the end.
   *
   * @param port the port, not attached to a classifier.
   *
   * @throws IllegalArgumentException if the port belongs to a classifier.
   */
  public final void addPort(final Port port) {
    if (port.getOwner() != null) {
      throw new IllegalArgumentException("The port already belongs to a class.");
    }
    ports.add(port);
    port.setOwner(this);
    changed();
  }

  /**
   * Removes a port.
   *
   * @param port the port.
   *
   * @return {@code true} if the port belonged to this class and is removed.
   */
  public final boolean removePort(final Port port) {
    if (!ports.remove(port)) {
      return false;
    }
    port.setOwner(null);
    changed();
    return true;
  }

}
