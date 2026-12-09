package ch.heig.sipa.slyum.model.uml;

import java.util.List;
import java.util.Optional;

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
 * Tests of {@link ClassModel}.
 */
final class ClassModelTest {

  /** A large identifier, above those given by the model. */
  private static final int LARGE_ID = 40;

  /** The model of the test. */
  private final ClassModel model = new ClassModel();
  /** The listener of the model. */
  private final RecordingListener listener = new RecordingListener();
  /** A class of the model. */
  private final ClassEntity first = model.add(new ClassEntity(model.nextId(), "A"));
  /** A class of the model. */
  private final ClassEntity second = model.add(new ClassEntity(model.nextId(), "B"));
  /** A class of the model. */
  private final ClassEntity third = model.add(new ClassEntity(model.nextId(), "C"));

  /**
   * The identifiers given by the model follow the largest identifier of its elements.
   */
  @Test
  @DisplayName("Model: a new identifier follows the largest identifier of the model")
  void testNextId() {
    final int next = model.nextId();
    model.add(new ClassEntity(LARGE_ID, "Far"));
    model.add(new ClassEntity(next, "Near"));
    assertAll(
        () -> assertEquals(third.getId() + 1, next),
        () -> assertEquals(LARGE_ID + 1, model.nextId()));
  }

  /**
   * The addition of an element is notified to the listeners, until they are unregistered.
   */
  @Test
  @DisplayName("Model: an addition is notified to the registered listeners")
  void testListeners() {
    model.addListener(listener);
    final ClassEntity added = model.add(new ClassEntity(model.nextId(), "D"));
    final List<String> events = listener.take();
    model.removeListener(listener);
    model.add(new ClassEntity(model.nextId(), "E"));
    assertAll(
        () -> assertEquals(List.of(RecordingListener.ADDED + added.getId()), events),
        () -> assertEquals(List.of(), listener.take()),
        () -> assertSame(model, added.getModel()),
        () -> assertThrows(NullPointerException.class, () -> model.addListener(null)));
  }

  /**
   * An element is added once, to one model, with an identifier unique in the model.
   */
  @Test
  @DisplayName("Model: an element is added once, with an identifier unique in the model")
  void testDuplicate() {
    final ClassModel other = new ClassModel();
    final ClassEntity elsewhere = other.add(new ClassEntity(model.nextId(), "Other"));
    final ModelException again = assertThrows(ModelException.class, () -> model.add(first));
    final ClassEntity same = new ClassEntity(first.getId(), "Same");
    assertAll(
        () -> assertEquals(ValidationError.DUPLICATE_ELEMENT, again.getError()),
        () -> assertThrows(ModelException.class, () -> model.add(same)),
        () -> assertThrows(ModelException.class, () -> model.add(elsewhere)),
        () -> assertFalse(model.contains(elsewhere)));
  }

  /**
   * A relation joins classifiers of the model; an association class is attached to an association of the model.
   */
  @Test
  @DisplayName("Model: a relation or an association class refers only to elements of the model")
  void testUnknownElement() {
    final ClassEntity outside = new ClassEntity(model.nextId(), "Outside");
    final Binary unknownEnd = new Binary(model.nextId(), AggregationKind.NONE, first, outside);
    final Binary notAdded = new Binary(model.nextId(), AggregationKind.NONE, first, second);
    final ModelException exception = assertThrows(ModelException.class, () -> model.add(unknownEnd));
    final AssociationClass job = new AssociationClass(model.nextId(), "Job", notAdded);
    assertAll(
        () -> assertEquals(ValidationError.UNKNOWN_ELEMENT, exception.getError()),
        () -> assertThrows(ModelException.class, () -> model.add(job)),
        () -> assertNull(unknownEnd.getModel()));
  }

  /**
   * The elements are found by identifier, by kind, and the relations by classifier.
   */
  @Test
  @DisplayName("Model: the elements are found by identifier, by kind and by classifier")
  void testQueries() {
    final Binary works = model.add(new Binary(model.nextId(), AggregationKind.NONE, first, second));
    final Inheritance inheritance = model.add(new Inheritance(model.nextId(), second, third));
    assertAll(
        () -> assertEquals(Optional.of(works), model.find(works.getId())),
        () -> assertEquals(Optional.empty(), model.find(LARGE_ID)),
        () -> assertTrue(model.contains(works)),
        () -> assertFalse(model.contains(new ClassEntity(first.getId(), "A"))),
        () -> assertEquals(List.of(first, second, third, works, inheritance), model.getElements()),
        () -> assertEquals(List.of(first, second, third), model.getEntities()),
        () -> assertEquals(List.of(works, inheritance), model.getRelations()),
        () -> assertEquals(List.of(inheritance), model.elementsOf(Inheritance.class)),
        () -> assertEquals(List.of(works, inheritance), model.relationsOf(second)),
        () -> assertEquals(List.of(works), model.relationsOf(first)),
        () -> assertEquals(List.of(third), model.parentsOf(second)),
        () -> assertEquals(List.of(), model.parentsOf(third)),
        () -> assertEquals(List.of(second), model.childrenOf(third)),
        () -> assertEquals(List.of(), model.childrenOf(second)));
  }

