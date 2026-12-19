package ch.heig.sipa.slyum.model.uml;

import java.util.ArrayList;
import java.util.List;

/**
 * The properties of an operation read from the text in its braces (§9.6.4), before they are given to the operation,
 * so that an invalid text leaves the operation unchanged: {@code abstract}, {@code query}, {@code redefines name}, the
 * order and the uniqueness of the result ({@link CollectionModifiers}), any other property being a constraint.
 *
 * <p>Mutable while it is read, confined to {@link Operation#setText(String)}.</p>
 */
final class OperationProperties {

  /** The property of an abstract operation. */
  public static final String ABSTRACT = "abstract";
  /** The property of a query. */
  public static final String QUERY = "query";
  /** The keyword of a redefined operation. */
  public static final String REDEFINES = "redefines";

  /** {@code true} if {@code abstract} is read. */
  private boolean abstractRead;
  /** {@code true} if {@code query} is read. */
  private boolean queryRead;
  /** The order and the uniqueness of the result. */
  private final CollectionModifiers collection = new CollectionModifiers();
  /** The names of the redefined operations. */
  private final List<String> redefined = new ArrayList<>();
  /** The constraints: the properties that are not keywords. */
  private final List<String> constraints = new ArrayList<>();

  /**
   * Creates the properties by default: none set, the result unordered and unique.
   */
  OperationProperties() {
    // Nothing is read yet.
  }

  /**
   * Reads the properties of an operation.
   *
   * @param texts the properties, stripped and not blank, in order.
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name after {@code redefines} is not
   *                        valid.
   */
  void read(final List<String> texts) {
    for (final String text : texts) {
      if (!collection.read(text)) {
        readOther(text);
      }
    }
  }

  /**
   * Reads a property that is neither the order nor the uniqueness of the result.
   *
   * @param text the property, stripped and not blank.
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name after {@code redefines} is not
   *                        valid.
   */
  private void readOther(final String text) {
    if (ABSTRACT.equals(text)) {
      abstractRead = true;
    } else if (QUERY.equals(text)) {
      queryRead = true;
    } else if (text.startsWith(REDEFINES + " ") || REDEFINES.equals(text)) {
      redefined.add(Names.check(text.substring(REDEFINES.length()).strip()));
    } else {
      constraints.add(text);
    }
  }

  /**
   * Tells whether {@code abstract} is read.
   *
   * @return {@code true} if the operation is said abstract.
   */
  boolean isAbstract() {
    return abstractRead;
  }

  /**
   * Tells whether {@code query} is read.
   *
   * @return {@code true} if the operation is said a query.
   */
  boolean isQuery() {
    return queryRead;
  }

  /**
   * Returns the order and the uniqueness of the result read.
   *
   * @return the order and the uniqueness.
   */
  CollectionModifiers collection() {
    return collection;
  }

  /**
   * Returns the names of the redefined operations read.
   *
   * @return the names, unmodifiable, in order.
   */
  List<String> redefined() {
    return List.copyOf(redefined);
  }

  /**
   * Returns the constraints read: the properties that are not keywords.
   *
   * @return the constraints, unmodifiable, in order.
   */
  List<String> constraints() {
    return List.copyOf(constraints);
  }

}
