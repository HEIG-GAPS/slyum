package ch.heig.sipa.slyum.model.uml;

import java.util.List;

/**
 * An abstraction (UML 2.5.1, §7.7.4): a dependency between two views of the same thing, shown with the keyword
 * «abstraction», or with a stereotype of the standard profile (§22.3: «Derive», «Refine», «Trace»); a realization is
 * an abstraction too ({@link Realization}).
 *
 * <p>Not thread-safe, as its model.</p>
 */
public sealed class Abstraction extends Dependency permits Realization {

  /** The keyword of an abstraction. */
  public static final String KEYWORD = "abstraction";

  /** The stereotype applied, or {@code null} for a plain abstraction. */
  private final StandardStereotype stereotype;

  /**
   * Creates an abstraction, plain or of a stereotype of an abstraction (UML 2.5.1, §22.3).
   *
   * @param id the identifier, unique in the project, positive.
   * @param clients the clients, at least one.
   * @param suppliers the suppliers, at least one.
   * @param stereotype the stereotype of an abstraction, or {@code null} for a plain abstraction.
   *
   * @return the abstraction.
   *
   * @throws IllegalArgumentException if the identifier is not positive, if there is no client or no supplier, or if
   *     the stereotype is one of a usage.
   */
  public static Abstraction create(final int id, final List<? extends Classifier> clients,
                                   final List<? extends Classifier> suppliers, final StandardStereotype stereotype) {
    if (stereotype != null && stereotype.ofUsage()) {
      throw new IllegalArgumentException("The stereotype is not one of an abstraction.");
    }
    return new Abstraction(id, clients, suppliers, stereotype);
  }

  /**
   * Creates an abstraction whose stereotype is checked ({@link #create}), or a realization, without stereotype.
   *
   * @param id the identifier, unique in the project, positive.
   * @param clients the clients, at least one.
   * @param suppliers the suppliers, at least one.
   * @param stereotype the stereotype of an abstraction, or {@code null}.
   *
   * @throws IllegalArgumentException if the identifier is not positive, or if there is no client or no supplier.
   */
  Abstraction(final int id, final List<? extends Classifier> clients, final List<? extends Classifier> suppliers,
              final StandardStereotype stereotype) {
    super(id, clients, suppliers);
    this.stereotype = stereotype;
  }

  /**
   * Returns the stereotype applied.
   *
   * @return the stereotype, or {@code null} for a plain abstraction or a realization.
   */
  public StandardStereotype getStereotype() {
    return stereotype;
  }

  /**
   * Returns the keyword of the abstraction, or of its stereotype; a realization, which has none, overrides it.
   *
   * @return {@code abstraction}, or the name of the stereotype.
   */
  @Override
  public String getKeyword() {
    return stereotype == null ? KEYWORD : stereotype.keyword();
  }

}
