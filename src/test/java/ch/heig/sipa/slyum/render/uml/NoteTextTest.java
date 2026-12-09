package ch.heig.sipa.slyum.render.uml;

import ch.heig.sipa.slyum.render.FixedMeasurer;
import ch.heig.sipa.slyum.render.FontSpec;
import ch.heig.sipa.slyum.render.TextMeasurer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link NoteText}: the subset of Markdown of the notes and the wrapping of its pieces.
 */
final class NoteTextTest {

  /** A wide width: every line of the tests fits. */
  private static final double WIDE = 1000;
  /** The width of four characters of {@link FixedMeasurer}. */
  private static final double FOUR = 4 * FixedMeasurer.CHAR_WIDTH;
  /** The font of the tests. */
  private static final FontSpec FONT = DiagramStyle.DEFAULT.font();

  /**
   * Returns a piece in the regular font.
   *
   * @param text the text.
   *
   * @return the piece.
   */
  private static NoteText.Run plain(final String text) {
    return new NoteText.Run(text, false, false);
  }

  /**
   * Returns a piece in bold.
   *
   * @param text the text.
   *
   * @return the piece.
   */
  private static NoteText.Run bold(final String text) {
    return new NoteText.Run(text, true, false);
  }

  /**
   * Returns a piece in italics.
   *
   * @param text the text.
   *
   * @return the piece.
   */
  private static NoteText.Run italic(final String text) {
    return new NoteText.Run(text, false, true);
  }

  /**
   * Wraps a text with the measure of the tests and returns the texts of its lines.
   *
   * @param text the text.
   * @param width the width available.
   * @param measurer the measure of the texts.
   *
   * @return the texts of the lines.
   */
  private static List<String> texts(final String text, final double width, final TextMeasurer measurer) {
    return NoteText.wrap(text, FONT, width, measurer).stream().map(NoteText.Line::text).toList();
  }

  /**
   * Text between two asterisks is bold, and the asterisks are not drawn.
   */
  @Test
  @DisplayName("Note: **text** is drawn in bold")
  void testBold() {
    assertAll(
        () -> assertEquals(List.of(plain("a "), bold("b c"), plain(" d")), NoteText.inline("a **b c** d")),
        () -> assertEquals(List.of(bold("x"), italic("y")), NoteText.inline("**x**_y_")));
  }

  /**
   * Text between single asterisks or underscores is italic; an underscore inside a word is written as it is.
   */
  @Test
  @DisplayName("Note: *text* and _text_ are drawn in italics, an underscore inside a word is kept")
  void testItalic() {
    assertAll(
        () -> assertEquals(List.of(plain("a "), italic("b"), plain(" "), italic("c d")),
                           NoteText.inline("a *b* _c d_")),
        () -> assertEquals(List.of(plain("snake_case_name")), NoteText.inline("snake_case_name")),
        () -> assertEquals(List.of(plain("a_ "), italic("b")), NoteText.inline("a_ _b_")),
        () -> assertEquals(List.of(plain("_a_b")), NoteText.inline("_a_b")),
        () -> assertEquals(List.of(italic("a"), plain(" b")), NoteText.inline("_a_ b")),
        () -> assertEquals(List.of(italic("a"), plain(" "), bold("b")), NoteText.inline("*a* **b**")),
        () -> assertEquals(List.of(new NoteText.Run("x", true, true)), NoteText.inline("***x***")),
        () -> assertEquals(List.of(italic("a "), new NoteText.Run("b", true, true), italic(" c")),
                           NoteText.inline("*a **b** c*")));
  }

  /**
   * Text between back quotes is drawn as it is, without the back quotes, its delimiters not read.
   */
  @Test
  @DisplayName("Note: `code` is drawn without its back quotes, as it is written")
  void testCode() {
    assertAll(
        () -> assertEquals(List.of(plain("call f(*a*)")), NoteText.inline("call `f(*a*)`")),
        () -> assertEquals(List.of(bold("x")), NoteText.inline("**`x`**")),
        () -> assertEquals(List.of(plain("``")), NoteText.inline("``")));
  }

