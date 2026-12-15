package ch.heig.sipa.slyum.model.uml;

import java.util.List;
import java.util.Objects;

/**
 * A reception of a class (UML 2.5.1, §10.3.4): the declaration that the class reacts to a signal, shown in a
 * compartment “receptions” below the operations, as an operation with the keyword «signal»:
 * {@code «signal» name (parameters)}, the name being the one of the signal received.
 *
 * <p>The receptions are held by the model, drawn and edited by the lot of the features (beta.3 of the plan of the
 * class diagram).</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class Reception {

  /** The class holding the reception, or {@code null} while it is not added. */
  private UmlClass owner;

  /** The name, the one of the signal received. */
  private String name;
  /** The visibility; public by default. */
  private Visibility visibility = Visibility.PUBLIC;
  /** The parameters, the attributes of the signal. */
  private List<Parameter> parameters = List.of();

  /**
   * Creates a public reception without parameter.
   *
   * @param name the name of the signal received, valid ({@link Names}).
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   */
  public Reception(final String name) {
    this.name = Names.check(name);
  }

  /**
   * Returns a copy of the reception, not attached to a class.
   *
   * @return the copy.
   */
  public Reception copy() {
    final Reception copy = new Reception(name);
    copy.visibility = visibility;
    copy.parameters = parameters;
    return copy;
  }

  /**
   * Returns the name.
   *
   * @return the name of the signal received.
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
   * Returns the parameters.
   *
   * @return the parameters, in order, unmodifiable.
   */
  public List<Parameter> getParameters() {
    return List.copyOf(parameters);
  }

  /**
   * Changes the parameters.
   *
   * @param newParameters the parameters.
   *
   * @throws NullPointerException if the list or a parameter is {@code null}.
   */
  public void setParameters(final List<Parameter> newParameters) {
    parameters = List.copyOf(newParameters);
    changed();
  }

  /**
   * Returns the class holding the reception.
   *
   * @return the class, or {@code null} while the reception is not added.
   */
  public UmlClass getOwner() {
    return owner;
  }

  /**
   * Attaches the reception to its class, or detaches it.
   *
   * @param newOwner the class, or {@code null} when the reception is removed.
   */
  void setOwner(final UmlClass newOwner) {
    owner = newOwner;
  }

  /**
   * Reports a change of the reception as a change of its class.
   */
  private void changed() {
    if (owner != null) {
      owner.changed();
    }
  }

}
