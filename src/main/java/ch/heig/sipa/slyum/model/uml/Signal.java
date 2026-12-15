package ch.heig.sipa.slyum.model.uml;

import java.util.Objects;

/**
 * A signal (UML 2.5.1, §10.3): the specification of an asynchronous message, a rectangle with the keyword «signal»
 * and its attributes, the data the signal carries (§10.3.4); a signal has no operation. A class receives a signal by a
 * reception ({@link Reception}).
 *
 * <p>The signals are held by the model, drawn and edited by the lot of the classifiers (beta.5 of the plan of the
 * class diagram).</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class Signal extends SimpleClassifier {

  /** The keyword of a signal. */
  public static final String STEREOTYPE = "signal";

  /**
   * Creates a signal without attribute.
   *
   * @param id the identifier, unique in the project, positive.
   * @param name the name, valid ({@link Names}).
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   */
  public Signal(final int id, final String name) {
    super(id, name);
  }

  @Override
  public String getStereotype() {
    return STEREOTYPE;
  }

  /**
   * Refuses an operation: a signal has attributes only (UML 2.5.1, §10.3).
   *
   * @param operation the operation.
   * @param index the position.
   *
   * @throws ModelException with {@link ValidationError#SIGNAL_OPERATION} always.
   * @throws NullPointerException if the operation is {@code null}.
   */
  @Override
  public void addOperation(final Operation operation, final int index) {
    Objects.requireNonNull(operation, "operation");
    throw new ModelException(ValidationError.SIGNAL_OPERATION);
  }

  @Override
  public Signal copy(final int newId) {
    return copyInto(new Signal(newId, getName()));
  }

}
