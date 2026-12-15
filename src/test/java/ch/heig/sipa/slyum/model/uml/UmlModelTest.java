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
 * Tests of {@link UmlModel}.
 */
final class UmlModelTest {

  /** A large identifier, above those given by the model. */
  private static final int LARGE_ID = 40;

  /** The model of the test. */
  private final UmlModel model = new UmlModel();
  /** The listener of the model. */
  private final RecordingListener listener = new RecordingListener();
  /** A class of the model. */
  private final UmlClass first = model.add(new UmlClass(model.nextId(), "A"));
  /** A class of the model. */
  private final UmlClass second = model.add(new UmlClass(model.nextId(), "B"));
  /** A class of the model. */
  private final UmlClass third = model.add(new UmlClass(model.nextId(), "C"));

  /**
   * The identifiers given by the model follow the largest identifier of its elements.
   */
  @Test
  @DisplayName("Model: a new identifier follows the largest identifier of the model")
  void testNextId() {
    final int next = model.nextId();
    model.add(new UmlClass(LARGE_ID, "Far"));
    model.add(new UmlClass(next, "Near"));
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
    final UmlClass added = model.add(new UmlClass(model.nextId(), "D"));
    final List<String> events = listener.take();
    model.removeListener(listener);
    model.add(new UmlClass(model.nextId(), "E"));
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
    final UmlModel other = new UmlModel();
    final UmlClass elsewhere = other.add(new UmlClass(model.nextId(), "Other"));
    final ModelException again = assertThrows(ModelException.class, () -> model.add(first));
    final UmlClass same = new UmlClass(first.getId(), "Same");
    assertAll(
        () -> assertEquals(ValidationError.DUPLICATE_ELEMENT, again.getError()),
        () -> assertThrows(ModelException.class, () -> model.add(same)),
        () -> assertThrows(ModelException.class, () -> model.add(elsewhere)),
        () -> assertFalse(model.contains(elsewhere)));
  }

  /**
   * A relation joins classifiers of the model, so does the association of an association class.
   */
  @Test
  @DisplayName("Model: a relation or an association class refers only to elements of the model")
  void testUnknownElement() {
    final UmlClass outside = new UmlClass(model.nextId(), "Outside");
    final Binary unknownEnd = new Binary(model.nextId(), AggregationKind.NONE, first, outside);
    final ModelException exception = assertThrows(ModelException.class, () -> model.add(unknownEnd));
    final AssociationClass job = new AssociationClass(model.nextId(), "Job", first, outside);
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
    final Generalization generalization = model.add(new Generalization(model.nextId(), second, third));
    assertAll(
        () -> assertEquals(Optional.of(works), model.find(works.getId())),
        () -> assertEquals(Optional.empty(), model.find(LARGE_ID)),
        () -> assertEquals(Optional.of(works), model.find(works.getId(), Binary.class)),
        () -> assertEquals(Optional.empty(), model.find(works.getId(), Classifier.class)),
        () -> assertEquals(Optional.empty(), model.find(LARGE_ID, Classifier.class)),
        () -> assertTrue(model.contains(works)),
        () -> assertFalse(model.contains(new UmlClass(first.getId(), "A"))),
        () -> assertEquals(List.of(first, second, third, works, generalization), model.getElements()),
        () -> assertEquals(List.of(first, second, third), model.getClassifiers()),
        () -> assertEquals(List.of(works, generalization), model.getRelationships()),
        () -> assertEquals(List.of(generalization), model.elementsOf(Generalization.class)),
        () -> assertEquals(List.of(works, generalization), model.relationshipsOf(second)),
        () -> assertEquals(List.of(works), model.relationshipsOf(first)),
        () -> assertEquals(List.of(third), model.generalsOf(second)),
        () -> assertEquals(List.of(), model.generalsOf(third)),
        () -> assertEquals(List.of(second), model.specificsOf(third)),
        () -> assertEquals(List.of(), model.specificsOf(second)));
  }

  /**
   * Removing an element that is not in the model removes nothing.
   */
  @Test
  @DisplayName("Model: removing an element absent from the model removes nothing")
  void testRemoveAbsent() {
    assertEquals(List.of(), model.remove(new UmlClass(model.nextId(), "Outside")));
  }

  /**
   * Removing a classifier removes the relations that join it first, and is notified.
   */
  @Test
  @DisplayName("Model: removing a classifier removes its relations")
  void testRemoveEntity() {
    final Binary works = model.add(new Binary(model.nextId(), AggregationKind.NONE, first, second));
    final Dependency uses = model.add(new Dependency(model.nextId(), second, third));
    final Generalization generalization = model.add(new Generalization(model.nextId(), third, first));
    final Nesting inner = model.add(new Nesting(model.nextId(), third, second));
    model.addListener(listener);
    final List<Element> removed = model.remove(first);
    assertAll(
        () -> assertEquals(List.of(works, generalization, first), removed),
        () -> assertEquals(List.of(second, third, uses, inner), model.getElements()),
        () -> assertNull(first.getModel()),
        () -> assertEquals(List.of(RecordingListener.REMOVED + works.getId(),
                                   RecordingListener.REMOVED + generalization.getId(),
                                   RecordingListener.REMOVED + first.getId()), listener.take()));
  }

