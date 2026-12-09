package ch.heig.sipa.slyum.model.uml;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Type}.
 */
final class TypeTest {

  /** The number of dimensions of a three-dimensional array. */
  private static final int THREE_DIMENSIONS = 3;

  /**
   * The constant {@code void} is usable as soon as the class is loaded (its form is initialised before it).
   */
  @Test
  @DisplayName("Type: the constant void is initialised with the class")
  void testVoid() {
    assertEquals("void", Type.VOID.text());
  }

  /**
   * A type is a word without white space, followed by array dimensions, sized ones first.
   */
  @Test
  @DisplayName("Type: a type is a word, optionally followed by array dimensions")
  void testIsValid() {
    assertAll(
        () -> assertTrue(Type.isValid("int")),
        () -> assertTrue(Type.isValid("List<String>")),
        () -> assertTrue(Type.isValid("int[]")),
        () -> assertTrue(Type.isValid("int[3][]")),
        () -> assertFalse(Type.isValid(null)),
        () -> assertFalse(Type.isValid("")),
        () -> assertFalse(Type.isValid("unsigned int")),
        () -> assertFalse(Type.isValid("int[][3]")),
        () -> assertFalse(Type.isValid("[]")),
        () -> assertFalse(Type.isValid("int[")));
  }

  /**
   * The dimensions are checked one by one: digits or nothing between brackets, the empty ones last; the white spaces
   * rejected are the ASCII ones.
   */
  @Test
  @DisplayName("Type: each dimension holds digits or nothing, and only the ASCII white spaces are rejected")
  void testIsValidDimensions() {
    assertAll(
        () -> assertTrue(Type.isValid("a[12][3][][]")),
        () -> assertTrue(Type.isValid("Map<K,V>[2]")),
        () -> assertTrue(Type.isValid("a b")),
        () -> assertFalse(Type.isValid("int[x]")),
        () -> assertFalse(Type.isValid("int[-1]")),
        () -> assertFalse(Type.isValid("int[2")),
        () -> assertFalse(Type.isValid("int]")),
        () -> assertFalse(Type.isValid("int[]x")),
        () -> assertFalse(Type.isValid("int[2]x")),
        () -> assertFalse(Type.isValid("\tint")),
        () -> assertFalse(Type.isValid("int\u000Bx")),
        () -> assertFalse(Type.isValid("in\ft")),
        () -> assertFalse(Type.isValid("in\rt")),
        () -> assertFalse(Type.isValid("in\nt")),
        () -> assertFalse(Type.isValid("in]t")));
  }

  /**
   * The creation of an invalid type fails with the matching error.
   */
  @Test
  @DisplayName("Type: an invalid type is rejected with INVALID_TYPE")
  void testConstructor() {
    final ModelException exception = assertThrows(ModelException.class, () -> new Type("a b"));
    assertAll(
        () -> assertEquals(ValidationError.INVALID_TYPE, exception.getError()),
        () -> assertThrows(ModelException.class, () -> new Type(null)),
        () -> assertEquals("String", new Type("String").text()));
  }

  /**
   * The dimensions are the number of brackets; the text is the type itself.
   */
  @Test
  @DisplayName("Type: the dimensions are counted and the text is shown as is")
  void testDimensionsAndText() {
    assertAll(
        () -> assertEquals(0, Type.VOID.dimensions()),
        () -> assertEquals(THREE_DIMENSIONS, new Type("int[2][4][]").dimensions()),
        () -> assertEquals("void", Type.VOID.toString()),
        () -> assertEquals(new Type("int"), new Type("int")));
  }

}
