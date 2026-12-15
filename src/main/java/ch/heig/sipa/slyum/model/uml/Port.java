package ch.heig.sipa.slyum.model.uml;

import java.util.Objects;

/**
 * A port of a class (UML 2.5.1, §11.3.4): a point of interaction of the class with its environment, a small square on
 * its border, with its name and its type, {@code name : Type [multiplicity]}. UML makes a port a property; Slyum keeps
 * the ports apart from the attributes, since they are drawn on the border, not in a compartment.
 *
 * <p>A port is a service port by default ({@code isService}); a behavior port ({@code isBehavior}) sends its requests
 * to the behavior of the class; a conjugated port ({@code isConjugated}) exchanges the provided and the required
 * interfaces of its type, shown with a tilde before the type.</p>
 *
 * <p>The ports are held by the model, drawn and edited by the lot of the classifiers (beta.5 of the plan of the class
 * diagram).</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class Port {

  /** The class holding the port, or {@code null} while it is not added. */
  private UmlClass owner;

  /** The name. */
  private String name;
  /** The type. */
  private Type type;
  /** The visibility; public by default. */
  private Visibility visibility = Visibility.PUBLIC;
  /** The multiplicity; one by default. */
  private Multiplicity multiplicity = Multiplicity.ONE;
  /** {@code true} for a service port, the default. */
  private boolean service = true;
  /** {@code true} for a behavior port. */
  private boolean behavior;
  /** {@code true} for a conjugated port. */
  private boolean conjugated;

  /**
   * Creates a public service port, of multiplicity one.
   *
   * @param name the name, valid ({@link Names}).
   * @param type the type.
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   * @throws NullPointerException if the type is {@code null}.
   */
  public Port(final String name, final Type type) {
    this.name = Names.check(name);
    this.type = Objects.requireNonNull(type, "type");
  }

  /**
   * Returns a copy of the port, not attached to a class.
   *
   * @return the copy.
   */
  public Port copy() {
    final Port copy = new Port(name, type);
    copy.visibility = visibility;
    copy.multiplicity = multiplicity;
    copy.service = service;
    copy.behavior = behavior;
    copy.conjugated = conjugated;
    return copy;
  }

  /**
   * Returns the name.
   *
   * @return the name.
   */
  public String getName() {
    return name;
  }

  /**
   * Changes the name.
   *
   * @param newName the name, valid ({@link Names}).
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   */
  public void setName(final String newName) {
    name = Names.check(newName);
    changed();
  }

  /**
   * Returns the type.
   *
   * @return the type.
   */
  public Type getType() {
    return type;
  }

  /**
   * Changes the type.
   *
   * @param newType the type.
   *
   * @throws NullPointerException if the type is {@code null}.
   */
  public void setType(final Type newType) {
    type = Objects.requireNonNull(newType, "type");
    changed();
  }

  /**
   * Returns the visibility.
   *
   * @return the visibility.
   */
  public Visibility getVisibility() {
    return visibility;
  }

  /**
   * Changes the visibility.
   *
   * @param newVisibility the visibility.
   *
   * @throws NullPointerException if the visibility is {@code null}.
   */
  public void setVisibility(final Visibility newVisibility) {
    visibility = Objects.requireNonNull(newVisibility, "visibility");
    changed();
  }

  /**
   * Returns the multiplicity.
   *
   * @return the multiplicity, one by default.
   */
  public Multiplicity getMultiplicity() {
    return multiplicity;
  }

  /**
   * Changes the multiplicity.
   *
   * @param newMultiplicity the multiplicity.
   *
   * @throws NullPointerException if the multiplicity is {@code null}.
   */
  public void setMultiplicity(final Multiplicity newMultiplicity) {
    multiplicity = Objects.requireNonNull(newMultiplicity, "multiplicity");
    changed();
  }

  /**
   * Tells whether the port is a service port.
   *
   * @return {@code true} for a service port, the default.
   */
  public boolean isService() {
    return service;
  }

  /**
   * Changes whether the port is a service port.
   *
   * @param newService {@code true} for a service port.
   */
  public void setService(final boolean newService) {
    service = newService;
    changed();
  }

  /**
   * Tells whether the port is a behavior port.
   *
   * @return {@code true} for a behavior port.
   */
  public boolean isBehavior() {
    return behavior;
  }

  /**
   * Changes whether the port is a behavior port.
   *
   * @param newBehavior {@code true} for a behavior port.
   */
  public void setBehavior(final boolean newBehavior) {
    behavior = newBehavior;
    changed();
  }

  /**
   * Tells whether the port is conjugated.
   *
   * @return {@code true} for a conjugated port.
   */
  public boolean isConjugated() {
    return conjugated;
  }

  /**
   * Changes whether the port is conjugated.
   *
   * @param newConjugated {@code true} for a conjugated port.
   */
  public void setConjugated(final boolean newConjugated) {
    conjugated = newConjugated;
    changed();
  }

  /**
   * Returns the class holding the port.
   *
   * @return the class, or {@code null} while the port is not added.
   */
  public UmlClass getOwner() {
    return owner;
  }

  /**
   * Attaches the port to its class, or detaches it.
   *
   * @param newOwner the class, or {@code null} when the port is removed.
   */
  void setOwner(final UmlClass newOwner) {
    owner = newOwner;
  }

  /**
   * Reports a change of the port as a change of its class.
   */
  private void changed() {
    if (owner != null) {
      owner.changed();
    }
  }

}
