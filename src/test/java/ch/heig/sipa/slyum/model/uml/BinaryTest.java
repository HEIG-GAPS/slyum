package ch.heig.sipa.slyum.model.uml;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Binary} and of {@link Association}.
 */
final class BinaryTest {

  /** The model of the test. */
  private final UmlModel model = new UmlModel();
  /** A class of the model. */
  private final UmlClass person = model.add(new UmlClass(model.nextId(), "Person"));
  /** Another class of the model. */
  private final UmlClass company = model.add(new UmlClass(model.nextId(), "Company"));

  /**
   * A binary association joins two classifiers by two ends, is bidirectional and unnamed.
   */
  @Test
  @DisplayName("Association: a binary association joins two classifiers by two ends")
  void testConstructor() {
    final Binary works = new Binary(model.nextId(), AggregationKind.NONE, person, company);
    assertAll(
        () -> assertEquals(AggregationKind.NONE, works.getKind()),
        () -> assertEquals(Navigation.BIDIRECTIONAL, works.getNavigation()),
        () -> assertEquals("", works.getName()),
        () -> assertSame(person, works.getSource()),
        () -> assertSame(company, works.getTarget()),
        () -> assertSame(person, works.getFirst().getEndType()),
        () -> assertSame(company, works.getSecond().getEndType()),
        () -> assertSame(works, works.getFirst().getAssociation()),
        () -> assertEquals(List.of(person, company), works.getClassifiers()),
        () -> assertEquals(List.of(works.getFirst(), works.getSecond()), works.getMemberEnds()),
        () -> assertThrows(NullPointerException.class, () -> new Binary(1, null, person, company)),
        () -> assertThrows(NullPointerException.class, () -> new Binary(1, AggregationKind.NONE, null, company)));
  }

  /**
   * An association may join a classifier to itself.
   */
  @Test
  @DisplayName("Association: a binary association may join a classifier to itself")
  void testReflexive() {
    final Binary manages = new Binary(model.nextId(), AggregationKind.NONE, person, person);
    assertAll(
        () -> assertEquals(List.of(person, person), manages.getClassifiers()),
        () -> assertTrue(manages.involves(person)),
        () -> assertFalse(manages.involves(company)));
  }

  /**
   * The end of a classifier is found; a classifier that is not an end has none.
   */
  @Test
  @DisplayName("Association: the end of a classifier is found")
  void testRoleOf() {
    final Binary works = new Binary(model.nextId(), AggregationKind.NONE, person, company);
    assertAll(
        () -> assertEquals(Optional.of(works.getSecond()), works.memberEndOf(company)),
        () -> assertEquals(Optional.empty(), works.memberEndOf(new UmlClass(model.nextId(), "Other"))));
  }

  /**
   * The name, the kind (aggregation, composition) and the navigability are changed and notified.
   */
  @Test
  @DisplayName("Association: aggregation, composition, navigability and name are changed")
  void testSetters() {
    final Binary works = model.add(new Binary(model.nextId(), AggregationKind.NONE, person, company));
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    works.setName("  works for ");
    works.setKind(AggregationKind.COMPOSITION);
    works.setNavigation(Navigation.FIRST_TO_SECOND);
    final String event = RecordingListener.changed(works);
    assertAll(
        () -> assertEquals("works for", works.getName()),
        () -> assertEquals(AggregationKind.COMPOSITION, works.getKind()),
        () -> assertEquals(Navigation.FIRST_TO_SECOND, works.getNavigation()),
        () -> assertEquals(List.of(event, event, event), listener.take()),
        () -> assertThrows(NullPointerException.class, () -> works.setName(null)),
        () -> assertThrows(NullPointerException.class, () -> works.setKind(null)),
        () -> assertThrows(NullPointerException.class, () -> works.setNavigation(null)));
  }

  /**
   * An end belongs to one association only, and is detached only from its own association.
   */
  @Test
  @DisplayName("Association: an end belongs to one association only")
  void testAttach() {
    final Binary works = new Binary(model.nextId(), AggregationKind.NONE, person, company);
    final Binary other = new Binary(model.nextId(), AggregationKind.NONE, company, person);
    final Property role = works.getFirst();
    assertAll(
        () -> assertThrows(IllegalArgumentException.class, () -> other.attach(role)),
        () -> assertFalse(other.detach(role)),
        () -> assertSame(works, role.getAssociation()),
        () -> assertEquals(2, works.size()));
  }

