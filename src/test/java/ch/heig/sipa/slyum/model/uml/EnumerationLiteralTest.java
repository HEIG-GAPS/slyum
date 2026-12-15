package ch.heig.sipa.slyum.model.uml;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests of {@link EnumerationLiteral}.
 */
final class EnumerationLiteralTest {

  /**
   * A literal of an enumeration has a valid name.
   */
  @Test
  @DisplayName("Enumeration: a literal has a valid name")
  void testValue() {
    final EnumerationLiteral value = new EnumerationLiteral("RED");
    value.setName("GREEN");
    final ModelException exception = assertThrows(ModelException.class, () -> new EnumerationLiteral("DARK RED"));
    assertAll(
        () -> assertEquals("GREEN", value.getName()),
        () -> assertEquals(ValidationError.INVALID_NAME, exception.getError()),
        () -> assertThrows(ModelException.class, () -> value.setName("")),
        () -> assertEquals("GREEN", value.getName()));
  }

  /**
   * A change of a literal of an enumeration of a model is notified as a change of the enumeration.
   */
  @Test
  @DisplayName("A change of a literal is notified as a change of its enumeration")
  void testChangeNotified() {
    final UmlModel model = new UmlModel();
    final Enumeration colour = model.add(new Enumeration(model.nextId(), "Colour"));
    final EnumerationLiteral value = new EnumerationLiteral("RED");
    colour.addLiteral(value);
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    value.setName("BLUE");
    assertEquals(List.of(RecordingListener.changed(colour)), listener.take());
  }

}
