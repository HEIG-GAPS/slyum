package ch.heig.sipa.slyum.model.uml14;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link ClassEntity}.
 */
final class ClassEntityTest {

  /** The type {@code int}. */
  private static final Type INT = new Type("int");
  /** The identifier of the copies. */
  private static final int COPY_ID = 9;

  /**
   * A class has a valid name and no stereotype.
   */
  @Test
  @DisplayName("Class: a class has a valid name and no stereotype")
  void testNameAndStereotype() {
    final ClassEntity entity = new ClassEntity(1, "Person");
    final ModelException exception = assertThrows(ModelException.class, () -> new ClassEntity(1, "a b"));
    entity.setName("Student");
    assertAll(
        () -> assertEquals("Student", entity.getName()),
        () -> assertEquals("", entity.getStereotype()),
        () -> assertEquals(ValidationError.INVALID_NAME, exception.getError()),
        () -> assertThrows(ModelException.class, () -> entity.setName(" ")),
        () -> assertEquals("Student", entity.getName()));
  }

  /**
   * The copy of a class has its properties and copies of its members, without model.
   */
  @Test
  @DisplayName("The copy of a class has its properties and copies of its members")
  void testCopy() {
    final ClassModel model = new ClassModel();
    final ClassEntity entity = model.add(new ClassEntity(model.nextId(), "Person"));
    entity.setVisibility(Visibility.PACKAGE);
    entity.setAbstract(true);
    final Attribute attribute = new Attribute("age", INT);
    final Method method = new Method("run", INT, Visibility.PUBLIC);
    method.setAbstract(true);
    entity.addAttribute(attribute);
    entity.addMethod(method);
    final ClassEntity copy = entity.copy(COPY_ID);
    assertAll(
        () -> assertEquals(COPY_ID, copy.getId()),
        () -> assertNull(copy.getModel()),
        () -> assertEquals("Person", copy.getName()),
        () -> assertEquals(Visibility.PACKAGE, copy.getVisibility()),
        () -> assertTrue(copy.isAbstract()),
        () -> assertEquals(List.of("age"), copy.getAttributes().stream().map(Attribute::getName).toList()),
        () -> assertNotSame(attribute, copy.getAttributes().getFirst()),
        () -> assertSame(copy, copy.getAttributes().getFirst().getOwner()),
        () -> assertTrue(copy.getMethods().getFirst().isAbstract()),
        () -> assertNotSame(method, copy.getMethods().getFirst()));
  }

}
