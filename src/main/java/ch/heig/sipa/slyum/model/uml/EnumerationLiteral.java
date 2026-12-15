package ch.heig.sipa.slyum.model.uml;

/**
 * A literal of an enumeration.
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class EnumerationLiteral extends Member {

  /** The literal. */
  private String value;

  /**
   * Creates a literal.
   *
   * @param value the literal, valid ({@link Names}).
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the literal is not valid.
   */
  public EnumerationLiteral(final String value) {
    this.value = Names.check(value);
  }

  /**
   * Returns the literal.
   *
   * @return the literal.
   */
  public String getName() {
    return value;
  }

  /**
   * Changes the literal.
   *
   * @param newValue the literal, valid ({@link Names}).
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the literal is not valid.
   */
  public void setName(final String newValue) {
    value = Names.check(newValue);
    changed();
  }

}