  /**
   * Removing an element that is not in the model removes nothing.
   */
  @Test
  @DisplayName("Model: removing an element absent from the model removes nothing")
  void testRemoveAbsent() {
    assertEquals(List.of(), model.remove(new ClassEntity(model.nextId(), "Outside")));
  }

  /**
   * Removing a classifier removes the relations that join it first, and is notified.
   */
  @Test
  @DisplayName("Model: removing a classifier removes its relations")
  void testRemoveEntity() {
    final Binary works = model.add(new Binary(model.nextId(), AggregationKind.NONE, first, second));
    final Dependency uses = model.add(new Dependency(model.nextId(), second, third));
    final Inheritance inheritance = model.add(new Inheritance(model.nextId(), third, first));
    final InnerClass inner = model.add(new InnerClass(model.nextId(), third, second));
    model.addListener(listener);
    final List<UmlElement> removed = model.remove(first);
    assertAll(
        () -> assertEquals(List.of(works, inheritance, first), removed),
        () -> assertEquals(List.of(second, third, uses, inner), model.getElements()),
        () -> assertNull(first.getModel()),
        () -> assertEquals(List.of(RecordingListener.REMOVED + works.getId(),
                                   RecordingListener.REMOVED + inheritance.getId(),
                                   RecordingListener.REMOVED + first.getId()), listener.take()));
  }

  /**
   * Removing an association removes its association class, with the relations of the association class.
   */
  @Test
  @DisplayName("Model: removing an association removes its association class")
  void testRemoveAssociation() {
    final Binary works = model.add(new Binary(model.nextId(), AggregationKind.NONE, first, second));
    final Binary other = model.add(new Binary(model.nextId(), AggregationKind.NONE, second, third));
    final AssociationClass job = model.add(new AssociationClass(model.nextId(), "Job", works));
    final AssociationClass contract = model.add(new AssociationClass(model.nextId(), "Contract", other));
    final Dependency uses = model.add(new Dependency(model.nextId(), job, third));
    final Multi multi = model.add(new Multi(model.nextId(), List.of(first, second, third)));
    final List<UmlElement> removed = model.remove(works);
    assertAll(
        () -> assertEquals(List.of(uses, job, works), removed),
        () -> assertEquals(List.of(first, second, third, other, contract, multi), model.getElements()));
  }

  /**
   * Removing a classifier of an association with an association class removes both.
   */
  @Test
  @DisplayName("Model: removing a classifier removes the association class of its associations")
  void testRemoveEntityWithAssociationClass() {
    final Binary works = model.add(new Binary(model.nextId(), AggregationKind.NONE, first, second));
    final AssociationClass job = model.add(new AssociationClass(model.nextId(), "Job", works));
    final Dependency uses = model.add(new Dependency(model.nextId(), job, first));
    final List<UmlElement> removed = model.remove(first);
    assertAll(
        () -> assertEquals(List.of(uses, job, works, first), removed),
        () -> assertEquals(List.of(second, third), model.getElements()));
  }

  /**
   * Removing a classifier of an n-ary association removes the association if it would keep fewer than three ends,
   * and removes only the end otherwise.
   */
  @Test
  @DisplayName("Model: an n-ary association left with fewer than three classifiers is removed")
  void testRemoveEntityOfMulti() {
    final ClassEntity fourth = model.add(new ClassEntity(model.nextId(), "D"));
    final ClassEntity fifth = model.add(new ClassEntity(model.nextId(), "E"));
    final Multi small = model.add(new Multi(model.nextId(), List.of(first, second, third)));
    final Multi large = model.add(new Multi(model.nextId(), List.of(first, second, third, fourth)));
    final Multi unrelated = model.add(new Multi(model.nextId(), List.of(second, third, fourth)));
    final List<UmlElement> removed = model.remove(first);
    final List<UmlElement> removedFifth = model.remove(fifth);
    assertAll(
        () -> assertEquals(List.of(small, first), removed),
        () -> assertEquals(List.of(fifth), removedFifth),
        () -> assertEquals(List.of(second, third, fourth), large.getEntities()),
        () -> assertSame(model, large.getModel()),
        () -> assertSame(model, unrelated.getModel()));
  }

  /**
   * The search of the ancestors of a classifier visits each of them once, through a diamond of generalizations.
   */
  @Test
  @DisplayName("Model: the ancestors of a classifier are found through every generalization, each once")
  void testInherits() {
    final ClassEntity root = model.add(new ClassEntity(model.nextId(), "Root"));
    model.add(new Inheritance(model.nextId(), first, second));
    model.add(new Inheritance(model.nextId(), first, third));
    model.add(new Inheritance(model.nextId(), second, root));
    model.add(new Inheritance(model.nextId(), third, root));
    final ClassEntity other = model.add(new ClassEntity(model.nextId(), "Other"));
    assertAll(
        () -> assertTrue(model.inherits(first, root, null)),
        () -> assertFalse(model.inherits(first, other, null)),
        () -> assertFalse(model.inherits(root, first, null)));
  }

