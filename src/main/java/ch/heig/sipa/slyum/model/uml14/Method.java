package ch.heig.sipa.slyum.model.uml14;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * An operation of a class or of an interface, or a constructor: {@code visibility name (parameters) : return type};
 * an operation of class scope (static) is underlined, an abstract operation in italics (§2.1 of AGENTS.md).
 *
 * <p>Rules (as Slyum 5.x): only an abstract classifier can have an abstract operation; a constructor is neither
 * static nor abstract and has no return type. The text of an operation can be typed directly in the diagram
 * ({@link #setText(String)}): {@code +name(a : int, b : String) : void}, every part being optional but the name.</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class Method extends Member {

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
  public Method(final String name, final Type returnType, final Visibility visibility) {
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
  private Method(final String name, final Type returnType, final Visibility visibility, final boolean constructor) {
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
  public static Method constructor(final String name, final Visibility visibility) {
    return new Method(name, Type.VOID, visibility, true);
  }

  /**
   * Returns a copy of this operation, not attached to a classifier.
   *
   * @return the copy, with the same values and parameters.
   */
  public Method copy() {
    final Method copy = new Method(name, returnType, visibility, constructor);
    copy.isStatic = isStatic;
    copy.isAbstract = isAbstract;
    copy.parameters.addAll(parameters);
    copy.parametersView = parametersView;
    return copy;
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
    if (newAbstract && getOwner() instanceof SimpleEntity entity && !entity.isAbstract()) {
      throw new ModelException(ValidationError.ABSTRACT_METHOD_IN_CONCRETE_CLASS);
    }
    if (!newAbstract && getOwner() instanceof InterfaceEntity) {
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
   * the parameters typed replace the parameters when the parentheses are typed.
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
      if (after.startsWith(TYPE_SEPARATOR)) {
        newType = new Type(after.substring(1).strip());
      }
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
   * Returns the operation in the UML notation, as Slyum 5.x shows it: {@code + name (a : int) : void}.
   *
   * @param view how the parameters are shown; {@link ParametersView#DEFAULT} shows names and types.
   * @param withReturnType {@code true} to show the return type (never shown for a constructor).
   *
   * @return the text of the operation.
   */
  public String toText(final ParametersView view, final boolean withReturnType) {
    final String shown = parameters.stream().map(parameter -> switch (view) {
      case NAME -> parameter.name();
      case TYPE -> parameter.type().toString();
      case NOTHING -> "";
      case DEFAULT, TYPE_AND_NAME -> parameter.toString();
    }).collect(Collectors.joining(", "));
    final String signature = visibility.symbol() + " " + name + " (" + (view == ParametersView.NOTHING ? "" : shown)
                             + ")";
    return (withReturnType && !constructor) ? (signature + " " + TYPE_SEPARATOR + " " + returnType) : signature;
  }

}
