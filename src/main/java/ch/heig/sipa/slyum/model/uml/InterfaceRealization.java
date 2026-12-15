package ch.heig.sipa.slyum.model.uml;

import java.util.List;

/**
 * The realization of an interface by a class (UML 2.5.1, §10.4.4): a dashed line with a hollow triangle from the
 * class towards the interface, without keyword; the class implements the operations of the interface. In Slyum 5.x
 * and in the format version 2, it is a generalization of a class towards an interface.
 *
 * <p>Rules (§10.5.6): the client, the implementing classifier, is a class (an association class included); the
 * supplier, the contract, is an interface. Its label is its name only: typing a keyword renames it, never changes
 * its kind ({@link UmlModel#relabel}).</p>
 *
 * <p>Its depth of inheritance is the one of the metaclasses of UML 2.5.1 (Element, Relationship, Dependency,
 * Abstraction, Realization), which the model follows (decision D13): the rule of SonarQube on the number of parents
 * does not apply.</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
@SuppressWarnings("java:S110")
public final class InterfaceRealization extends Realization implements Specialization {

  /**
   * Creates the realization of an interface by a class.
   *
   * @param id the identifier, unique in the project, positive.
   * @param implementing the class that realizes the interface.
   * @param contract the interface realized.
   *
   * @throws IllegalArgumentException if the identifier is not positive.
   * @throws NullPointerException if a classifier is {@code null}.
   */
  public InterfaceRealization(final int id, final UmlClass implementing, final Interface contract) {
    super(id, List.of(implementing), List.of(contract));
  }

  /**
   * Returns the class that realizes the interface.
   *
   * @return the class.
   */
  @Override
  public UmlClass getSpecific() {
    return (UmlClass) getSource();
  }

  /**
   * Returns the interface realized.
   *
   * @return the interface.
   */
  @Override
  public Interface getGeneral() {
    return (Interface) getTarget();
  }

  /**
   * Returns no keyword: the realization of an interface is shown by its hollow triangle.
   *
   * @return an empty text.
   */
  @Override
  public String getKeyword() {
    return "";
  }

  /**
   * Checks that the client is a class and the supplier an interface.
   *
   * @param client the client.
   * @param supplier the supplier.
   *
   * @throws ModelException with {@link ValidationError#INTERFACE_REALIZATION_ENDS} otherwise.
   */
  @Override
  void checkEnds(final Classifier client, final Classifier supplier) {
    if (!(client instanceof UmlClass) || !(supplier instanceof Interface)) {
      throw new ModelException(ValidationError.INTERFACE_REALIZATION_ENDS);
    }
  }

}
