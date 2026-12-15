package ch.heig.sipa.slyum.model.uml;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * A parameter of an operation (UML 2.5.1, §9.4.4):
 * {@code [direction] name ':' type ['[' multiplicity ']'] ['=' default] ['{' property, … '}']}.
 *
 * <p>The diagram shows today {@code name : type}; the direction, the multiplicity, the default value and the
 * properties are held by the model, drawn and edited by the lot of the features (beta.3 of the plan of the class
 * diagram).</p>
 *
 * <p>Immutable, safe for concurrent use: an operation replaces its parameters instead of changing them.</p>
 *
 * @param name the name, valid ({@link Names}).
 * @param type the type.
 * @param direction the direction, {@link ParameterDirectionKind#IN} by default.
 * @param multiplicity the multiplicity, one by default.
 * @param defaultValue the default value, empty for none.
 * @param properties the properties, none by default, unmodifiable.
 */
public record Parameter(String name, Type type, ParameterDirectionKind direction, Multiplicity multiplicity,
                        String defaultValue, Set<ParameterProperty> properties) {

  /**
   * Checks the parameter and copies its properties.
   *
   * @param name the name.
   * @param type the type.
   * @param direction the direction.
   * @param multiplicity the multiplicity.
   * @param defaultValue the default value.
   * @param properties the properties.
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   * @throws NullPointerException if a value is {@code null}.
   */
  public Parameter {
    Names.check(name);
    Objects.requireNonNull(type, "type");
    Objects.requireNonNull(direction, "direction");
    Objects.requireNonNull(multiplicity, "multiplicity");
    Objects.requireNonNull(defaultValue, "defaultValue");
    properties = properties.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(properties));
  }

  /**
   * Creates a parameter {@code in}, of multiplicity one, without default value nor property.
   *
   * @param name the name, valid ({@link Names}).
   * @param type the type.
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   * @throws NullPointerException if the type is {@code null}.
   */
  public Parameter(final String name, final Type type) {
    this(name, type, ParameterDirectionKind.IN, Multiplicity.ONE, "", Set.of());
  }

  /**
   * Tells whether the parameter has a property.
   *
   * @param property the property.
   *
   * @return {@code true} if the parameter has it.
   */
  public boolean has(final ParameterProperty property) {
    return properties.contains(property);
  }

  /**
   * Returns the parameter in the notation shown today.
   *
   * @return {@code name : type}.
   */
  @Override
  public String toString() {
    return name + " : " + type;
  }

}
