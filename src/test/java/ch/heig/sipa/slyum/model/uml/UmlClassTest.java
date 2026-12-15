package ch.heig.sipa.slyum.model.uml;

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
 * Tests of {@link UmlClass}.
 */
final class UmlClassTest {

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
    final UmlClass entity = new UmlClass(1, "Person");
    final ModelException exception = assertThrows(ModelException.class, () -> new UmlClass(1, "a b"));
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
    final UmlModel model = new UmlModel();
    final UmlClass entity = model.add(new UmlClass(model.nextId(), "Person"));
    entity.setVisibility(Visibility.PACKAGE);
    entity.setAbstract(true);
    final Property property = new Property("age", INT);
    final Operation operation = new Operation("run", INT, Visibility.PUBLIC);
    operation.setAbstract(true);
    entity.addAttribute(property);
    entity.addOperation(operation);
    final UmlClass copy = entity.copy(COPY_ID);
    assertAll(
        () -> assertEquals(COPY_ID, copy.getId()),
        () -> assertNull(copy.getModel()),
        () -> assertEquals("Person", copy.getName()),
        () -> assertEquals(Visibility.PACKAGE, copy.getVisibility()),
        () -> assertTrue(copy.isAbstract()),
        () -> assertEquals(List.of("age"), copy.getAttributes().stream().map(Property::getName).toList()),
        () -> assertNotSame(property, copy.getAttributes().getFirst()),
        () -> assertSame(copy, copy.getAttributes().getFirst().getOwner()),
        () -> assertTrue(copy.getOperations().getFirst().isAbstract()),
        () -> assertNotSame(operation, copy.getOperations().getFirst()));
  }

}
