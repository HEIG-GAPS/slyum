package ch.heig.sipa.slyum.model.uml14;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests of {@link EnumValue}.
 */
final class EnumValueTest {

  /**
   * A literal of an enumeration has a valid name.
   */
  @Test
  @DisplayName("Enumeration: a literal has a valid name")
  void testValue() {
    final EnumValue value = new EnumValue("RED");
    value.setValue("GREEN");
    final ModelException exception = assertThrows(ModelException.class, () -> new EnumValue("DARK RED"));
    assertAll(
        () -> assertEquals("GREEN", value.getValue()),
        () -> assertEquals(ValidationError.INVALID_NAME, exception.getError()),
        () -> assertThrows(ModelException.class, () -> value.setValue("")),
        () -> assertEquals("GREEN", value.getValue()));
  }

  /**
   * A change of a literal of an enumeration of a model is notified as a change of the enumeration.
   */
  @Test
  @DisplayName("A change of a literal is notified as a change of its enumeration")
  void testChangeNotified() {
    final ClassModel model = new ClassModel();
    final EnumEntity colour = model.add(new EnumEntity(model.nextId(), "Colour"));
    final EnumValue value = new EnumValue("RED");
    colour.addValue(value);
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    value.setValue("BLUE");
    assertEquals(List.of(RecordingListener.changed(colour)), listener.take());
  }

}
