package ch.heig.sipa.slyum.model.uml;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests of {@link Nesting} and of the ownership of the nested classifiers by the model.
 */
final class NestingTest {

  /** The model of the test. */
  private final UmlModel model = new UmlModel();
  /** The enclosing class. */
  private final UmlClass outer = model.add(new UmlClass(model.nextId(), "Map"));
  /** The inner classifier. */
  private final Enumeration inner = model.add(new Enumeration(model.nextId(), "Kind"));
  /** Another class. */
  private final UmlClass entry = model.add(new UmlClass(model.nextId(), "Entry"));

  /**
   * A nesting goes from the nested classifier to the enclosing one and is named after both.
   */
  @Test
  @DisplayName("Nesting: the line goes from the nested classifier to the enclosing one")
  void testConstructor() {
    final Nesting relation = new Nesting(model.nextId(), inner, outer);
    final int id = model.nextId();
    assertAll(
        () -> assertSame(inner, relation.getNestedClassifier()),
        () -> assertSame(outer, relation.getNestingClassifier()),
        () -> assertSame(inner, relation.getSource()),
        () -> assertSame(outer, relation.getTarget()),
        () -> assertEquals("Kind - Map", relation.getName()),
        () -> assertThrows(NullPointerException.class, () -> new Nesting(id, null, outer)),
        () -> assertThrows(NullPointerException.class, () -> new Nesting(id, inner, null)));
  }

  /**
   * The nested and the enclosing classifiers are changed and the change notified.
   */
  @Test
  @DisplayName("Nesting: the nested and the enclosing classifiers are changed")
  void testSetters() {
    final Nesting relation = model.add(new Nesting(model.nextId(), inner, outer));
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    relation.setNestedClassifier(entry);
    relation.setNestingClassifier(outer);
    final String event = RecordingListener.changed(relation);
    assertAll(
        () -> assertSame(entry, relation.getNestedClassifier()),
        () -> assertSame(outer, relation.getNestingClassifier()),
        () -> assertEquals(List.of(event, event), listener.take()),
        () -> assertThrows(NullPointerException.class, () -> relation.setNestedClassifier(null)),
        () -> assertThrows(NullPointerException.class, () -> relation.setNestingClassifier(null)));
  }

  /**
   * A nesting of a model links only classifiers of the model; a rejected change leaves it unchanged.
   */
  @Test
  @DisplayName("Nesting: the classifiers of a nesting of a model are elements of the model")
  void testUnknownElement() {
    final Nesting relation = model.add(new Nesting(model.nextId(), inner, outer));
    final UmlClass outside = new UmlClass(model.nextId(), "Outside");
    final ModelException child = assertThrows(ModelException.class, () -> relation.setNestedClassifier(outside));
    final ModelException parent = assertThrows(ModelException.class, () -> relation.setNestingClassifier(outside));
    assertAll(
        () -> assertEquals(ValidationError.UNKNOWN_ELEMENT, child.getError()),
        () -> assertEquals(ValidationError.UNKNOWN_ELEMENT, parent.getError()),
        () -> assertSame(inner, relation.getNestedClassifier()),
        () -> assertSame(outer, relation.getNestingClassifier()));
  }

  /**
   * A nesting not yet added to a model may refer to any classifier: its rules are checked by the model.
   */
  @Test
  @DisplayName("Nesting: a nesting without model may refer to any classifier")
  void testWithoutModel() {
    final Nesting relation = new Nesting(model.nextId(), entry, outer);
    relation.setNestingClassifier(inner);
    assertSame(inner, relation.getNestingClassifier());
  }

  /**
   * Reversing a nesting exchanges the nested and the enclosing classifiers, under the same rules: an enumeration does
   * not enclose a classifier.
   */
  @Test
  @DisplayName("Nesting: reversing a nesting exchanges the classifiers, under the same rules")
  void testReverse() {
    final Nesting relation = model.add(new Nesting(model.nextId(), entry, outer));
    final Nesting kind = model.add(new Nesting(model.nextId(), inner, outer));
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    relation.reverse();
    final ModelException refused = assertThrows(ModelException.class, kind::reverse);
    assertAll(
        () -> assertSame(outer, relation.getNestedClassifier()),
        () -> assertSame(entry, relation.getNestingClassifier()),
        () -> assertEquals(List.of(RecordingListener.changed(relation)), listener.take()),
        () -> assertEquals(ValidationError.NESTING_OWNER, refused.getError()),
        () -> assertSame(inner, kind.getNestedClassifier()));
  }

  /**
   * A classifier is nested in a class or an interface, and in one only (UML 2.5.1, §9.2, {@code nestedClassifier});
   * the model gives the enclosing classifier and the nested ones.
   */
  @Test
  @DisplayName("Nesting: a classifier is nested in one class or interface only")
  void testOwner() {
    final Interface shown = model.add(new Interface(model.nextId(), "Shown"));
    final Nesting first = model.add(new Nesting(model.nextId(), inner, outer));
    model.add(new Nesting(model.nextId(), entry, shown));
    final Nesting secondOwner = new Nesting(model.nextId(), inner, entry);
    final Nesting inEnumeration = new Nesting(model.nextId(), outer, inner);
    final ModelException second = assertThrows(ModelException.class, () -> model.add(secondOwner));
    final ModelException enumeration = assertThrows(ModelException.class, () -> model.add(inEnumeration));
    final ModelException changed = assertThrows(ModelException.class, () -> first.setNestedClassifier(entry));
    assertAll(
        () -> assertEquals(ValidationError.NESTING_OWNER, second.getError()),
        () -> assertEquals(ValidationError.NESTING_OWNER, enumeration.getError()),
        () -> assertEquals(ValidationError.NESTING_OWNER, changed.getError()),
        () -> assertEquals(Optional.of(outer), model.nestingOf(inner)),
        () -> assertEquals(Optional.empty(), model.nestingOf(outer)),
        () -> assertEquals(List.of(inner), model.nestedOf(outer)),
        () -> assertEquals(List.of(entry), model.nestedOf(shown)),
        () -> assertDoesNotThrow(() -> first.setNestingClassifier(shown)));
  }

  /**
   * The ownership of the nested classifiers is a tree: a classifier is never nested in itself, directly or through
   * other classifiers.
   */
  @Test
  @DisplayName("Nesting: a classifier cannot be nested in itself, directly or through other classifiers")
  void testCycle() {
    final UmlClass book = model.add(new UmlClass(model.nextId(), "Book"));
    model.add(new Nesting(model.nextId(), entry, outer));
    final Nesting top = model.add(new Nesting(model.nextId(), outer, book));
    final Nesting inItself = new Nesting(model.nextId(), book, book);
    final ModelException itself = assertThrows(ModelException.class, () -> model.add(inItself));
    final ModelException through = assertThrows(ModelException.class, () -> top.setNestingClassifier(entry));
    assertAll(
        () -> assertEquals(ValidationError.NESTING_CYCLE, itself.getError()),
        () -> assertEquals(ValidationError.NESTING_CYCLE, through.getError()),
        () -> assertSame(book, top.getNestingClassifier()));
  }
}
