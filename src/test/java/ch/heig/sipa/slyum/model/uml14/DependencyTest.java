package ch.heig.sipa.slyum.model.uml14;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests of {@link Dependency}.
 */
final class DependencyTest {

  /** The model of the test. */
  private final ClassModel model = new ClassModel();
  /** The client of the dependency. */
  private final ClassEntity client = model.add(new ClassEntity(model.nextId(), "Client"));
  /** The supplier of the dependency. */
  private final ClassEntity supplier = model.add(new ClassEntity(model.nextId(), "Supplier"));

  /**
   * A dependency goes from the client to the supplier, labelled «use» by default.
   */
  @Test
  @DisplayName("Dependency: a dependency goes from the client to the supplier, labelled use by default")
  void testConstructor() {
    final Dependency dependency = new Dependency(model.nextId(), client, supplier);
    final int id = model.nextId();
    assertAll(
        () -> assertSame(client, dependency.getSource()),
        () -> assertSame(supplier, dependency.getTarget()),
        () -> assertEquals("use", dependency.getLabel()),
        () -> assertEquals("use", dependency.getName()),
        () -> assertThrows(NullPointerException.class, () -> new Dependency(id, null, supplier)),
        () -> assertThrows(NullPointerException.class, () -> new Dependency(id, client, null)));
  }

  /**
   * The label, the client and the supplier are changed and the change notified.
   */
  @Test
  @DisplayName("Dependency: the label, the client and the supplier are changed")
  void testSetters() {
    final Dependency dependency = model.add(new Dependency(model.nextId(), client, supplier));
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    dependency.setLabel(" create ");
    dependency.setSource(supplier);
    dependency.setTarget(client);
    final String event = RecordingListener.changed(dependency);
    assertAll(
        () -> assertEquals("create", dependency.getLabel()),
        () -> assertSame(supplier, dependency.getSource()),
        () -> assertSame(client, dependency.getTarget()),
        () -> assertEquals(List.of(event, event, event), listener.take()),
        () -> assertThrows(NullPointerException.class, () -> dependency.setLabel(null)),
        () -> assertThrows(NullPointerException.class, () -> dependency.setSource(null)),
        () -> assertThrows(NullPointerException.class, () -> dependency.setTarget(null)));
  }

  /**
   * A dependency of a model links only classifiers of the model; a rejected change leaves it unchanged.
   */
  @Test
  @DisplayName("Dependency: the client and the supplier of a dependency of a model are elements of the model")
  void testUnknownElement() {
    final Dependency dependency = model.add(new Dependency(model.nextId(), client, supplier));
    final ClassEntity outside = new ClassEntity(model.nextId(), "Outside");
    final ModelException source = assertThrows(ModelException.class, () -> dependency.setSource(outside));
    final ModelException target = assertThrows(ModelException.class, () -> dependency.setTarget(outside));
    assertAll(
        () -> assertEquals(ValidationError.UNKNOWN_ELEMENT, source.getError()),
        () -> assertEquals(ValidationError.UNKNOWN_ELEMENT, target.getError()),
        () -> assertSame(client, dependency.getSource()),
        () -> assertSame(supplier, dependency.getTarget()));
  }

  /**
   * Reversing a dependency exchanges the client and the supplier.
   */
  @Test
  @DisplayName("Dependency: reversing a dependency exchanges the client and the supplier")
  void testReverse() {
    final Dependency dependency = new Dependency(model.nextId(), client, supplier);
    dependency.reverse();
    assertAll(
        () -> assertSame(supplier, dependency.getSource()),
        () -> assertSame(client, dependency.getTarget()));
  }
}
