package ch.heig.sipa.slyum.model.uml14;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests of {@link Visibility}.
 */
final class VisibilityTest {

  /**
   * The symbols of the visibilities are those of UML 1.4.
   */
  @Test
  @DisplayName("Visibility: + public, # protected, - private, ~ package")
  void testSymbol() {
    assertAll(
        () -> assertEquals('+', Visibility.PUBLIC.symbol()),
        () -> assertEquals('#', Visibility.PROTECTED.symbol()),
        () -> assertEquals('-', Visibility.PRIVATE.symbol()),
        () -> assertEquals('~', Visibility.PACKAGE.symbol()));
  }

  /**
   * A visibility is found from its symbol; another character has no visibility.
   */
  @Test
  @DisplayName("Visibility: a visibility is found from its symbol")
  void testOfSymbol() {
    assertAll(
        () -> assertEquals(Optional.of(Visibility.PUBLIC), Visibility.ofSymbol('+')),
        () -> assertEquals(Optional.of(Visibility.PACKAGE), Visibility.ofSymbol('~')),
        () -> assertEquals(Optional.empty(), Visibility.ofSymbol('x')));
  }

}
