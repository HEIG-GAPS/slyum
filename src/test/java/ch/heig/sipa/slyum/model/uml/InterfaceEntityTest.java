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
 * Tests of {@link InterfaceEntity}.
 */
final class InterfaceEntityTest {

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
    assertEquals("interface", new InterfaceEntity(1, "Runnable").getStereotype());
  }

  /**
   * An interface is always abstract, its name in roman as in the figures of UML 2.5.1 (decided by the maintainer on
   * 2026-12-11).
   */
  @Test
  @DisplayName("Interface: an interface is always abstract, its name in roman")
  void testAlwaysAbstract() {
    final InterfaceEntity entity = new InterfaceEntity(1, "Runnable");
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
    final InterfaceEntity entity = new InterfaceEntity(1, "Runnable");
    final Attribute attribute = new Attribute("MAX", INT);
    entity.addAttribute(attribute);
    assertAll(
        () -> assertTrue(attribute.isStatic()),
        () -> assertEquals(List.of(attribute), entity.getAttributes()));
  }

  /**
   * The operations of an interface are abstract, except a constructor.
   */
  @Test
  @DisplayName("Interface: the operations of an interface are abstract")
  void testAbstractMethods() {
    final InterfaceEntity entity = new InterfaceEntity(1, "Runnable");
    final Method method = new Method("run", Type.VOID, Visibility.PUBLIC);
    final Method constructor = Method.constructor("Runnable", Visibility.PUBLIC);
    entity.addMethod(method);
    entity.addMethod(constructor);
    assertAll(
        () -> assertTrue(method.isAbstract()),
        () -> assertFalse(constructor.isAbstract()),
        () -> assertTrue(entity.hasAbstractMethods()));
  }

  /**
   * A member of another classifier is rejected before being changed.
   */
  @Test
  @DisplayName("Interface: a member of another classifier is rejected unchanged")
  void testMemberOwnedOnce() {
    final ClassEntity owner = new ClassEntity(1, "A");
    final InterfaceEntity entity = new InterfaceEntity(2, "Runnable");
    final Attribute attribute = new Attribute("count", INT);
    final Method method = new Method("run", Type.VOID, Visibility.PUBLIC);
    owner.addAttribute(attribute);
    owner.addMethod(method);
    assertAll(
        () -> assertThrows(IllegalArgumentException.class, () -> entity.addAttribute(attribute)),
        () -> assertThrows(IllegalArgumentException.class, () -> entity.addMethod(method)),
        () -> assertFalse(attribute.isStatic()),
        () -> assertFalse(method.isAbstract()));
  }

  /**
   * The copy of an interface is an interface with copies of its members.
   */
  @Test
  @DisplayName("The copy of an interface is an interface with copies of its members")
  void testCopy() {
    final InterfaceEntity entity = new InterfaceEntity(1, "Runnable");
    entity.addAttribute(new Attribute("MAX", INT));
    entity.addMethod(new Method("run", Type.VOID, Visibility.PUBLIC));
    final InterfaceEntity copy = entity.copy(COPY_ID);
    assertAll(
        () -> assertInstanceOf(InterfaceEntity.class, copy),
        () -> assertEquals(COPY_ID, copy.getId()),
        () -> assertEquals("Runnable", copy.getName()),
        () -> assertTrue(copy.getAttributes().getFirst().isStatic()),
        () -> assertTrue(copy.getMethods().getFirst().isAbstract()));
  }

  /**
   * A member added at a position outside the lists is rejected before being changed.
   */
  @Test
  @DisplayName("Interface: a member added at an invalid position is rejected unchanged")
  void testInvalidPosition() {
    final InterfaceEntity entity = new InterfaceEntity(1, "Runnable");
    final Attribute attribute = new Attribute("count", INT);
    final Method method = new Method("run", Type.VOID, Visibility.PUBLIC);
    assertAll(
        () -> assertThrows(IndexOutOfBoundsException.class, () -> entity.addAttribute(attribute, 1)),
        () -> assertThrows(IndexOutOfBoundsException.class, () -> entity.addMethod(method, -1)),
        () -> assertFalse(attribute.isStatic()),
        () -> assertFalse(method.isAbstract()),
        () -> assertTrue(entity.getMembers().isEmpty()));
  }
}
