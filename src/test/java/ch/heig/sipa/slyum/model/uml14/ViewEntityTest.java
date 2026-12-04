package ch.heig.sipa.slyum.model.uml14;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link ViewEntity}.
 */
final class ViewEntityTest {

  /**
   * Each view tells which compartments of a classifier are shown.
   */
  @Test
  @DisplayName("Class: each view tells whether the attributes and the operations are shown")
  void testCompartments() {
    assertAll(
        () -> assertTrue(ViewEntity.ALL.attributes()),
        () -> assertTrue(ViewEntity.ALL.methods()),
        () -> assertTrue(ViewEntity.ONLY_ATTRIBUTES.attributes()),
        () -> assertFalse(ViewEntity.ONLY_ATTRIBUTES.methods()),
        () -> assertFalse(ViewEntity.ONLY_METHODS.attributes()),
        () -> assertTrue(ViewEntity.ONLY_METHODS.methods()),
        () -> assertFalse(ViewEntity.NOTHING.attributes()),
        () -> assertFalse(ViewEntity.NOTHING.methods()));
  }

}
