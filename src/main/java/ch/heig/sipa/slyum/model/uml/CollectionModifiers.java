package ch.heig.sipa.slyum.model.uml;

/**
 * The order and the uniqueness of the values of a typed element, read from its modifiers: {@code ordered},
 * {@code unordered}, {@code unique}, {@code nonunique}, {@code seq} or {@code sequence} (ordered and not unique), the
 * last one read winning (§9.4.4, §9.5.4, §9.6.4); unordered and unique by default. Shared by the attributes, the
 * parameters and the result of an operation.
 *
 * <p>Mutable while it is read, confined to the reading of one text.</p>
 */
final class CollectionModifiers {

  /** The modifier of ordered values. */
  private static final String ORDERED = "ordered";
  /** The modifier of values not ordered, the default. */
  private static final String UNORDERED = "unordered";
  /** The modifier of values without duplicate, the default. */
  private static final String UNIQUE = "unique";
  /** The modifier of values that may have duplicates. */
  private static final String NONUNIQUE = "nonunique";
  /** The modifier of ordered values that may have duplicates. */
  private static final String SEQ = "seq";
  /** The long form of {@link #SEQ}. */
  private static final String SEQUENCE = "sequence";

  /** {@code true} if the values are ordered. */
  private boolean orderedValues;
  /** {@code true} if the values are unique. */
  private boolean uniqueValues = true;

  /**
   * Creates the order and the uniqueness by default: unordered, unique.
   */
  CollectionModifiers() {
    // Nothing is read yet.
  }

  /**
   * Reads a modifier if it is one of the order or of the uniqueness.
   *
   * @param text the modifier, stripped.
   *
   * @return {@code true} if the modifier was one of them, now read; {@code false} otherwise.
   */
  boolean read(final String text) {
    switch (text) {
      case ORDERED -> orderedValues = true;
      case UNORDERED -> orderedValues = false;
      case UNIQUE -> uniqueValues = true;
      case NONUNIQUE -> uniqueValues = false;
      case SEQ, SEQUENCE -> {
        orderedValues = true;
        uniqueValues = false;
      }
      default -> {
        return false;
      }
    }
    return true;
  }

  /**
   * Tells whether the values read are ordered.
   *
   * @return {@code true} for ordered values.
   */
  boolean isOrdered() {
    return orderedValues;
  }

  /**
   * Tells whether the values read are unique.
   *
   * @return {@code true} for values without duplicate.
   */
  boolean isUnique() {
    return uniqueValues;
  }

  /**
   * Returns the modifier of the order and the uniqueness of values, when they are not the default (unordered,
   * unique; decided by the maintainer on 2026-12-18, D21 of the plan of the class diagram).
   *
   * @param ordered {@code true} for ordered values.
   * @param unique {@code true} for values without duplicate.
   *
   * @return {@code ordered}, {@code nonunique}, {@code seq}, or an empty text for the default.
   */
  static String format(final boolean ordered, final boolean unique) {
    if (ordered) {
      return unique ? ORDERED : SEQ;
    }
    return unique ? "" : NONUNIQUE;
  }

}
