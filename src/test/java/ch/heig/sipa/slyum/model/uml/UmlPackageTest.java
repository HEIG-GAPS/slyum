package ch.heig.sipa.slyum.model.uml;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link UmlPackage} and of the namespace of the elements ({@link Element#getNamespace()}).
 */
final class UmlPackageTest {

  /**
   * A package has a valid name, which can change.
   */
  @Test
  @DisplayName("Package: a package has a valid name")
  void testName() {
    final UmlPackage library = new UmlPackage(1, "library");
    library.setName("lending");
    assertAll(
        () -> assertEquals("lending", library.getName()),
        () -> assertThrows(ModelException.class, () -> library.setName("two words")),
        () -> assertThrows(ModelException.class, () -> new UmlPackage(2, "")));
  }

  /**
   * An element belongs to the model or to a package of the model; a change of namespace is reported to the listeners.
   */
  @Test
  @DisplayName("Package: an element is owned by the model or by one of its packages")
  void testNamespace() {
    final UmlModel model = new UmlModel();
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    final UmlPackage library = model.add(new UmlPackage(model.nextId(), "library"));
    final UmlClass book = model.add(new UmlClass(model.nextId(), "Book"));
    final UmlClass reader = new UmlClass(model.nextId(), "Reader");
    reader.setNamespace(library);
    model.add(reader);
    listener.take();
    book.setNamespace(library);
    final List<String> events = listener.take();
    final List<Element> owned = model.ownedElements(library);
    final List<Element> roots = model.ownedElements(null);
    book.setNamespace(null);
    assertAll(
        () -> assertEquals(List.of(book, reader), owned),
        () -> assertEquals(List.of(library), roots),
        () -> assertNull(book.getNamespace()),
        () -> assertSame(library, reader.getNamespace()),
        () -> assertEquals(List.of(RecordingListener.changed(book)), events));
  }

  /**
   * A package of another model is refused as namespace, by the setter and when the element is added.
   */
  @Test
  @DisplayName("Package: the namespace of an element is a package of its model")
  void testUnknownNamespace() {
    final UmlModel model = new UmlModel();
    final UmlPackage other = new UmlPackage(model.nextId(), "other");
    final UmlClass book = model.add(new UmlClass(model.nextId(), "Book"));
    final UmlClass reader = new UmlClass(model.nextId(), "Reader");
    reader.setNamespace(other);
    final ModelException set = assertThrows(ModelException.class, () -> book.setNamespace(other));
    final ModelException added = assertThrows(ModelException.class, () -> model.add(reader));
    assertAll(
        () -> assertEquals(ValidationError.UNKNOWN_ELEMENT, set.getError()),
        () -> assertEquals(ValidationError.UNKNOWN_ELEMENT, added.getError()),
        () -> assertNull(book.getNamespace()));
  }

  /**
   * The ownership of the elements is a tree: a package never owns itself, directly or through other packages.
   */
  @Test
  @DisplayName("Package: a package cannot contain itself, directly or through other packages")
  void testCycle() {
    final UmlModel model = new UmlModel();
    final UmlPackage outer = model.add(new UmlPackage(model.nextId(), "outer"));
    final UmlPackage inner = model.add(new UmlPackage(model.nextId(), "inner"));
    inner.setNamespace(outer);
    final ModelException itself = assertThrows(ModelException.class, () -> outer.setNamespace(outer));
    final ModelException through = assertThrows(ModelException.class, () -> outer.setNamespace(inner));
    assertAll(
        () -> assertEquals(ValidationError.PACKAGE_CYCLE, itself.getError()),
        () -> assertEquals(ValidationError.PACKAGE_CYCLE, through.getError()),
        () -> assertNull(outer.getNamespace()),
        () -> assertTrue(inner.isWithin(outer)),
        () -> assertFalse(outer.isWithin(inner)));
  }

  /**
   * Removing a package removes the elements it owns, the packages within it and their elements.
   */
  @Test
  @DisplayName("Package: removing a package removes the elements it owns")
  void testRemove() {
    final UmlModel model = new UmlModel();
    final UmlPackage outer = model.add(new UmlPackage(model.nextId(), "outer"));
    final UmlPackage inner = new UmlPackage(model.nextId(), "inner");
    inner.setNamespace(outer);
    model.add(inner);
    final UmlClass book = new UmlClass(model.nextId(), "Book");
    book.setNamespace(inner);
    model.add(book);
    final UmlClass kept = model.add(new UmlClass(model.nextId(), "Reader"));
    final List<Element> removed = model.remove(outer);
    assertAll(
        () -> assertEquals(List.of(book, inner, outer), removed),
        () -> assertEquals(List.of(kept), model.getElements()));
  }

}
