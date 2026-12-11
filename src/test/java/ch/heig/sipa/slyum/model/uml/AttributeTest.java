package ch.heig.sipa.slyum.model.uml;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Attribute}.
 */
final class AttributeTest {

  /** The type {@code int}. */
  private static final Type INT = new Type("int");
  /** The type {@code String}. */
  private static final Type STRING = new Type("String");

  /**
   * An attribute has a valid name and a type; it is private, of instance scope, variable and without default value.
   */
  @Test
  @DisplayName("Feature: a new attribute is private, of instance scope, with a valid name and a type")
  void testConstructor() {
    final Attribute attribute = new Attribute("count", INT);
    final ModelException exception = assertThrows(ModelException.class, () -> new Attribute("a b", INT));
    assertAll(
        () -> assertEquals("count", attribute.getName()),
        () -> assertEquals(INT, attribute.getType()),
        () -> assertEquals(Visibility.PRIVATE, attribute.getVisibility()),
        () -> assertFalse(attribute.isStatic()),
        () -> assertFalse(attribute.isConstant()),
        () -> assertEquals("", attribute.getDefaultValue()),
        () -> assertNull(attribute.getOwner()),
        () -> assertEquals(ValidationError.INVALID_NAME, exception.getError()),
        () -> assertThrows(NullPointerException.class, () -> new Attribute("count", null)));
  }

  /**
   * The setters change the attribute and reject invalid values.
   */
  @Test
  @DisplayName("Feature: the properties of an attribute are changed and checked")
  void testSetters() {
    final Attribute attribute = new Attribute("count", INT);
    attribute.setName("total");
    attribute.setType(STRING);
    attribute.setVisibility(Visibility.PUBLIC);
    attribute.setStatic(true);
    attribute.setConstant(true);
    attribute.setDefaultValue("\"none\"");
    assertAll(
        () -> assertEquals("total", attribute.getName()),
        () -> assertEquals(STRING, attribute.getType()),
        () -> assertEquals(Visibility.PUBLIC, attribute.getVisibility()),
        () -> assertTrue(attribute.isStatic()),
        () -> assertTrue(attribute.isConstant()),
        () -> assertEquals("\"none\"", attribute.getDefaultValue()),
        () -> assertThrows(ModelException.class, () -> attribute.setName("")),
        () -> assertThrows(NullPointerException.class, () -> attribute.setType(null)),
        () -> assertThrows(NullPointerException.class, () -> attribute.setVisibility(null)),
        () -> assertThrows(NullPointerException.class, () -> attribute.setDefaultValue(null)));
  }

  /**
   * Each change of an attribute owned by a classifier of a model is notified as a change of the classifier.
   */
  @Test
  @DisplayName("A change of an attribute is notified as a change of its classifier")
  void testChangeNotified() {
    final ClassModel model = new ClassModel();
    final RecordingListener listener = new RecordingListener();
    final ClassEntity owner = model.add(new ClassEntity(model.nextId(), "A"));
    final Attribute attribute = new Attribute("count", INT);
    owner.addAttribute(attribute);
    model.addListener(listener);
    listener.take();
    attribute.setName("total");
    attribute.setType(STRING);
    attribute.setVisibility(Visibility.PUBLIC);
    attribute.setStatic(true);
    attribute.setConstant(true);
    attribute.setDefaultValue("1");
    attribute.setText("x : int");
    final String event = RecordingListener.changed(owner);
    assertEquals(List.of(event, event, event, event, event, event, event), listener.take());
  }

  /**
   * The copy has the same properties, without owner.
   */
  @Test
  @DisplayName("The copy of an attribute has its properties and no owner")
  void testCopy() {
    final ClassEntity owner = new ClassEntity(1, "A");
    final Attribute attribute = new Attribute("count", INT);
    attribute.setVisibility(Visibility.PROTECTED);
    attribute.setStatic(true);
    attribute.setConstant(true);
    attribute.setDefaultValue("0");
    owner.addAttribute(attribute);
    final Attribute copy = attribute.copy();
    assertAll(
        () -> assertNotSame(attribute, copy),
        () -> assertNull(copy.getOwner()),
        () -> assertEquals("count", copy.getName()),
        () -> assertEquals(INT, copy.getType()),
        () -> assertEquals(Visibility.PROTECTED, copy.getVisibility()),
        () -> assertTrue(copy.isStatic()),
        () -> assertTrue(copy.isConstant()),
        () -> assertEquals("0", copy.getDefaultValue()));
  }

  /**
   * The text {@code visibility name : type} is parsed; the missing parts keep their value.
   */
  @Test
  @DisplayName("Feature: the text visibility name : type of an attribute is parsed")
  void testSetText() {
    final Attribute attribute = new Attribute("count", INT);
    attribute.setText(" + total : String ");
    assertAll(
        () -> assertEquals(Visibility.PUBLIC, attribute.getVisibility()),
        () -> assertEquals("total", attribute.getName()),
        () -> assertEquals(STRING, attribute.getType()));
    attribute.setText("size");
    assertAll(
        () -> assertEquals(Visibility.PUBLIC, attribute.getVisibility()),
        () -> assertEquals("size", attribute.getName()),
        () -> assertEquals(STRING, attribute.getType()));
    attribute.setText("#flag:boolean");
    assertAll(
        () -> assertEquals(Visibility.PROTECTED, attribute.getVisibility()),
        () -> assertEquals("flag", attribute.getName()),
        () -> assertEquals(new Type("boolean"), attribute.getType()));
  }

  /**
   * An invalid text is rejected and leaves the attribute unchanged.
   */
  @Test
  @DisplayName("Feature: an invalid text leaves the attribute unchanged")
  void testSetTextInvalid() {
    final Attribute attribute = new Attribute("count", INT);
    assertAll(
        () -> assertThrows(ModelException.class, () -> attribute.setText("   ")),
        () -> assertThrows(ModelException.class, () -> attribute.setText("+")),
        () -> assertThrows(ModelException.class, () -> attribute.setText("two words : int")),
        () -> assertThrows(ModelException.class, () -> attribute.setText("+ total :")),
        () -> assertThrows(ModelException.class, () -> attribute.setText("+ total : a b")),
        () -> assertEquals("count", attribute.getName()),
        () -> assertEquals(INT, attribute.getType()),
        () -> assertEquals(Visibility.PRIVATE, attribute.getVisibility()));
  }

  /**
   * The text of an attribute is {@code visibility name : type}, with {@code {readOnly}} for a constant (UML 2.5.1,
   * §9.5.4, decided by the maintainer on 2026-12-10); its text edited has no property.
   */
  @Test
  @DisplayName("Attribute: an attribute is shown as visibility name : type, {readOnly} for a constant")
  void testToText() {
    final Attribute attribute = new Attribute("count", INT);
    assertEquals("- count : int", attribute.toText());
    assertEquals("- count", attribute.toTextWithoutType());
    attribute.setConstant(true);
    assertAll(
        () -> assertEquals("- count : int {readOnly}", attribute.toText()),
        () -> assertEquals("- count {readOnly}", attribute.toTextWithoutType()),
        () -> assertEquals("- count : int", attribute.toEditText()));
  }

}
