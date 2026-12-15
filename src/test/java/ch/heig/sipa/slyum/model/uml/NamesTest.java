package ch.heig.sipa.slyum.model.uml;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Names}.
 */
final class NamesTest {

  /**
   * A name is a non-empty text without white space.
   */
  @Test
  @DisplayName("Name: a name is not empty and holds no white space")
  void testIsValid() {
    assertAll(
        () -> assertTrue(Names.isValid("Person")),
        () -> assertTrue(Names.isValid("a_b$1")),
        () -> assertFalse(Names.isValid(null)),
        () -> assertFalse(Names.isValid("")),
        () -> assertFalse(Names.isValid("first name")),
        () -> assertFalse(Names.isValid("name\t")));
  }

  /**
   * The check returns a valid name and rejects an invalid one with the matching error.
   */
  @Test
  @DisplayName("Name: an invalid name is rejected with INVALID_NAME")
  void testCheck() {
    final String name = "Person";
    final ModelException exception = assertThrows(ModelException.class, () -> Names.check("two words"));
    assertAll(
        () -> assertSame(name, Names.check(name)),
        () -> assertEquals(ValidationError.INVALID_NAME, exception.getError()),
        () -> assertThrows(ModelException.class, () -> Names.check(null)));
  }

  /**
   * The sanitization strips the text and replaces each run of white space by an underscore.
   */
  @Test
  @DisplayName("Name: a text is sanitized into a valid name")
  void testSanitize() {
    assertAll(
        () -> assertEquals("first_name", Names.sanitize("  first   name ")),
        () -> assertEquals("a_b_c", Names.sanitize("a\tb\nc")),
        () -> assertEquals("name", Names.sanitize("name")));
  }

  /**
   * A list of names is checked name by name; a list of free texts is stripped, without blank text.
   */
  @Test
  @DisplayName("Names: a list of names is checked, a list of texts stripped and without blank text")
  void testLists() {
    final List<String> spaced = List.of("a", "b c");
    final List<String> blank = List.of("ok", "\t");
    assertAll(
        () -> assertEquals(List.of("a", "b"), Names.checkAll(List.of("a", "b"))),
        () -> assertThrows(ModelException.class, () -> Names.checkAll(spaced)),
        () -> assertEquals(List.of("x > 0"), Names.texts(List.of(" x > 0 "))),
        () -> assertThrows(IllegalArgumentException.class, () -> Names.texts(blank)));
  }

}
