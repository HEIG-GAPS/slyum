package ch.heig.sipa.slyum.model.uml;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link EnumEntity}.
 */
final class EnumEntityTest {

  /** The identifier of the copies. */
  private static final int COPY_ID = 9;

  /**
   * An enumeration has the keyword «enumeration» (UML 2.5.1, §10.2.4) and its name never in italics.
   */
  @Test
  @DisplayName("Enumeration: an enumeration has the keyword «enumeration» and its name upright")
  void testStereotype() {
    final EnumEntity entity = new EnumEntity(1, "Colour");
    assertAll(
        () -> assertEquals("enumeration", entity.getStereotype()),
        () -> assertFalse(entity.isNameItalic()),
        () -> assertEquals(List.of(), entity.getMembers()));
  }

  /**
   * The literals are added at the end or at an index, removed and moved; they know their owner.
   */
  @Test
  @DisplayName("Enumeration: the literals are added, removed and moved")
  void testValues() {
    final EnumEntity entity = new EnumEntity(1, "Colour");
    final EnumValue red = new EnumValue("RED");
    final EnumValue green = new EnumValue("GREEN");
    entity.addValue(green);
    entity.addValue(red, 0);
    final List<EnumValue> values = entity.getValues();
    final EnumEntity other = new EnumEntity(2, "Other");
    assertAll(
        () -> assertEquals(List.of(red, green), values),
        () -> assertEquals(List.of(red, green), entity.getMembers()),
        () -> assertSame(entity, red.getOwner()),
        () -> assertThrows(UnsupportedOperationException.class, values::clear),
        () -> assertThrows(IllegalArgumentException.class, () -> other.addValue(red)));
    entity.moveValue(red, 1);
    assertEquals(List.of(green, red), entity.getValues());
    entity.moveValue(red, 1);
    entity.moveValue(new EnumValue("BLUE"), -1);
    assertEquals(List.of(green, red), entity.getValues());
    assertAll(
        () -> assertTrue(entity.removeValue(red)),
        () -> assertNull(red.getOwner()),
        () -> assertFalse(entity.removeValue(red)),
        () -> assertEquals(List.of(green), entity.getValues()));
  }

  /**
   * Each change of an enumeration of a model is notified.
   */
  @Test
  @DisplayName("A change of an enumeration is notified")
  void testChangeNotified() {
    final ClassModel model = new ClassModel();
    final EnumEntity entity = model.add(new EnumEntity(model.nextId(), "Colour"));
    final EnumValue red = new EnumValue("RED");
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    entity.addValue(red);
    entity.addValue(new EnumValue("GREEN"));
    entity.moveValue(red, 1);
    entity.moveValue(red, 1);
    entity.removeValue(red);
    entity.removeValue(red);
    final String event = RecordingListener.changed(entity);
    assertEquals(List.of(event, event, event, event), listener.take());
  }

  /**
   * The copy of an enumeration has copies of its literals.
   */
  @Test
  @DisplayName("The copy of an enumeration has copies of its literals")
  void testCopy() {
    final EnumEntity entity = new EnumEntity(1, "Colour");
    final EnumValue red = new EnumValue("RED");
    entity.addValue(red);
    final EnumEntity copy = entity.copy(COPY_ID);
    assertAll(
        () -> assertEquals(COPY_ID, copy.getId()),
        () -> assertEquals("Colour", copy.getName()),
        () -> assertEquals(List.of("RED"), copy.getValues().stream().map(EnumValue::getValue).toList()),
        () -> assertNotSame(red, copy.getValues().getFirst()),
        () -> assertSame(copy, copy.getValues().getFirst().getOwner()));
  }

}
