package ch.heig.sipa.slyum.model.uml;

/**
 * A data type (UML 2.5.1, §10.2): a classifier whose instances are identified by their value, a rectangle with the
 * keyword «dataType», its attributes and its operations (§10.2.4); a primitive type is a data type
 * ({@link PrimitiveType}).
 *
 * <p>UML makes an enumeration a data type too; Slyum keeps {@link Enumeration} apart, its literals under its name and
 * without other compartments (decided by the maintainer on 2026-12-10). The data types are held by the model, drawn
 * and edited by the lot of the classifiers (beta.5 of the plan of the class diagram).</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
public sealed class DataType extends SimpleClassifier permits PrimitiveType {

  /** The keyword of a data type. */
  public static final String STEREOTYPE = "dataType";

  /**
   * Creates a data type without member.
   *
   * @param id the identifier, unique in the project, positive.
   * @param name the name, valid ({@link Names}).
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   */
  public DataType(final int id, final String name) {
    super(id, name);
  }

  /**
   * Returns the keyword of a data type; a primitive type overrides it.
   *
   * @return {@value #STEREOTYPE}.
   */
  @Override
  public String getStereotype() {
    return STEREOTYPE;
  }

  /**
   * Returns a copy of the data type with its members; a primitive type overrides it.
   *
   * @param newId the identifier of the copy.
   *
   * @return the copy, not in a model.
   */
  @Override
  public DataType copy(final int newId) {
    return copyInto(new DataType(newId, getName()));
  }

}
