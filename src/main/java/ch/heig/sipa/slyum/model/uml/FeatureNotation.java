package ch.heig.sipa.slyum.model.uml;

import java.util.ArrayList;
import java.util.List;

/**
 * The text of a typed element of UML 2.5.1, shared by the attributes (§9.5.4), the parameters (§9.4.4) and the result
 * of an operation (§9.6.4): {@code name [':' type] ['[' multiplicity ']'] ['=' default] ['{' modifier, … '}']}, what
 * comes before the name (visibility, {@code /} of a derived property, direction of a parameter) being read by the
 * element itself.
 *
 * <p><b>Reading</b> ({@link #parse(String)}), from the end of the text: the modifiers are the last block in braces,
 * split at the commas that are not nested in brackets, parentheses, braces or quotes; the default value follows the
 * first {@code =}; the multiplicity is the last part in brackets, unless it is a dimension of an array written right
 * after a type ({@code int[]}, {@code int[3]}, D1 of the plan of the class diagram), so that {@code int [3]} is a
 * type of multiplicity 3 and {@code int[3]} an array of three integers; the type follows the first {@code :}; the
 * rest is the name. The modifiers are given as texts, each element interpreting its own keywords.</p>
 *
 * <p><b>Writing</b> ({@link #format(String, Type, Multiplicity, String, List)}): the same order, a multiplicity of one,
 * an empty default value and an empty list of modifiers left out, as UML 2.5.1 does (§9.5.4: without multiplicity,
 * the multiplicity is 1).</p>
 *
 * <p>Stateless, thread-safe.</p>
 */
public final class FeatureNotation {

  /** The separator of the name and the type. */
  private static final char TYPE_SEPARATOR = ':';
  /** The separator of the default value. */
  private static final char DEFAULT_SEPARATOR = '=';
  /** The opening of the multiplicity. */
  private static final char MULTIPLICITY_OPEN = '[';
  /** The closing of the multiplicity. */
  private static final char MULTIPLICITY_CLOSE = ']';
  /** The opening of the modifiers. */
  private static final char MODIFIERS_OPEN = '{';
  /** The closing of the modifiers. */
  private static final char MODIFIERS_CLOSE = '}';
  /** The separator of the modifiers. */
  private static final char MODIFIER_SEPARATOR = ',';
  /** The characters that open a nested part of a modifier. */
  private static final String OPENINGS = "([{";
  /** The characters that close a nested part of a modifier. */
  private static final String CLOSINGS = ")]}";
  /** The name given to the parts of a result. */
  private static final String RESULT = "result";
  /** The quotes of a text in a modifier. */
  private static final String QUOTES = "\"'";

  /**
   * The parts read from a text.
   *
   * @param name the name, valid ({@link Names}).
   * @param type the type, {@code null} when none is written.
   * @param multiplicity the multiplicity, {@code null} when none is written.
   * @param defaultValue the default value, empty when none is written.
   * @param modifiers the modifiers in braces, stripped, not blank, in order.
   */
  record Parts(String name, Type type, Multiplicity multiplicity, String defaultValue, List<String> modifiers) {
  }

  /**
   * A text split after the visibility that may start it.
   *
   * @param visibility the visibility typed, or the one given when none is typed.
   * @param rest the text after the visibility, stripped.
   */
  record Visible(Visibility visibility, String rest) {
  }

  /**
   * Prevents the instantiation of this utility class.
   */
  private FeatureNotation() {
  }

  /**
   * Reads the visibility that may start the text of a member ({@code +}, {@code -}, {@code #}, {@code ~}).
   *
   * @param text the text of the member.
   * @param current the visibility kept when none is typed.
   *
   * @return the visibility and the rest of the text, stripped.
   */
  static Visible visible(final String text, final Visibility current) {
    final String stripped = text.strip();
    if (stripped.isEmpty()) {
      return new Visible(current, stripped);
    }
    return Visibility.ofSymbol(stripped.charAt(0))
        .map(symbol -> new Visible(symbol, stripped.substring(1).strip()))
        .orElseGet(() -> new Visible(current, stripped));
  }

