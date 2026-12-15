package ch.heig.sipa.slyum.model.uml;

/**
 * A relationship through which a classifier takes the features of another one: a generalization
 * ({@link Generalization}), or the realization of an interface by a class ({@link InterfaceRealization}). Both are
 * drawn with a hollow triangle towards the general classifier, and both bring the operations to override or to
 * implement (the "overrides and implementations" of Slyum 5.x); UML 2.5.1 keeps them apart (§9.2.3, §10.4.3).
 *
 * <p>Not thread-safe, as its model.</p>
 */
public sealed interface Specialization permits Generalization, InterfaceRealization {

  /**
   * Creates the specialization of a classifier by another one: the realization of an interface by a class, a
   * generalization otherwise, as the inheritance tool of Slyum 5.x and its files give them.
   *
   * @param id the identifier, unique in the project, positive.
   * @param specific the specific classifier, the child.
   * @param general the general classifier, the parent.
   *
   * @return an {@link InterfaceRealization} from a class to an interface, a {@link Generalization} otherwise; not
   *         added to a model.
   *
   * @throws ModelException with {@link ValidationError#INTERFACE_INHERITS_CLASS} if an interface would inherit from a
   *     class, with {@link ValidationError#INHERITANCE_CYCLE} if the classifiers are the same.
   */
  static Relationship between(final int id, final SimpleClassifier specific, final SimpleClassifier general) {
    if (specific instanceof UmlClass implementing && general instanceof Interface contract) {
      return new InterfaceRealization(id, implementing, contract);
    }
    return new Generalization(id, specific, general);
  }

  /**
   * Returns the identifier of the relationship.
   *
   * @return the identifier, unique in the project.
   */
  int getId();

  /**
   * Returns the specific classifier: the child of a generalization, the class that realizes an interface.
   *
   * @return the classifier.
   */
  SimpleClassifier getSpecific();

  /**
   * Returns the general classifier: the parent of a generalization, the interface realized.
   *
   * @return the classifier.
   */
  SimpleClassifier getGeneral();

}
