package ch.heig.sipa.slyum.model.uml14;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests of {@link UmlElement}.
 */
final class UmlElementTest {

  /** An identifier used by the tests. */
  private static final int ID = 7;

  /**
   * The identifier of an element is positive.
   */
  @Test
  @DisplayName("Model: the identifier of an element is positive")
  void testId() {
    assertAll(
        () -> assertEquals(ID, new ClassEntity(ID, "A").getId()),
        () -> assertThrows(IllegalArgumentException.class, () -> new ClassEntity(0, "A")),
        () -> assertThrows(IllegalArgumentException.class, () -> new ClassEntity(-1, "A")));
  }

  /**
   * An element knows its model once added; a change of an element outside a model notifies nobody.
   */
  @Test
  @DisplayName("An element knows its model, and changes without model are not notified")
  void testModel() {
    final ClassEntity entity = new ClassEntity(ID, "A");
    final ClassModel model = new ClassModel();
    assertNull(entity.getModel());
    assertDoesNotThrow(() -> entity.setName("B"));
    model.add(entity);
    assertSame(model, entity.getModel());
  }

}
