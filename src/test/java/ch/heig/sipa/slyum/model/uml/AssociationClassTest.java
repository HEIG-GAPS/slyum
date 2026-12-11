package ch.heig.sipa.slyum.model.uml;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
   * An association class may be an end of an association that has its own association class (C, association class
   * of A–B, is an end of C–D whose association class is E).
   */
  @Test
  @DisplayName("Association class: an association class may be an end of another association with an association "
               + "class")
  void testAssociationClassAtEnd() {
    final AssociationClass job = model.add(new AssociationClass(model.nextId(), "Job", works));
    final ClassEntity contract = model.add(new ClassEntity(model.nextId(), "Contract"));
    final Binary signs = model.add(new Binary(model.nextId(), AggregationKind.NONE, job, contract));
    final AssociationClass signature = model.add(new AssociationClass(model.nextId(), "Signature", signs));
    final Binary other = model.add(new Binary(model.nextId(), AggregationKind.NONE, contract, job));
    signature.setAssociation(other);
    assertAll(
        () -> assertSame(other, signature.getAssociation()),
        () -> assertTrue(model.contains(signature)));
  }

  /**
   * An association class is never an end of its own association, directly or through the association of another
   * association class (UML 2.5.1, §11.8.2.4, {@code cannot_be_defined}).
   */
  @Test
  @DisplayName("Association class: an association class is never an end of its own association, even through "
               + "another association class")
  void testNoCycle() {
    final AssociationClass job = model.add(new AssociationClass(model.nextId(), "Job", works));
    final Binary self = model.add(new Binary(model.nextId(), AggregationKind.NONE, job, person));
    final ClassEntity contract = model.add(new ClassEntity(model.nextId(), "Contract"));
    final Binary signs = model.add(new Binary(model.nextId(), AggregationKind.NONE, job, contract));
    final AssociationClass signature = model.add(new AssociationClass(model.nextId(), "Signature", signs));
    final ModelException direct = assertThrows(ModelException.class, () -> job.setAssociation(self));
    final Role first = works.getFirst();
    final Role second = signs.getSecond();
    final ModelException indirect = assertThrows(ModelException.class, () -> first.setEntity(signature));
    assertAll(
        () -> assertEquals(ValidationError.ASSOCIATION_CLASS_CYCLE, direct.getError()),
        () -> assertEquals(ValidationError.ASSOCIATION_CLASS_CYCLE, indirect.getError()),
        () -> assertSame(works, job.getAssociation()),
        () -> assertSame(person, works.getFirst().getEntity()),
        () -> assertThrows(ModelException.class, () -> second.setEntity(signature)),
        () -> assertSame(contract, signs.getSecond().getEntity()));
  }

  /**
   * The walk looking for a cycle ends on association classes already visited, and on classes that are not
   * association classes.
   */
  @Test
  @DisplayName("Association class: the search of a cycle visits each association class once")
  void testReaches() {
    final AssociationClass job = model.add(new AssociationClass(model.nextId(), "Job", works));
    final Binary pair = model.add(new Binary(model.nextId(), AggregationKind.NONE, job, job));
    final AssociationClass twice = model.add(new AssociationClass(model.nextId(), "Twice", pair));
    final AssociationClass elsewhere = new AssociationClass(model.nextId(), "Elsewhere", works);
    assertAll(
        () -> assertTrue(AssociationClass.reaches(twice, twice)),
        () -> assertFalse(AssociationClass.reaches(twice, elsewhere)),
        () -> assertFalse(AssociationClass.reaches(job, twice)),
        () -> assertFalse(AssociationClass.reaches(person, job)));
  }

  /**
   * An association class in a model is attached only to an association of the model.
   */
  @Test
  @DisplayName("Association class: its association is an element of its model")
  void testUnknownAssociation() {
    final AssociationClass job = model.add(new AssociationClass(model.nextId(), "Job", works));
    final Binary outside = new Binary(model.nextId(), AggregationKind.NONE, company, person);
    final ModelException exception = assertThrows(ModelException.class, () -> job.setAssociation(outside));
    assertAll(
        () -> assertEquals(ValidationError.UNKNOWN_ELEMENT, exception.getError()),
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
    final AssociationClass free = new AssociationClass(model.nextId(), "Free", works);
    free.setAssociation(other);
    assertAll(
        () -> assertSame(other, job.getAssociation()),
        () -> assertSame(other, free.getAssociation()),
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


  /**
   * No end of the association of an association class specializes it (UML 2.5.1, §11.8.2.4,
   * {@code cannot_be_defined}): a generalization that would make an end, or a classifier an end inherits from,
   * specialize the association class or one of its descendants is rejected, the model unchanged; a classifier that is
   * not an end may specialize it.
   */
  @Test
  @DisplayName("Association class: no end of its association specializes it")
  void testSpecializedEnd() {
    final AssociationClass job = model.add(new AssociationClass(model.nextId(), "Job", works));
    final ClassEntity staff = model.add(new ClassEntity(model.nextId(), "Staff"));
    final ClassEntity base = model.add(new ClassEntity(model.nextId(), "Base"));
    model.add(new Inheritance(model.nextId(), staff, job));
    model.add(new Inheritance(model.nextId(), person, base));
    final int before = model.getElements().size();
    final Inheritance direct = new Inheritance(model.nextId(), person, job);
    final Inheritance throughParent = new Inheritance(model.nextId(), company, staff);
    final Inheritance throughChild = new Inheritance(model.nextId(), base, staff);
    assertAll(
        () -> assertEquals(ValidationError.ASSOCIATION_CLASS_SPECIALIZED_END,
                           assertThrows(ModelException.class, () -> model.add(direct)).getError()),
        () -> assertEquals(ValidationError.ASSOCIATION_CLASS_SPECIALIZED_END,
                           assertThrows(ModelException.class, () -> model.add(throughParent)).getError()),
        () -> assertEquals(ValidationError.ASSOCIATION_CLASS_SPECIALIZED_END,
                           assertThrows(ModelException.class, () -> model.add(throughChild)).getError()),
        () -> assertEquals(before, model.getElements().size()));
  }

  /**
   * The rule is also checked when a generalization, an end or the association of an association class changes; an
   * enumeration, which inherits from nothing, may be an end.
   */
  @Test
  @DisplayName("Association class: no end of its association specializes it, after a change")
  void testSpecializedEndChanged() {
    final AssociationClass job = model.add(new AssociationClass(model.nextId(), "Job", works));
    final ClassEntity student = model.add(new ClassEntity(model.nextId(), "Student"));
    final ClassEntity other = model.add(new ClassEntity(model.nextId(), "Other"));
    final ClassEntity sub = model.add(new ClassEntity(model.nextId(), "Sub"));
    final EnumEntity level = model.add(new EnumEntity(model.nextId(), "Level"));
    final Inheritance studentJob = model.add(new Inheritance(model.nextId(), student, job));
    final Inheritance companyOther = model.add(new Inheritance(model.nextId(), company, other));
    model.add(new Inheritance(model.nextId(), sub, other));
    final Binary studies = model.add(new Binary(model.nextId(), AggregationKind.NONE, student, company));
    final Binary graded = model.add(new Binary(model.nextId(), AggregationKind.NONE, level, company));
    final Binary subs = model.add(new Binary(model.nextId(), AggregationKind.NONE, sub, person));
    final Role first = works.getFirst();
    assertAll(
        () -> assertEquals(ValidationError.ASSOCIATION_CLASS_SPECIALIZED_END,
                           assertThrows(ModelException.class, () -> first.setEntity(student)).getError()),
        () -> assertEquals(ValidationError.ASSOCIATION_CLASS_SPECIALIZED_END,
                           assertThrows(ModelException.class, () -> job.setAssociation(studies)).getError()),
        () -> assertEquals(ValidationError.ASSOCIATION_CLASS_SPECIALIZED_END,
                           assertThrows(ModelException.class, () -> companyOther.setParent(job)).getError()),
        () -> assertEquals(ValidationError.ASSOCIATION_CLASS_SPECIALIZED_END,
                           assertThrows(ModelException.class, () -> studentJob.setChild(person)).getError()),
        () -> assertEquals(ValidationError.ASSOCIATION_CLASS_SPECIALIZED_END,
                           assertThrows(ModelException.class, () -> model.attach(other, subs)).getError()),
        () -> assertSame(other, companyOther.getParent()),
        () -> assertSame(student, studentJob.getChild()));
    job.setAssociation(graded);
    first.setEntity(other);
    final ClassEntity temp = model.add(new ClassEntity(model.nextId(), "Temp"));
    final Inheritance tempJob = model.add(new Inheritance(model.nextId(), temp, job));
    assertAll(
        () -> assertSame(graded, job.getAssociation()),
        () -> assertSame(other, works.getFirst().getEntity()),
        () -> assertTrue(model.contains(tempJob)));
  }

}
