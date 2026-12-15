package ch.heig.sipa.slyum.model.uml;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Generalization}.
 */
final class GeneralizationTest {

  /** The model of the test. */
  private final UmlModel model = new UmlModel();
  /** A class of the model. */
  private final UmlClass animal = model.add(new UmlClass(model.nextId(), "Animal"));
  /** Another class of the model. */
  private final UmlClass dog = model.add(new UmlClass(model.nextId(), "Dog"));
  /** An interface of the model. */
  private final Interface pet = model.add(new Interface(model.nextId(), "Pet"));
  /** Another interface of the model. */
  private final Interface named = model.add(new Interface(model.nextId(), "Named"));

  /**
   * A generalization goes from the child to the parent and is named after both.
   */
  @Test
  @DisplayName("Generalization: a generalization goes from the child to the parent")
  void testConstructor() {
    final Generalization generalization = new Generalization(model.nextId(), dog, animal);
    final int id = model.nextId();
    assertAll(
        () -> assertSame(dog, generalization.getSpecific()),
        () -> assertSame(animal, generalization.getGeneral()),
        () -> assertSame(dog, generalization.getSource()),
        () -> assertSame(animal, generalization.getTarget()),
        () -> assertEquals(List.of(dog, animal), generalization.getClassifiers()),
        () -> assertTrue(generalization.involves(animal)),
        () -> assertEquals("Dog - Animal", generalization.getName()),
        () -> assertThrows(NullPointerException.class, () -> new Generalization(id, null, animal)),
        () -> assertThrows(NullPointerException.class, () -> new Generalization(id, dog, null)));
  }

  /**
   * A classifier specializes a classifier of its kind (UML 2.5.1, {@code specialize_type}): an interface never
   * inherits from a class, and a class realizes an interface instead of inheriting from it; an interface extends
   * another one.
   */
  @Test
  @DisplayName("Generalization: a classifier specializes a classifier of its kind, a class realizes an interface")
  void testInterfaceInheritsClass() {
    final int id = model.nextId();
    final ModelException exception =
        assertThrows(ModelException.class, () -> new Generalization(id, pet, animal));
    final ModelException realized = assertThrows(ModelException.class, () -> new Generalization(id, dog, pet));
    assertAll(
        () -> assertEquals(ValidationError.INTERFACE_INHERITS_CLASS, exception.getError()),
        () -> assertEquals(ValidationError.CLASS_INHERITS_INTERFACE, realized.getError()),
        () -> assertInstanceOf(InterfaceRealization.class, Specialization.between(id, dog, pet)),
        () -> assertInstanceOf(Generalization.class, Specialization.between(id, named, pet)),
        () -> assertDoesNotThrow(() -> new Generalization(model.nextId(), named, pet)));
  }

  /**
   * The child and the parent are changed, checked and the change notified.
   */
  @Test
  @DisplayName("Generalization: the child and the parent are changed and checked")
  void testSetters() {
    final Generalization generalization = model.add(new Generalization(model.nextId(), named, pet));
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    final ModelException exception = assertThrows(ModelException.class, () -> generalization.setGeneral(animal));
    final ModelException realized = assertThrows(ModelException.class, () -> generalization.setSpecific(dog));
    final Interface other = model.add(new Interface(model.nextId(), "Other"));
    generalization.setSpecific(other);
    generalization.setGeneral(named);
    final String event = RecordingListener.changed(generalization);
    assertAll(
        () -> assertEquals(ValidationError.INTERFACE_INHERITS_CLASS, exception.getError()),
        () -> assertEquals(ValidationError.CLASS_INHERITS_INTERFACE, realized.getError()),
        () -> assertSame(other, generalization.getSpecific()),
        () -> assertSame(named, generalization.getGeneral()),
        () -> assertEquals(List.of(RecordingListener.ADDED + other.getId(), event, event), listener.take()));
  }

