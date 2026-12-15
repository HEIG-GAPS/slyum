package ch.heig.sipa.slyum.model.uml;

import java.util.List;

/**
 * A realization (UML 2.5.1, §7.7.4): an abstraction in which the client realizes the supplier, a dashed line with a
 * hollow triangle towards the supplier, without keyword; read from the keyword «realize» of UML 1.4 (AGENTS.md §2.2).
 * A substitution is a realization too ({@link Substitution}).
 *
 * <p>Not thread-safe, as its model.</p>
 */
public sealed class Realization extends Abstraction permits Substitution, InterfaceRealization {

  /** The keyword of UML 1.4 read as a realization. */
  public static final String KEYWORD = "realize";

  /**
   * Creates a realization.
   *
   * @param id the identifier, unique in the project, positive.
   * @param clients the clients, at least one.
   * @param suppliers the suppliers, at least one.
   *
   * @throws IllegalArgumentException if the identifier is not positive, or if there is no client or no supplier.
   */
  public Realization(final int id, final List<? extends Classifier> clients,
                     final List<? extends Classifier> suppliers) {
    super(id, clients, suppliers, null);
  }

  /**
   * Returns no keyword: a realization is shown by its hollow triangle; a substitution, which has one, overrides it,
   * and so does an interface realization, to say it has none either.
   *
   * @return an empty text.
   */
  @Override
  public String getKeyword() {
    return "";
  }

}