  /**
   * Reversing a binary association exchanges the classifiers of its ends; the roles, the kind and the navigability
   * stay at their place, as "Change orientation" of Slyum 5.x.
   */
  @Test
  @DisplayName("Association: reversing a binary association exchanges the classifiers of its ends")
  void testReverse() {
    final Binary owns = model.add(new Binary(model.nextId(), AggregationKind.COMPOSITION, person, company));
    owns.getFirst().setName("owner");
    owns.setNavigation(Navigation.FIRST_TO_SECOND);
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    owns.reverse();
    assertAll(
        () -> assertSame(company, owns.getFirst().getEndType()),
        () -> assertSame(person, owns.getSecond().getEndType()),
        () -> assertEquals("owner", owns.getFirst().getName()),
        () -> assertEquals(AggregationKind.COMPOSITION, owns.getKind()),
        () -> assertEquals(Navigation.FIRST_TO_SECOND, owns.getNavigation()),
        () -> assertEquals(List.of(RecordingListener.changed(owns)), listener.take()));
  }

  /**
   * The whole of a composition, its first end, has an upper bound of at most one (UML 2.5.1, §9.9.17,
   * {@code multiplicity_of_composite}): a change of the kind or of the multiplicity that breaks it is rejected, the
   * association unchanged; the part and the whole of an aggregation take any multiplicity.
   */
  @Test
  @DisplayName("Composition: the whole of a composition has an upper bound of at most one")
  void testCompositeMultiplicity() {
    final Binary owns = model.add(new Binary(model.nextId(), AggregationKind.AGGREGATION, person, company));
    owns.getFirst().setMultiplicity(Multiplicity.ZERO_OR_MORE);
    final ModelException kind = assertThrows(ModelException.class, () -> owns.setKind(AggregationKind.COMPOSITION));
    assertEquals(AggregationKind.AGGREGATION, owns.getKind());
    owns.getFirst().setMultiplicity(Multiplicity.OPTIONAL);
    owns.setKind(AggregationKind.COMPOSITION);
    owns.getSecond().setMultiplicity(Multiplicity.ONE_OR_MORE);
    final Property wholeEnd = owns.getFirst();
    final Multiplicity two = new Multiplicity(1, 2);
    final ModelException whole = assertThrows(ModelException.class, () -> wholeEnd.setMultiplicity(two));
    owns.getFirst().setMultiplicity(Multiplicity.ONE);
    assertAll(
        () -> assertEquals(ValidationError.COMPOSITE_MULTIPLICITY, kind.getError()),
        () -> assertEquals(ValidationError.COMPOSITE_MULTIPLICITY, whole.getError()),
        () -> assertEquals(AggregationKind.COMPOSITION, owns.getKind()),
        () -> assertEquals(Multiplicity.ONE, owns.getFirst().getMultiplicity()),
        () -> assertEquals(Multiplicity.ONE_OR_MORE, owns.getSecond().getMultiplicity()));
  }

  /**
   * An end of a multi-association, or of a binary association that is not a composition, takes any multiplicity.
   */
  @Test
  @DisplayName("Composition: only the whole of a composition is bounded")
  void testCompositeMultiplicityOthers() {
    final UmlClass third = model.add(new UmlClass(model.nextId(), "Third"));
    final Multi multi = new Multi(model.nextId(), List.of(person, company, third));
    final Binary works = new Binary(model.nextId(), AggregationKind.NONE, person, company);
    multi.getMemberEnds().getFirst().setMultiplicity(Multiplicity.ZERO_OR_MORE);
    works.getFirst().setMultiplicity(Multiplicity.ZERO_OR_MORE);
    works.setKind(AggregationKind.NONE);
    final Property free = new Property(person);
    free.setMultiplicity(Multiplicity.ZERO_OR_MORE);
    assertAll(
        () -> assertEquals(Multiplicity.ZERO_OR_MORE, multi.getMemberEnds().getFirst().getMultiplicity()),
        () -> assertEquals(Multiplicity.ZERO_OR_MORE, works.getFirst().getMultiplicity()),
        () -> assertEquals(Multiplicity.ZERO_OR_MORE, free.getMultiplicity()));
  }

