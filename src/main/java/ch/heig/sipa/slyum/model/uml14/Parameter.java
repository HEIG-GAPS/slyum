package ch.heig.sipa.slyum.model.uml14;

import java.util.Objects;

/**
 * A parameter of a method: {@code name : type}.
 *
 * <p>Immutable, safe for concurrent use: a method replaces its parameters instead of changing them.</p>
 *
 * @param name the name, valid ({@link Names}).
 * @param type the type.
 */
public record Parameter(String name, Type type) {

  /**
   * Checks the parameter.
   *
   * @param name the name.
   * @param type the type.
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   * @throws NullPointerException if the type is {@code null}.
   */
  public Parameter {
    Names.check(name);
    Objects.requireNonNull(type, "type");
  }

  /**
   * Returns the parameter in the UML notation.
   *
   * @return {@code name : type}.
   */
  @Override
  public String toString() {
    return name + " : " + type;
  }

}
