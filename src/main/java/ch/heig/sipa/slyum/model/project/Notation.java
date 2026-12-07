package ch.heig.sipa.slyum.model.project;

/**
 * A paradigm of modelling, with its source of truth (AGENTS.md §2): the notation of the diagrams of a project. Each
 * {@link DiagramType} belongs to one notation.
 *
 * <p>The notations of the roadmap are all declared, so that the classification of the diagrams (notation and type)
 * is fixed from the start; only the notations that have at least one {@link DiagramType} can be used. A notation
 * without a source of truth fixed by the maintainer never gets a type of diagram.</p>
 *
 * <p>The identifier of a notation ({@link #id()}) is written in the project files, as the first part of the identifier
 * of a type of diagram: it never changes once a version of the application is released.</p>
 *
 * <p>Immutable, safe for concurrent use.</p>
 */
public enum Notation {

  /**
   * UML, followed in its latest version (decided by the maintainer, 2026-12-07), today OMG UML 2.5.1, formal/17-12-05:
   * the class diagram is implemented, still in the notation of UML 1.4 (OMG formal/01-09-67) until its conversion.
   */
  UML("uml"),

  /** Merise: to do, reference work to be fixed by the maintainer. */
  MERISE("merise"),

  /** MADS: to do, reference work to be fixed by the maintainer. */
  MADS("mads"),

  /** Entity-relationship (P. P. Chen, 1976): to do. */
  ER("er");

  /** The identifier, written in the project files. */
  private final String id;

  /**
   * Creates a notation.
   *
   * @param id the identifier, lower case letters and digits.
   */
  Notation(final String id) {
    this.id = id;
  }

  /**
   * Returns the identifier written in the project files and used by the keys of the texts of the interface.
   *
   * @return the identifier, lower case letters and digits, e.g. {@code uml}.
   */
  public String id() {
    return id;
  }

}
