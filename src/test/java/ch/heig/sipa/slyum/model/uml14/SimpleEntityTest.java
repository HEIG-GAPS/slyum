package ch.heig.sipa.slyum.model.uml14;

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
 * Tests of {@link SimpleEntity}, through a class.
 */
final class SimpleEntityTest {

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
    final ClassEntity entity = new ClassEntity(1, "A");
    assertAll(
        () -> assertEquals(Visibility.PUBLIC, entity.getVisibility()),
        () -> assertFalse(entity.isAbstract()),
        () -> assertFalse(entity.isNameItalic()),
        () -> assertFalse(entity.hasAbstractMethods()),
        () -> assertEquals(List.of(), entity.getMembers()),
        () -> assertThrows(NullPointerException.class, () -> entity.setVisibility(null)));
  }

  /**
   * An abstract class has its name in italics.
   */
  @Test
  @DisplayName("Class: an abstract class has its name in italics")
  void testAbstractItalic() {
    final ClassEntity entity = new ClassEntity(1, "A");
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
    final ClassEntity entity = new ClassEntity(1, "A");
    entity.setAbstract(true);
    final Method method = new Method("run", INT, Visibility.PUBLIC);
    method.setAbstract(true);
    entity.addMethod(method);
    final boolean before = entity.hasAbstractMethods();
    entity.setAbstract(false);
    assertAll(
        () -> assertTrue(before),
        () -> assertFalse(method.isAbstract()),
        () -> assertFalse(entity.hasAbstractMethods()));
  }

  /**
   * An abstract operation cannot be added to a concrete class.
   */
  @Test
  @DisplayName("Class: an abstract operation cannot be added to a concrete class")
  void testAbstractMethodInConcreteClass() {
    final ClassEntity entity = new ClassEntity(1, "A");
    final Method method = new Method("run", INT, Visibility.PUBLIC);
    method.setAbstract(true);
    final ModelException exception = assertThrows(ModelException.class, () -> entity.addMethod(method));
    assertAll(
        () -> assertEquals(ValidationError.ABSTRACT_METHOD_IN_CONCRETE_CLASS, exception.getError()),
        () -> assertNull(method.getOwner()),
        () -> assertEquals(List.of(), entity.getMethods()));
  }

  /**
   * The attributes are added at the end or at an index, removed and moved; they know their owner.
   */
  @Test
  @DisplayName("Class: the attributes are added, removed and moved")
  void testAttributes() {
    final ClassEntity entity = new ClassEntity(1, "A");
    final Attribute first = new Attribute("a", INT);
    final Attribute second = new Attribute("b", INT);
    final Attribute third = new Attribute("c", INT);
    entity.addAttribute(second);
    entity.addAttribute(first, 0);
    entity.addAttribute(third);
    final List<Attribute> attributes = entity.getAttributes();
    assertAll(
        () -> assertEquals(List.of(first, second, third), attributes),
        () -> assertSame(entity, first.getOwner()),
        () -> assertThrows(UnsupportedOperationException.class, attributes::clear));
    entity.moveAttribute(third, -FAR);
    assertEquals(List.of(third, first, second), entity.getAttributes());
    entity.moveAttribute(third, 1);
    assertEquals(List.of(first, third, second), entity.getAttributes());
    entity.moveAttribute(second, FAR);
    entity.moveAttribute(new Attribute("d", INT), 1);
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
    final ClassEntity entity = new ClassEntity(1, "A");
    final Method first = new Method("a", INT, Visibility.PUBLIC);
    final Method second = new Method("b", INT, Visibility.PUBLIC);
    entity.addMethod(second);
    entity.addMethod(first, 0);
    assertAll(
        () -> assertEquals(List.of(first, second), entity.getMethods()),
        () -> assertSame(entity, second.getOwner()));
    entity.moveMethod(first, 1);
    assertEquals(List.of(second, first), entity.getMethods());
    entity.moveMethod(first, 1);
    entity.moveMethod(new Method("c", INT, Visibility.PUBLIC), 1);
    assertEquals(List.of(second, first), entity.getMethods());
    assertAll(
        () -> assertTrue(entity.removeMethod(first)),
        () -> assertNull(first.getOwner()),
        () -> assertFalse(entity.removeMethod(first)),
        () -> assertEquals(List.of(second), entity.getMethods()));
  }

  /**
   * The members are the attributes then the operations.
   */
  @Test
  @DisplayName("Class: the members are the attributes then the operations")
  void testMembers() {
    final ClassEntity entity = new ClassEntity(1, "A");
    final Method method = new Method("run", INT, Visibility.PUBLIC);
    final Attribute attribute = new Attribute("count", INT);
    entity.addMethod(method);
    entity.addAttribute(attribute);
    assertEquals(List.of(attribute, method), entity.getMembers());
  }

  /**
   * A member belongs to one classifier only.
   */
  @Test
  @DisplayName("A member belongs to one classifier only")
  void testMemberOwnedOnce() {
    final ClassEntity entity = new ClassEntity(1, "A");
    final ClassEntity other = new ClassEntity(2, "B");
    final Attribute attribute = new Attribute("count", INT);
    final Method method = new Method("run", INT, Visibility.PUBLIC);
    entity.addAttribute(attribute);
    entity.addMethod(method);
    assertAll(
        () -> assertThrows(IllegalArgumentException.class, () -> other.addAttribute(attribute)),
        () -> assertThrows(IllegalArgumentException.class, () -> other.addMethod(method)),
        () -> assertSame(entity, attribute.getOwner()),
        () -> assertSame(entity, method.getOwner()));
  }

  /**
   * Each change of a classifier of a model is notified.
   */
  @Test
  @DisplayName("A change of a class is notified")
  void testChangeNotified() {
    final ClassModel model = new ClassModel();
    final ClassEntity entity = model.add(new ClassEntity(model.nextId(), "A"));
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    final Attribute first = new Attribute("a", INT);
    final Method method = new Method("run", INT, Visibility.PUBLIC);
    entity.setName("B");
    entity.setVisibility(Visibility.PRIVATE);
    entity.setAbstract(true);
    entity.addAttribute(first);
    entity.addAttribute(new Attribute("b", INT));
    entity.moveAttribute(first, 1);
    entity.removeAttribute(first);
    entity.addMethod(method);
    entity.addMethod(new Method("stop", INT, Visibility.PUBLIC));
    entity.moveMethod(method, 1);
    entity.removeMethod(method);
    final int changes = listener.take().size();
    entity.moveAttribute(first, 1);
    entity.removeMethod(method);
    assertAll(
        () -> assertEquals(CHANGES, changes),
        () -> assertEquals(List.of(), listener.take()));
  }

}
