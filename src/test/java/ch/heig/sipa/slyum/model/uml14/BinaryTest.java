package ch.heig.sipa.slyum.model.uml14;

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
  private final ClassModel model = new ClassModel();
  /** A class of the model. */
  private final ClassEntity person = model.add(new ClassEntity(model.nextId(), "Person"));
  /** Another class of the model. */
  private final ClassEntity company = model.add(new ClassEntity(model.nextId(), "Company"));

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
        () -> assertSame(person, works.getFirst().getEntity()),
        () -> assertSame(company, works.getSecond().getEntity()),
        () -> assertSame(works, works.getFirst().getAssociation()),
        () -> assertEquals(List.of(person, company), works.getEntities()),
        () -> assertEquals(List.of(works.getFirst(), works.getSecond()), works.getRoles()),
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
        () -> assertEquals(List.of(person, person), manages.getEntities()),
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
        () -> assertEquals(Optional.of(works.getSecond()), works.roleOf(company)),
        () -> assertEquals(Optional.empty(), works.roleOf(new ClassEntity(model.nextId(), "Other"))));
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
    final Role role = works.getFirst();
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
        () -> assertSame(company, owns.getFirst().getEntity()),
        () -> assertSame(person, owns.getSecond().getEntity()),
        () -> assertEquals("owner", owns.getFirst().getName()),
        () -> assertEquals(AggregationKind.COMPOSITION, owns.getKind()),
        () -> assertEquals(Navigation.FIRST_TO_SECOND, owns.getNavigation()),
        () -> assertEquals(List.of(RecordingListener.changed(owns)), listener.take()));
  }
}
