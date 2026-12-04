package ch.heig.sipa.slyum.model.uml14;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests of {@link AssociationClass}.
 */
final class AssociationClassTest {

  /** The model of the test. */
  private final ClassModel model = new ClassModel();
  /** A class of the model. */
  private final ClassEntity person = model.add(new ClassEntity(model.nextId(), "Person"));
  /** Another class of the model. */
  private final ClassEntity company = model.add(new ClassEntity(model.nextId(), "Company"));
  /** An association between the two classes. */
  private final Binary works = model.add(new Binary(model.nextId(), AggregationKind.NONE, person, company));

  /**
   * An association class is a class attached to a binary association.
   */
  @Test
  @DisplayName("Association class: a class attached to a binary association")
  void testAssociation() {
    final AssociationClass job = new AssociationClass(model.nextId(), "Job", works);
    final int id = model.nextId();
    assertAll(
        () -> assertSame(works, job.getAssociation()),
        () -> assertEquals("", job.getStereotype()),
        () -> assertThrows(NullPointerException.class, () -> new AssociationClass(id, "Job", null)));
  }

  /**
   * No end of the association of an association class is an association class.
   */
  @Test
  @DisplayName("Association class: no end of its association is an association class")
  void testNoAssociationClassAtEnd() {
    final AssociationClass job = model.add(new AssociationClass(model.nextId(), "Job", works));
    final Binary first = new Binary(model.nextId(), AggregationKind.NONE, job, person);
    final Binary second = new Binary(model.nextId(), AggregationKind.NONE, person, job);
    final int id = model.nextId();
    final ModelException exception =
        assertThrows(ModelException.class, () -> new AssociationClass(id, "Bad", first));
    assertAll(
        () -> assertEquals(ValidationError.ASSOCIATION_CLASS_OF_ASSOCIATION_CLASS, exception.getError()),
        () -> assertThrows(ModelException.class, () -> job.setAssociation(second)),
        () -> assertSame(works, job.getAssociation()));
  }

  /**
   * An association class is attached to another association, and the change is notified.
   */
  @Test
  @DisplayName("An association class is attached to another association")
  void testSetAssociation() {
    final AssociationClass job = model.add(new AssociationClass(model.nextId(), "Job", works));
    final Binary other = model.add(new Binary(model.nextId(), AggregationKind.NONE, company, person));
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    job.setAssociation(other);
    assertAll(
        () -> assertSame(other, job.getAssociation()),
        () -> assertEquals(List.of(RecordingListener.changed(job)), listener.take()),
        () -> assertThrows(NullPointerException.class, () -> job.setAssociation(null)));
  }

  /**
   * The copy of an association class is a class, without association.
   */
  @Test
  @DisplayName("The copy of an association class is a class without association")
  void testCopy() {
    final AssociationClass job = new AssociationClass(model.nextId(), "Job", works);
    final ClassEntity copy = job.copy(model.nextId());
    assertAll(
        () -> assertInstanceOf(ClassEntity.class, copy),
        () -> assertFalse(copy instanceof AssociationClass),
        () -> assertEquals("Job", copy.getName()));
  }

}