  /**
   * Removing an association class removes its relations and its association, which leaves the model with it.
   */
  @Test
  @DisplayName("Model: removing an association class removes its relations and its association")
  void testRemoveAssociationClass() {
    final AssociationClass job = model.add(new AssociationClass(model.nextId(), "Job", first, second));
    final AssociationClass contract = model.add(new AssociationClass(model.nextId(), "Contract", second, third));
    final Dependency uses = model.add(new Dependency(model.nextId(), job, third));
    final Multi multi = model.add(new Multi(model.nextId(), List.of(first, second, third)));
    final List<Element> removed = model.remove(job);
    assertAll(
        () -> assertEquals(List.of(uses, job), removed),
        () -> assertNull(job.getAssociation().getModel()),
        () -> assertSame(model, contract.getAssociation().getModel()),
        () -> assertEquals(List.of(first, second, third, contract, multi), model.getElements()));
  }

  /**
   * Removing a classifier at an end of the association of an association class removes the association class.
   */
  @Test
  @DisplayName("Model: removing a classifier removes the association classes whose association it ends")
  void testRemoveEntityWithAssociationClass() {
    final AssociationClass job = model.add(new AssociationClass(model.nextId(), "Job", first, second));
    final Dependency uses = model.add(new Dependency(model.nextId(), job, first));
    final List<Element> removed = model.remove(first);
    assertAll(
        () -> assertEquals(List.of(uses, job, first), removed),
        () -> assertEquals(List.of(second, third), model.getElements()));
  }

  /**
   * Removing a classifier of an n-ary association removes the association if it would keep fewer than three ends,
   * and removes only the end otherwise.
   */
  @Test
  @DisplayName("Model: an n-ary association left with fewer than three classifiers is removed")
  void testRemoveEntityOfMulti() {
    final UmlClass fourth = model.add(new UmlClass(model.nextId(), "D"));
    final UmlClass fifth = model.add(new UmlClass(model.nextId(), "E"));
    final Multi small = model.add(new Multi(model.nextId(), List.of(first, second, third)));
    final Multi large = model.add(new Multi(model.nextId(), List.of(first, second, third, fourth)));
    final Multi unrelated = model.add(new Multi(model.nextId(), List.of(second, third, fourth)));
    final List<Element> removed = model.remove(first);
    final List<Element> removedFifth = model.remove(fifth);
    assertAll(
        () -> assertEquals(List.of(small, first), removed),
        () -> assertEquals(List.of(fifth), removedFifth),
        () -> assertEquals(List.of(second, third, fourth), large.getClassifiers()),
        () -> assertSame(model, large.getModel()),
        () -> assertSame(model, unrelated.getModel()));
  }

  /**
   * The search of the ancestors of a classifier visits each of them once, through a diamond of generalizations.
   */
  @Test
  @DisplayName("Model: the ancestors of a classifier are found through every generalization, each once")
  void testInherits() {
    final UmlClass root = model.add(new UmlClass(model.nextId(), "Root"));
    model.add(new Generalization(model.nextId(), first, second));
    model.add(new Generalization(model.nextId(), first, third));
    model.add(new Generalization(model.nextId(), second, root));
    model.add(new Generalization(model.nextId(), third, root));
    final UmlClass other = model.add(new UmlClass(model.nextId(), "Other"));
    assertAll(
        () -> assertTrue(model.inherits(first, root, null)),
        () -> assertFalse(model.inherits(first, other, null)),
        () -> assertFalse(model.inherits(root, first, null)));
  }

