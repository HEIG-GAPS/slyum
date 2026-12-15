package ch.heig.sipa.slyum.model.uml;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link SimpleClassifier}, through a class.
 */
final class SimpleClassifierTest {

  /** The type {@code int}. */
  private static final Type INT = new Type("int");
  /** A large offset, beyond the size of any list of the tests. */
  private static final int FAR = 10;
  /** The number of changes made to the class by {@link #testChangeNotified()}. */
  private static final int CHANGES = 11;

  /**
   * A new classifier is public, concrete and without member.
   */
  @Test
  @DisplayName("Class: a new class is public, concrete and without member")
  void testConstructor() {
    final UmlClass entity = new UmlClass(1, "A");
    assertAll(
        () -> assertEquals(Visibility.PUBLIC, entity.getVisibility()),
        () -> assertFalse(entity.isAbstract()),
        () -> assertFalse(entity.isNameItalic()),
        () -> assertFalse(entity.hasAbstractOperations()),
        () -> assertEquals(List.of(), entity.getMembers()),
        () -> assertThrows(NullPointerException.class, () -> entity.setVisibility(null)));
  }

  /**
   * An abstract class has its name in italics.
   */
  @Test
  @DisplayName("Class: an abstract class has its name in italics")
  void testAbstractItalic() {
    final UmlClass entity = new UmlClass(1, "A");
    entity.setAbstract(true);
    entity.setVisibility(Visibility.PACKAGE);
    assertAll(
        () -> assertTrue(entity.isAbstract()),
        () -> assertTrue(entity.isNameItalic()),
        () -> assertEquals(Visibility.PACKAGE, entity.getVisibility()));
  }

  /**
   * Making a class concrete makes its abstract operations concrete.
   */
  @Test
  @DisplayName("Class: a concrete class has no abstract operation, making it concrete makes them concrete")
  void testConcreteClass() {
    final UmlClass entity = new UmlClass(1, "A");
    entity.setAbstract(true);
    final Operation operation = new Operation("run", INT, Visibility.PUBLIC);
    operation.setAbstract(true);
    entity.addOperation(operation);
    final boolean before = entity.hasAbstractOperations();
    entity.setAbstract(false);
    assertAll(
        () -> assertTrue(before),
        () -> assertFalse(operation.isAbstract()),
        () -> assertFalse(entity.hasAbstractOperations()));
  }

  /**
   * An abstract operation cannot be added to a concrete class.
   */
  @Test
  @DisplayName("Class: an abstract operation cannot be added to a concrete class")
  void testAbstractMethodInConcreteClass() {
    final UmlClass entity = new UmlClass(1, "A");
    final Operation operation = new Operation("run", INT, Visibility.PUBLIC);
    operation.setAbstract(true);
    final ModelException exception = assertThrows(ModelException.class, () -> entity.addOperation(operation));
    assertAll(
        () -> assertEquals(ValidationError.ABSTRACT_METHOD_IN_CONCRETE_CLASS, exception.getError()),
        () -> assertNull(operation.getOwner()),
        () -> assertEquals(List.of(), entity.getOperations()));
  }

  /**
   * The attributes are added at the end or at an index, removed and moved; they know their owner.
   */
  @Test
  @DisplayName("Class: the attributes are added, removed and moved")
  void testAttributes() {
    final UmlClass entity = new UmlClass(1, "A");
    final Property first = new Property("a", INT);
    final Property second = new Property("b", INT);
    final Property third = new Property("c", INT);
    entity.addAttribute(second);
    entity.addAttribute(first, 0);
    entity.addAttribute(third);
    final List<Property> properties = entity.getAttributes();
    assertAll(
        () -> assertEquals(List.of(first, second, third), properties),
        () -> assertSame(entity, first.getOwner()),
        () -> assertThrows(UnsupportedOperationException.class, properties::clear));
    entity.moveAttribute(third, -FAR);
    assertEquals(List.of(third, first, second), entity.getAttributes());
    entity.moveAttribute(third, 1);
    assertEquals(List.of(first, third, second), entity.getAttributes());
    entity.moveAttribute(second, FAR);
    entity.moveAttribute(new Property("d", INT), 1);
    assertEquals(List.of(first, third, second), entity.getAttributes());
    assertAll(
        () -> assertTrue(entity.removeAttribute(third)),
        () -> assertNull(third.getOwner()),
        () -> assertFalse(entity.removeAttribute(third)),
        () -> assertEquals(List.of(first, second), entity.getAttributes()));
  }

