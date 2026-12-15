package ch.heig.sipa.slyum.model.uml;

import java.util.List;

/**
 * A usage (UML 2.5.1, §7.7.4): a dependency in which the client needs the supplier, shown with the keyword «use», or
 * with a stereotype of the standard profile (§22.3: «Call», «Create», «Instantiate», «Send», «Responsibility»).
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class Usage extends Dependency {

  /** The keyword of a usage. */
  public static final String KEYWORD = "use";

  /** The stereotype applied, or {@code null} for a plain usage. */
  private final StandardStereotype stereotype;

  /**
   * Creates a usage between a client and a supplier.
   *
   * @param id the identifier, unique in the project, positive.
   * @param client the client.
   * @param supplier the supplier.
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   * @throws NullPointerException if a classifier is {@code null}.
   */
  public Usage(final int id, final Classifier client, final Classifier supplier) {
    this(id, List.of(client), List.of(supplier), null);
  }

  /**
   * Creates a usage.
   *
   * @param id the identifier, unique in the project, positive.
   * @param clients the clients, at least one.
   * @param suppliers the suppliers, at least one.
   * @param stereotype the stereotype of a usage, or {@code null} for a plain usage.
   *
   * @throws IllegalArgumentException if the identifier is not positive, if there is no client or no supplier, or if
   *     the stereotype is one of an abstraction.
   */
  public Usage(final int id, final List<? extends Classifier> clients, final List<? extends Classifier> suppliers,
               final StandardStereotype stereotype) {
    if (stereotype != null && !stereotype.ofUsage()) {
      throw new IllegalArgumentException("The stereotype is not one of a usage.");
    }
    super(id, clients, suppliers);
    this.stereotype = stereotype;
  }

  /**
   * Returns the stereotype applied.
   *
   * @return the stereotype, or {@code null} for a plain usage.
   */
  public StandardStereotype getStereotype() {
    return stereotype;
  }

  @Override
  public String getKeyword() {
    return stereotype == null ? KEYWORD : stereotype.keyword();
  }

}
