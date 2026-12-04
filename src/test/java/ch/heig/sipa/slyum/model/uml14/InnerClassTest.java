package ch.heig.sipa.slyum.model.uml14;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests of {@link InnerClass}.
 */
final class InnerClassTest {

  /** The model of the test. */
  private final ClassModel model = new ClassModel();
  /** The enclosing class. */
  private final ClassEntity outer = model.add(new ClassEntity(model.nextId(), "Map"));
  /** The inner classifier. */
  private final EnumEntity inner = model.add(new EnumEntity(model.nextId(), "Kind"));

  /**
   * An inner class relation goes from the inner classifier to the enclosing one and is named after both.
   */
  @Test
  @DisplayName("Inner class: the relation goes from the inner classifier to the enclosing one")
  void testConstructor() {
    final InnerClass relation = new InnerClass(model.nextId(), inner, outer);
    final int id = model.nextId();
    assertAll(
        () -> assertSame(inner, relation.getChild()),
        () -> assertSame(outer, relation.getParent()),
        () -> assertSame(inner, relation.getSource()),
        () -> assertSame(outer, relation.getTarget()),
        () -> assertEquals("Kind - Map", relation.getName()),
        () -> assertThrows(NullPointerException.class, () -> new InnerClass(id, null, outer)),
        () -> assertThrows(NullPointerException.class, () -> new InnerClass(id, inner, null)));
  }

  /**
   * The inner and the enclosing classifiers are changed and the change notified.
   */
  @Test
  @DisplayName("Inner class: the inner and the enclosing classifiers are changed")
  void testSetters() {
    final InnerClass relation = model.add(new InnerClass(model.nextId(), inner, outer));
    final ClassEntity other = model.add(new ClassEntity(model.nextId(), "Entry"));
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    relation.setChild(other);
    relation.setParent(inner);
    final String event = RecordingListener.changed(relation);
    assertAll(
        () -> assertSame(other, relation.getChild()),
        () -> assertSame(inner, relation.getParent()),
        () -> assertEquals(List.of(event, event), listener.take()),
        () -> assertThrows(NullPointerException.class, () -> relation.setChild(null)),
        () -> assertThrows(NullPointerException.class, () -> relation.setParent(null)));
  }

  /**
   * A relation of a model links only classifiers of the model; a rejected change leaves it unchanged.
   */
  @Test
  @DisplayName("Inner class: the classifiers of a relation of a model are elements of the model")
  void testUnknownElement() {
    final InnerClass relation = model.add(new InnerClass(model.nextId(), inner, outer));
    final ClassEntity outside = new ClassEntity(model.nextId(), "Outside");
    final ModelException child = assertThrows(ModelException.class, () -> relation.setChild(outside));
    final ModelException parent = assertThrows(ModelException.class, () -> relation.setParent(outside));
    assertAll(
        () -> assertEquals(ValidationError.UNKNOWN_ELEMENT, child.getError()),
        () -> assertEquals(ValidationError.UNKNOWN_ELEMENT, parent.getError()),
        () -> assertSame(inner, relation.getChild()),
        () -> assertSame(outer, relation.getParent()));
  }

  /**
   * Reversing the relation exchanges the inner and the enclosing classifiers.
   */
  @Test
  @DisplayName("Inner class: reversing the relation exchanges the inner and the enclosing classifiers")
  void testReverse() {
    final InnerClass relation = model.add(new InnerClass(model.nextId(), inner, outer));
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    relation.reverse();
    assertAll(
        () -> assertSame(outer, relation.getChild()),
        () -> assertSame(inner, relation.getParent()),
        () -> assertEquals(List.of(RecordingListener.changed(relation)), listener.take()));
  }
}