  /**
   * Reads a text {@code name [: type] [[multiplicity]] [= default] [{modifier, …}]}.
   *
   * @param text the text, without what comes before the name.
   *
   * @return the parts read.
   *
   * @throws ModelException with {@link ValidationError#INVALID_NAME} if the name is not valid,
   *                        {@link ValidationError#INVALID_TYPE} if a type is written but is not valid, or
   *                        {@link ValidationError#INVALID_MULTIPLICITY} if a multiplicity is written but is not valid.
   */
  static Parts parse(final String text) {
    String rest = text.strip();
    List<String> modifiers = List.of();
    final int modifiersStart = modifiersStart(rest);
    if (modifiersStart >= 0) {
      modifiers = split(rest.substring(modifiersStart + 1, rest.length() - 1));
      rest = rest.substring(0, modifiersStart).strip();
    }
    String defaultValue = "";
    final int equals = rest.indexOf(DEFAULT_SEPARATOR);
    if (equals >= 0) {
      defaultValue = rest.substring(equals + 1).strip();
      rest = rest.substring(0, equals).strip();
    }
    Multiplicity multiplicity = null;
    final int multiplicityStart = multiplicityStart(rest, rest.indexOf(TYPE_SEPARATOR) >= 0);
    if (multiplicityStart >= 0) {
      multiplicity = Multiplicity.parse(rest.substring(multiplicityStart + 1, rest.length() - 1));
      rest = rest.substring(0, multiplicityStart).strip();
    }
    Type type = null;
    final int colon = rest.indexOf(TYPE_SEPARATOR);
    if (colon >= 0) {
      type = new Type(rest.substring(colon + 1).strip());
      rest = rest.substring(0, colon).strip();
    }
    return new Parts(Names.check(rest), type, multiplicity, defaultValue, modifiers);
  }

  /**
   * Reads the result of an operation written after the colon that follows its parentheses: {@code [type]
   * ['[' multiplicity ']']} (§9.6.4), the dimensions of an array written right after the type being kept in it.
   *
   * @param text the text after the colon.
   *
   * @return the parts read, named by the given text: its type {@code null} when none is written, its multiplicity
   *         {@code null} when none is written, without default value nor modifier.
   *
   * @throws ModelException with {@link ValidationError#INVALID_TYPE} or {@link ValidationError#INVALID_MULTIPLICITY}
   *                        if the type or the multiplicity is not valid.
   */
  static Parts parseResult(final String text) {
    String rest = text.strip();
    Multiplicity multiplicity = null;
    final int multiplicityStart = multiplicityStart(rest, true);
    if (multiplicityStart >= 0) {
      multiplicity = Multiplicity.parse(rest.substring(multiplicityStart + 1, rest.length() - 1));
      rest = rest.substring(0, multiplicityStart).strip();
    }
    return new Parts(RESULT, rest.isEmpty() ? null : new Type(rest), multiplicity, "", List.of());
  }

  /**
   * Finds the opening brace of the block of modifiers ending the text: the brace matching its last character.
   *
   * @param text the text, stripped.
   *
   * @return the index of the opening brace, or {@code -1} if the text does not end with a block in braces.
   */
  static int modifiersStart(final String text) {
    if (text.isEmpty() || text.charAt(text.length() - 1) != MODIFIERS_CLOSE) {
      return -1;
    }
    int depth = 0;
    for (int index = text.length() - 1; index >= 0; index--) {
      final char character = text.charAt(index);
      depth += nesting(character, MODIFIERS_CLOSE, MODIFIERS_OPEN);
      if (character == MODIFIERS_OPEN && depth == 0) {
        return index;
      }
    }
    return -1;
  }

