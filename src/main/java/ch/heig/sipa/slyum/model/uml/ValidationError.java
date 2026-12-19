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

  /**
   * A property of a parameter is not one of UML 2.5.1 (§9.4.4): {@code ordered}, {@code unordered}, {@code unique},
   * {@code nonunique}, {@code seq}, {@code sequence}, {@code exception} or {@code stream}.
   */
  UNKNOWN_PROPERTY,

  /** An abstract method is added to a class that is not abstract. */
  ABSTRACT_METHOD_IN_CONCRETE_CLASS,

  /** An interface would inherit from a class. */
  INTERFACE_INHERITS_CLASS,

  /**
   * A class would inherit from an interface: it realizes it (UML 2.5.1, §9.9.4.8, Classifier {@code specialize_type},
   * and §10.4.3, InterfaceRealization).
   */
  CLASS_INHERITS_INTERFACE,

  /** An interface realization would not go from a class to an interface (UML 2.5.1, §10.5.6). */
  INTERFACE_REALIZATION_ENDS,

  /**
   * A generalization would join classifiers of incompatible kinds, such as a data type and a signal (UML 2.5.1,
   * §9.9.4.8, Classifier {@code specialize_type}).
   */
  GENERALIZATION_KINDS,

  /** A signal would have an operation: it has attributes only (UML 2.5.1, §10.3). */
  SIGNAL_OPERATION,

  /**
   * The generalizations of a generalization set would not share their general classifier (UML 2.5.1, §9.9.8,
   * GeneralizationSet {@code generalization_same_classifier}).
   */
  GENERALIZATION_SET,

  /**
   * A template binding would substitute a parameter that its template does not have (UML 2.5.1, §7.8.15,
   * TemplateBinding {@code parameter_substitution_formal}).
   */
  TEMPLATE_BINDING,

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
   * An end of an n-ary association would be an aggregation, or both ends of a binary association (UML 2.5.1, §11.8.1,
   * Association {@code binary_associations}: only a binary association is an aggregation, one of its ends only).
   */
  AGGREGATION_ENDS,

  /**
   * A class that is an association class already would become the association class of another association (UML
   * 2.5.1, §11.5.3: an association class is one association, with the features of a class).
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

  /**
   * A classifier would be nested in a classifier that is not a class nor an interface, or in a second one (UML 2.5.1,
   * §9.2, Class and Interface {@code nestedClassifier}: a classifier has one owner).
   */
  NESTING_OWNER,

  /** A classifier would be nested in itself, directly or through other classifiers (the ownership is a tree). */
  NESTING_CYCLE,

  /**
   * A package would own itself, directly or through other packages (UML 2.5.1, §7.8.12, Namespace: the ownership of
   * the elements is a tree).
   */
  PACKAGE_CYCLE,

  /** An element refers to an element that is not in the model. */
  UNKNOWN_ELEMENT,

  /**
   * An element is added twice to the model, two elements have the same identifier, or a classifier would be twice an
   * end of a multi-association.
   */
  DUPLICATE_ELEMENT,

  /** A diagram would show a relation without all its classifiers. */
  RELATION_ENDS_HIDDEN

}
