package ch.heig.sipa.slyum.persistence.legacy;

import ch.heig.sipa.slyum.model.uml.AggregationKind;
import ch.heig.sipa.slyum.model.uml.AssociationClass;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.Dependency;
import ch.heig.sipa.slyum.model.uml.Enumeration;
import ch.heig.sipa.slyum.model.uml.Generalization;
import ch.heig.sipa.slyum.model.uml.ModelException;
import ch.heig.sipa.slyum.model.uml.Multiplicity;
import ch.heig.sipa.slyum.model.uml.Nesting;
import ch.heig.sipa.slyum.model.uml.Operation;
import ch.heig.sipa.slyum.model.uml.Parameter;
import ch.heig.sipa.slyum.model.uml.Property;
import ch.heig.sipa.slyum.model.uml.Realization;
import ch.heig.sipa.slyum.model.uml.Type;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.Usage;
import ch.heig.sipa.slyum.model.uml.ValidationError;
import ch.heig.sipa.slyum.model.uml.Visibility;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Uml14Conversion}: the changes of a class diagram of UML 1.4 that UML 2.5.1 asks, each listed.
 */
final class Uml14ConversionTest {

  /** The size of the arrays of the tests. */
  private static final int SIZE = 3;

  /** The model of the tests. */
  private final UmlModel model = new UmlModel();
  /** The conversion of the tests. */
  private final Uml14Conversion conversion = new Uml14Conversion(model);
  /** A class. */
  private final UmlClass person = model.add(new UmlClass(model.nextId(), "Person"));
  /** Another class. */
  private final UmlClass company = model.add(new UmlClass(model.nextId(), "Company"));

  /**
   * A composition whose whole has an upper bound above one becomes a shared aggregation, listed; a composition whose
   * whole has at most one, and another kind, are kept.
   */
  @Test
  @DisplayName("Conversion: a composition whose whole has an upper bound above 1 becomes a shared aggregation")
  void testComposition() {
    final Binary many = new Binary(model.nextId(), AggregationKind.COMPOSITION, person, company);
    final Binary unlimited = new Binary(model.nextId(), AggregationKind.COMPOSITION, person, company);
    final Binary one = new Binary(model.nextId(), AggregationKind.COMPOSITION, person, company);
    final Binary plain = new Binary(model.nextId(), AggregationKind.NONE, person, company);
    conversion.composition(many, 2);
    conversion.composition(unlimited, Multiplicity.MANY);
    conversion.composition(one, 1);
    conversion.composition(plain, Multiplicity.MANY);
    final Notice corrected = new Notice(Notice.Kind.COMPOSITION_CORRECTED, "Person – Company");
    assertAll(
        () -> assertEquals(AggregationKind.AGGREGATION, many.getKind()),
        () -> assertEquals(AggregationKind.AGGREGATION, unlimited.getKind()),
        () -> assertEquals(AggregationKind.COMPOSITION, one.getKind()),
        () -> assertEquals(AggregationKind.NONE, plain.getKind()),
        () -> assertEquals(List.of(corrected, corrected), conversion.notices()));
  }

  /**
   * A generalization making an end of the association of an association class specialize it, the second nesting of a
   * classifier and a nesting in itself are left out and listed; another refusal of the model is thrown.
   */
  @Test
  @DisplayName("Conversion: the generalizations and nestings that UML 2.5.1 forbids are left out and listed")
  void testLeftOut() {
    final AssociationClass job = model.add(new AssociationClass(model.nextId(), "Job", person, company));
    final UmlClass map = model.add(new UmlClass(model.nextId(), "Map"));
    final boolean first = conversion.add(new Nesting(model.nextId(), person, map));
    final boolean second = conversion.add(new Nesting(model.nextId(), person, company));
    final boolean itself = conversion.add(new Nesting(model.nextId(), map, map));
    final boolean specialized = conversion.add(new Generalization(model.nextId(), person, job));
    model.add(new Generalization(model.nextId(), company, map));
    final Generalization cycle = new Generalization(model.nextId(), map, company);
    assertAll(
        () -> assertTrue(first),
        () -> assertFalse(second),
        () -> assertFalse(itself),
        () -> assertFalse(specialized),
        () -> assertEquals(ValidationError.INHERITANCE_CYCLE,
                           assertThrows(ModelException.class, () -> conversion.add(cycle)).getError()),
        () -> assertEquals(List.of(new Notice(Notice.Kind.NESTING_SKIPPED, "Person → Company"),
                                   new Notice(Notice.Kind.NESTING_SKIPPED, "Map → Map"),
                                   new Notice(Notice.Kind.GENERALIZATION_SKIPPED, "Person → Job")),
                           conversion.notices()));
  }

