package ch.heig.sipa.slyum.model.project;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests of {@link Notation}: the paradigms of the roadmap and their identifiers in the project files.
 */
final class NotationTest {

  /**
   * The notations of the roadmap are declared, each with a stable identifier.
   */
  @Test
  @DisplayName("Notation: UML, Merise, MADS and ER are declared with stable identifiers")
  void testIdentifiers() {
    assertEquals(List.of("uml", "merise", "mads", "er"),
                 Arrays.stream(Notation.values()).map(Notation::id).toList());
  }

}
