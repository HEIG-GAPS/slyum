package ch.heig.sipa.slyum.model.uml;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link AssociationClass}.
 */
final class AssociationClassTest {

  /** The model of the test. */
  private final UmlModel model = new UmlModel();
  /** A class of the model. */
  private final UmlClass person = model.add(new UmlClass(model.nextId(), "Person"));
  /** Another class of the model. */
  private final UmlClass company = model.add(new UmlClass(model.nextId(), "Company"));
  /**
   * An association class is one element: a class and its binary association, of the same identifier, created
   * between two classifiers or with the ends of a binary association, copied.
   */
  @Test
  @DisplayName("Association class: one element, a class and its binary association")
  void testAssociation() {
    final AssociationClass job = new AssociationClass(model.nextId(), "Job", person, company);
    final Binary works = new Binary(model.nextId(), AggregationKind.AGGREGATION, person, company);
    works.getFirst().setName("employee");
    works.getFirst().setMultiplicity(Multiplicity.parse("1..*"));
    final AssociationClass copied = new AssociationClass(model.nextId(), "Copied", works);
    final int id = model.nextId();
    assertAll(
        () -> assertEquals(job.getId(), job.getAssociation().getId()),
        () -> assertEquals(List.of(person, company), job.getAssociation().getClassifiers()),
        () -> assertEquals(AggregationKind.NONE, job.getAssociation().getKind()),
        () -> assertEquals("", job.getStereotype()),
        () -> assertEquals(copied.getId(), copied.getAssociation().getId()),
        () -> assertEquals("employee", copied.getAssociation().getFirst().getName()),
        () -> assertEquals("1..*", copied.getAssociation().getFirst().getMultiplicity().toString()),
        () -> assertEquals(AggregationKind.AGGREGATION, copied.getAssociation().getKind()),
        () -> assertNotSame(works.getFirst(), copied.getAssociation().getFirst()),
        () -> assertSame(copied.getAssociation(), copied.getAssociation().getFirst().getAssociation()),
        () -> assertThrows(NullPointerException.class, () -> new AssociationClass(id, "Job", null, company)));
  }

  /**
   * The association of an association class belongs to the model of the class, not to its elements; removing an end
   * removes the association class, removing the association class removes its association.
   */
  @Test
  @DisplayName("Association class: its association belongs to it, removed with it or with an end")
  void testModel() {
    final AssociationClass job = model.add(new AssociationClass(model.nextId(), "Job", person, company));
    final AssociationClass other = model.add(new AssociationClass(model.nextId(), "Other", person, company));
    final boolean inModel = job.getAssociation().getModel() == model;
    final boolean element = model.find(job.getId()).orElseThrow() == job;
    final boolean relationship = model.getRelationships().contains(job.getAssociation());
    model.remove(other);
    final boolean otherOut = other.getAssociation().getModel() == null;
    model.remove(company);
    assertAll(
        () -> assertTrue(inModel),
        () -> assertTrue(element),
        () -> assertFalse(relationship),
        () -> assertTrue(otherOut),
        () -> assertFalse(model.contains(job)),
        () -> assertNull(job.getAssociation().getModel()));
  }

