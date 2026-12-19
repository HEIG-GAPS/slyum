package ch.heig.sipa.slyum.model.uml;

import java.util.ArrayList;
import java.util.List;

/**
 * The modifiers of a property read from the text in its braces (§9.5.4), before they are given to the property, so
 * that an invalid text leaves the property unchanged: {@code readOnly}, {@code union}, {@code id},
 * {@code redefines name}, {@code subsets name}, the order and the uniqueness ({@link CollectionModifiers}), any other
 * modifier being a constraint.
 *
 * <p>Mutable while it is read, confined to {@link Property#setText(String)}.</p>
 */
final class PropertyModifiers {

  /** The modifier of a property read only. */
  public static final String READ_ONLY = "readOnly";
  /** The modifier of a derived union. */
  public static final String UNION = "union";
  /** The modifier of an identifier. */
  public static final String ID = "id";
  /** The keyword of a redefined property. */
  public static final String REDEFINES = "redefines";
  /** The keyword of a subsetted property. */
  public static final String SUBSETS = "subsets";

  /** {@code true} if {@code readOnly} is read. */
  private boolean readOnlyRead;
  /** {@code true} if {@code union} is read. */
  private boolean unionRead;
  /** The order and the uniqueness of the values. */
  private final CollectionModifiers collection = new CollectionModifiers();
  /** {@code true} if {@code id} is read. */
  private boolean idRead;
  /** The names of the redefined properties. */
  private final List<String> redefined = new ArrayList<>();
  /** The names of the subsetted properties. */
  private final List<String> subsetted = new ArrayList<>();
  /** The constraints: the modifiers that are not keywords. */
  private final List<String> constraints = new ArrayList<>();

  /**
   * Creates the modifiers by default: none set, the values unordered and unique.
   */
  private PropertyModifiers() {
    // Nothing is read yet.
  }

  /**
   * Reads the modifiers of a property.
   *
   * @param texts the modifiers, stripped and not blank, in order.
   *
   * @return the modifiers read.
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name after {@code redefines} or
   *                        {@code subsets} is not valid.
   */
  static PropertyModifiers read(final List<String> texts) {
    final PropertyModifiers result = new PropertyModifiers();
    texts.forEach(result::read);
    return result;
  }

  /**
   * Reads one modifier: a keyword, a keyword followed by a name, or else a constraint.
   *
   * @param text the modifier, stripped and not blank.
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name after {@code redefines} or
   *                        {@code subsets} is not valid.
   */
  private void read(final String text) {
    if (collection.read(text) || readFlag(text)) {
      return;
    }
    final int space = text.indexOf(' ');
    final String keyword = space < 0 ? text : text.substring(0, space);
    final String argument = space < 0 ? "" : text.substring(space + 1).strip();
    switch (keyword) {
      case REDEFINES -> redefined.add(Names.check(argument));
      case SUBSETS -> subsetted.add(Names.check(argument));
      default -> constraints.add(text);
    }
  }

  /**
   * Reads a modifier made of a keyword only.
   *
   * @param text the modifier.
   *
   * @return {@code true} if it is a keyword without argument, now read; {@code false} otherwise.
   */
  private boolean readFlag(final String text) {
    switch (text) {
      case READ_ONLY -> readOnlyRead = true;
      case UNION -> unionRead = true;
      case ID -> idRead = true;
      default -> {
        return false;
      }
    }
    return true;
  }

  /**
   * Tells whether {@code readOnly} is read.
   *
   * @return {@code true} for a property read only.
   */
  boolean isReadOnly() {
    return readOnlyRead;
  }

  /**
   * Tells whether {@code union} is read.
   *
   * @return {@code true} for a derived union.
   */
  boolean isUnion() {
    return unionRead;
  }

  /**
   * Tells whether {@code id} is read.
   *
   * @return {@code true} for a property that identifies the instances of its classifier.
   */
  boolean isId() {
    return idRead;
  }

  /**
   * Returns the order and the uniqueness of the values read.
   *
   * @return the order and the uniqueness.
   */
  CollectionModifiers collection() {
    return collection;
  }

  /**
   * Returns the names of the redefined properties read.
   *
   * @return the names, unmodifiable, in order.
   */
  List<String> redefined() {
    return List.copyOf(redefined);
  }

  /**
   * Returns the names of the subsetted properties read.
   *
   * @return the names, unmodifiable, in order.
   */
  List<String> subsetted() {
    return List.copyOf(subsetted);
  }

  /**
   * Returns the constraints read: the modifiers that are not keywords.
   *
   * @return the constraints, unmodifiable, in order.
   */
  List<String> constraints() {
    return List.copyOf(constraints);
  }

}