  /**
   * A classifier never inherits from itself.
   */
  @Test
  @DisplayName("Generalization: a classifier cannot inherit from itself")
  void testSelf() {
    final int id = model.nextId();
    final Generalization generalization = model.add(new Generalization(model.nextId(), dog, animal));
    final ModelException exception = assertThrows(ModelException.class, () -> new Generalization(id, dog, dog));
    assertAll(
        () -> assertEquals(ValidationError.INHERITANCE_CYCLE, exception.getError()),
        () -> assertThrows(ModelException.class, () -> generalization.setGeneral(dog)),
        () -> assertThrows(ModelException.class, () -> generalization.setSpecific(animal)),
        () -> assertSame(dog, generalization.getSpecific()),
        () -> assertSame(animal, generalization.getGeneral()));
  }

  /**
   * No cycle of generalizations is created, by an addition or a change (UML 1.4: circular inheritance is not
   * allowed).
   */
  @Test
  @DisplayName("Generalization: circular inheritance is not allowed")
  void testCycle() {
    final UmlClass puppy = model.add(new UmlClass(model.nextId(), "Puppy"));
    model.add(new Generalization(model.nextId(), puppy, dog));
    final Generalization dogAnimal = model.add(new Generalization(model.nextId(), dog, animal));
    final Generalization closing = new Generalization(model.nextId(), animal, puppy);
    final ModelException added = assertThrows(ModelException.class, () -> model.add(closing));
    final ModelException changed = assertThrows(ModelException.class, () -> dogAnimal.setGeneral(puppy));
    assertAll(
        () -> assertEquals(ValidationError.INHERITANCE_CYCLE, added.getError()),
        () -> assertEquals(ValidationError.INHERITANCE_CYCLE, changed.getError()),
        () -> assertSame(animal, dogAnimal.getGeneral()),
        () -> assertFalse(model.contains(closing)),
        () -> assertDoesNotThrow(() -> model.add(new Generalization(model.nextId(), puppy, animal))));
  }

  /**
   * The classifiers of a generalization of a model are elements of the model.
   */
  @Test
  @DisplayName("Generalization: the classifiers of a generalization of a model are elements of the model")
  void testUnknownElement() {
    final Generalization generalization = model.add(new Generalization(model.nextId(), dog, animal));
    final UmlClass outside = new UmlClass(model.nextId(), "Outside");
    final ModelException exception = assertThrows(ModelException.class, () -> generalization.setGeneral(outside));
    assertAll(
        () -> assertEquals(ValidationError.UNKNOWN_ELEMENT, exception.getError()),
        () -> assertThrows(ModelException.class, () -> generalization.setSpecific(outside)),
        () -> assertSame(animal, generalization.getGeneral()));
  }

  /**
   * A generalization not yet added to a model may refer to any classifier.
   */
  @Test
  @DisplayName("Generalization: a generalization without model may refer to any classifier")
  void testWithoutModel() {
    final Generalization generalization = new Generalization(model.nextId(), dog, animal);
    final UmlClass outside = new UmlClass(model.nextId(), "Outside");
    generalization.setGeneral(outside);
    assertAll(
        () -> assertSame(outside, generalization.getGeneral()),
        () -> assertNull(generalization.getModel()));
  }

  /**
   * Reversing a generalization exchanges the child and the parent, under the same rules.
   */
  @Test
  @DisplayName("Generalization: reversing a generalization exchanges the child and the parent, under the same rules")
  void testReverse() {
    final Generalization generalization = model.add(new Generalization(model.nextId(), dog, animal));
    final Generalization extension = model.add(new Generalization(model.nextId(), named, pet));
    generalization.reverse();
    extension.reverse();
    assertAll(
        () -> assertSame(animal, generalization.getSpecific()),
        () -> assertSame(dog, generalization.getGeneral()),
        () -> assertSame(pet, extension.getSpecific()),
        () -> assertSame(named, extension.getGeneral()));
  }
}