  /**
   * The label of a dependency becomes its kind and its name; the change is listed when the text changes beyond its
   * case and its spaces, «realize» becoming a realization.
   */
  @Test
  @DisplayName("Conversion: the label of a dependency becomes a kind and a name, listed when its text changes")
  void testDependency() {
    final Dependency use = conversion.dependency(model.nextId(), person, company, "« use »");
    final Dependency call = conversion.dependency(model.nextId(), person, company, "«call»");
    final Dependency named = conversion.dependency(model.nextId(), person, company, "uses");
    final Dependency friend = conversion.dependency(model.nextId(), person, company, "«friend»");
    final Dependency realize = conversion.dependency(model.nextId(), person, company, "«realize»");
    assertAll(
        () -> assertInstanceOf(Usage.class, use),
        () -> assertInstanceOf(Usage.class, call),
        () -> assertEquals("uses", named.getLabel()),
        () -> assertEquals("friend", friend.getLabel()),
        () -> assertInstanceOf(Realization.class, realize),
        () -> assertEquals(List.of(
            new Notice(Notice.Kind.DEPENDENCY_CONVERTED, "Person → Company", List.of("«friend»", "friend")),
            new Notice(Notice.Kind.REALIZATION_CONVERTED, "Person → Company", List.of("«realize»"))),
                           conversion.notices()));
  }

  /**
   * A class attached to an association becomes its association class; the name of the association, dropped, is
   * listed, an association without name listing nothing.
   */
  @Test
  @DisplayName("Conversion: the name of an association merged into its association class is dropped and listed")
  void testAttach() {
    final UmlClass job = model.add(new UmlClass(model.nextId(), "Job"));
    final UmlClass loan = model.add(new UmlClass(model.nextId(), "Loan"));
    final Binary works = model.add(new Binary(model.nextId(), AggregationKind.NONE, person, company));
    works.setName("works");
    final Binary borrows = model.add(new Binary(model.nextId(), AggregationKind.NONE, company, person));
    final AssociationClass attached = conversion.attach(job, works);
    conversion.attach(loan, borrows);
    assertAll(
        () -> assertSame(attached, model.find(job.getId()).orElseThrow()),
        () -> assertEquals(List.of(new Notice(Notice.Kind.ASSOCIATION_NAME_DROPPED, "Job", List.of("works"))),
                           conversion.notices()));
  }

  /**
   * The array of one dimension of a classifier of the model becomes a multiplicity, for an attribute, the result of an
   * operation and a parameter (D1, D6); the arrays of a primitive type, of a type that is not a classifier of the
   * model, of several dimensions, or of a size too large for a number, are kept.
   */
  @Test
  @DisplayName("Conversion: the array of a type of a classifier of the model becomes a multiplicity")
  void testArrays() {
    person.addAttribute(new Property("employers", new Type("Company[]")));
    person.addAttribute(new Property("previous", new Type("Company[3]")));
    person.addAttribute(new Property("scores", new Type("int[]")));
    person.addAttribute(new Property("others", new Type("Other[]")));
    person.addAttribute(new Property("grid", new Type("Company[][]")));
    person.addAttribute(new Property("huge", new Type("Company[99999999999]")));
    final Operation hire = new Operation("hire", new Type("Person[]"), Visibility.PUBLIC);
    hire.setParameters(List.of(new Parameter("candidates", new Type("Person[]")),
                               new Parameter("count", new Type("int"))));
    company.addOperation(hire);
    final Operation plain = new Operation("size", new Type("int"), Visibility.PUBLIC);
    plain.setParameters(List.of(new Parameter("from", new Type("int"))));
    company.addOperation(plain);
    model.add(new Enumeration(model.nextId(), "Level"));
    conversion.arrays();
    final List<Property> attributes = person.getAttributes();
    assertAll(
        () -> assertEquals("Company", attributes.get(0).getType().text()),
        () -> assertEquals(Multiplicity.ZERO_OR_MORE, attributes.get(0).getMultiplicity()),
        () -> assertEquals(new Multiplicity(SIZE, SIZE), attributes.get(1).getMultiplicity()),
        () -> assertEquals(List.of("int[]", "Other[]", "Company[][]", "Company[99999999999]"),
                           attributes.subList(2, attributes.size()).stream().map(Property::getType)
                                     .map(Type::text).toList()),
        () -> assertEquals("Person", hire.getReturnType().text()),
        () -> assertEquals(Multiplicity.ZERO_OR_MORE, hire.getResultMultiplicity()),
        () -> assertEquals("Person", hire.getParameters().getFirst().type().text()),
        () -> assertEquals(Multiplicity.ZERO_OR_MORE, hire.getParameters().getFirst().multiplicity()),
        () -> assertEquals("int", hire.getParameters().getLast().type().text()),
        () -> assertEquals(List.of(
            new Notice(Notice.Kind.ARRAY_CONVERTED, "Person.employers", List.of("Company[]", "Company [0..*]")),
            new Notice(Notice.Kind.ARRAY_CONVERTED, "Person.previous", List.of("Company[3]", "Company [3]")),
            new Notice(Notice.Kind.ARRAY_CONVERTED, "Company.hire()", List.of("Person[]", "Person [0..*]")),
            new Notice(Notice.Kind.ARRAY_CONVERTED, "Company.hire(candidates)", List.of("Person[]", "Person [0..*]"))),
                           conversion.notices()));
  }

  /**
   * The arguments of the message of a notice are its subject, then its details.
   */
  @Test
  @DisplayName("Notice: the arguments of its message are its subject and its details")
  void testNoticeArguments() {
    assertAll(
        () -> assertArrayEquals(new Object[] {"A", "b", "c"},
                                new Notice(Notice.Kind.DEPENDENCY_CONVERTED, "A", List.of("b", "c")).arguments()),
        () -> assertArrayEquals(new Object[] {"A"}, new Notice(Notice.Kind.NAME_CORRECTED, "A").arguments()));
  }

}
