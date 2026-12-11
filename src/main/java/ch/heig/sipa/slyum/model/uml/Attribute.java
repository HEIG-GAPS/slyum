package ch.heig.sipa.slyum.model.uml;

import java.util.Objects;

/**
 * An attribute of a class or of an interface: {@code visibility name : type = default value}; an attribute of class
 * scope (static) is underlined in the diagram (§2.2 of AGENTS.md).
 *
 * <p>The text of an attribute can be typed directly in the diagram ({@link #setText(String)}), as in Slyum 5.x:
 * {@code -name : String}, the visibility and the type being optional.</p>
 *
 * <p>Not thread-safe, as its model.</p>
 */
public final class Attribute extends Member {

  /** The separator of the name and the type. */
  private static final String TYPE_SEPARATOR = ":";

  /** The name. */
  private String name;
  /** The type. */
  private Type type;
  /** The visibility; private by default, as in Slyum 5.x. */
  private Visibility visibility = Visibility.PRIVATE;
  /** {@code true} for an attribute of class scope. */
  private boolean isStatic;
  /** {@code true} for a constant (read only). */
  private boolean constant;
  /** The default value, possibly empty. */
  private String defaultValue = "";

  /**
   * Creates a private attribute.
   *
   * @param name the name, valid ({@link Names}).
   * @param type the type.
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   * @throws NullPointerException if the type is {@code null}.
   */
  public Attribute(final String name, final Type type) {
    this.name = Names.check(name);
    this.type = Objects.requireNonNull(type, "type");
  }

  /**
   * Returns a copy of this attribute, not attached to a classifier.
   *
   * @return the copy, with the same values.
   */
  public Attribute copy() {
    final Attribute copy = new Attribute(name, type);
    copy.visibility = visibility;
    copy.isStatic = isStatic;
    copy.constant = constant;
    copy.defaultValue = defaultValue;
    return copy;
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
   * Returns the type.
   *
   * @return the type.
   */
  public Type getType() {
    return type;
  }

  /**
   * Changes the type.
   *
   * @param newType the type.
   *
   * @throws NullPointerException if the type is {@code null}.
   */
  public void setType(final Type newType) {
    type = Objects.requireNonNull(newType, "type");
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
   * Tells whether the attribute is of class scope.
   *
   * @return {@code true} for a static attribute.
   */
  public boolean isStatic() {
    return isStatic;
  }

  /**
   * Changes the scope of the attribute.
   *
   * @param newStatic {@code true} for an attribute of class scope.
   */
  public void setStatic(final boolean newStatic) {
    isStatic = newStatic;
    changed();
  }

  /**
   * Tells whether the attribute is a constant.
   *
   * @return {@code true} for a constant.
   */
  public boolean isConstant() {
    return constant;
  }

  /**
   * Changes whether the attribute is a constant.
   *
   * @param newConstant {@code true} for a constant.
   */
  public void setConstant(final boolean newConstant) {
    constant = newConstant;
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
    return constant ? " {readOnly}" : "";
  }

}
