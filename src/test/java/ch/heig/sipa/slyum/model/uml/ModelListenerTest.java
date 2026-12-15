package ch.heig.sipa.slyum.model.uml;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

/**
 * Tests of {@link ModelListener}.
 */
final class ModelListenerTest {

  /**
   * The default methods of a listener ignore the events, so that a listener implements only those it needs.
   */
  @Test
  @DisplayName("A listener ignores by default the events it does not implement")
  void testDefaultMethods() {
    final ModelListener listener = new ModelListener() {
    };
    final UmlModel model = new UmlModel();
    model.addListener(listener);
    final UmlClass entity = model.add(new UmlClass(model.nextId(), "A"));
    assertAll(
        () -> assertDoesNotThrow(() -> entity.setName("B")),
        () -> assertDoesNotThrow(() -> model.setName("Domain")),
        () -> assertDoesNotThrow(() -> model.remove(entity)),
        () -> assertDoesNotThrow(() -> listener.elementAdded(entity)));
  }

}