  /**
   * An association class may be an end of an association that has its own association class (C, association class
   * of A–B, is an end of C–D whose association class is E).
   */
  @Test
  @DisplayName("Association class: an association class may be an end of another association with an association "
               + "class")
  void testAssociationClassAtEnd() {
    final AssociationClass job = model.add(new AssociationClass(model.nextId(), "Job", person, company));
    final UmlClass contract = model.add(new UmlClass(model.nextId(), "Contract"));
    final AssociationClass signature = model.add(new AssociationClass(model.nextId(), "Signature", job,
                                                                      contract));
    signature.getAssociation().getFirst().setEndType(company);
    signature.getAssociation().getFirst().setEndType(job);
    assertAll(
        () -> assertSame(job, signature.getAssociation().getFirst().getEndType()),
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
    final AssociationClass job = model.add(new AssociationClass(model.nextId(), "Job", person, company));
    final UmlClass contract = model.add(new UmlClass(model.nextId(), "Contract"));
    final AssociationClass signature = model.add(new AssociationClass(model.nextId(), "Signature", job,
                                                                      contract));
    final Property first = job.getAssociation().getFirst();
    final Property second = signature.getAssociation().getSecond();
    final ModelException direct = assertThrows(ModelException.class, () -> first.setEndType(job));
    final ModelException indirect = assertThrows(ModelException.class, () -> first.setEndType(signature));
    assertAll(
        () -> assertEquals(ValidationError.ASSOCIATION_CLASS_CYCLE, direct.getError()),
        () -> assertEquals(ValidationError.ASSOCIATION_CLASS_CYCLE, indirect.getError()),
        () -> assertSame(person, first.getEndType()),
        () -> assertThrows(ModelException.class, () -> second.setEndType(signature)),
        () -> assertSame(contract, second.getEndType()));
  }

  /**
   * The walk looking for a cycle ends on association classes already visited, and on classes that are not
   * association classes.
   */
  @Test
  @DisplayName("Association class: the search of a cycle visits each association class once")
  void testReaches() {
    final AssociationClass job = model.add(new AssociationClass(model.nextId(), "Job", person, company));
    final AssociationClass twice = model.add(new AssociationClass(model.nextId(), "Twice", job, job));
    final AssociationClass elsewhere = new AssociationClass(model.nextId(), "Elsewhere", person, company);
    assertAll(
        () -> assertTrue(AssociationClass.reaches(twice, twice)),
        () -> assertFalse(AssociationClass.reaches(twice, elsewhere)),
        () -> assertFalse(AssociationClass.reaches(job, twice)),
        () -> assertFalse(AssociationClass.reaches(person, job)));
  }

  /**
   * The copy of an association class is a class, without association.
   */
  @Test
  @DisplayName("The copy of an association class is a class without association")
  void testCopy() {
    final AssociationClass job = new AssociationClass(model.nextId(), "Job", person, company);
    final UmlClass copy = job.copy(model.nextId());
    assertAll(
        () -> assertInstanceOf(UmlClass.class, copy),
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
    final AssociationClass job = model.add(new AssociationClass(model.nextId(), "Job", person, company));
    final UmlClass staff = model.add(new UmlClass(model.nextId(), "Staff"));
    final UmlClass base = model.add(new UmlClass(model.nextId(), "Base"));
    model.add(new Generalization(model.nextId(), staff, job));
    model.add(new Generalization(model.nextId(), person, base));
    final int before = model.getElements().size();
    final Generalization direct = new Generalization(model.nextId(), person, job);
    final Generalization throughParent = new Generalization(model.nextId(), company, staff);
    final Generalization throughChild = new Generalization(model.nextId(), base, staff);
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
   * The rule is also checked when a generalization or an end of the association of an association class changes; an
   * enumeration, which inherits from nothing, may be an end.
   */
  @Test
  @DisplayName("Association class: no end of its association specializes it, after a change")
  void testSpecializedEndChanged() {
    final AssociationClass job = model.add(new AssociationClass(model.nextId(), "Job", person, company));
    final UmlClass student = model.add(new UmlClass(model.nextId(), "Student"));
    final UmlClass other = model.add(new UmlClass(model.nextId(), "Other"));
    final UmlClass sub = model.add(new UmlClass(model.nextId(), "Sub"));
    final Enumeration level = model.add(new Enumeration(model.nextId(), "Level"));
    final Generalization studentJob = model.add(new Generalization(model.nextId(), student, job));
    final Generalization companyOther = model.add(new Generalization(model.nextId(), company, other));
    model.add(new Generalization(model.nextId(), sub, other));
    final Binary subs = model.add(new Binary(model.nextId(), AggregationKind.NONE, sub, person));
    final Property first = job.getAssociation().getFirst();
    assertAll(
        () -> assertEquals(ValidationError.ASSOCIATION_CLASS_SPECIALIZED_END,
                           assertThrows(ModelException.class, () -> first.setEndType(student)).getError()),
        () -> assertEquals(ValidationError.ASSOCIATION_CLASS_SPECIALIZED_END,
                           assertThrows(ModelException.class, () -> companyOther.setGeneral(job)).getError()),
        () -> assertEquals(ValidationError.ASSOCIATION_CLASS_SPECIALIZED_END,
                           assertThrows(ModelException.class, () -> studentJob.setSpecific(person)).getError()),
        () -> assertEquals(ValidationError.ASSOCIATION_CLASS_SPECIALIZED_END,
                           assertThrows(ModelException.class, () -> model.attach(other, subs)).getError()),
        () -> assertSame(other, companyOther.getGeneral()),
        () -> assertSame(student, studentJob.getSpecific()));
    first.setEndType(other);
    job.getAssociation().getSecond().setEndType(level);
    final UmlClass temp = model.add(new UmlClass(model.nextId(), "Temp"));
    final Generalization tempJob = model.add(new Generalization(model.nextId(), temp, job));
    assertAll(
        () -> assertSame(other, first.getEndType()),
        () -> assertSame(level, job.getAssociation().getSecond().getEndType()),
        () -> assertTrue(model.contains(tempJob)));
  }

}
