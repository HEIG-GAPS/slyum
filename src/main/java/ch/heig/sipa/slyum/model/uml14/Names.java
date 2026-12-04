package ch.heig.sipa.slyum.model.uml14;

import java.util.regex.Pattern;

/**
 * The rules of the names of the model: names of classifiers, features, parameters, roles and enumeration literals.
 *
 * <p>As in Slyum 5.x, a name is valid when it is not empty and holds no white space: the editor is used to learn UML,
 * not a programming language, so that no syntax of a language is imposed. A white space typed in the name of a
 * classifier is replaced by an underscore (issue #118 of Slyum 5.1.1).</p>
 *
 * <p>Stateless, safe for concurrent use.</p>
 */
public final class Names {

  /** An ASCII white space: space, tabulation, line feed, vertical tabulation, form feed, carriage return. */
  private static final Pattern SPACE = Pattern.compile("[ \\t\\n\\x0B\\f\\r]");
  /** A sequence of ASCII white spaces. */
  private static final Pattern SPACES = Pattern.compile("[ \\t\\n\\x0B\\f\\r]+");

  /**
   * Prevents the instantiation of this utility class.
   */
  private Names() {
  }

  /**
   * Tells whether a name is valid.
   *
   * @param name the name, possibly {@code null}.
   *
   * @return {@code true} if the name is not {@code null}, not empty and holds no white space.
   */
  public static boolean isValid(final String name) {
    return name != null && !name.isEmpty() && !SPACE.matcher(name).find();
  }

  /**
   * Checks a name.
   *
   * @param name the name.
   *
   * @return the name itself.
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   */
  public static String check(final String name) {
    if (!isValid(name)) {
      throw new ModelException(ValidationError.INVALID_NAME);
    }
    return name;
  }

  /**
   * Turns a text typed by the user into the name of a classifier: the spaces at both ends are removed, the other
   * sequences of white spaces become an underscore.
   *
   * @param text the text typed.
   *
   * @return the name, possibly empty (then not valid).
   */
  public static String sanitize(final String text) {
    return SPACES.matcher(text.strip()).replaceAll("_");
  }

}
