package ch.heig.sipa.slyum.persistence.legacy;

import java.util.Objects;

/**
 * Something the import of a file of Slyum 5.x had to change or leave out, shown to the user after the conversion.
 *
 * <p>Slyum 5.x asked the user for a new name each time a name of its file was not valid; the import corrects it
 * instead and tells it, so that a whole folder can be converted at once.</p>
 *
 * <p>Immutable, safe for concurrent use.</p>
 *
 * @param kind what was done.
 * @param subject the element concerned, as written in the file (a name or an identifier), shown to the user only,
 *                never logged.
 */
public record Notice(Kind kind, String subject) {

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
    LAYOUT_CREATED

  }

  /**
   * Checks the notice.
   *
   * @param kind what was done.
   * @param subject the element concerned.
   *
   * @throws NullPointerException if a value is {@code null}.
   */
  public Notice {
    Objects.requireNonNull(kind, "kind");
    Objects.requireNonNull(subject, "subject");
  }

}
