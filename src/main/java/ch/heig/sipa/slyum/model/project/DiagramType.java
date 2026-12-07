package ch.heig.sipa.slyum.model.project;

import java.util.Arrays;
import java.util.Optional;

/**
 * The type of a diagram: a kind of diagram of a {@link Notation} (decided by the maintainer, 2026-12-01). The diagrams
 * of a project form a flat list, each one classified by its type; the project tree shows the type as a tag next to the
 * name of the diagram.
 *
 * <p><b>Design.</b> Only the types implemented are declared: a constant is added, with its notation, when a type of
 * diagram is implemented (AGENTS.md §2: no notation before its source of truth is fixed). So every constant is
 * available, {@link #values()} is the list a chooser of the type of a new diagram offers, and the readers never meet a
 * declared but unusable type. Declaring the future types with an "available" flag was rejected: it would name
 * features that are not specified yet, and every user of the types would have to filter them. The identifier
 * ({@link #id()}), {@code <notation>.<kind>}, is derived from the notation, so that a new type needs no other change in
 * the persistence; the interface needs only its texts ({@code diagram.type.<id>} and {@code notation.<notation>}).</p>
 *
 * <p>The identifier is written in the project files: it never changes once a version of the application is
 * released.</p>
 *
 * <p>Immutable, safe for concurrent use.</p>
 */
public enum DiagramType {

  /** The class diagram of UML ("Static Structure Diagrams" of the UML Notation Guide of UML 1.4 today). */
  UML_CLASS(Notation.UML, "class");

  /** The type of a diagram created without a type, and of the diagrams of the files without type (Slyum 5.x). */
  public static final DiagramType DEFAULT = UML_CLASS;

  /** The notation. */
  private final Notation notation;
  /** The kind of diagram in its notation. */
  private final String kind;

  /**
   * Creates a type of diagram.
   *
   * @param notation the notation.
   * @param kind the kind of diagram in the notation, lower case letters and digits.
   */
  DiagramType(final Notation notation, final String kind) {
    this.notation = notation;
    this.kind = kind;
  }

  /**
   * Returns the notation.
   *
   * @return the notation of the diagrams of this type.
   */
  public Notation notation() {
    return notation;
  }

  /**
   * Returns the identifier written in the project files and used by the keys of the texts of the interface.
   *
   * @return the identifier of the notation, a dot and the kind of diagram, e.g. {@code uml.class}.
   */
  public String id() {
    return notation.id() + "." + kind;
  }

  /**
   * Returns the type of an identifier.
   *
   * @param id the identifier, as written by {@link #id()}.
   *
   * @return the type, or nothing if no type has this identifier (a type unknown to this version, or a value that is
   *         not an identifier).
   */
  public static Optional<DiagramType> fromId(final String id) {
    return Arrays.stream(values()).filter(type -> type.id().equals(id)).findFirst();
  }

}
