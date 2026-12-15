package ch.heig.sipa.slyum.model.uml;

import java.util.Objects;

/**
 * The substitution of a parameter of a template by an actual value in a template binding (UML 2.5.1, §7.3.4):
 * {@code formal -> actual}.
 *
 * <p>Immutable, safe for concurrent use.</p>
 *
 * @param formal the name of the parameter of the template, valid ({@link Names}).
 * @param actual the value that replaces it, not blank, stripped.
 */
public record TemplateParameterSubstitution(String formal, String actual) {

  /**
   * Checks the substitution.
   *
   * @param formal the name of the parameter.
   * @param actual the value.
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   * @throws IllegalArgumentException if the value is blank.
   * @throws NullPointerException if a value is {@code null}.
   */
  public TemplateParameterSubstitution {
    Names.check(formal);
    actual = Objects.requireNonNull(actual, "actual").strip();
    if (actual.isEmpty()) {
      throw new IllegalArgumentException("A parameter is substituted by a value.");
    }
  }

}
