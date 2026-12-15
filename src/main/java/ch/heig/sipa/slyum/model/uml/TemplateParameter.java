package ch.heig.sipa.slyum.model.uml;

import java.util.Objects;

/**
 * A parameter of a template classifier (UML 2.5.1, §7.3.4, §9.3.4), shown in a dashed rectangle at the upper right
 * corner of the classifier: {@code name [':' type] ['=' default]}, a classifier parameter without type.
 *
 * <p>Immutable, safe for concurrent use: a classifier replaces its parameters instead of changing them.</p>
 *
 * @param name the name, valid ({@link Names}).
 * @param type the type of the values, empty for a classifier parameter.
 * @param defaultValue the default, empty for none.
 */
public record TemplateParameter(String name, String type, String defaultValue) {

  /**
   * Checks the parameter and strips its texts.
   *
   * @param name the name.
   * @param type the type.
   * @param defaultValue the default.
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   * @throws NullPointerException if a value is {@code null}.
   */
  public TemplateParameter {
    Names.check(name);
    type = Objects.requireNonNull(type, "type").strip();
    defaultValue = Objects.requireNonNull(defaultValue, "defaultValue").strip();
  }

  /**
   * Creates a classifier parameter, without type nor default.
   *
   * @param name the name, valid ({@link Names}).
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   */
  public TemplateParameter(final String name) {
    this(name, "", "");
  }

}
