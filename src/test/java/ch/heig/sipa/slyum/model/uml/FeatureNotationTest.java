package ch.heig.sipa.slyum.model.uml;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests of {@link FeatureNotation}.
 */
final class FeatureNotationTest {

  /** The multiplicity {@code 3}. */
  private static final Multiplicity THREE = Multiplicity.parse("3");

  /**
   * Every part of the notation is read.
   */
  @Test
  @DisplayName("Feature notation: name, type, multiplicity, default value and modifiers are read")
  void testParseAll() {
    final FeatureNotation.Parts parts = FeatureNotation.parse("  books : Book [0..*] = none {ordered, size() > 0} ");
    assertAll(
        () -> assertEquals("books", parts.name()),
        () -> assertEquals(new Type("Book"), parts.type()),
        () -> assertEquals(Multiplicity.ZERO_OR_MORE, parts.multiplicity()),
        () -> assertEquals("none", parts.defaultValue()),
        () -> assertEquals(List.of("ordered", "size() > 0"), parts.modifiers()));
  }

  /**
   * A name alone is read, the other parts absent.
   */
  @Test
  @DisplayName("Feature notation: a name alone has no type, no multiplicity, no default value, no modifier")
  void testParseName() {
    final FeatureNotation.Parts parts = FeatureNotation.parse("count");
    assertAll(
        () -> assertEquals("count", parts.name()),
        () -> assertNull(parts.type()),
        () -> assertNull(parts.multiplicity()),
        () -> assertEquals("", parts.defaultValue()),
        () -> assertEquals(List.of(), parts.modifiers()));
  }

  /**
   * The dimension of an array written right after a type is part of the type; a part in brackets after a space, or
   * that is not a dimension, is a multiplicity (D1 of the plan of the class diagram).
   */
  @Test
  @DisplayName("Feature notation: int[3] is an array type, int [3] a multiplicity")
  void testDimensionOrMultiplicity() {
    assertAll(
        () -> assertEquals(new Type("int[3]"), FeatureNotation.parse("a : int[3]").type()),
        () -> assertNull(FeatureNotation.parse("a : int[3]").multiplicity()),
        () -> assertEquals(new Type("int[]"), FeatureNotation.parse("a : int[]").type()),
        () -> assertEquals(THREE, FeatureNotation.parse("a : int [3]").multiplicity()),
        () -> assertEquals(new Type("int[]"), FeatureNotation.parse("a : int[] [2]").type()),
        () -> assertEquals(new Multiplicity(2, 2), FeatureNotation.parse("a : int[] [2]").multiplicity()),
        () -> assertEquals(Multiplicity.ZERO_OR_MORE, FeatureNotation.parse("a : int[*]").multiplicity()),
        () -> assertEquals(new Type("int"), FeatureNotation.parse("a : int[0..*]").type()),
        () -> assertEquals(THREE, FeatureNotation.parse("a[3]").multiplicity()),
        () -> assertEquals("a", FeatureNotation.parse("a [1..2]").name()));
  }

  /**
   * An invalid part is rejected with the error that names it.
   */
  @Test
  @DisplayName("Feature notation: an invalid name, type or multiplicity is rejected")
  void testParseInvalid() {
    assertAll(
        () -> assertEquals(ValidationError.INVALID_NAME,
                           assertThrows(ModelException.class, () -> FeatureNotation.parse(" ")).getError()),
        () -> assertEquals(ValidationError.INVALID_NAME,
                           assertThrows(ModelException.class, () -> FeatureNotation.parse("a b : int")).getError()),
        () -> assertEquals(ValidationError.INVALID_TYPE,
                           assertThrows(ModelException.class, () -> FeatureNotation.parse("a : ")).getError()),
        () -> assertEquals(ValidationError.INVALID_TYPE,
                           assertThrows(ModelException.class, () -> FeatureNotation.parse("a : int]")).getError()),
        () -> assertEquals(ValidationError.INVALID_MULTIPLICITY,
                           assertThrows(ModelException.class, () -> FeatureNotation.parse("a : int [x]")).getError()),
        () -> assertEquals(ValidationError.INVALID_MULTIPLICITY,
                           assertThrows(ModelException.class,
                                        () -> FeatureNotation.parse("a : int [2..1]")).getError()));
  }

  /**
   * The block of modifiers is the block in braces ending the text, nested braces included; a closing brace without
   * its opening one is not a block.
   */
  @Test
  @DisplayName("Feature notation: the modifiers are the block in braces ending the text")
  void testModifiersBlock() {
    assertAll(
        () -> assertEquals(List.of("a {b}"), FeatureNotation.parse("x : int {a {b}}").modifiers()),
        () -> assertEquals(List.of(), FeatureNotation.parse("x : int {}").modifiers()),
        () -> assertEquals(new Type("int}"), FeatureNotation.parse("x : int}").type()),
        () -> assertEquals("{1}", FeatureNotation.parse("x : int = {1} {ordered}").defaultValue()));
  }

  /**
   * The modifiers are split at the commas that are not nested, blank ones left out.
   */
  @Test
  @DisplayName("Feature notation: the modifiers are split at the commas that are not nested")
  void testSplit() {
    assertAll(
        () -> assertEquals(List.of("max(a, b) > 0", "x in [1, 2]", "{c, d}", "s = 'a, b'", "t = \"c, d\""),
                           FeatureNotation.split("max(a, b) > 0, x in [1, 2], {c, d}, s = 'a, b', t = \"c, d\"")),
        () -> assertEquals(List.of("a", "b"), FeatureNotation.split(" a , , b ,")),
        () -> assertEquals(List.of(), FeatureNotation.split("  ")));
  }

  /**
   * The text written leaves out the multiplicity one, an empty default value and no modifier.
   */
  @Test
  @DisplayName("Feature notation: a multiplicity of one, no default value and no modifier are not written")
  void testFormat() {
    assertAll(
        () -> assertEquals("a : int", FeatureNotation.format("a", new Type("int"), Multiplicity.ONE, "", List.of())),
        () -> assertEquals("a", FeatureNotation.format("a", null, Multiplicity.ONE, "", List.of())),
        () -> assertEquals("a : int [0..*] = 1 {ordered, id}",
                           FeatureNotation.format("a", new Type("int"), Multiplicity.ZERO_OR_MORE, "1",
                                                  List.of("ordered", "id"))));
  }

}
