package ch.heig.sipa.slyum.model.uml14;

/**
 * The type of an attribute, of a parameter or the return type of a method: a name, followed by the dimensions of an
 * array, e.g. {@code int}, {@code List<String>}, {@code double[3][]}.
 *
 * <p>Rules (as Slyum 5.x): the text is not empty and holds no white space; the dimensions of an array are
 * {@code [n]} or {@code []}, and the empty dimensions come last ({@code int[][2]} is rejected). The name itself is free
 * (no syntax of a programming language is imposed).</p>
 *
 * <p>Algorithm: a single scan, without regular expression (no backtracking, whatever the length of the text). The
 * name is the longest prefix without bracket nor white space (the white spaces are the ASCII ones: space, tabulation,
 * line feed, vertical tabulation, form feed, carriage return); each dimension that follows is an opening bracket,
 * decimal digits (ASCII) or nothing, and a closing bracket.</p>
 *
 * <p>Immutable, safe for concurrent use.</p>
 *
 * @param text the type as written in the diagram.
 */
public record Type(String text) {

  /** The type of a method that returns nothing. */
  public static final Type VOID = new Type("void");
  /** The character opening a dimension. */
  private static final char OPEN = '[';
  /** The character closing a dimension. */
  private static final char CLOSE = ']';
  /** The vertical tabulation, a white space. */
  private static final char VERTICAL_TAB = 0x0B;

  /**
   * Checks the type.
   *
   * @param text the type as written in the diagram.
   *
   * @throws ModelException with {@link ValidationError#INVALID_TYPE} if the type is not well formed.
   */
  public Type {
    if (!isValid(text)) {
      throw new ModelException(ValidationError.INVALID_TYPE);
    }
  }

  /**
   * Tells whether a text is a valid type.
   *
   * @param text the text, possibly {@code null}.
   *
   * @return {@code true} if the text is a type.
   */
  public static boolean isValid(final String text) {
    if (text == null) {
      return false;
    }
    final int nameEnd = nameEnd(text);
    return nameEnd > 0 && hasValidDimensions(text, nameEnd);
  }

  /**
   * Finds the end of the name: the first bracket or white space.
   *
   * @param text the text of the type, not {@code null}.
   *
   * @return the index of the first character after the name, 0 if the name is empty.
   */
  private static int nameEnd(final String text) {
    int index = 0;
    while (index < text.length() && isNameCharacter(text.charAt(index))) {
      index++;
    }
    return index;
  }

  /**
   * Tells whether a character can be part of the name of a type.
   *
   * @param character the character.
   *
   * @return {@code true} unless the character is a bracket or an ASCII white space.
   */
  private static boolean isNameCharacter(final char character) {
    return switch (character) {
      case OPEN, CLOSE, ' ', '\t', '\n', VERTICAL_TAB, '\f', '\r' -> false;
      default -> true;
    };
  }

  /**
   * Checks the dimensions that follow the name: each one is {@code [n]} or {@code []}, and no sized dimension follows
   * an empty one.
   *
   * @param text the text of the type, not {@code null}.
   * @param start the index of the first character after the name.
   *
   * @return {@code true} if the rest of the text is made of valid dimensions only (possibly none).
   */
  private static boolean hasValidDimensions(final String text, final int start) {
    int index = start;
    boolean emptySeen = false;
    while (index < text.length()) {
      final int close = dimensionEnd(text, index);
      if (close < 0) {
        return false;
      }
      final boolean empty = close == index + 1;
      if (emptySeen && !empty) {
        return false;
      }
      emptySeen = empty;
      index = close + 1;
    }
    return true;
  }

  /**
   * Finds the end of a dimension: an opening bracket, ASCII decimal digits or nothing, then a closing bracket.
   *
   * @param text the text of the type, not {@code null}.
   * @param start the index where the dimension starts, lower than the length of the text.
   *
   * @return the index of the closing bracket, or -1 if the text at {@code start} is not a dimension.
   */
  private static int dimensionEnd(final String text, final int start) {
    if (text.charAt(start) != OPEN) {
      return -1;
    }
    int index = start + 1;
    while (index < text.length() && isDigit(text.charAt(index))) {
      index++;
    }
    return (index < text.length() && text.charAt(index) == CLOSE) ? index : -1;
  }

  /**
   * Tells whether a character is an ASCII decimal digit.
   *
   * @param character the character.
   *
   * @return {@code true} for {@code 0} to {@code 9}.
   */
  private static boolean isDigit(final char character) {
    return character >= '0' && character <= '9';
  }

  /**
   * Returns the number of dimensions of the array, or 0 if the type is not an array.
   *
   * @return the number of pairs of brackets.
   */
  public int dimensions() {
    return (int) text.chars().filter(character -> character == '[').count();
  }

  /**
   * Returns the type as written in the diagram.
   *
   * @return the text of the type.
   */
  @Override
  public String toString() {
    return text;
  }

}
