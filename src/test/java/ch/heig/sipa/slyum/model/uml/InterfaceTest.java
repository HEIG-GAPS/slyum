package ch.heig.sipa.slyum.model.uml;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Interface}.
 */
final class InterfaceTest {

  /** The type {@code int}. */
  private static final Type INT = new Type("int");
  /** The identifier of the copies. */
  private static final int COPY_ID = 9;

  /**
   * An interface is a classifier with the keyword «interface» (UML 2.5.1, §10.4.4).
   */
  @Test
  @DisplayName("Interface: an interface has the keyword «interface»")
  void testStereotype() {
    assertEquals("interface", new Interface(1, "Runnable").getStereotype());
  }

  /**
   * An interface is always abstract, its name in roman as in the figures of UML 2.5.1 (decided by the maintainer on
   * 2026-12-11).
   */
  @Test
  @DisplayName("Interface: an interface is always abstract, its name in roman")
  void testAlwaysAbstract() {
    final Interface entity = new Interface(1, "Runnable");
    final boolean before = entity.isAbstract();
    entity.setAbstract(false);
    assertAll(
        () -> assertTrue(before),
        () -> assertTrue(entity.isAbstract()),
        () -> assertFalse(entity.isNameItalic()));
  }

  /**
   * The attributes of an interface are of class scope.
   */
  @Test
  @DisplayName("Interface: the attributes of an interface are static")
  void testStaticAttributes() {
    final Interface entity = new Interface(1, "Runnable");
    final Property property = new Property("MAX", INT);
    entity.addAttribute(property);
    assertAll(
        () -> assertTrue(property.isStatic()),
        () -> assertEquals(List.of(property), entity.getAttributes()));
  }

  /**
   * The operations of an interface are abstract, except a constructor.
   */
  @Test
  @DisplayName("Interface: the operations of an interface are abstract")
  void testAbstractMethods() {
    final Interface entity = new Interface(1, "Runnable");
    final Operation operation = new Operation("run", Type.VOID, Visibility.PUBLIC);
    final Operation constructor = Operation.constructor("Runnable", Visibility.PUBLIC);
    entity.addOperation(operation);
    entity.addOperation(constructor);
    assertAll(
        () -> assertTrue(operation.isAbstract()),
        () -> assertFalse(constructor.isAbstract()),
        () -> assertTrue(entity.hasAbstractOperations()));
  }

  /**
   * A member of another classifier is rejected before being changed.
   */
  @Test
  @DisplayName("Interface: a member of another classifier is rejected unchanged")
  void testMemberOwnedOnce() {
    final UmlClass owner = new UmlClass(1, "A");
    final Interface entity = new Interface(2, "Runnable");
    final Property property = new Property("count", INT);
    final Operation operation = new Operation("run", Type.VOID, Visibility.PUBLIC);
    owner.addAttribute(property);
    owner.addOperation(operation);
    assertAll(
        () -> assertThrows(IllegalArgumentException.class, () -> entity.addAttribute(property)),
        () -> assertThrows(IllegalArgumentException.class, () -> entity.addOperation(operation)),
        () -> assertFalse(property.isStatic()),
        () -> assertFalse(operation.isAbstract()));
  }

  /**
   * The copy of an interface is an interface with copies of its members.
   */
  @Test
  @DisplayName("The copy of an interface is an interface with copies of its members")
  void testCopy() {
    final Interface entity = new Interface(1, "Runnable");
    entity.addAttribute(new Property("MAX", INT));
    entity.addOperation(new Operation("run", Type.VOID, Visibility.PUBLIC));
    final Interface copy = entity.copy(COPY_ID);
    assertAll(
        () -> assertInstanceOf(Interface.class, copy),
        () -> assertEquals(COPY_ID, copy.getId()),
        () -> assertEquals("Runnable", copy.getName()),
        () -> assertTrue(copy.getAttributes().getFirst().isStatic()),
        () -> assertTrue(copy.getOperations().getFirst().isAbstract()));
  }

  /**
   * A member added at a position outside the lists is rejected before being changed.
   */
  @Test
  @DisplayName("Interface: a member added at an invalid position is rejected unchanged")
  void testInvalidPosition() {
    final Interface entity = new Interface(1, "Runnable");
    final Property property = new Property("count", INT);
    final Operation operation = new Operation("run", Type.VOID, Visibility.PUBLIC);
    assertAll(
        () -> assertThrows(IndexOutOfBoundsException.class, () -> entity.addAttribute(property, 1)),
        () -> assertThrows(IndexOutOfBoundsException.class, () -> entity.addOperation(operation, -1)),
        () -> assertFalse(property.isStatic()),
        () -> assertFalse(operation.isAbstract()),
        () -> assertTrue(entity.getMembers().isEmpty()));
  }
}
