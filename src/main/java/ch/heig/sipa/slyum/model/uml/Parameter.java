package ch.heig.sipa.slyum.model.uml;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * A parameter of an operation (UML 2.5.1, §9.4.4):
 * {@code [direction] name ':' type ['[' multiplicity ']'] ['=' default] ['{' property, … '}']}.
 *
 * <p>Its text ({@link #toString()}) shows every part, the direction {@code in} and the default order and uniqueness
 * left out; it is read back by {@link #parse(String)}.</p>
 *
 * <p>Immutable, safe for concurrent use: an operation replaces its parameters instead of changing them.</p>
 *
 * @param name the name, valid ({@link Names}).
 * @param type the type.
 * @param direction the direction, {@link ParameterDirectionKind#IN} by default.
 * @param multiplicity the multiplicity, one by default.
 * @param defaultValue the default value, empty for none.
 * @param properties the properties, none by default, unmodifiable.
 */
public record Parameter(String name, Type type, ParameterDirectionKind direction, Multiplicity multiplicity,
                        String defaultValue, Set<ParameterProperty> properties) {

  /** The separator of the name and the type. */
  private static final String TYPE_SEPARATOR = ":";
  /** The property of a parameter whose values are exceptions. */
  private static final String EXCEPTION = "exception";
  /** The property of a parameter whose values stream. */
  private static final String STREAM = "stream";

  /**
   * Checks the parameter and copies its properties.
   *
   * @param name the name.
   * @param type the type.
   * @param direction the direction.
   * @param multiplicity the multiplicity.
   * @param defaultValue the default value.
   * @param properties the properties.
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   * @throws NullPointerException if a value is {@code null}.
   */
  public Parameter {
    Names.check(name);
    Objects.requireNonNull(type, "type");
    Objects.requireNonNull(direction, "direction");
    Objects.requireNonNull(multiplicity, "multiplicity");
    Objects.requireNonNull(defaultValue, "defaultValue");
    properties = properties.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(properties));
  }

  /**
   * Creates a parameter {@code in}, of multiplicity one, without default value nor property.
   *
   * @param name the name, valid ({@link Names}).
   * @param type the type.
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid.
   * @throws NullPointerException if the type is {@code null}.
   */
  public Parameter(final String name, final Type type) {
    this(name, type, ParameterDirectionKind.IN, Multiplicity.ONE, "", Set.of());
  }

  /**
   * Tells whether the parameter has a property.
   *
   * @param property the property.
   *
   * @return {@code true} if the parameter has it.
   */
  public boolean has(final ParameterProperty property) {
    return properties.contains(property);
  }

  /**
   * Reads a parameter typed in the diagram, in the notation of UML 2.5.1 (§9.4.4):
   * {@code [direction] name ':' type ['[' multiplicity ']'] ['=' default] ['{' property, … '}']}, the direction
   * {@code in} when it is not typed; the properties {@code ordered}, {@code unordered}, {@code unique},
   * {@code nonunique}, {@code seq} (or {@code sequence}), {@code exception} and {@code stream}, the last one winning
   * when two of them contradict each other. A first word that is a direction is the name when nothing but the type
   * follows it ({@code in : int}).
   *
   * @param text the text of the parameter.
   *
   * @return the parameter.
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid,
   *                        {@link ValidationError#INVALID_TYPE} if the type is missing or not valid,
   *                        {@link ValidationError#INVALID_MULTIPLICITY} if the multiplicity is not valid, or
   *                        {@link ValidationError#UNKNOWN_PROPERTY} if a property is not one of these.
   */
  public static Parameter parse(final String text) {
    final String stripped = text.strip();
    ParameterDirectionKind direction = ParameterDirectionKind.IN;
    String rest = stripped;
    final int space = indexOfSpace(stripped);
    if (space > 0) {
      final String after = stripped.substring(space).strip();
      for (final ParameterDirectionKind kind : ParameterDirectionKind.values()) {
        if (kind.keyword().equals(stripped.substring(0, space)) && !after.startsWith(TYPE_SEPARATOR)) {
          direction = kind;
          rest = after;
        }
      }
    }
    final FeatureNotation.Parts parts = FeatureNotation.parse(rest);
    if (parts.type() == null) {
      throw new ModelException(ValidationError.INVALID_TYPE);
    }
    return new Parameter(parts.name(), parts.type(), direction,
                         parts.multiplicity() == null ? Multiplicity.ONE : parts.multiplicity(), parts.defaultValue(),
                         properties(parts.modifiers()));
  }

  /**
   * Reads the properties of a parameter: the order and the uniqueness of its values, {@code exception} and
   * {@code stream}, the last one winning when two of them contradict each other.
   *
   * @param modifiers the properties in braces, stripped and not blank, in order.
   *
   * @return the properties read.
   *
   * @throws ModelException with {@link ValidationError#UNKNOWN_PROPERTY} if a property is not one of these.
   */
  private static Set<ParameterProperty> properties(final List<String> modifiers) {
    final CollectionModifiers collection = new CollectionModifiers();
    final Set<ParameterProperty> properties = EnumSet.noneOf(ParameterProperty.class);
    for (final String modifier : modifiers) {
      if (!collection.read(modifier)) {
        properties.add(otherProperty(modifier));
      }
    }
    if (collection.isOrdered()) {
      properties.add(ParameterProperty.ORDERED);
    }
    if (!collection.isUnique()) {
      properties.add(ParameterProperty.NONUNIQUE);
    }
    return properties;
  }

  /**
   * Finds the first white space of a text, the end of its first word.
   *
   * @param text the text.
   *
   * @return the index of its first white space, or {@code -1} if it has none.
   */
  private static int indexOfSpace(final String text) {
    for (int index = 0; index < text.length(); index++) {
      if (Character.isWhitespace(text.charAt(index))) {
        return index;
      }
    }
    return -1;
  }

  /**
   * Reads a property of a parameter that is neither its order nor its uniqueness.
   *
   * @param text the property.
   *
   * @return {@link ParameterProperty#EXCEPTION} or {@link ParameterProperty#STREAM}.
   *
   * @throws ModelException with {@link ValidationError#UNKNOWN_PROPERTY} if it is another text.
   */
  private static ParameterProperty otherProperty(final String text) {
    return switch (text) {
      case EXCEPTION -> ParameterProperty.EXCEPTION;
      case STREAM -> ParameterProperty.STREAM;
      default -> throw new ModelException(ValidationError.UNKNOWN_PROPERTY);
    };
  }

  /**
   * Returns the parameter in the notation of UML 2.5.1 (§9.4.4), read back by {@link #parse(String)}: its direction
   * when it is not {@code in}, the default, its name, its type, its multiplicity when it is not one, its default
   * value and its properties, the order and the uniqueness only when they are not the default (D21 of the plan of the
   * class diagram).
   *
   * @return e.g. {@code name : String} or {@code out items : Item [0..*] {ordered, stream}}.
   */
  @Override
  public String toString() {
    final String prefix = direction == ParameterDirectionKind.IN ? "" : (direction.keyword() + " ");
    final List<String> shown = new ArrayList<>();
    final String collection = CollectionModifiers.format(has(ParameterProperty.ORDERED),
                                                         !has(ParameterProperty.NONUNIQUE));
    if (!collection.isEmpty()) {
      shown.add(collection);
    }
    if (has(ParameterProperty.EXCEPTION)) {
      shown.add(EXCEPTION);
    }
    if (has(ParameterProperty.STREAM)) {
      shown.add(STREAM);
    }
    return prefix + FeatureNotation.format(name, type, multiplicity, defaultValue, shown);
  }

}
