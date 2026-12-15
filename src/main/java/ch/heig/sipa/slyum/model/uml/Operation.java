package ch.heig.sipa.slyum.model.uml;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * An operation of a class or of an interface, or a constructor, in the UML 2.5.1 notation (§9.6.4, §2.2 of AGENTS.md):
 * {@code visibility name (parameters) : return type}, nothing after the parentheses for an operation without result
 * (the type {@link Type#VOID} of the format); an operation of class scope (static) is underlined, an abstract operation
 * of a class is followed by {@code {abstract}} (decided by the maintainer on 2026-12-10), the operations of an
 * interface being abstract without saying it; a constructor is an operation with the stereotype «Create» returning
 * its class (§11.4.4, §22.3).
 *
 * <p>Rules (as Slyum 5.x): only an abstract classifier can have an abstract operation; a constructor is neither
 * static nor abstract and has no return type of its own. The text of an operation can be typed directly in the
 * diagram ({@link #setText(String)}): {@code +name(a : int, b : String) : String}, every part being optional but the
 * name.</p>
 *
 * <p><b>Properties</b> (§9.6.4), held by the model: {@code query}, the multiplicity of the result and whether its
 * values are ordered and unique, the names of the operations it redefines ({@code redefines}), the types of the
 * exceptions it raises (§9.6.3, {@code raisedException}) and its constraints. The diagram shows today the visibility,
 * the name, the parameters, the result and {@code {abstract}}; the other properties are drawn and edited by the lot
 * of the features (beta.3 of the plan of the class diagram).</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class Operation extends Member {

  /** The keyword of a constructor, the stereotype «Create» of the standard profile (UML 2.5.1, §22.3). */
  public static final String CREATE = "«Create»";
  /** The property of an abstract operation (decided by the maintainer on 2026-12-10). */
  public static final String ABSTRACT = "{abstract}";
  /** The separator of a name and its type. */
  private static final String TYPE_SEPARATOR = ":";
  /** The separator of the parameters. */
  private static final String PARAMETER_SEPARATOR = ",";

  /** {@code true} for a constructor. */
  private final boolean constructor;
  /** The name. */
  private String name;
  /** The return type; {@link Type#VOID} for a constructor. */
  private Type returnType;
  /** The visibility. */
  private Visibility visibility;
  /** {@code true} for an operation of class scope. */
  private boolean isStatic;
  /** {@code true} for an abstract operation. */
  private boolean isAbstract;
  /** The parameters, in order. */
  private final List<Parameter> parameters = new ArrayList<>();
  /** How the parameters are shown. */
  private ParametersView parametersView = ParametersView.DEFAULT;
  /** {@code true} for an operation that does not change the state of the system ({@code {query}}). */
  private boolean query;
  /** The multiplicity of the result; one by default. */
  private Multiplicity resultMultiplicity = Multiplicity.ONE;
  /** {@code true} if the values of the result are ordered. */
  private boolean resultOrdered;
  /** {@code true} if the values of the result are unique, the default. */
  private boolean resultUnique = true;
  /** The names of the operations this one redefines. */
  private List<String> redefined = List.of();
  /** The types of the exceptions the operation raises. */
  private List<Type> raisedExceptions = List.of();
  /** The constraints, each one a text shown in the braces. */
  private List<String> constraints = List.of();

  /**
   * Creates an operation without parameter.
   *
   * @param name the name, valid ({@link Names}).
   * @param returnType the return type.
   * @param visibility the visibility.
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   * @throws NullPointerException if the return type or the visibility is {@code null}.
   */
  public Operation(final String name, final Type returnType, final Visibility visibility) {
    this(name, returnType, visibility, false);
  }

  /**
   * Creates an operation or a constructor without parameter.
   *
   * @param name the name, valid ({@link Names}).
   * @param returnType the return type, ignored for a constructor.
   * @param visibility the visibility.
   * @param constructor {@code true} for a constructor.
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   * @throws NullPointerException if the return type or the visibility is {@code null}.
   */
  private Operation(final String name, final Type returnType, final Visibility visibility, final boolean constructor) {
    this.name = Names.check(name);
    this.returnType = constructor ? Type.VOID : Objects.requireNonNull(returnType, "returnType");
    this.visibility = Objects.requireNonNull(visibility, "visibility");
    this.constructor = constructor;
  }

  /**
   * Creates a constructor without parameter.
   *
   * @param name the name, normally the name of the class, valid ({@link Names}).
   * @param visibility the visibility.
   *
   * @return the constructor.
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   */
  public static Operation constructor(final String name, final Visibility visibility) {
    return new Operation(name, Type.VOID, visibility, true);
  }

  /**
   * Returns a copy of this operation, not attached to a classifier.
   *
   * @return the copy, with the same values and parameters.
   */
  public Operation copy() {
    final Operation copy = new Operation(name, returnType, visibility, constructor);
    copy.isStatic = isStatic;
    copy.isAbstract = isAbstract;
    copy.parameters.addAll(parameters);
    copy.parametersView = parametersView;
    copy.query = query;
    copy.resultMultiplicity = resultMultiplicity;
    copy.resultOrdered = resultOrdered;
    copy.resultUnique = resultUnique;
    copy.redefined = redefined;
    copy.raisedExceptions = raisedExceptions;
    copy.constraints = constraints;
    return copy;
  }

  /**
   * Tells whether the operation is a query, which does not change the state of the system ({@code {query}}).
   *
   * @return {@code true} for a query.
   */
  public boolean isQuery() {
    return query;
  }

  /**
   * Changes whether the operation is a query.
   *
   * @param newQuery {@code true} for a query.
   */
  public void setQuery(final boolean newQuery) {
    query = newQuery;
    changed();
  }

  /**
   * Returns the multiplicity of the result.
   *
   * @return the multiplicity, one by default.
   */
  public Multiplicity getResultMultiplicity() {
    return resultMultiplicity;
  }

  /**
   * Changes the multiplicity of the result.
   *
   * @param newMultiplicity the multiplicity.
   *
   * @throws NullPointerException if the multiplicity is {@code null}.
   */
  public void setResultMultiplicity(final Multiplicity newMultiplicity) {
    resultMultiplicity = Objects.requireNonNull(newMultiplicity, "multiplicity");
    changed();
  }

  /**
   * Tells whether the values of the result are ordered ({@code {ordered}}).
   *
   * @return {@code true} for ordered values.
   */
  public boolean isResultOrdered() {
    return resultOrdered;
  }

  /**
   * Changes whether the values of the result are ordered.
   *
   * @param newOrdered {@code true} for ordered values.
   */
  public void setResultOrdered(final boolean newOrdered) {
    resultOrdered = newOrdered;
    changed();
  }

  /**
   * Tells whether the values of the result are unique, the default; {@code {nonunique}} otherwise.
   *
   * @return {@code true} for values without duplicate.
   */
  public boolean isResultUnique() {
    return resultUnique;
  }

  /**
   * Changes whether the values of the result are unique.
   *
   * @param newUnique {@code true} for values without duplicate.
   */
  public void setResultUnique(final boolean newUnique) {
    resultUnique = newUnique;
    changed();
  }

  /**
   * Returns the names of the operations this one redefines ({@code {redefines name}}).
   *
   * @return the names, in order, unmodifiable.
   */
  public List<String> getRedefined() {
    return List.copyOf(redefined);
  }

  /**
   * Changes the operations this one redefines.
   *
   * @param names the names of the operations, each one valid ({@link Names}).
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if a name is not valid.
   */
  public void setRedefined(final List<String> names) {
    redefined = Names.checkAll(names);
    changed();
  }

  /**
   * Returns the types of the exceptions the operation raises.
   *
   * @return the types, in order, unmodifiable.
   */
  public List<Type> getRaisedExceptions() {
    return List.copyOf(raisedExceptions);
  }

  /**
   * Changes the types of the exceptions the operation raises.
   *
   * @param types the types.
   *
   * @throws NullPointerException if the list or a type is {@code null}.
   */
  public void setRaisedExceptions(final List<Type> types) {
    raisedExceptions = List.copyOf(types);
    changed();
  }

  /**
   * Returns the constraints of the operation, shown in its braces.
   *
   * @return the constraints, in order, unmodifiable.
   */
  public List<String> getConstraints() {
    return List.copyOf(constraints);
  }

  /**
   * Changes the constraints of the operation.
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

  /**
   * Tells whether this operation is a constructor.
   *
   * @return {@code true} for a constructor.
   */
  public boolean isConstructor() {
    return constructor;
  }

  /**
   * Returns the name.
   *
   * @return the name.
   */
  public String getName() {
    return name;
  }

  /**
   * Changes the name.
   *
   * @param newName the name, valid ({@link Names}).
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   */
  public void setName(final String newName) {
    name = Names.check(newName);
    changed();
  }

  /**
   * Returns the return type.
   *
   * @return the return type, {@link Type#VOID} for a constructor.
   */
  public Type getReturnType() {
    return returnType;
  }

  /**
   * Changes the return type; a constructor keeps no return type.
   *
   * @param newType the return type.
   *
   * @throws NullPointerException if the type is {@code null}.
   */
  public void setReturnType(final Type newType) {
    Objects.requireNonNull(newType, "returnType");
    if (constructor) {
      return;
    }
    returnType = newType;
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
   * Tells whether the operation is of class scope; a constructor never is.
   *
   * @return {@code true} for a static operation.
   */
  public boolean isStatic() {
    return isStatic;
  }

  /**
   * Changes the scope of the operation; a constructor stays of instance scope.
   *
   * @param newStatic {@code true} for an operation of class scope.
   */
  public void setStatic(final boolean newStatic) {
    if (constructor) {
      return;
    }
    isStatic = newStatic;
    changed();
  }

  /**
   * Tells whether the operation is abstract; a constructor never is.
   *
   * @return {@code true} for an abstract operation.
   */
  public boolean isAbstract() {
    return isAbstract;
  }

  /**
   * Changes whether the operation is abstract; a constructor stays concrete.
   *
   * @param newAbstract {@code true} for an abstract operation.
   *
   * @throws ModelException with {@link ValidationError#ABSTRACT_METHOD_IN_CONCRETE_CLASS} if the operation becomes
   *                        abstract in a classifier that is not abstract, with
   *                        {@link ValidationError#CONCRETE_METHOD_IN_INTERFACE} if an operation of an interface
   *                        would stop being abstract.
   */
  public void setAbstract(final boolean newAbstract) {
    if (constructor) {
      return;
    }
    if (newAbstract && getOwner() instanceof SimpleClassifier entity && !entity.isAbstract()) {
      throw new ModelException(ValidationError.ABSTRACT_METHOD_IN_CONCRETE_CLASS);
    }
    if (!newAbstract && getOwner() instanceof Interface) {
      throw new ModelException(ValidationError.CONCRETE_METHOD_IN_INTERFACE);
    }
    isAbstract = newAbstract;
    changed();
  }

  /**
   * Makes the operation abstract or concrete without checking its classifier: used by the classifier itself when it
   * changes.
   *
   * @param newAbstract {@code true} for an abstract operation.
   */
  void forceAbstract(final boolean newAbstract) {
    isAbstract = newAbstract && !constructor;
  }

  /**
   * Returns the parameters.
   *
   * @return the parameters, in order, unmodifiable.
   */
  public List<Parameter> getParameters() {
    return List.copyOf(parameters);
  }

  /**
   * Replaces the parameters.
   *
   * @param newParameters the parameters, in order.
   *
   * @throws NullPointerException if the list or a parameter is {@code null}.
   */
  public void setParameters(final List<Parameter> newParameters) {
    final List<Parameter> checked = List.copyOf(newParameters);
    parameters.clear();
    parameters.addAll(checked);
    changed();
  }

  /**
   * Returns how the parameters are shown.
   *
   * @return the choice of the operation, {@link ParametersView#DEFAULT} for the choice of the diagram.
   */
  public ParametersView getParametersView() {
    return parametersView;
  }

  /**
   * Changes how the parameters are shown.
   *
   * @param newView the choice of the operation, {@link ParametersView#DEFAULT} for the choice of the diagram.
   *
   * @throws NullPointerException if the choice is {@code null}.
   */
  public void setParametersView(final ParametersView newView) {
    parametersView = Objects.requireNonNull(newView, "parametersView");
    changed();
  }

  /**
   * Changes the visibility, the name, the parameters and the return type from a text typed in the diagram:
   * {@code [visibility] name [( [name : type [, name : type]...] ) [: type]]}. The parts not typed keep their value;
   * the parameters typed replace the parameters when the parentheses are typed, and the operation then has no result
   * if no type follows them ({@link Type#VOID}).
   *
   * @param text the text typed.
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} or {@link ValidationError#INVALID_TYPE} if a
   *                        name or a type is not valid; the operation is then unchanged.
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
    final int open = rest.indexOf('(');
    final int close = rest.lastIndexOf(')');
    final String newName = Names.check((open < 0 ? rest : rest.substring(0, open)).strip());
    List<Parameter> newParameters = parameters;
    Type newType = returnType;
    if (open >= 0) {
      final int end = close > open ? close : rest.length();
      newParameters = parseParameters(rest.substring(open + 1, end));
      final String after = close > open ? rest.substring(close + 1).strip() : "";
      final String typed = after.startsWith(TYPE_SEPARATOR) ? after.substring(1).strip() : "";
      newType = typed.isEmpty() ? Type.VOID : new Type(typed);
    }
    name = newName;
    visibility = newVisibility;
    final List<Parameter> copied = List.copyOf(newParameters);
    parameters.clear();
    parameters.addAll(copied);
    if (!constructor) {
      returnType = newType;
    }
    changed();
  }

  /**
   * Reads the parameters typed between the parentheses of an operation: {@code name : type} separated by commas; an
   * empty part is ignored.
   *
   * @param text the text between the parentheses.
   *
   * @return the parameters, in order.
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} or {@link ValidationError#INVALID_TYPE} if a
   *                        parameter has no type, or a name or a type is not valid.
   */
  private static List<Parameter> parseParameters(final String text) {
    final List<Parameter> result = new ArrayList<>();
    for (final String part : text.split(PARAMETER_SEPARATOR)) {
      if (part.isBlank()) {
        continue;
      }
      final int separator = part.indexOf(TYPE_SEPARATOR);
      if (separator < 0) {
        throw new ModelException(ValidationError.INVALID_TYPE);
      }
      result.add(new Parameter(part.substring(0, separator).strip(),
                               new Type(part.substring(separator + 1).strip())));
    }
    return result;
  }

  /**
   * Returns the operation in the UML 2.5.1 notation (§9.6.4), with its return type (for a constructor, its class):
   * {@code «Create» + Person (name : String) : Person} for a constructor, {@code + area () : double {abstract}} for an
   * abstract operation of a class, {@code + print ()} for an operation without result.
   *
   * @param view how the parameters are shown; {@link ParametersView#DEFAULT} shows names and types.
   *
   * @return the text of the operation.
   */
  public String toText(final ParametersView view) {
    return text(view, resultText());
  }

  /**
   * Returns the operation in the UML 2.5.1 notation without its return type, as a diagram that hides the types shows
   * it: {@code «Create» + Person (name : String)}, {@code + area () {abstract}}.
   *
   * @param view how the parameters are shown; {@link ParametersView#DEFAULT} shows names and types.
   *
   * @return the text of the operation.
   */
  public String toTextWithoutType(final ParametersView view) {
    return text(view, "");
  }

  /**
   * Builds the text of the operation: the keyword of a constructor, its signature, the given result and the property
   * of an abstract operation of a class.
   *
   * @param view how the parameters are shown.
   * @param result the result with its separator, or an empty text to hide it.
   *
   * @return the text of the operation.
   */
  private String text(final ParametersView view, final String result) {
    final String keyword = constructor ? (CREATE + " ") : "";
    final String properties = (isAbstract && !(getOwner() instanceof Interface)) ? (" " + ABSTRACT) : "";
    return keyword + signature(view) + result + properties;
  }

  /**
   * Returns the text of the operation edited in the diagram: the parts read by {@link #setText(String)}, without the
   * keyword of a constructor nor the properties.
   *
   * @return e.g. {@code + go (a : int) : String}, {@code + print ()} for an operation without result.
   */
  public String toEditText() {
    return signature(ParametersView.DEFAULT) + (constructor ? "" : resultText());
  }

  /**
   * Returns the visibility, the name and the parameters of the operation.
   *
   * @param view how the parameters are shown; {@link ParametersView#DEFAULT} shows names and types.
   *
   * @return e.g. {@code + go (a : int)}.
   */
  private String signature(final ParametersView view) {
    final String shown = parameters.stream().map(parameter -> switch (view) {
      case NAME -> parameter.name();
      case TYPE -> parameter.type().toString();
      case NOTHING -> "";
      case DEFAULT, TYPE_AND_NAME -> parameter.toString();
    }).collect(Collectors.joining(", "));
    return visibility.symbol() + " " + name + " (" + (view == ParametersView.NOTHING ? "" : shown) + ")";
  }

  /**
   * Returns the result of the operation with its separator: the return type, the class of a constructor.
   *
   * @return e.g. {@code " : String"}; an empty text for an operation without result ({@link Type#VOID}) or a
   *         constructor not attached to a classifier yet.
   */
  private String resultText() {
    if (constructor) {
      return getOwner() == null ? "" : (" " + TYPE_SEPARATOR + " " + getOwner().getName());
    }
    return Type.VOID.equals(returnType) ? "" : (" " + TYPE_SEPARATOR + " " + returnType);
  }

}
