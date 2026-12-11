package ch.heig.sipa.slyum.model.uml;

import java.util.List;

/**
 * The multiplicity of an end of an association, in the UML 2.5.1 notation (§7.5.4, §2.2 of AGENTS.md):
 * {@code lower..upper}, {@code *} for an unlimited upper bound, a single number when both bounds are equal.
 *
 * <p><b>Algorithm</b> of {@link #parse(String)}: the text is cut at its first {@code ..}; each part is a bound, a
 * number of one to nine ASCII digits or {@code *}, surrounded by ASCII white spaces. The text is read in linear time,
 * without regular expression.</p>
 *
 * <p>The unlimited upper bound is {@link #MANY}, the value saved by Slyum 5.x ({@code Integer.MAX_VALUE}).</p>
 *
 * <p>Immutable, safe for concurrent use.</p>
 *
 * @param lower the lower bound, not negative.
 * @param upper the upper bound, not below the lower bound; {@link #MANY} for an unlimited bound.
 */
public record Multiplicity(int lower, int upper) {

  /** The unlimited upper bound, {@code *}. */
  public static final int MANY = Integer.MAX_VALUE;
  /** Exactly one: {@code 1}, the multiplicity of a new end. */
  public static final Multiplicity ONE = new Multiplicity(1, 1);
  /** Zero or one: {@code 0..1}. */
  public static final Multiplicity OPTIONAL = new Multiplicity(0, 1);
  /** Zero or more: {@code 0..*}. */
  public static final Multiplicity ZERO_OR_MORE = new Multiplicity(0, MANY);
  /** One or more: {@code 1..*}. */
  public static final Multiplicity ONE_OR_MORE = new Multiplicity(1, MANY);
  /** The usual multiplicities, offered by the fields of the cardinalities: {@code 1, 0..1, 0..*, 1..*}. */
  public static final List<Multiplicity> COMMON = List.of(ONE, OPTIONAL, ZERO_OR_MORE, ONE_OR_MORE);
  /** The symbol of the unlimited bound. */
  private static final String STAR = "*";
  /** The separator of the bounds. */
  private static final String RANGE = "..";
  /** The maximum number of digits of a bound, so that it fits in an {@code int}. */
  private static final int MAX_DIGITS = 9;
  /** The ASCII white spaces around a bound, except the vertical tabulation. */
  private static final String SPACES = " \t\n\f\r";
  /** The vertical tabulation, an ASCII white space. */
  private static final char VERTICAL_TAB = 0x0B;

  /**
   * Checks the bounds.
   *
   * @param lower the lower bound.
   * @param upper the upper bound.
   *
   * @throws ModelException with {@link ValidationError#INVALID_MULTIPLICITY} if a bound is negative or the lower
   *                        bound is above the upper bound.
   */
  public Multiplicity {
    if (lower < 0 || lower > upper) {
      throw new ModelException(ValidationError.INVALID_MULTIPLICITY);
    }
  }

  /**
   * Reads a multiplicity typed by the user: {@code 1}, {@code 0..1}, {@code *}, {@code 1..*}.
   *
   * @param text the multiplicity.
   *
   * @return the multiplicity; a single {@code *} means zero or more.
   *
   * @throws ModelException with {@link ValidationError#INVALID_MULTIPLICITY} if the text is not a multiplicity.
   */
  public static Multiplicity parse(final String text) {
    final int range = text.indexOf(RANGE);
    if (range < 0) {
      final String bound = bound(text);
      return STAR.equals(bound) ? ZERO_OR_MORE : new Multiplicity(Integer.parseInt(bound), Integer.parseInt(bound));
    }
    final String first = bound(text.substring(0, range));
    if (STAR.equals(first)) {
      throw new ModelException(ValidationError.INVALID_MULTIPLICITY);
    }
    final String second = bound(text.substring(range + RANGE.length()));
    return new Multiplicity(Integer.parseInt(first), STAR.equals(second) ? MANY : Integer.parseInt(second));
  }

  /**
   * Reads a bound: removes the ASCII white spaces around it, then checks that it is {@code *} or a number of one to
   * {@link #MAX_DIGITS} ASCII digits.
   *
   * @param text the bound with its white spaces.
   *
   * @return the bound without its white spaces.
   *
   * @throws ModelException with {@link ValidationError#INVALID_MULTIPLICITY} if the text is not a bound.
   */
  private static String bound(final String text) {
    int start = 0;
    int end = text.length();
    while (start < end && isSpace(text.charAt(start))) {
      start++;
    }
    while (end > start && isSpace(text.charAt(end - 1))) {
      end--;
    }
    final String bound = text.substring(start, end);
    if (!STAR.equals(bound) && !isNumber(bound)) {
      throw new ModelException(ValidationError.INVALID_MULTIPLICITY);
    }
    return bound;
  }

  /**
   * Tells whether a text is a number of one to {@link #MAX_DIGITS} ASCII digits.
   *
   * @param text the text.
   *
   * @return {@code true} for a number.
   */
  private static boolean isNumber(final String text) {
    return !text.isEmpty() && text.length() <= MAX_DIGITS && text.chars().allMatch(c -> c >= '0' && c <= '9');
  }

  /**
   * Tells whether a character is an ASCII white space: space, tabulations, line feed, form feed or carriage return.
   *
   * @param character the character.
   *
   * @return {@code true} for an ASCII white space.
   */
  private static boolean isSpace(final char character) {
    return character == VERTICAL_TAB || SPACES.indexOf(character) >= 0;
  }

  /**
   * Returns the multiplicity in the UML notation.
   *
   * @return e.g. {@code 1}, {@code 0..1}, {@code 0..*}, {@code 1..*}, {@code *} for {@code *..*}.
   */
  @Override
  public String toString() {
    final String upperText = upper == MANY ? STAR : String.valueOf(upper);
    if (lower == upper) {
      return upperText;
    }
    return lower + ".." + upperText;
  }

}