  /**
   * The kind and the navigability of a binary association are held by its ends (UML 2.5.1, §9.5.3, §11.5.3): the
   * kind by the second end, the part, the navigability by each end; an association whose ends are both not navigable
   * is shown as navigable in both directions.
   */
  @Test
  @DisplayName("Association: the kind and the navigability are held by the ends")
  void testEnds() {
    final Binary works = model.add(new Binary(model.nextId(), AggregationKind.AGGREGATION, company, person));
    final AggregationKind second = works.getSecond().getAggregation();
    final AggregationKind first = works.getFirst().getAggregation();
    works.setNavigation(Navigation.FIRST_TO_SECOND);
    final boolean[] oneWay = {works.getFirst().isNavigable(), works.getSecond().isNavigable()};
    works.setNavigation(Navigation.SECOND_TO_FIRST);
    final Navigation back = works.getNavigation();
    works.getSecond().setNavigable(true);
    final Navigation both = works.getNavigation();
    works.getFirst().setNavigable(false);
    works.getSecond().setNavigable(false);
    assertAll(
        () -> assertEquals(AggregationKind.AGGREGATION, second),
        () -> assertEquals(AggregationKind.NONE, first),
        () -> assertFalse(oneWay[0]),
        () -> assertTrue(oneWay[1]),
        () -> assertEquals(Navigation.SECOND_TO_FIRST, back),
        () -> assertEquals(Navigation.BIDIRECTIONAL, both),
        () -> assertEquals(Navigation.BIDIRECTIONAL, works.getNavigation()));
  }

  /**
   * Only a binary association is an aggregation, one of its ends only (UML 2.5.1, §11.8.1,
   * {@code binary_associations}); the whole of a composite end has an upper bound of at most one.
   */
  @Test
  @DisplayName("Association: only one end of a binary association is an aggregation")
  void testAggregationEnds() {
    final Binary works = model.add(new Binary(model.nextId(), AggregationKind.AGGREGATION, company, person));
    final UmlClass third = model.add(new UmlClass(model.nextId(), "Third"));
    final Multi multi = model.add(new Multi(model.nextId(), List.of(person, company, third)));
    final Property first = works.getFirst();
    final Property naryEnd = multi.getMemberEnds().getFirst();
    final ModelException both = assertThrows(ModelException.class,
                                             () -> first.setAggregation(AggregationKind.COMPOSITION));
    final ModelException nary = assertThrows(ModelException.class,
                                             () -> naryEnd.setAggregation(AggregationKind.AGGREGATION));
    works.getSecond().setAggregation(AggregationKind.NONE);
    works.getSecond().setMultiplicity(Multiplicity.ZERO_OR_MORE);
    final ModelException whole = assertThrows(ModelException.class,
                                              () -> first.setAggregation(AggregationKind.COMPOSITION));
    works.getFirst().setAggregation(AggregationKind.AGGREGATION);
    multi.getMemberEnds().getFirst().setAggregation(AggregationKind.NONE);
    final Binary owns = model.add(new Binary(model.nextId(), AggregationKind.NONE, company, person));
    owns.getSecond().setAggregation(AggregationKind.COMPOSITION);
    assertAll(
        () -> assertEquals(AggregationKind.COMPOSITION, owns.getKind()),
        () -> assertEquals(ValidationError.AGGREGATION_ENDS, both.getError()),
        () -> assertEquals(ValidationError.AGGREGATION_ENDS, nary.getError()),
        () -> assertEquals(ValidationError.COMPOSITE_MULTIPLICITY, whole.getError()),
        () -> assertEquals(AggregationKind.AGGREGATION, works.getFirst().getAggregation()),
        () -> assertEquals(AggregationKind.NONE, works.getKind()),
        () -> assertThrows(NullPointerException.class, () -> first.setAggregation(null)));
  }

}
