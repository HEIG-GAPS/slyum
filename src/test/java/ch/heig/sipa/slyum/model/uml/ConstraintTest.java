package ch.heig.sipa.slyum.model.uml;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Constraint}.
 */
final class ConstraintTest {

  /** The changes reported by {@link #testValues()}: the name, the specification and the elements. */
  private static final int CHANGES = 3;
  /** The model of the test. */
  private final UmlModel model = new UmlModel();
  /** A class of the model. */
  private final UmlClass account = model.add(new UmlClass(model.nextId(), "Account"));
  /** Another class of the model. */
  private final UmlClass person = model.add(new UmlClass(model.nextId(), "Person"));

  /**
   * A constraint has a specification, not blank, an optional name and the elements it constrains, of its model.
   */
  @Test
  @DisplayName("Constraint: a constraint has a specification and constrains elements of its model")
  void testValues() {
    final Constraint xor = model.add(new Constraint(model.nextId(), " xor ", List.of(account)));
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    xor.setName(" owner ");
    xor.setSpecification("or");
    xor.setConstrainedElements(List.of(account, person));
    final UmlClass outside = new UmlClass(model.nextId(), "Outside");
    final int id = model.nextId();
    final List<Element> none = List.of();
    final List<Element> unknown = List.of(outside);
    final Constraint elsewhere = new Constraint(id, "x", unknown);
    assertAll(
        () -> assertEquals("owner", xor.getName()),
        () -> assertEquals("or", xor.getSpecification()),
        () -> assertEquals(List.of(account, person), xor.getConstrainedElements()),
        () -> assertEquals(CHANGES, listener.take().size()),
        () -> assertEquals("", new Constraint(model.nextId(), "x", List.of()).getName()),
        () -> assertThrows(IllegalArgumentException.class, () -> new Constraint(id, " ", none)),
        () -> assertThrows(IllegalArgumentException.class, () -> xor.setSpecification("")),
        () -> assertThrows(NullPointerException.class, () -> xor.setName(null)),
        () -> assertEquals(ValidationError.UNKNOWN_ELEMENT, assertThrows(ModelException.class,
            () -> xor.setConstrainedElements(unknown)).getError()),
        () -> assertEquals(ValidationError.UNKNOWN_ELEMENT, assertThrows(ModelException.class,
            () -> model.add(elsewhere)).getError()));
  }

  /**
   * A constraint loses an element removed from the model, and is removed with its last one; it follows a class that
   * becomes an association class.
   */
  @Test
  @DisplayName("Constraint: a constraint is removed with the last element it constrains")
  void testRemove() {
    final Constraint both = model.add(new Constraint(model.nextId(), "xor", List.of(account, person)));
    final Constraint alone = model.add(new Constraint(model.nextId(), "single", List.of(account)));
    final UmlClass other = model.add(new UmlClass(model.nextId(), "Other"));
    final UmlClass third = model.add(new UmlClass(model.nextId(), "Third"));
    final Binary binary = model.add(new Binary(model.nextId(), AggregationKind.NONE, other, third));
    final AssociationClass attached = model.attach(person, binary);
    final List<Element> constrained = both.getConstrainedElements();
    final List<Element> removed = model.remove(account);
    assertAll(
        () -> assertEquals(List.of(account, attached), constrained),
        () -> assertTrue(removed.contains(alone)),
        () -> assertFalse(removed.contains(both)),
        () -> assertEquals(List.of(attached), both.getConstrainedElements()));
  }

}
