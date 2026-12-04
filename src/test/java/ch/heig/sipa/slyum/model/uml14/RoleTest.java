package ch.heig.sipa.slyum.model.uml14;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests of {@link Role}.
 */
final class RoleTest {

  /** A bound used by the tests. */
  private static final int FIVE = 5;

  /** The model of the test. */
  private final ClassModel model = new ClassModel();
  /** A class of the model. */
  private final ClassEntity person = model.add(new ClassEntity(model.nextId(), "Person"));
  /** Another class of the model. */
  private final ClassEntity company = model.add(new ClassEntity(model.nextId(), "Company"));

  /**
   * A new end has a classifier, no name, a private visibility and the multiplicity 1.
   */
  @Test
  @DisplayName("Association: a new end has no name, is private and of multiplicity 1")
  void testConstructor() {
    final Role role = new Role(person);
    assertAll(
        () -> assertNull(role.getAssociation()),
        () -> assertSame(person, role.getEntity()),
        () -> assertEquals("", role.getName()),
        () -> assertEquals(Visibility.PRIVATE, role.getVisibility()),
        () -> assertEquals(Multiplicity.ONE, role.getMultiplicity()),
        () -> assertThrows(NullPointerException.class, () -> new Role(null)));
  }

  /**
   * The name of an end is empty or valid.
   */
  @Test
  @DisplayName("Association: the role name of an end is empty or a valid name")
  void testName() {
    final Role role = new Role(person);
    role.setName("employee");
    final String named = role.getName();
    final ModelException exception = assertThrows(ModelException.class, () -> role.setName("an employee"));
    role.setName("");
    assertAll(
        () -> assertEquals("employee", named),
        () -> assertEquals(ValidationError.INVALID_NAME, exception.getError()),
        () -> assertEquals("", role.getName()));
  }

  /**
   * The setters change the end and reject {@code null}.
   */
  @Test
  @DisplayName("Association: the classifier, visibility and multiplicity of an end are changed")
  void testSetters() {
    final Role role = new Role(person);
    final Multiplicity many = new Multiplicity(1, FIVE);
    role.setEntity(company);
    role.setVisibility(Visibility.PUBLIC);
    role.setMultiplicity(many);
    assertAll(
        () -> assertSame(company, role.getEntity()),
        () -> assertEquals(Visibility.PUBLIC, role.getVisibility()),
        () -> assertEquals(many, role.getMultiplicity()),
        () -> assertThrows(NullPointerException.class, () -> role.setEntity(null)),
        () -> assertThrows(NullPointerException.class, () -> role.setVisibility(null)),
        () -> assertThrows(NullPointerException.class, () -> role.setMultiplicity(null)));
  }

  /**
   * The text of an end is its visibility and its name, or nothing without name.
   */
  @Test
  @DisplayName("Association: an end is shown as visibility name, nothing without name")
  void testToText() {
    final Role role = new Role(person);
    final String unnamed = role.toText();
    role.setName("employee");
    assertAll(
        () -> assertEquals("", unnamed),
        () -> assertEquals("-employee", role.toText()));
  }

  /**
   * A change of an end of an association of a model is notified as a change of the association; an end without
   * association notifies nobody.
   */
  @Test
  @DisplayName("A change of an end is notified as a change of its association")
  void testChangeNotified() {
    final Binary works = model.add(new Binary(model.nextId(), AggregationKind.NONE, person, company));
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    final Role role = works.getFirst();
    role.setName("employee");
    role.setEntity(person);
    role.setVisibility(Visibility.PUBLIC);
    role.setMultiplicity(Multiplicity.OPTIONAL);
    final String event = RecordingListener.changed(works);
    assertAll(
        () -> assertEquals(List.of(event, event, event, event), listener.take()),
        () -> assertDoesNotThrow(() -> new Role(person).setName("alone")));
  }

}
