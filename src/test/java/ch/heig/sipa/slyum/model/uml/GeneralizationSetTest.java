package ch.heig.sipa.slyum.model.uml;

import java.util.List;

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
 * Tests of {@link GeneralizationSet}.
 */
final class GeneralizationSetTest {

  /** The changes reported by {@link #testValues()}: five values and a generalization added. */
  private static final int CHANGES = 6;
  /** The model of the test. */
  private final UmlModel model = new UmlModel();
  /** The general class. */
  private final UmlClass person = model.add(new UmlClass(model.nextId(), "Person"));
  /** A specific class. */
  private final UmlClass man = model.add(new UmlClass(model.nextId(), "Man"));
  /** Another specific class. */
  private final UmlClass woman = model.add(new UmlClass(model.nextId(), "Woman"));
  /** A generalization. */
  private final Generalization first = model.add(new Generalization(model.nextId(), man, person));
  /** Another generalization of the same general class. */
  private final Generalization second = model.add(new Generalization(model.nextId(), woman, person));

  /**
   * A set is incomplete and overlapping by default; its values change and are reported; its generalizations have the
   * same general classifier.
   */
  @Test
  @DisplayName("Generalization set: its generalizations have the same general classifier")
  void testValues() {
    final GeneralizationSet gender = model.add(new GeneralizationSet(model.nextId(), List.of(first)));
    final boolean[] defaults = {gender.isCovering(), gender.isDisjoint()};
    final UmlClass genderType = model.add(new UmlClass(model.nextId(), "Gender"));
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    gender.setName(" gender ");
    gender.setCovering(true);
    gender.setDisjoint(true);
    gender.setPowertype(genderType);
    gender.setGeneralizations(List.of(first, second));
    final Generalization other = model.add(new Generalization(model.nextId(), genderType, man));
    final List<Generalization> mixed = List.of(first, other);
    final List<Generalization> none = List.of();
    final int id = model.nextId();
    final UmlClass outside = new UmlClass(model.nextId(), "Outside");
    assertAll(
        () -> assertFalse(defaults[0]),
        () -> assertFalse(defaults[1]),
        () -> assertEquals("gender", gender.getName()),
        () -> assertTrue(gender.isCovering()),
        () -> assertTrue(gender.isDisjoint()),
        () -> assertSame(genderType, gender.getPowertype()),
        () -> assertEquals(List.of(first, second), gender.getGeneralizations()),
        () -> assertEquals(CHANGES, listener.take().size()),
        () -> assertEquals(ValidationError.GENERALIZATION_SET, assertThrows(ModelException.class,
            () -> gender.setGeneralizations(mixed)).getError()),
        () -> assertThrows(IllegalArgumentException.class, () -> new GeneralizationSet(id, none)),
        () -> assertThrows(NullPointerException.class, () -> gender.setName(null)),
        () -> assertEquals(ValidationError.UNKNOWN_ELEMENT, assertThrows(ModelException.class,
            () -> gender.setPowertype(outside)).getError()),
        () -> assertEquals(ValidationError.GENERALIZATION_SET, assertThrows(ModelException.class,
            () -> second.setGeneral(genderType)).getError()));
  }

  /**
   * A set loses a generalization removed, its powertype when it is removed, and is removed with its last
   * generalization; its powertype follows a class that becomes an association class.
   */
  @Test
  @DisplayName("Generalization set: a set is removed with its last generalization")
  void testRemove() {
    final UmlClass genderType = model.add(new UmlClass(model.nextId(), "Gender"));
    final GeneralizationSet gender = model.add(new GeneralizationSet(model.nextId(), List.of(first, second)));
    gender.setPowertype(genderType);
    final Binary binary = model.add(new Binary(model.nextId(), AggregationKind.NONE, man, woman));
    final AssociationClass attached = model.attach(genderType, binary);
    final UmlClass powertype = (UmlClass) gender.getPowertype();
    model.remove(attached);
    final Classifier afterRemoval = gender.getPowertype();
    model.remove(first);
    final boolean kept = model.contains(gender);
    model.remove(second);
    final GeneralizationSet alone = model.add(new GeneralizationSet(model.nextId(), List.of(
        model.add(new Generalization(model.nextId(), man, person)))));
    second.setGeneral(man);
    final List<Generalization> removed = List.of(second);
    assertAll(
        () -> assertSame(attached, powertype),
        () -> assertNull(afterRemoval),
        () -> assertTrue(kept),
        () -> assertFalse(model.contains(gender)),
        () -> assertTrue(model.contains(alone)),
        () -> assertEquals(ValidationError.UNKNOWN_ELEMENT, assertThrows(ModelException.class,
            () -> alone.setGeneralizations(removed)).getError()));
  }

  /**
   * A set added with its powertype refers to it; its powertype may be removed; a generalization of a set changed
   * towards the same general classifier, or alone in its set, is accepted; a class that becomes an association class
   * other than the powertype leaves it.
   */
  @Test
  @DisplayName("Generalization set: its powertype and its generalizations change within the rule")
  void testChanges() {
    final UmlClass genderType = model.add(new UmlClass(model.nextId(), "Gender"));
    final GeneralizationSet gender = new GeneralizationSet(model.nextId(), List.of(first, second));
    gender.setPowertype(genderType);
    model.add(gender);
    final UmlClass child = model.add(new UmlClass(model.nextId(), "Child"));
    final Generalization lone = model.add(new Generalization(model.nextId(), child, man));
    model.add(new GeneralizationSet(model.nextId(), List.of(lone)));
    first.setGeneral(person);
    lone.setGeneral(woman);
    model.attach(child, model.add(new Binary(model.nextId(), AggregationKind.NONE, man, woman)));
    final Classifier kept = gender.getPowertype();
    gender.setPowertype(null);
    assertAll(
        () -> assertSame(genderType, kept),
        () -> assertNull(gender.getPowertype()),
        () -> assertSame(woman, lone.getGeneral()));
  }

}
