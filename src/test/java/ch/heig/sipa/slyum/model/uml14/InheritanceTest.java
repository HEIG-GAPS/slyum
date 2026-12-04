package ch.heig.sipa.slyum.model.uml14;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Inheritance}.
 */
final class InheritanceTest {

  /** The model of the test. */
  private final ClassModel model = new ClassModel();
  /** A class of the model. */
  private final ClassEntity animal = model.add(new ClassEntity(model.nextId(), "Animal"));
  /** Another class of the model. */
  private final ClassEntity dog = model.add(new ClassEntity(model.nextId(), "Dog"));
  /** An interface of the model. */
  private final InterfaceEntity pet = model.add(new InterfaceEntity(model.nextId(), "Pet"));
  /** Another interface of the model. */
  private final InterfaceEntity named = model.add(new InterfaceEntity(model.nextId(), "Named"));

  /**
   * A generalization goes from the child to the parent and is named after both.
   */
  @Test
  @DisplayName("Generalization: a generalization goes from the child to the parent")
  void testConstructor() {
    final Inheritance inheritance = new Inheritance(model.nextId(), dog, animal);
    final int id = model.nextId();
    assertAll(
        () -> assertSame(dog, inheritance.getChild()),
        () -> assertSame(animal, inheritance.getParent()),
        () -> assertSame(dog, inheritance.getSource()),
        () -> assertSame(animal, inheritance.getTarget()),
        () -> assertEquals(List.of(dog, animal), inheritance.getEntities()),
        () -> assertTrue(inheritance.involves(animal)),
        () -> assertEquals("Dog - Animal", inheritance.getName()),
        () -> assertThrows(NullPointerException.class, () -> new Inheritance(id, null, animal)),
        () -> assertThrows(NullPointerException.class, () -> new Inheritance(id, dog, null)));
  }

  /**
   * An interface cannot inherit from a class; a class may realize an interface, an interface extend another.
   */
  @Test
  @DisplayName("Generalization: an interface cannot inherit from a class")
  void testInterfaceInheritsClass() {
    final int id = model.nextId();
    final ModelException exception =
        assertThrows(ModelException.class, () -> new Inheritance(id, pet, animal));
    assertAll(
        () -> assertEquals(ValidationError.INTERFACE_INHERITS_CLASS, exception.getError()),
        () -> assertDoesNotThrow(() -> new Inheritance(model.nextId(), dog, pet)),
        () -> assertDoesNotThrow(() -> new Inheritance(model.nextId(), named, pet)));
  }

  /**
   * The child and the parent are changed, checked and the change notified.
   */
  @Test
  @DisplayName("Generalization: the child and the parent are changed and checked")
  void testSetters() {
    final Inheritance inheritance = model.add(new Inheritance(model.nextId(), named, pet));
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    final ModelException exception = assertThrows(ModelException.class, () -> inheritance.setParent(animal));
    inheritance.setParent(named);
    inheritance.setChild(dog);
    inheritance.setParent(animal);
    final String event = RecordingListener.changed(inheritance);
    assertAll(
        () -> assertEquals(ValidationError.INTERFACE_INHERITS_CLASS, exception.getError()),
        () -> assertThrows(ModelException.class, () -> inheritance.setChild(pet)),
        () -> assertSame(dog, inheritance.getChild()),
        () -> assertSame(animal, inheritance.getParent()),
        () -> assertEquals(List.of(event, event, event), listener.take()));
  }

}
