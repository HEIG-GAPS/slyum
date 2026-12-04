package ch.heig.sipa.slyum.model.uml14;

/**
 * A literal of an enumeration.
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class EnumValue extends Member {

  /** The literal. */
  private String value;

  /**
   * Creates a literal.
   *
   * @param value the literal, valid ({@link Names}).
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the literal is not valid.
   */
  public EnumValue(final String value) {
    this.value = Names.check(value);
  }

  /**
   * Returns the literal.
   *
   * @return the literal.
   */
  public String getValue() {
    return value;
  }

  /**
   * Changes the literal.
   *
   * @param newValue the literal, valid ({@link Names}).
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the literal is not valid.
   */
  public void setValue(final String newValue) {
    value = Names.check(newValue);
    changed();
  }

}
