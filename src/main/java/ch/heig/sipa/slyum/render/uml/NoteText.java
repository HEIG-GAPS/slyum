package ch.heig.sipa.slyum.render.uml;

import ch.heig.sipa.slyum.render.FontSpec;
import ch.heig.sipa.slyum.render.TextMeasurer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * The text of a note, written with a simple subset of Markdown, and its wrapping at the width of the note.
 *
 * <p><b>Subset</b>: {@code **bold**}, {@code *italic*} and {@code _italic_}, {@code `code`} (drawn without its back
 * quotes, in the font of the note: the diagrams bundle no monospace font, and the exports draw exactly what the screen
 * shows), and the bullet lists, a line starting with {@code "- "} or {@code "* "}, drawn with a bullet {@value #BULLET}
 * and indented. A backslash before {@code * _ ` \} writes the character itself. Anything else is drawn as written, and
 * a delimiter without its pair stays as it is.</p>
 *
 * <p><b>Algorithm</b>: a small parser of its own rather than a full CommonMark parser, so that the text of the notes
 * written before (by Slyum 5.x too) keeps its look: a heading, a numbered list, a quote or a link of CommonMark would
 * change the text drawn, whereas here only the delimiters of the subset do. Each line of the text is a paragraph; its
 * inline spans are read from left to right, a span opening only when its pair is found further on the line, the
 * content of a bold or italic span being read again for the spans it holds. As CommonMark, an opening delimiter is
 * followed by a non-space and a closing one preceded by a non-space; an underscore opens and closes only at the border
 * of a word, so that {@code snake_case_names} stay as they are. Each paragraph is then wrapped as the plain text of
 * Slyum 5.x ({@link #wrap}): word by word at the width available, a word wider than it cut where it reaches the
 * border, each piece measured in its own font (bold, italic).</p>
 *
 * <p>Pure functions, safe for concurrent use; the records are immutable.</p>
 */
public final class NoteText {

  /** The bullet drawn before the first line of an item of a list. */
  public static final String BULLET = "•";
  /** The characters that a backslash writes as they are. */
  private static final String ESCAPED = "*_`\\";
  /** The length of an escape: a backslash and the character it escapes. */
  private static final int ESCAPE_LENGTH = 2;
  /** The delimiter of bold. */
  private static final String BOLD = "**";
  /** The markers of an item of a list, at the start of a line. */
  private static final List<String> ITEMS = List.of("- ", "* ");
  /** The length of the marker of an item of a list. */
  private static final int ITEM_LENGTH = 2;

  /**
   * A piece of text drawn in one style.
   *
   * @param text the text, without its delimiters.
   * @param bold {@code true} if it is drawn in bold.
   * @param italic {@code true} if it is drawn in italics.
   */
  public record Run(String text, boolean bold, boolean italic) {

    /**
     * Returns the font of the piece.
     *
     * @param base the font of the note.
     *
     * @return the font, bold and italic as the piece.
     */
    public FontSpec font(final FontSpec base) {
      return base.withBold(base.bold() || bold).withItalic(base.italic() || italic);
    }

  }

  /**
   * A line of a note, as drawn.
   *
   * @param runs the pieces of the line, in order, two neighbours never of the same style.
   * @param bullet {@code true} for the first line of an item of a list, drawn after a bullet.
   * @param indent the indent of the pieces from the left margin: the width of the bullet in an item of a list, zero
   *     otherwise.
   */
  public record Line(List<Run> runs, boolean bullet, double indent) {

    /**
     * Creates a line.
     *
     * @param runs the pieces of the line, copied.
     * @param bullet {@code true} for the first line of an item of a list.
     * @param indent the indent of the pieces.
     */
    public Line {
      runs = List.copyOf(runs);
    }

    /**
     * Returns the text of the line, without its delimiters nor its bullet.
     *
     * @return the text.
     */
    public String text() {
      return runs.stream().map(Run::text).collect(Collectors.joining());
    }

  }

  /**
   * A line of the text: an item of a list or a plain paragraph.
   *
   * @param runs its pieces.
   * @param item {@code true} for an item of a list.
   */
  private record Paragraph(List<Run> runs, boolean item) {
  }

  /**
   * A span of the text between two delimiters.
   *
   * @param from the index of its first character, after the opening delimiter.
   * @param to the index after its last character, at the closing delimiter.
   * @param next the index after the closing delimiter.
   * @param bold {@code true} for a bold span.
   * @param italic {@code true} for an italic span.
   */
  private record Span(int from, int to, int next, boolean bold, boolean italic) {

    /**
     * Tells whether the span is code, read as it is.
     *
     * @return {@code true} for code: neither bold nor italic.
     */
    boolean code() {
      return !bold && !italic;
    }

  }

  /**
   * Prevents the creation of instances: static methods only.
   */
  private NoteText() {
  }

  /**
   * Wraps the text of a note at a width: each line of the text, read for the subset of Markdown, is broken between
   * its words where the next word would go past the width, and a word wider than the width is cut; the lines of an
   * item of a list are indented by the width of the bullet.
   *
   * @param text the text, its lines separated by {@code \n}.
   * @param font the font of the note.
   * @param width the width available.
   * @param measurer the measure of the texts.
   *
   * @return the lines, at least one.
   */
  public static List<Line> wrap(final String text, final FontSpec font, final double width,
                                final TextMeasurer measurer) {
    final List<Line> lines = new ArrayList<>();
    final double bulletWidth = measurer.width(BULLET + " ", font);
    for (final String source : text.split("\n", -1)) {
      final Paragraph paragraph = paragraph(source);
      final double indent = paragraph.item() ? bulletWidth : 0;
      final List<List<Run>> wrapped = wrap(paragraph.runs(), font, Math.max(0, width - indent), measurer);
      for (int index = 0; index < wrapped.size(); index++) {
        lines.add(new Line(wrapped.get(index), paragraph.item() && index == 0, indent));
      }
    }
    return lines;
  }

  /**
   * Reads a line of the text: an item of a list when it starts with its marker, then its inline spans.
   *
   * @param source the line.
   *
   * @return the paragraph.
   */
  private static Paragraph paragraph(final String source) {
    final boolean item = ITEMS.stream().anyMatch(source::startsWith);
    return new Paragraph(inline(item ? source.substring(ITEM_LENGTH) : source), item);
  }

  /**
   * Reads the inline spans of a line: bold, italic, code and the escaped characters.
   *
   * @param text the line.
   *
   * @return the pieces of the line, two neighbours never of the same style, none empty.
   */
  static List<Run> inline(final String text) {
    final List<Run> runs = new ArrayList<>();
    read(text, false, false, runs);
    return merged(runs);
  }

  /**
   * Reads a text in a style, from left to right: a backslash writes the character after it, a span is read in its
   * style, any other character is written as it is.
   *
   * @param text the text.
   * @param bold {@code true} if the text is in bold.
   * @param italic {@code true} if the text is in italics.
   * @param runs receives the pieces read.
   */
  private static void read(final String text, final boolean bold, final boolean italic, final List<Run> runs) {
    final StringBuilder plain = new StringBuilder();
    int index = 0;
    while (index < text.length()) {
      if (escapes(text, index)) {
        plain.append(text.charAt(index + 1));
        index += ESCAPE_LENGTH;
        continue;
      }
      final Optional<Span> span = span(text, index);
      if (span.isEmpty()) {
        plain.append(text.charAt(index));
        index++;
      } else {
        runs.add(new Run(plain.toString(), bold, italic));
        plain.setLength(0);
        index = styled(text, span.get(), bold, italic, runs);
      }
    }
    runs.add(new Run(plain.toString(), bold, italic));
  }

  /**
   * Tells whether a backslash at an index of a text escapes the character after it.
   *
   * @param text the text.
   * @param index the index.
   *
   * @return {@code true} if the character at the index is a backslash followed by a character of {@link #ESCAPED}.
   */
  private static boolean escapes(final String text, final int index) {
    return text.charAt(index) == '\\' && index + 1 < text.length() && ESCAPED.indexOf(text.charAt(index + 1)) >= 0;
  }

  /**
   * Reads a span in its style: a span of code as it is, any other one read again in its style.
   *
   * @param text the text.
   * @param found the span.
   * @param bold {@code true} if the text around the span is in bold.
   * @param italic {@code true} if the text around the span is in italics.
   * @param runs receives the pieces read.
   *
   * @return the index of the text after the span.
   */
  private static int styled(final String text, final Span found, final boolean bold, final boolean italic,
                            final List<Run> runs) {
    final String content = text.substring(found.from(), found.to());
    if (found.code()) {
      runs.add(new Run(content, bold, italic));
    } else {
      read(content, bold || found.bold(), italic || found.italic(), runs);
    }
    return found.next();
  }

  /**
   * Returns the span opening at an index of a text, if its delimiter is there and its pair further on.
   *
   * @param text the text.
   * @param index the index.
   *
   * @return the span, or nothing.
   */
  private static Optional<Span> span(final String text, final int index) {
    final char current = text.charAt(index);
    if (current == '`') {
      final int end = text.indexOf('`', index + 1);
      return end > index + 1 ? Optional.of(new Span(index + 1, end, end + 1, false, false)) : Optional.empty();
    }
    if (text.startsWith(BOLD, index)) {
      final int end = closingBold(text, index + BOLD.length());
      if (end >= 0) {
        return Optional.of(new Span(index + BOLD.length(), end, end + BOLD.length(), true, false));
      }
    }
    final int end = switch (current) {
      case '*' -> closingStar(text, index + 1);
      case '_' -> (index == 0 || !Character.isLetterOrDigit(text.charAt(index - 1)))
                  ? closingUnderscore(text, index + 1) : -1;
      default -> -1;
    };
    return end >= 0 ? Optional.of(new Span(index + 1, end, end + 1, false, true)) : Optional.empty();
  }

  /**
   * Tells whether a span may open at an index: a character is there, and it is not a space.
   *
   * @param text the text.
   * @param from the index of the first character of the span.
   *
   * @return {@code true} if the span may open.
   */
  private static boolean opens(final String text, final int from) {
    return from < text.length() && !Character.isWhitespace(text.charAt(from));
  }

  /**
   * Tells whether a delimiter at an index may close a span: the character before it is not a space.
   *
   * @param text the text.
   * @param index the index of the delimiter, after the first character of the span.
   *
   * @return {@code true} if it may close.
   */
  private static boolean closes(final String text, final int index) {
    return !Character.isWhitespace(text.charAt(index - 1));
  }

  /**
   * Finds the delimiter closing a bold span; in a run of asterisks, the last two close it, so that
   * {@code ***text***} is bold and italic.
   *
   * @param text the text.
   * @param from the index of the first character of the span.
   *
   * @return the index of the closing delimiter, or -1 if there is none.
   */
  private static int closingBold(final String text, final int from) {
    if (!opens(text, from)) {
      return -1;
    }
    int end = text.indexOf(BOLD, from + 1);
    while (end >= 0 && !closes(text, end)) {
      end = text.indexOf(BOLD, end + 1);
    }
    while (end >= 0 && end + BOLD.length() < text.length() && text.charAt(end + BOLD.length()) == '*') {
      end++;
    }
    return end;
  }

  /**
   * Finds the asterisk closing an italic span: a single one, not part of a delimiter of bold.
   *
   * @param text the text.
   * @param from the index of the first character of the span.
   *
   * @return the index of the closing asterisk, or -1 if there is none.
   */
  private static int closingStar(final String text, final int from) {
    if (!opens(text, from)) {
      return -1;
    }
    for (int end = from + 1; end < text.length(); end++) {
      if (text.charAt(end) == '*' && closes(text, end) && single(text, end)) {
        return end;
      }
    }
    return -1;
  }

  /**
   * Tells whether an asterisk of a text stands alone, neither after nor before another asterisk.
   *
   * @param text the text.
   * @param end the index of the asterisk, after the first character.
   *
   * @return {@code true} if the characters around it are not asterisks.
   */
  private static boolean single(final String text, final int end) {
    return text.charAt(end - 1) != '*' && (end + 1 == text.length() || text.charAt(end + 1) != '*');
  }

  /**
   * Finds the underscore closing an italic span: one at the end of a word.
   *
   * @param text the text.
   * @param from the index of the first character of the span.
   *
   * @return the index of the closing underscore, or -1 if there is none.
   */
  private static int closingUnderscore(final String text, final int from) {
    if (!opens(text, from)) {
      return -1;
    }
    for (int end = from + 1; end < text.length(); end++) {
      if (text.charAt(end) == '_' && closes(text, end)
          && (end + 1 == text.length() || !Character.isLetterOrDigit(text.charAt(end + 1)))) {
        return end;
      }
    }
    return -1;
  }

  /**
   * Joins the neighbouring pieces of the same style and drops the empty ones.
   *
   * @param runs the pieces.
   *
   * @return the pieces joined.
   */
  private static List<Run> merged(final List<Run> runs) {
    final List<Run> result = new ArrayList<>();
    for (final Run run : runs) {
      if (run.text().isEmpty()) {
        continue;
      }
      if (!result.isEmpty() && result.getLast().bold() == run.bold() && result.getLast().italic() == run.italic()) {
        final Run last = result.removeLast();
        result.add(new Run(last.text() + run.text(), run.bold(), run.italic()));
      } else {
        result.add(run);
      }
    }
    return result;
  }

  /**
   * Wraps a paragraph at a width, as the plain text of Slyum 5.x: its words, separated by spaces, are added to the
   * line while it fits; a word that does not fit starts the next line, cut if it is wider than the width.
   *
   * @param runs the pieces of the paragraph.
   * @param font the font of the note.
   * @param width the width available.
   * @param measurer the measure of the texts.
   *
   * @return the lines, at least one, each a list of pieces.
   */
  private static List<List<Run>> wrap(final List<Run> runs, final FontSpec font, final double width,
                                      final TextMeasurer measurer) {
    final List<List<Run>> lines = new ArrayList<>();
    List<Run> line = List.of();
    for (final List<Run> word : words(runs)) {
      final List<Run> candidate = line.isEmpty() ? word : joined(line, word);
      if (width(candidate, font, measurer) <= width) {
        line = candidate;
        continue;
      }
      if (!line.isEmpty()) {
        lines.add(line);
      }
      line = cut(word, font, width, measurer, lines);
    }
    lines.add(line);
    return lines;
  }

  /**
   * Splits the pieces of a paragraph into words, at each space; two spaces in a row give an empty word.
   *
   * @param runs the pieces.
   *
   * @return the words, at least one, each a list of pieces.
   */
  private static List<List<Run>> words(final List<Run> runs) {
    final List<List<Run>> words = new ArrayList<>();
    List<Run> word = new ArrayList<>();
    for (final Run run : runs) {
      final String[] parts = run.text().split(" ", -1);
      for (int index = 0; index < parts.length; index++) {
        if (index > 0) {
          words.add(merged(word));
          word = new ArrayList<>();
        }
        word.add(new Run(parts[index], run.bold(), run.italic()));
      }
    }
    words.add(merged(word));
    return words;
  }

  /**
   * Joins a word to a line, after a space in the style of the end of the line.
   *
   * @param line the line, not empty.
   * @param word the word.
   *
   * @return the pieces of the line followed by the word.
   */
  private static List<Run> joined(final List<Run> line, final List<Run> word) {
    final List<Run> result = new ArrayList<>(line);
    result.add(new Run(" ", line.getLast().bold(), line.getLast().italic()));
    result.addAll(word);
    return merged(result);
  }

  /**
   * Measures pieces of text, each in its font.
   *
   * @param runs the pieces.
   * @param font the font of the note.
   * @param measurer the measure of the texts.
   *
   * @return the sum of their widths.
   */
  private static double width(final List<Run> runs, final FontSpec font, final TextMeasurer measurer) {
    return runs.stream().mapToDouble(run -> measurer.width(run.text(), run.font(font))).sum();
  }

  /**
   * Cuts a word wider than a width into lines, each of at least one character. The longest start of the word that
   * fits is found character by character; it never reaches the whole word, which does not fit.
   *
   * @param word the pieces of the word.
   * @param font the font of the note.
   * @param width the width available.
   * @param measurer the measure of the texts.
   * @param lines the lines, to which the full pieces of the word are added.
   *
   * @return the last piece of the word, which starts the next line.
   */
  private static List<Run> cut(final List<Run> word, final FontSpec font, final double width,
                               final TextMeasurer measurer, final List<List<Run>> lines) {
    List<Run> rest = word;
    while (width(rest, font, measurer) > width && length(rest) > 1) {
      int end = 1;
      while (width(slice(rest, 0, end + 1), font, measurer) <= width) {
        end++;
      }
      lines.add(slice(rest, 0, end));
      rest = slice(rest, end, length(rest));
    }
    return rest;
  }

  /**
   * Counts the characters (code points) of pieces of text.
   *
   * @param runs the pieces.
   *
   * @return the number of code points.
   */
  private static int length(final List<Run> runs) {
    return runs.stream().mapToInt(run -> run.text().codePointCount(0, run.text().length())).sum();
  }

  /**
   * Returns a part of pieces of text, between two characters (code points), never inside a character.
   *
   * @param runs the pieces.
   * @param from the index of the first code point.
   * @param to the index after the last code point.
   *
   * @return the pieces of the part.
   */
  private static List<Run> slice(final List<Run> runs, final int from, final int to) {
    final List<Run> result = new ArrayList<>();
    int start = 0;
    for (final Run run : runs) {
      final String text = run.text();
      final int count = text.codePointCount(0, text.length());
      final int first = Math.clamp((long) from - start, 0, count);
      final int last = Math.clamp((long) to - start, 0, count);
      if (first < last) {
        result.add(new Run(text.substring(text.offsetByCodePoints(0, first), text.offsetByCodePoints(0, last)),
                           run.bold(), run.italic()));
      }
      start += count;
    }
    return result;
  }

}
