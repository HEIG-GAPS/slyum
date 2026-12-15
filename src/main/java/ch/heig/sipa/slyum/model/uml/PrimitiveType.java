package ch.heig.sipa.slyum.model.uml;

/**
 * A primitive type (UML 2.5.1, §10.2.4): a data type without structure, such as {@code Integer} or {@code Boolean},
 * shown with the keyword «primitive».
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class PrimitiveType extends DataType {

  /** The keyword of a primitive type. */
  public static final String STEREOTYPE = "primitive";

  /**
   * Creates a primitive type.
   *
   * @param id the identifier, unique in the project, positive.
   * @param name the name, valid ({@link Names}).
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   */
  public PrimitiveType(final int id, final String name) {
    super(id, name);
  }

  @Override
  public String getStereotype() {
    return STEREOTYPE;
  }

  @Override
  public PrimitiveType copy(final int newId) {
    return copyInto(new PrimitiveType(newId, getName()));
  }

}