  /**
   * Alpha 2 feedback: a class becomes the association class of a binary association; it keeps its identifier, its
   * name, its abstraction and its members, and its relations are attached to it, at either end.
   */
  @Test
  @DisplayName("Association class: a class attached to an association keeps its identifier, members and relations")
  void testAttach() {
    final Binary association = model.add(new Binary(model.nextId(), AggregationKind.NONE, first, second));
    final ClassEntity fourth = model.add(new ClassEntity(model.nextId(), "D"));
    final ClassEntity fifth = model.add(new ClassEntity(model.nextId(), "F"));
    third.setAbstract(true);
    third.addAttribute(new Attribute("size", new Type("int")));
    final Binary owned = model.add(new Binary(model.nextId(), AggregationKind.NONE, third, first));
    final Binary owner = model.add(new Binary(model.nextId(), AggregationKind.NONE, first, third));
    final Inheritance child = model.add(new Inheritance(model.nextId(), third, fourth));
    final Inheritance parent = model.add(new Inheritance(model.nextId(), fifth, third));
    final InnerClass inner = model.add(new InnerClass(model.nextId(), third, fourth));
    final InnerClass outer = model.add(new InnerClass(model.nextId(), fourth, third));
    final Dependency from = model.add(new Dependency(model.nextId(), third, fourth));
    final Dependency to = model.add(new Dependency(model.nextId(), fourth, third));
    model.addListener(listener);
    final AssociationClass attached = model.attach(third, association);
    assertAll(
        () -> assertEquals(third.getId(), attached.getId()),
        () -> assertSame(attached, model.find(third.getId()).orElseThrow()),
        () -> assertSame(association, attached.getAssociation()),
        () -> assertEquals("C", attached.getName()),
        () -> assertTrue(attached.isAbstract()),
        () -> assertEquals("size", attached.getAttributes().getFirst().getName()),
        () -> assertNull(third.getModel()),
        () -> assertSame(model, attached.getModel()),
        () -> assertSame(attached, owned.getFirst().getEntity()),
        () -> assertSame(attached, owner.getSecond().getEntity()),
        () -> assertSame(first, owner.getFirst().getEntity()),
        () -> assertSame(attached, child.getChild()),
        () -> assertSame(attached, parent.getParent()),
        () -> assertSame(attached, inner.getChild()),
        () -> assertSame(attached, outer.getParent()),
        () -> assertSame(attached, from.getSource()),
        () -> assertSame(attached, to.getTarget()),
        () -> assertEquals(List.of(RecordingListener.CHANGED + attached.getId()), listener.take()));
  }

  /**
   * Alpha 2 feedback: an association has one association class at most, an association class is not attached a
   * second time, a class is never an end of its own association, and the elements are of the model; a refused
   * attachment changes nothing.
   */
  @Test
  @DisplayName("Association class: one per association, never an end of its association, of the model")
  void testAttachRefused() {
    final Binary association = model.add(new Binary(model.nextId(), AggregationKind.NONE, first, second));
    final AssociationClass existing = model.add(new AssociationClass(model.nextId(), "E", association));
    final Binary other = model.add(new Binary(model.nextId(), AggregationKind.NONE, existing, third));
    final Binary free = model.add(new Binary(model.nextId(), AggregationKind.NONE, second, third));
    final ClassEntity outside = new ClassEntity(model.nextId(), "Outside");
    final Binary away = new Binary(model.nextId(), AggregationKind.NONE, first, second);
    assertAll(
        () -> assertEquals(ValidationError.ASSOCIATION_CLASS_TAKEN,
                           assertThrows(ModelException.class, () -> model.attach(third, association)).getError()),
        () -> assertEquals(ValidationError.ASSOCIATION_CLASS_TAKEN,
                           assertThrows(ModelException.class, () -> model.attach(existing, free)).getError()),
        () -> assertEquals(ValidationError.ASSOCIATION_CLASS_CYCLE,
                           assertThrows(ModelException.class, () -> model.attach(third, free)).getError()),
        () -> assertEquals(ValidationError.ASSOCIATION_CLASS_CYCLE,
                           assertThrows(ModelException.class, () -> model.attach(first, other)).getError()),
        () -> assertEquals(ValidationError.UNKNOWN_ELEMENT,
                           assertThrows(ModelException.class, () -> model.attach(outside, free)).getError()),
        () -> assertEquals(ValidationError.UNKNOWN_ELEMENT,
                           assertThrows(ModelException.class, () -> model.attach(first, away)).getError()),
        () -> assertSame(third, model.find(third.getId()).orElseThrow()),
        () -> assertSame(first, model.find(first.getId()).orElseThrow()));
  }

}