  /**
   * Alpha 2 feedback: a class becomes the association class of a binary association; it keeps its identifier, its
   * name, its abstraction and its members, and its relations are attached to it, at either end; the association, its
   * ends copied into the association class, leaves the model, its constraints moving to the association class.
   */
  @Test
  @DisplayName("Association class: a class attached to an association keeps its identifier, members and relations")
  void testAttach() {
    final Binary association = model.add(new Binary(model.nextId(), AggregationKind.NONE, first, second));
    final UmlClass fourth = model.add(new UmlClass(model.nextId(), "D"));
    final UmlClass fifth = model.add(new UmlClass(model.nextId(), "F"));
    third.setAbstract(true);
    third.addAttribute(new Property("size", new Type("int")));
    final Binary owned = model.add(new Binary(model.nextId(), AggregationKind.NONE, third, first));
    final Binary owner = model.add(new Binary(model.nextId(), AggregationKind.NONE, first, third));
    final Generalization child = model.add(new Generalization(model.nextId(), third, fourth));
    final Generalization parent = model.add(new Generalization(model.nextId(), fifth, third));
    final Nesting inner = model.add(new Nesting(model.nextId(), third, fourth));
    final Nesting outer = model.add(new Nesting(model.nextId(), fifth, third));
    final Dependency from = model.add(new Dependency(model.nextId(), third, fourth));
    final Dependency to = model.add(new Dependency(model.nextId(), fourth, third));
    association.getFirst().setName("employee");
    final Constraint constraint = model.add(new Constraint(model.nextId(), "xor", List.of(association, third)));
    model.addListener(listener);
    final AssociationClass attached = model.attach(third, association);
    assertAll(
        () -> assertEquals(third.getId(), attached.getId()),
        () -> assertSame(attached, model.find(third.getId()).orElseThrow()),
        () -> assertEquals(List.of(first, second), attached.getAssociation().getClassifiers()),
        () -> assertEquals("employee", attached.getAssociation().getFirst().getName()),
        () -> assertFalse(model.contains(association)),
        () -> assertNull(association.getModel()),
        () -> assertSame(model, attached.getAssociation().getModel()),
        () -> assertEquals(List.of(attached, attached), constraint.getConstrainedElements()),
        () -> assertEquals("C", attached.getName()),
        () -> assertTrue(attached.isAbstract()),
        () -> assertEquals("size", attached.getAttributes().getFirst().getName()),
        () -> assertNull(third.getModel()),
        () -> assertSame(model, attached.getModel()),
        () -> assertSame(attached, owned.getFirst().getEndType()),
        () -> assertSame(attached, owner.getSecond().getEndType()),
        () -> assertSame(first, owner.getFirst().getEndType()),
        () -> assertSame(attached, child.getSpecific()),
        () -> assertSame(attached, parent.getGeneral()),
        () -> assertSame(attached, inner.getNestedClassifier()),
        () -> assertSame(attached, outer.getNestingClassifier()),
        () -> assertSame(attached, from.getSource()),
        () -> assertSame(attached, to.getTarget()),
        () -> assertEquals(List.of(RecordingListener.CHANGED + attached.getId(),
                                   RecordingListener.REMOVED + association.getId()), listener.take()));
  }

  /**
   * Alpha 2 feedback: an association class is not attached a second time, a class is never an end of its own
   * association, and the elements are of the model; a refused attachment changes nothing.
   */
  @Test
  @DisplayName("Association class: one per association, never an end of its association, of the model")
  void testAttachRefused() {
    final AssociationClass existing = model.add(new AssociationClass(model.nextId(), "E", first, second));
    final Binary other = model.add(new Binary(model.nextId(), AggregationKind.NONE, existing, third));
    final Binary free = model.add(new Binary(model.nextId(), AggregationKind.NONE, second, third));
    final UmlClass outside = new UmlClass(model.nextId(), "Outside");
    final Binary away = new Binary(model.nextId(), AggregationKind.NONE, first, second);
    assertAll(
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

  /**
   * A model has an identifier among the models of its project, positive, and a name, possibly empty; renaming it is
   * reported to its listeners.
   */
  @Test
  @DisplayName("Model: a model has a positive identifier and a name")
  void testIdentity() {
    final UmlModel other = new UmlModel(2);
    final boolean[] reported = new boolean[1];
    other.addListener(new ModelListener() {

      /**
       * Records the change of the model.
       */
      @Override
      public void modelChanged() {
        reported[0] = true;
      }

    });
    other.setName("  Domain ");
    assertAll(
        () -> assertEquals(UmlModel.DEFAULT_ID, model.getId()),
        () -> assertEquals("", model.getName()),
        () -> assertEquals(2, other.getId()),
        () -> assertEquals("Domain", other.getName()),
        () -> assertTrue(reported[0]),
        () -> assertThrows(IllegalArgumentException.class, () -> new UmlModel(0)),
        () -> assertThrows(NullPointerException.class, () -> other.setName(null)));
  }

  /**
   * A model alone counts its own identifiers; in a project, it takes them from the project, and refuses an element
   * whose identifier the project uses already.
   */
  @Test
  @DisplayName("Model: the identifiers of the elements are unique in the project")
  void testIdentifiers() {
    final int alone = model.nextId();
    final int[] given = {LARGE_ID};
    model.useIdentifiers(new Identifiers() {

      /**
       * Gives the next identifier of the project.
       *
       * @return the identifier.
       */
      @Override
      public int next() {
        given[0]++;
        return given[0];
      }

      /**
       * Tells whether the project uses an identifier: only {@code LARGE_ID} here.
       *
       * @param id the identifier.
       *
       * @return {@code true} for {@code LARGE_ID}.
       */
      @Override
      public boolean isUsed(final int id) {
        return id == LARGE_ID;
      }

    });
    final UmlClass clashing = new UmlClass(LARGE_ID, "D");
    final ModelException used = assertThrows(ModelException.class, () -> model.add(clashing));
    assertAll(
        () -> assertEquals(third.getId() + 1, alone),
        () -> assertEquals(LARGE_ID + 1, model.nextId()),
        () -> assertEquals(ValidationError.DUPLICATE_ELEMENT, used.getError()),
        () -> assertEquals(third.getId(), model.maxId()),
        () -> assertEquals(0, new UmlModel().maxId()),
        () -> assertThrows(NullPointerException.class, () -> model.useIdentifiers(null)));
  }

}