  /**
   * The operations are added at the end or at an index, removed and moved; they know their owner.
   */
  @Test
  @DisplayName("Class: the operations are added, removed and moved")
  void testMethods() {
    final UmlClass entity = new UmlClass(1, "A");
    final Operation first = new Operation("a", INT, Visibility.PUBLIC);
    final Operation second = new Operation("b", INT, Visibility.PUBLIC);
    entity.addOperation(second);
    entity.addOperation(first, 0);
    assertAll(
        () -> assertEquals(List.of(first, second), entity.getOperations()),
        () -> assertSame(entity, second.getOwner()));
    entity.moveOperation(first, 1);
    assertEquals(List.of(second, first), entity.getOperations());
    entity.moveOperation(first, 1);
    entity.moveOperation(new Operation("c", INT, Visibility.PUBLIC), 1);
    assertEquals(List.of(second, first), entity.getOperations());
    assertAll(
        () -> assertTrue(entity.removeOperation(first)),
        () -> assertNull(first.getOwner()),
        () -> assertFalse(entity.removeOperation(first)),
        () -> assertEquals(List.of(second), entity.getOperations()));
  }

  /**
   * The members are the attributes then the operations.
   */
  @Test
  @DisplayName("Class: the members are the attributes then the operations")
  void testMembers() {
    final UmlClass entity = new UmlClass(1, "A");
    final Operation operation = new Operation("run", INT, Visibility.PUBLIC);
    final Property property = new Property("count", INT);
    entity.addOperation(operation);
    entity.addAttribute(property);
    assertEquals(List.of(property, operation), entity.getMembers());
  }

  /**
   * A member belongs to one classifier only.
   */
  @Test
  @DisplayName("A member belongs to one classifier only")
  void testMemberOwnedOnce() {
    final UmlClass entity = new UmlClass(1, "A");
    final UmlClass other = new UmlClass(2, "B");
    final Property property = new Property("count", INT);
    final Operation operation = new Operation("run", INT, Visibility.PUBLIC);
    entity.addAttribute(property);
    entity.addOperation(operation);
    assertAll(
        () -> assertThrows(IllegalArgumentException.class, () -> other.addAttribute(property)),
        () -> assertThrows(IllegalArgumentException.class, () -> other.addOperation(operation)),
        () -> assertSame(entity, property.getOwner()),
        () -> assertSame(entity, operation.getOwner()));
  }

  /**
   * Each change of a classifier of a model is notified.
   */
  @Test
  @DisplayName("A change of a class is notified")
  void testChangeNotified() {
    final UmlModel model = new UmlModel();
    final UmlClass entity = model.add(new UmlClass(model.nextId(), "A"));
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    final Property first = new Property("a", INT);
    final Operation operation = new Operation("run", INT, Visibility.PUBLIC);
    entity.setName("B");
    entity.setVisibility(Visibility.PRIVATE);
    entity.setAbstract(true);
    entity.addAttribute(first);
    entity.addAttribute(new Property("b", INT));
    entity.moveAttribute(first, 1);
    entity.removeAttribute(first);
    entity.addOperation(operation);
    entity.addOperation(new Operation("stop", INT, Visibility.PUBLIC));
    entity.moveOperation(operation, 1);
    entity.removeOperation(operation);
    final int changes = listener.take().size();
    entity.moveAttribute(first, 1);
    entity.removeOperation(operation);
    assertAll(
        () -> assertEquals(CHANGES, changes),
        () -> assertEquals(List.of(), listener.take()));
  }

}
