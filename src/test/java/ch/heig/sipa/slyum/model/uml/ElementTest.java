package ch.heig.sipa.slyum.model.uml;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests of {@link Element}.
 */
final class ElementTest {

  /** An identifier used by the tests. */
  private static final int ID = 7;

  /**
   * The identifier of an element is positive.
   */
  @Test
  @DisplayName("Model: the identifier of an element is positive")
  void testId() {
    assertAll(
        () -> assertEquals(ID, new UmlClass(ID, "A").getId()),
        () -> assertThrows(IllegalArgumentException.class, () -> new UmlClass(0, "A")),
        () -> assertThrows(IllegalArgumentException.class, () -> new UmlClass(-1, "A")));
  }

  /**
   * An element knows its model once added; a change of an element outside a model notifies nobody.
   */
  @Test
  @DisplayName("An element knows its model, and changes without model are not notified")
  void testModel() {
    final UmlClass entity = new UmlClass(ID, "A");
    final UmlModel model = new UmlModel();
    assertNull(entity.getModel());
    assertDoesNotThrow(() -> entity.setName("B"));
    model.add(entity);
    assertSame(model, entity.getModel());
  }

}