  /**
   * A delimiter without its pair, or with a space on its inner side, is written as it is; a backslash writes the
   * character after it.
   */
  @Test
  @DisplayName("Note: a delimiter without its pair is kept, a backslash writes the delimiter itself")
  void testLiteral() {
    assertAll(
        () -> assertEquals(List.of(plain("2 * 3 * 4")), NoteText.inline("2 * 3 * 4")),
        () -> assertEquals(List.of(plain("**a")), NoteText.inline("**a")),
        () -> assertEquals(List.of(plain("** a**")), NoteText.inline("** a**")),
        () -> assertEquals(List.of(plain("*a **")), NoteText.inline("*a **")),
        () -> assertEquals(List.of(plain("a ** b** c")), NoteText.inline("a ** b** c")),
        () -> assertEquals(List.of(bold("a ** b")), NoteText.inline("**a ** b**")),
        () -> assertEquals(List.of(plain("*a* \\x _ \\")), NoteText.inline("\\*a\\* \\x \\_ \\\\")),
        () -> assertEquals(List.of(plain("_ a_")), NoteText.inline("_ a_")),
        () -> assertEquals(List.of(plain("_a _")), NoteText.inline("_a _")),
        () -> assertEquals(List.of(plain("*")), NoteText.inline("*")),
        () -> assertEquals(List.of(plain("a\\")), NoteText.inline("a\\")),
        () -> assertEquals(List.of(plain("`a")), NoteText.inline("`a")),
        () -> assertEquals(List.of(), NoteText.inline("")));
  }

  /**
   * A line starting with a dash or an asterisk and a space is an item of a list: its first line has a bullet, and
   * every line of it is indented by the width of the bullet.
   */
  @Test
  @DisplayName("Note: a line starting with \"- \" or \"* \" is an item of a list, drawn after a bullet and indented")
  void testList() {
    final List<NoteText.Line> lines = NoteText.wrap("- one two\n* *b*\n-x", FONT, FOUR + FixedMeasurer.CHAR_WIDTH * 2,
                                                    new FixedMeasurer());
    final double indent = 2 * FixedMeasurer.CHAR_WIDTH;
    assertAll(
        () -> assertEquals(List.of("one", "two", "b", "-x"), lines.stream().map(NoteText.Line::text).toList()),
        () -> assertTrue(lines.get(0).bullet()),
        () -> assertFalse(lines.get(1).bullet()),
        () -> assertEquals(indent, lines.get(1).indent()),
        () -> assertEquals(List.of(italic("b")), lines.get(2).runs()),
        () -> assertFalse(lines.getLast().bullet()),
        () -> assertEquals(0, lines.getLast().indent()),
        () -> assertEquals(List.of(""), texts("- ", 0, new FixedMeasurer())));
  }

  /**
   * A line is wrapped with each piece measured in its font: a bold word wider than the regular one goes to the next
   * line, and a styled word too wide is cut between its characters, keeping their styles.
   */
  @Test
  @DisplayName("Note: the text is wrapped with each piece measured in its font, bold or italic")
  void testWrapStyles() {
    final FixedMeasurer fixed = new FixedMeasurer();
    final TextMeasurer wideBold = new TextMeasurer() {
      @Override
      public double width(final String text, final FontSpec font) {
        return fixed.width(text, font) * (font.bold() ? 2 : 1);
      }

      @Override
      public double ascent(final FontSpec font) {
        return fixed.ascent(font);
      }

      @Override
      public double lineHeight(final FontSpec font) {
        return fixed.lineHeight(font);
      }
    };
    final List<NoteText.Line> cut = NoteText.wrap("a**bcd**", FONT, FOUR, wideBold);
    assertAll(
        () -> assertEquals(List.of("ab c", "d"), texts("ab c d", FOUR, wideBold)),
        () -> assertEquals(List.of("ab", "c", "d"), texts("ab **c** d", FOUR, wideBold)),
        () -> assertEquals(List.of("a b", "c"), texts("a b  c", FOUR - FixedMeasurer.CHAR_WIDTH, wideBold)),
        () -> assertEquals(List.of("ab", "cd"), cut.stream().map(NoteText.Line::text).toList()),
        () -> assertEquals(List.of(plain("a"), bold("b")), cut.getFirst().runs()),
        () -> assertEquals(List.of(bold("cd")), cut.getLast().runs()),
        () -> assertEquals(List.of("one two"), texts("one *two*", WIDE, wideBold)));
  }

  /**
   * The font of a piece is the font of the note, bold or italic as the piece.
   */
  @Test
  @DisplayName("Note: a piece is drawn in the font of the note, bold or italic as the piece")
  void testFont() {
    assertAll(
        () -> assertEquals(FONT, plain("a").font(FONT)),
        () -> assertEquals(FONT.withBold(true).withItalic(true), new NoteText.Run("a", true, true).font(FONT)),
        () -> assertEquals(FONT.withBold(true), plain("a").font(FONT.withBold(true))),
        () -> assertEquals(FONT.withItalic(true), plain("a").font(FONT.withItalic(true))));
  }

}
