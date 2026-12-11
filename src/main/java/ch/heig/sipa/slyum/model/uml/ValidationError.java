package ch.heig.sipa.slyum.model.uml;

/**
 * The reasons why a value or a change of the model is rejected. The user interface translates each code into a
 * localized message ({@code error.validation.<code>}); the model never shows a message itself.
 *
 * <p>Immutable, safe for concurrent use.</p>
 */
public enum ValidationError {

  /** A name is empty or holds a white space. */
  INVALID_NAME,

  /** A type is empty, holds a white space, or has dimensions of an array that are not well formed. */
  INVALID_TYPE,

  /** A multiplicity has a negative bound, or a lower bound above its upper bound. */
  INVALID_MULTIPLICITY,

  /** An abstract method is added to a class that is not abstract. */
  ABSTRACT_METHOD_IN_CONCRETE_CLASS,

  /** An interface would inherit from a class. */
  INTERFACE_INHERITS_CLASS,

  /**
   * An association class would be an end of its own association, directly or through the association of another
   * association class (UML 2.5.1, §11.8.2.4, AssociationClass {@code cannot_be_defined}: "An AssociationClass cannot
   * be defined between itself and something else").
   */
  ASSOCIATION_CLASS_CYCLE,

  /**
   * An end of the association of an association class would specialize the association class (UML 2.5.1, §11.8.2.4,
   * AssociationClass {@code cannot_be_defined}: no end type has the association class among its parents).
   */
  ASSOCIATION_CLASS_SPECIALIZED_END,

  /**
   * The whole of a composition would have an upper bound above one (UML 2.5.1, §9.9.17, Property
   * {@code multiplicity_of_composite}: "A multiplicity on the composing end of a composite aggregation must not have
   * an upper bound greater than 1").
   */
  COMPOSITE_MULTIPLICITY,

  /**
   * An association would have a second association class, or an association class would be attached to a second
   * association (UML 2.5.1, §11.5.3: an association class is one association, with the features of a class).
   */
  ASSOCIATION_CLASS_TAKEN,

  /**
   * A classifier would inherit from itself, directly or through other generalizations (UML 2.5.1, §9.9.4.8,
   * Classifier {@code no_cycles_in_generalization}: "Generalization hierarchies must be directed and acyclical").
   */
  INHERITANCE_CYCLE,

  /** An operation of an interface would not be abstract. */
  CONCRETE_METHOD_IN_INTERFACE,

  /** A multi-association would join fewer than three classifiers. */
  TOO_FEW_CLASSIFIERS,

  /** An element refers to an element that is not in the model. */
  UNKNOWN_ELEMENT,

  /**
   * An element is added twice to the model, two elements have the same identifier, or a classifier would be twice an
   * end of a multi-association.
   */
  DUPLICATE_ELEMENT

}
