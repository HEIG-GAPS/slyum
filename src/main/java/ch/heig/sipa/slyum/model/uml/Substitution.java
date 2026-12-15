package ch.heig.sipa.slyum.model.uml;

import java.util.List;

/**
 * A substitution (UML 2.5.1, §9.2.4): the client can stand for the supplier, which it does not specialize; a
 * dashed line with an open arrow and the keyword «substitute».
 *
 * <p>Its depth of inheritance is the one of the metaclasses of UML 2.5.1 (Element, Relationship, Dependency,
 * Abstraction, Realization), which the model follows (decision D13): the rule of SonarQube on the number of parents
 * does not apply.</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
@SuppressWarnings("java:S110")
public final class Substitution extends Realization {

  /** The keyword of a substitution. */
  public static final String KEYWORD = "substitute";

  /**
   * Creates a substitution.
   *
   * @param id the identifier, unique in the project, positive.
   * @param clients the clients, at least one.
   * @param suppliers the suppliers, at least one.
   *
   * @throws IllegalArgumentException if the identifier is not positive, or if there is no client or no supplier.
   */
  public Substitution(final int id, final List<? extends Classifier> clients,
                      final List<? extends Classifier> suppliers) {
    super(id, clients, suppliers);
  }

  @Override
  public String getKeyword() {
    return KEYWORD;
  }

}
