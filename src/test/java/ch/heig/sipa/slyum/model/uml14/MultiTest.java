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
 * Tests of {@link Multi}.
 */
final class MultiTest {

  /** The model of the test. */
  private final ClassModel model = new ClassModel();
  /** A class of the model. */
  private final ClassEntity first = model.add(new ClassEntity(model.nextId(), "A"));
  /** A class of the model. */
  private final ClassEntity second = model.add(new ClassEntity(model.nextId(), "B"));
  /** A class of the model. */
  private final ClassEntity third = model.add(new ClassEntity(model.nextId(), "C"));
  /** A class of the model. */
  private final ClassEntity fourth = model.add(new ClassEntity(model.nextId(), "D"));

  /**
   * An n-ary association joins at least three distinct classifiers, one end each.
   */
  @Test
  @DisplayName("Association: an n-ary association joins at least three distinct classifiers")
  void testConstructor() {
    final Multi multi = new Multi(model.nextId(), List.of(first, second, third));
    final int id = model.nextId();
    final List<Entity> two = List.of(first, second);
    final List<Entity> repeated = List.of(first, second, first);
    final ModelException tooFew = assertThrows(ModelException.class, () -> new Multi(id, two));
    assertAll(
        () -> assertEquals(List.of(first, second, third), multi.getEntities()),
        () -> assertSame(first, multi.getSource()),
        () -> assertSame(third, multi.getTarget()),
        () -> assertEquals(ValidationError.TOO_FEW_CLASSIFIERS, tooFew.getError()),
        () -> assertThrows(ModelException.class, () -> new Multi(id, repeated)));
  }

  /**
   * A classifier is added once to an n-ary association.
   */
  @Test
  @DisplayName("Association: a classifier is added once to an n-ary association")
  void testAddEntity() {
    final Multi multi = model.add(new Multi(model.nextId(), List.of(first, second, third)));
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    final Role added = multi.addEntity(fourth);
    final Role again = multi.addEntity(fourth);
    assertAll(
        () -> assertSame(added, again),
        () -> assertSame(multi, added.getAssociation()),
        () -> assertEquals(List.of(first, second, third, fourth), multi.getEntities()),
        () -> assertEquals(List.of(RecordingListener.changed(multi)), listener.take()));
  }

  /**
   * A classifier is removed from an n-ary association, which keeps at least three ends.
   */
  @Test
  @DisplayName("Association: an n-ary association keeps at least three classifiers")
  void testRemoveEntity() {
    final Multi multi = model.add(new Multi(model.nextId(), List.of(first, second, third, fourth)));
    final Role role = multi.roleOf(fourth).orElseThrow();
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    final boolean removed = multi.removeEntity(fourth);
    final ModelException exception = assertThrows(ModelException.class, () -> multi.removeEntity(first));
    assertAll(
        () -> assertTrue(removed),
        () -> assertNull(role.getAssociation()),
        () -> assertFalse(multi.removeEntity(fourth)),
        () -> assertEquals(ValidationError.TOO_FEW_CLASSIFIERS, exception.getError()),
        () -> assertEquals(List.of(first, second, third), multi.getEntities()),
        () -> assertEquals(List.of(RecordingListener.changed(multi)), listener.take()));
  }

  /**
   * The classifiers added to an n-ary association of a model are elements of the model.
   */
  @Test
  @DisplayName("Association: a classifier added to an n-ary association of a model is an element of the model")
  void testAddUnknownEntity() {
    final Multi multi = model.add(new Multi(model.nextId(), List.of(first, second, third)));
    final ClassEntity outside = new ClassEntity(model.nextId(), "Outside");
    final ModelException exception = assertThrows(ModelException.class, () -> multi.addEntity(outside));
    assertAll(
        () -> assertEquals(ValidationError.UNKNOWN_ELEMENT, exception.getError()),
        () -> assertEquals(List.of(first, second, third), multi.getEntities()));
  }
}
