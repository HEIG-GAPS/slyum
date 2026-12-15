package ch.heig.sipa.slyum.model.uml;

import java.util.List;
import java.util.Objects;

/**
 * A property of UML 2.5.1 (§9.5): an attribute of a classifier, or an end of an association (§11.5), one class as in
 * the specification (decided by the maintainer on 2026-12-11).
 *
 * <p><b>Attribute</b>: {@code [visibility] ['/'] name [':' type] ['[' multiplicity ']'] ['=' default]
 * ['{' modifier, … '}']} (§9.5.4), its type written as a {@link Type}; an attribute of class scope (static) is
 * underlined in the diagram. Its text can be typed directly in the diagram ({@link #setText(String)}), as in Slyum
 * 5.x: {@code -name : String}, the visibility and the type being optional.</p>
 *
 * <p><b>Association end</b> ({@link #Property(Classifier)}): its type is the classifier at this end
 * ({@link #getEndType()}), its name is the name of the role, possibly empty, shown with its visibility
 * ({@link #toEndText()}); its changes are reported as changes of its association. The whole of a composition (its
 * first end) has an upper bound of at most one (§9.9, {@code multiplicity_of_composite}).</p>
 *
 * <p><b>Modifiers</b> (§9.5.4), held for both kinds: {@code readOnly}, derived ({@code /}), {@code union} (derived
 * union), {@code ordered}, {@code unique} (by default; {@code nonunique} otherwise, {@code seq} for ordered and not
 * unique), {@code id}, {@code redefines} and {@code subsets} with the names of the properties, and constraints. The
 * diagram shows today {@code {readOnly}} only; the other modifiers are drawn and edited by the lot of the features
 * (beta.3 of the plan of the class diagram).</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class Property extends Member {

  /** The separator of the name and the type. */
  private static final String TYPE_SEPARATOR = ":";

  /** The name, valid for an attribute, possibly empty for an association end. */
  private String name;
  /** The type written, of an attribute; {@code null} for an association end. */
  private Type type;
  /** The classifier at this end of an association; {@code null} for an attribute. */
  private Classifier endType;
  /** The association of this end, set when the end is added to it; {@code null} for an attribute. */
  private Association association;
  /** The visibility; private by default, as in Slyum 5.x. */
  private Visibility visibility = Visibility.PRIVATE;
  /** The multiplicity; one by default (§9.5.4: without multiplicity, the multiplicity is 1). */
  private Multiplicity multiplicity = Multiplicity.ONE;
  /** {@code true} for a property of class scope. */
  private boolean isStatic;
  /** {@code true} for a property read only. */
  private boolean readOnly;
  /** {@code true} for a derived property, shown with {@code /}. */
  private boolean derived;
  /** {@code true} for a derived union, shown with {@code {union}}. */
  private boolean derivedUnion;
  /** {@code true} for an ordered collection. */
  private boolean ordered;
  /** {@code true} for a collection without duplicate, the default. */
  private boolean unique = true;
  /** {@code true} for a property that identifies the instances of its classifier, shown with {@code {id}}. */
  private boolean id;
  /** The default value, possibly empty. */
  private String defaultValue = "";
  /** The names of the properties this one redefines. */
  private List<String> redefined = List.of();
  /** The names of the properties this one subsets. */
  private List<String> subsetted = List.of();
  /** The constraints, each one a text shown in the braces. */
  private List<String> constraints = List.of();
  /** The kind of aggregation of the whole this property is a part of; none by default. */
  private AggregationKind aggregation = AggregationKind.NONE;
  /** {@code true} if the end can be navigated to from the other ends, the default. */
  private boolean navigable = true;
  /** The qualifiers of an association end, each one an attribute. */
  private List<Property> qualifiers = List.of();

  /**
   * Creates a private attribute.
   *
   * @param name the name, valid ({@link Names}).
   * @param type the type.
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   * @throws NullPointerException if the type is {@code null}.
   */
  public Property(final String name, final Type type) {
    this.name = Names.check(name);
    this.type = Objects.requireNonNull(type, "type");
  }

  /**
   * Creates an end of an association, without name, private, of multiplicity one.
   *
   * @param endType the classifier at this end.
   *
   * @throws NullPointerException if the classifier is {@code null}.
   */
  public Property(final Classifier endType) {
    this.name = "";
    this.endType = Objects.requireNonNull(endType, "endType");
  }

  /**
   * Returns a copy of this property, not attached to a classifier nor to an association.
   *
   * @return the copy, with the same values.
   */
  public Property copy() {
    final Property copy = endType == null ? new Property(name, type) : new Property(endType);
    copy.name = name;
    copy.visibility = visibility;
    copy.multiplicity = multiplicity;
    copy.isStatic = isStatic;
    copy.readOnly = readOnly;
    copy.derived = derived;
    copy.derivedUnion = derivedUnion;
    copy.ordered = ordered;
    copy.unique = unique;
    copy.id = id;
    copy.defaultValue = defaultValue;
    copy.redefined = redefined;
    copy.subsetted = subsetted;
    copy.constraints = constraints;
    copy.aggregation = aggregation;
    copy.navigable = navigable;
    copy.qualifiers = qualifiers.stream().map(Property::copy).toList();
    return copy;
  }

  // *******************************************************************************************************************
  // Association end
  // *******************************************************************************************************************

  /**
   * Tells whether the property is an end of an association.
   *
   * @return {@code true} for an end, {@code false} for an attribute.
   */
  public boolean isEnd() {
    return endType != null;
  }

  /**
   * Returns the association of this end.
   *
   * @return the association, or {@code null} for an attribute or before the end is added to its association.
   */
  public Association getAssociation() {
    return association;
  }

  /**
   * Attaches the end to its association.
   *
   * @param newAssociation the association.
   */
  void setAssociation(final Association newAssociation) {
    association = newAssociation;
  }

  /**
   * Returns the classifier at this end of an association.
   *
   * @return the classifier, or {@code null} for an attribute.
   */
  public Classifier getEndType() {
    return endType;
  }

  /**
   * Changes the classifier at this end of an association.
   *
   * @param newEndType the classifier.
   *
   * @throws ModelException with {@link ValidationError#UNKNOWN_ELEMENT} if the association is in a model that does not
   *     hold the classifier, with {@link ValidationError#DUPLICATE_ELEMENT} if the association is a
   *     multi-association of which the classifier is already another end, with
   *     {@link ValidationError#ASSOCIATION_CLASS_CYCLE} if an association class of the association would be reached
   *     from the classifier ({@link AssociationClass#reaches}), with
   *     {@link ValidationError#ASSOCIATION_CLASS_SPECIALIZED_END} if the classifier specializes an association class
   *     of the association; the end is then unchanged.
   * @throws IllegalStateException if the property is an attribute.
   * @throws NullPointerException if the classifier is {@code null}.
   */
  public void setEndType(final Classifier newEndType) {
    Objects.requireNonNull(newEndType, "endType");
    if (!isEnd()) {
      throw new IllegalStateException("An attribute has a type, not a classifier at an end.");
    }
    if (association != null) {
      check(association, newEndType);
    }
    endType = newEndType;
    changed();
  }

  /**
   * Checks a new classifier of this end against its association and the model of the association.
   *
   * @param owner the association of this end.
   * @param newEndType the classifier.
   *
   * @throws ModelException as {@link #setEndType}.
   */
  private void check(final Association owner, final Classifier newEndType) {
    owner.checkKnown(newEndType);
    if (owner instanceof Multi && owner.memberEndOf(newEndType).filter(end -> end != this).isPresent()) {
      throw new ModelException(ValidationError.DUPLICATE_ELEMENT);
    }
    final UmlModel model = owner.getModel();
    if (model == null) {
      return;
    }
    final List<AssociationClass> classes = model.elementsOf(AssociationClass.class).stream()
        .filter(associationClass -> associationClass.getAssociation() == owner).toList();
    if (classes.stream().anyMatch(associationClass -> AssociationClass.reaches(newEndType, associationClass))) {
      throw new ModelException(ValidationError.ASSOCIATION_CLASS_CYCLE);
    }
    if (classes.stream().anyMatch(associationClass -> model.specializes(newEndType, associationClass))) {
      throw new ModelException(ValidationError.ASSOCIATION_CLASS_SPECIALIZED_END);
    }
  }

  /**
   * Replaces the classifier at this end without check, for the exchange of the ends of an association, whose
   * classifiers stay the same.
   *
   * @param newEndType the classifier, already an end of the association.
   */
  void replaceEndType(final Classifier newEndType) {
    endType = newEndType;
  }

  /**
   * Returns the kind of aggregation (UML 2.5.1, §9.5.3, {@code aggregation}): on the end of a binary association
   * typed by the part, the diamond being drawn at the other end, the whole.
   *
   * @return none, shared ({@link AggregationKind#AGGREGATION}) or composite ({@link AggregationKind#COMPOSITION}).
   */
  public AggregationKind getAggregation() {
    return aggregation;
  }

  /**
   * Changes the kind of aggregation.
   *
   * @param newAggregation the kind.
   *
   * @throws ModelException with {@link ValidationError#AGGREGATION_ENDS} if the property is an end of an n-ary
   *     association, or of a binary association whose other end is an aggregation already (UML 2.5.1, §11.8.1,
   *     {@code binary_associations}); with {@link ValidationError#COMPOSITE_MULTIPLICITY} if it becomes a composition
   *     while the other end, the whole, has an upper bound above one.
   * @throws NullPointerException if the kind is {@code null}.
   */
  public void setAggregation(final AggregationKind newAggregation) {
    Objects.requireNonNull(newAggregation, "aggregation");
    if (newAggregation != AggregationKind.NONE) {
      final Property opposite = opposite();
      if (association instanceof Multi || (opposite != null && opposite.aggregation != AggregationKind.NONE)) {
        throw new ModelException(ValidationError.AGGREGATION_ENDS);
      }
      if (newAggregation == AggregationKind.COMPOSITION && opposite != null
          && !Binary.wholeAllowed(opposite.multiplicity)) {
        throw new ModelException(ValidationError.COMPOSITE_MULTIPLICITY);
      }
    }
    aggregation = newAggregation;
    changed();
  }

  /**
   * Changes the kind of aggregation without check nor notification, for the binary association that sets it.
   *
   * @param newAggregation the kind.
   */
  void putAggregation(final AggregationKind newAggregation) {
    aggregation = newAggregation;
  }

  /**
   * Tells whether the end is navigable (UML 2.5.1, §11.5.3): its instances can be reached from the other ends, an
   * arrow drawn at it.
   *
   * @return {@code true} for a navigable end, the default.
   */
  public boolean isNavigable() {
    return navigable;
  }

  /**
   * Changes whether the end is navigable.
   *
   * @param newNavigable {@code true} for a navigable end.
   */
  public void setNavigable(final boolean newNavigable) {
    navigable = newNavigable;
    changed();
  }

  /**
   * Changes whether the end is navigable without notification, for the binary association that sets it.
   *
   * @param newNavigable {@code true} for a navigable end.
   */
  void putNavigable(final boolean newNavigable) {
    navigable = newNavigable;
  }

  /**
   * Returns the qualifiers of an association end (UML 2.5.1, §11.5.4): the attributes, in a small rectangle at the end,
   * that select the instances at the other end.
   *
   * @return the qualifiers, in order, unmodifiable.
   */
  public List<Property> getQualifiers() {
    return List.copyOf(qualifiers);
  }

  /**
   * Changes the qualifiers of an association end.
   *
   * @param newQualifiers the qualifiers, attributes not attached to a classifier.
   *
   * @throws IllegalArgumentException if a qualifier is an association end or belongs to a classifier.
   * @throws NullPointerException if the list or a qualifier is {@code null}.
   */
  public void setQualifiers(final List<Property> newQualifiers) {
    final List<Property> checked = List.copyOf(newQualifiers);
    if (checked.stream().anyMatch(qualifier -> qualifier.isEnd() || qualifier.getOwner() != null)) {
      throw new IllegalArgumentException("A qualifier is an attribute of no classifier.");
    }
    qualifiers = checked;
    changed();
  }

  /**
   * Returns the other end of a binary association.
   *
   * @return the other end, or {@code null} for an attribute or an end of an n-ary association.
   */
  Property opposite() {
    if (!(association instanceof Binary binary)) {
      return null;
    }
    return binary.getFirst() == this ? binary.getSecond() : binary.getFirst();
  }

  /**
   * Returns the name of the role at this end in the notation, as Slyum 5.x shows it.
   *
   * @return the visibility symbol followed by the name, e.g. {@code -owner}, or an empty text without name.
   */
  public String toEndText() {
    return name.isEmpty() ? "" : (visibility.symbol() + name);
  }

  /**
   * Reports a change of an end as a change of its association, a change of an attribute as a change of its
   * classifier.
   */
  @Override
  void changed() {
    if (association != null) {
      association.changed();
    } else {
      super.changed();
    }
  }

  // *******************************************************************************************************************
  // Common values
  // *******************************************************************************************************************

  /**
   * Returns the name.
   *
   * @return the name; empty for an end without role name.
   */
  public String getName() {
    return name;
  }

  /**
   * Changes the name.
   *
   * @param newName the name, valid ({@link Names}); empty for no role name, at an end of an association only.
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   */
  public void setName(final String newName) {
    name = isEnd() && newName.isEmpty() ? "" : Names.check(newName);
    changed();
  }

  /**
   * Returns the type written of an attribute.
   *
   * @return the type, or {@code null} for an end, whose type is its classifier ({@link #getEndType()}).
   */
  public Type getType() {
    return type;
  }

  /**
   * Changes the type written of an attribute.
   *
   * @param newType the type.
   *
   * @throws IllegalStateException if the property is an end of an association.
   * @throws NullPointerException if the type is {@code null}.
   */
  public void setType(final Type newType) {
    Objects.requireNonNull(newType, "type");
    if (isEnd()) {
      throw new IllegalStateException("An end of an association is typed by its classifier.");
    }
    type = newType;
    changed();
  }

  /**
   * Returns the visibility.
   *
   * @return the visibility.
   */
  public Visibility getVisibility() {
    return visibility;
  }

  /**
   * Changes the visibility.
   *
   * @param newVisibility the visibility.
   *
   * @throws NullPointerException if the visibility is {@code null}.
   */
  public void setVisibility(final Visibility newVisibility) {
    visibility = Objects.requireNonNull(newVisibility, "visibility");
    changed();
  }

  /**
   * Returns the multiplicity.
   *
   * @return the multiplicity, one by default.
   */
  public Multiplicity getMultiplicity() {
    return multiplicity;
  }

  /**
   * Changes the multiplicity.
   *
   * @param newMultiplicity the multiplicity.
   *
   * @throws ModelException with {@link ValidationError#COMPOSITE_MULTIPLICITY} if this property is the whole of a
   *                        composition, the other end of a composite end, and the upper bound is above one; the
   *                        property is then unchanged.
   * @throws NullPointerException if the multiplicity is {@code null}.
   */
  public void setMultiplicity(final Multiplicity newMultiplicity) {
    Objects.requireNonNull(newMultiplicity, "multiplicity");
    final Property opposite = opposite();
    if (opposite != null && opposite.aggregation == AggregationKind.COMPOSITION
        && !Binary.wholeAllowed(newMultiplicity)) {
      throw new ModelException(ValidationError.COMPOSITE_MULTIPLICITY);
    }
    multiplicity = newMultiplicity;
    changed();
  }

  /**
   * Tells whether the property is of class scope.
   *
   * @return {@code true} for a static property.
   */
  public boolean isStatic() {
    return isStatic;
  }

  /**
   * Changes the scope of the property.
   *
   * @param newStatic {@code true} for a property of class scope.
   */
  public void setStatic(final boolean newStatic) {
    isStatic = newStatic;
    changed();
  }

  /**
   * Tells whether the property is read only ({@code {readOnly}}).
   *
   * @return {@code true} for a property read only.
   */
  public boolean isReadOnly() {
    return readOnly;
  }

  /**
   * Changes whether the property is read only.
   *
   * @param newReadOnly {@code true} for a property read only.
   */
  public void setReadOnly(final boolean newReadOnly) {
    readOnly = newReadOnly;
    changed();
  }

  /**
   * Returns the default value.
   *
   * @return the default value, empty if there is none.
   */
  public String getDefaultValue() {
    return defaultValue;
  }

  /**
   * Changes the default value.
   *
   * @param newDefaultValue the default value, empty for none.
   *
   * @throws NullPointerException if the value is {@code null}.
   */
  public void setDefaultValue(final String newDefaultValue) {
    defaultValue = Objects.requireNonNull(newDefaultValue, "defaultValue");
    changed();
  }

  // *******************************************************************************************************************
  // Modifiers (§9.5.4)
  // *******************************************************************************************************************

  /**
   * Tells whether the property is derived, shown with {@code /} before its name.
   *
   * @return {@code true} for a derived property.
   */
  public boolean isDerived() {
    return derived;
  }

  /**
   * Changes whether the property is derived.
   *
   * @param newDerived {@code true} for a derived property.
   */
  public void setDerived(final boolean newDerived) {
    derived = newDerived;
    changed();
  }

  /**
   * Tells whether the property is a derived union ({@code {union}}).
   *
   * @return {@code true} for a derived union.
   */
  public boolean isDerivedUnion() {
    return derivedUnion;
  }

  /**
   * Changes whether the property is a derived union.
   *
   * @param newDerivedUnion {@code true} for a derived union.
   */
  public void setDerivedUnion(final boolean newDerivedUnion) {
    derivedUnion = newDerivedUnion;
    changed();
  }

  /**
   * Tells whether the values are ordered ({@code {ordered}}, {@code {seq}} when they are not unique).
   *
   * @return {@code true} for ordered values.
   */
  public boolean isOrdered() {
    return ordered;
  }

  /**
   * Changes whether the values are ordered.
   *
   * @param newOrdered {@code true} for ordered values.
   */
  public void setOrdered(final boolean newOrdered) {
    ordered = newOrdered;
    changed();
  }

  /**
   * Tells whether the values are unique, the default; {@code {nonunique}} otherwise.
   *
   * @return {@code true} for values without duplicate.
   */
  public boolean isUnique() {
    return unique;
  }

  /**
   * Changes whether the values are unique.
   *
   * @param newUnique {@code true} for values without duplicate.
   */
  public void setUnique(final boolean newUnique) {
    unique = newUnique;
    changed();
  }

  /**
   * Tells whether the property identifies the instances of its classifier ({@code {id}}).
   *
   * @return {@code true} for an identifier.
   */
  public boolean isId() {
    return id;
  }

  /**
   * Changes whether the property identifies the instances of its classifier.
   *
   * @param newId {@code true} for an identifier.
   */
  public void setId(final boolean newId) {
    id = newId;
    changed();
  }

  /**
   * Returns the names of the properties this one redefines ({@code {redefines name}}).
   *
   * @return the names, in order, unmodifiable.
   */
  public List<String> getRedefined() {
    return List.copyOf(redefined);
  }

  /**
   * Changes the properties this one redefines.
   *
   * @param names the names of the properties, each one valid ({@link Names}).
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if a name is not valid.
   */
  public void setRedefined(final List<String> names) {
    redefined = Names.checkAll(names);
    changed();
  }

  /**
   * Returns the names of the properties this one subsets ({@code {subsets name}}).
   *
   * @return the names, in order, unmodifiable.
   */
  public List<String> getSubsetted() {
    return List.copyOf(subsetted);
  }

  /**
   * Changes the properties this one subsets.
   *
   * @param names the names of the properties, each one valid ({@link Names}).
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if a name is not valid.
   */
  public void setSubsetted(final List<String> names) {
    subsetted = Names.checkAll(names);
    changed();
  }

  /**
   * Returns the constraints of the property, shown in its braces.
   *
   * @return the constraints, in order, unmodifiable.
   */
  public List<String> getConstraints() {
    return List.copyOf(constraints);
  }

  /**
   * Changes the constraints of the property.
   *
   * @param newConstraints the constraints, each one a text not blank, stripped.
   *
   * @throws IllegalArgumentException if a constraint is blank.
   * @throws NullPointerException if the list or a constraint is {@code null}.
   */
  public void setConstraints(final List<String> newConstraints) {
    constraints = Names.texts(newConstraints);
    changed();
  }

  // *******************************************************************************************************************
  // Text of an attribute
  // *******************************************************************************************************************

  /**
   * Changes the visibility, the name and the type from a text typed in the diagram:
   * {@code [visibility] name [: type]}. The parts not typed keep their value.
   *
   * @param text the text typed.
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} or {@link ValidationError#INVALID_TYPE} if the
   *                        name or the type is not valid; the attribute is then unchanged.
   */
  public void setText(final String text) {
    String rest = text.strip();
    Visibility newVisibility = visibility;
    if (!rest.isEmpty()) {
      final var symbol = Visibility.ofSymbol(rest.charAt(0));
      if (symbol.isPresent()) {
        newVisibility = symbol.get();
        rest = rest.substring(1);
      }
    }
    final int separator = rest.indexOf(TYPE_SEPARATOR);
    final String newName = Names.check((separator < 0 ? rest : rest.substring(0, separator)).strip());
    final Type newType = separator < 0 ? type : new Type(rest.substring(separator + 1).strip());
    name = newName;
    type = newType;
    visibility = newVisibility;
    changed();
  }

  /**
   * Returns the attribute in the UML 2.5.1 notation (§9.5.4): with its type, without default value, with the property
   * {@code {readOnly}} of a constant (decided by the maintainer on 2026-12-10).
   *
   * @return e.g. {@code - name : String} or {@code + MAX : int {readOnly}}.
   */
  public String toText() {
    return toEditText() + properties();
  }

  /**
   * Returns the attribute in the UML 2.5.1 notation without its type, as a diagram that hides the types shows it:
   * without default value, with the property {@code {readOnly}} of a constant.
   *
   * @return e.g. {@code - name} or {@code + MAX {readOnly}}.
   */
  public String toTextWithoutType() {
    return visibility.symbol() + " " + name + properties();
  }

  /**
   * Returns the text of the attribute edited in the diagram: the parts read by {@link #setText(String)}, its
   * visibility, its name and its type, without its properties.
   *
   * @return e.g. {@code + MAX : int}.
   */
  public String toEditText() {
    return visibility.symbol() + " " + name + " " + TYPE_SEPARATOR + " " + type;
  }

  /**
   * Returns the properties of the attribute shown after it.
   *
   * @return {@code " {readOnly}"} for a constant, an empty text otherwise.
   */
  private String properties() {
    return readOnly ? " {readOnly}" : "";
  }

}
