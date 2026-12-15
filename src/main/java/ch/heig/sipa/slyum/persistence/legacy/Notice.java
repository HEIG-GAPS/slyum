package ch.heig.sipa.slyum.persistence.legacy;

import java.util.List;
import java.util.Objects;

/**
 * Something the opening of an older file had to change or leave out, shown to the user after the conversion: a file
 * of Slyum 5.x, or a project file of the alphas and of beta.1 (format versions 1 and 2).
 *
 * <p>Slyum 5.x asked the user for a new name each time a name of its file was not valid; the import corrects it
 * instead and tells it, so that a whole folder can be converted at once. The conversion of UML 1.4 to UML 2.5.1
 * ({@link Uml14Conversion}) lists the changes of the model it makes, never those of the notation alone (decided by
 * the maintainer on 2026-12-12).</p>
 *
 * <p>Immutable, safe for concurrent use.</p>
 *
 * @param kind what was done.
 * @param subject the element concerned, as written in the file (a name or an identifier), shown to the user only,
 *                never logged.
 * @param details the other values of the message of the kind (the text before and after the change), shown to the
 *                user only, never logged; unmodifiable.
 */
public record Notice(Kind kind, String subject, List<String> details) {

  /**
   * What the import did.
   */
  public enum Kind {

    /** A name holding spaces or empty was corrected. */
    NAME_CORRECTED,

    /** A type that is not valid was replaced. */
    TYPE_CORRECTED,

    /** An element refers to an element missing from the file, or breaks a rule of UML: it is left out. */
    ELEMENT_SKIPPED,

    /**
     * A composition whose whole has an upper bound above one becomes a shared aggregation (UML 2.5.1, §9.9.17,
     * {@code multiplicity_of_composite}).
     */
    COMPOSITION_CORRECTED,

    /** The file has no view: a diagram showing every classifier is created. */
    LAYOUT_CREATED,

    /**
     * A generalization making an end of the association of an association class specialize it is left out (UML 2.5.1,
     * §11.8.2.4, {@code cannot_be_defined}).
     */
    GENERALIZATION_SKIPPED,

    /** The second nesting of a classifier, or a nesting in itself, is left out (UML 2.5.1, §9.2, one owner). */
    NESTING_SKIPPED,

    /** The association of an association class loses its name: an association class has one name (§11.5.4). */
    ASSOCIATION_NAME_DROPPED,

    /** The label of a dependency becomes a kind and a name of UML 2.5.1 (AGENTS.md §2.2). */
    DEPENDENCY_CONVERTED,

    /** A dependency «realize» becomes a realization, a dashed line with a hollow triangle (UML 2.5.1, §7.7.4). */
    REALIZATION_CONVERTED,

    /** The array of a type of a classifier of the model becomes a multiplicity (decisions D1 and D6). */
    ARRAY_CONVERTED

  }

  /**
   * Checks the notice and copies its details.
   *
   * @param kind what was done.
   * @param subject the element concerned.
   * @param details the other values of the message.
   *
   * @throws NullPointerException if a value is {@code null}.
   */
  public Notice {
    Objects.requireNonNull(kind, "kind");
    Objects.requireNonNull(subject, "subject");
    details = List.copyOf(details);
  }

  /**
   * Creates a notice whose message names the element concerned only.
   *
   * @param kind what was done.
   * @param subject the element concerned.
   *
   * @throws NullPointerException if a value is {@code null}.
   */
  public Notice(final Kind kind, final String subject) {
    this(kind, subject, List.of());
  }

  /**
   * Returns the values of the message of the kind: the subject, then the details.
   *
   * @return the arguments of the message, in order.
   */
  public Object[] arguments() {
    final Object[] arguments = new Object[details.size() + 1];
    arguments[0] = subject;
    for (int index = 0; index < details.size(); index++) {
      arguments[index + 1] = details.get(index);
    }
    return arguments;
  }

}