  /**
   * Tells how a character changes the depth of nesting of a text, read in either direction: the character that
   * enters a nested part in that direction counts 1, the one that leaves it -1.
   *
   * @param character the character.
   * @param enter the character that enters a nested part (the opening one read forwards, the closing one backwards).
   * @param leave the character that leaves a nested part.
   *
   * @return 1 for {@code enter}, -1 for {@code leave}, 0 for another character.
   */
  static int nesting(final char character, final char enter, final char leave) {
    if (character == enter) {
      return 1;
    }
    return character == leave ? -1 : 0;
  }

  /**
   * Finds the opening bracket of the multiplicity ending the text: its last part in brackets, unless that part is a
   * dimension of an array written right after a type.
   *
   * @param text the text without its default value nor its modifiers, stripped.
   * @param typed {@code true} if the text holds a type, whose dimensions are then kept in it.
   *
   * @return the index of the opening bracket, or {@code -1} if the text has no multiplicity.
   */
  private static int multiplicityStart(final String text, final boolean typed) {
    if (text.isEmpty() || text.charAt(text.length() - 1) != MULTIPLICITY_CLOSE) {
      return -1;
    }
    final int open = text.lastIndexOf(MULTIPLICITY_OPEN);
    if (open < 0) {
      return -1;
    }
    final boolean attached = open > 0 && !Character.isWhitespace(text.charAt(open - 1));
    final boolean dimension = text.substring(open + 1, text.length() - 1).chars().allMatch(Character::isDigit);
    return (attached && typed && dimension) ? -1 : open;
  }

  /**
   * Splits the text of the modifiers at the commas that are not nested in brackets, parentheses, braces or quotes, so
   * that a constraint such as {@code max(a, b) > 0} stays one modifier.
   *
   * @param text the text between the braces.
   *
   * @return the modifiers, stripped, the blank ones left out.
   */
  public static List<String> split(final String text) {
    final List<String> parts = new ArrayList<>();
    int depth = 0;
    char quote = 0;
    int start = 0;
    for (int index = 0; index < text.length(); index++) {
      final char character = text.charAt(index);
      if (quote != 0) {
        quote = character == quote ? 0 : quote;
      } else if (QUOTES.indexOf(character) >= 0) {
        quote = character;
      } else if (character == MODIFIER_SEPARATOR && depth == 0) {
        parts.add(text.substring(start, index));
        start = index + 1;
      } else {
        depth += depthChange(character);
      }
    }
    parts.add(text.substring(start));
    return parts.stream().map(String::strip).filter(part -> !part.isEmpty()).toList();
  }

  /**
   * Tells how a character out of quotes changes the depth of nesting of the modifiers.
   *
   * @param character the character.
   *
   * @return 1 for an opening bracket, parenthesis or brace, -1 for a closing one, 0 for another character.
   */
  private static int depthChange(final char character) {
    if (OPENINGS.indexOf(character) >= 0) {
      return 1;
    }
    return CLOSINGS.indexOf(character) >= 0 ? -1 : 0;
  }

  /**
   * Writes a text {@code name [: type] [[multiplicity]] [= default] [{modifier, …}]}.
   *
   * @param name the name.
   * @param type the type, {@code null} to leave it out (a diagram that hides the types).
   * @param multiplicity the multiplicity, left out when it is one.
   * @param defaultValue the default value, left out when it is empty.
   * @param modifiers the modifiers, left out when there is none.
   *
   * @return e.g. {@code books : Book [0..*] {ordered}}.
   */
  static String format(final String name, final Type type, final Multiplicity multiplicity, final String defaultValue,
                       final List<String> modifiers) {
    final StringBuilder text = new StringBuilder(name);
    if (type != null) {
      text.append(' ').append(TYPE_SEPARATOR).append(' ').append(type);
    }
    if (!Multiplicity.ONE.equals(multiplicity)) {
      text.append(" [").append(multiplicity).append(MULTIPLICITY_CLOSE);
    }
    if (!defaultValue.isEmpty()) {
      text.append(' ').append(DEFAULT_SEPARATOR).append(' ').append(defaultValue);
    }
    if (!modifiers.isEmpty()) {
      text.append(" {").append(String.join(", ", modifiers)).append(MODIFIERS_CLOSE);
    }
    return text.toString();
  }

}
