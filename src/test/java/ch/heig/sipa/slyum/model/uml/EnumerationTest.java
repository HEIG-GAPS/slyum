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
 * Tests of {@link Enumeration}.
 */
final class EnumerationTest {

  /** The identifier of the copies. */
  private static final int COPY_ID = 9;

  /**
   * An enumeration has the keyword «enumeration» (UML 2.5.1, §10.2.4) and its name never in italics.
   */
  @Test
  @DisplayName("Enumeration: an enumeration has the keyword «enumeration» and its name upright")
  void testStereotype() {
    final Enumeration entity = new Enumeration(1, "Colour");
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
    final Enumeration entity = new Enumeration(1, "Colour");
    final EnumerationLiteral red = new EnumerationLiteral("RED");
    final EnumerationLiteral green = new EnumerationLiteral("GREEN");
    entity.addLiteral(green);
    entity.addLiteral(red, 0);
    final List<EnumerationLiteral> values = entity.getLiterals();
    final Enumeration other = new Enumeration(2, "Other");
    assertAll(
        () -> assertEquals(List.of(red, green), values),
        () -> assertEquals(List.of(red, green), entity.getMembers()),
        () -> assertSame(entity, red.getOwner()),
        () -> assertThrows(UnsupportedOperationException.class, values::clear),
        () -> assertThrows(IllegalArgumentException.class, () -> other.addLiteral(red)));
    entity.moveLiteral(red, 1);
    assertEquals(List.of(green, red), entity.getLiterals());
    entity.moveLiteral(red, 1);
    entity.moveLiteral(new EnumerationLiteral("BLUE"), -1);
    assertEquals(List.of(green, red), entity.getLiterals());
    assertAll(
        () -> assertTrue(entity.removeLiteral(red)),
        () -> assertNull(red.getOwner()),
        () -> assertFalse(entity.removeLiteral(red)),
        () -> assertEquals(List.of(green), entity.getLiterals()));
  }

  /**
   * Each change of an enumeration of a model is notified.
   */
  @Test
  @DisplayName("A change of an enumeration is notified")
  void testChangeNotified() {
    final UmlModel model = new UmlModel();
    final Enumeration entity = model.add(new Enumeration(model.nextId(), "Colour"));
    final EnumerationLiteral red = new EnumerationLiteral("RED");
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    entity.addLiteral(red);
    entity.addLiteral(new EnumerationLiteral("GREEN"));
    entity.moveLiteral(red, 1);
    entity.moveLiteral(red, 1);
    entity.removeLiteral(red);
    entity.removeLiteral(red);
    final String event = RecordingListener.changed(entity);
    assertEquals(List.of(event, event, event, event), listener.take());
  }

  /**
   * The copy of an enumeration has copies of its literals.
   */
  @Test
  @DisplayName("The copy of an enumeration has copies of its literals")
  void testCopy() {
    final Enumeration entity = new Enumeration(1, "Colour");
    final EnumerationLiteral red = new EnumerationLiteral("RED");
    entity.addLiteral(red);
    final Enumeration copy = entity.copy(COPY_ID);
    assertAll(
        () -> assertEquals(COPY_ID, copy.getId()),
        () -> assertEquals("Colour", copy.getName()),
        () -> assertEquals(List.of("RED"), copy.getLiterals().stream().map(EnumerationLiteral::getName).toList()),
        () -> assertNotSame(red, copy.getLiterals().getFirst()),
        () -> assertSame(copy, copy.getLiterals().getFirst().getOwner()));
  }

}
