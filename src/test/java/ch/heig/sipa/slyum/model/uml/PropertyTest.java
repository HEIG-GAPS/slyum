package ch.heig.sipa.slyum.model.uml;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Property}.
 */
final class PropertyTest {

  /** The type {@code int}. */
  private static final Type INT = new Type("int");
  /** The type {@code String}. */
  private static final Type STRING = new Type("String");
  /** The number of changes of the modifiers made by {@link #testModifiers()}. */
  private static final int MODIFIER_CHANGES = 9;

  /**
   * An attribute has a valid name and a type; it is private, of instance scope, variable and without default value.
   */
  @Test
  @DisplayName("Feature: a new attribute is private, of instance scope, with a valid name and a type")
  void testConstructor() {
    final Property property = new Property("count", INT);
    final ModelException exception = assertThrows(ModelException.class, () -> new Property("a b", INT));
    assertAll(
        () -> assertEquals("count", property.getName()),
        () -> assertEquals(INT, property.getType()),
        () -> assertEquals(Visibility.PRIVATE, property.getVisibility()),
        () -> assertFalse(property.isStatic()),
        () -> assertFalse(property.isReadOnly()),
        () -> assertEquals("", property.getDefaultValue()),
        () -> assertNull(property.getOwner()),
        () -> assertEquals(ValidationError.INVALID_NAME, exception.getError()),
        () -> assertThrows(NullPointerException.class, () -> new Property("count", null)));
  }

  /**
   * The setters change the attribute and reject invalid values.
   */
  @Test
  @DisplayName("Feature: the properties of an attribute are changed and checked")
  void testSetters() {
    final Property property = new Property("count", INT);
    property.setName("total");
    property.setType(STRING);
    property.setVisibility(Visibility.PUBLIC);
    property.setStatic(true);
    property.setReadOnly(true);
    property.setDefaultValue("\"none\"");
    assertAll(
        () -> assertEquals("total", property.getName()),
        () -> assertEquals(STRING, property.getType()),
        () -> assertEquals(Visibility.PUBLIC, property.getVisibility()),
        () -> assertTrue(property.isStatic()),
        () -> assertTrue(property.isReadOnly()),
        () -> assertEquals("\"none\"", property.getDefaultValue()),
        () -> assertThrows(ModelException.class, () -> property.setName("")),
        () -> assertThrows(NullPointerException.class, () -> property.setType(null)),
        () -> assertThrows(NullPointerException.class, () -> property.setVisibility(null)),
        () -> assertThrows(NullPointerException.class, () -> property.setDefaultValue(null)));
  }

  /**
   * Each change of an attribute owned by a classifier of a model is notified as a change of the classifier.
   */
  @Test
  @DisplayName("A change of an attribute is notified as a change of its classifier")
  void testChangeNotified() {
    final UmlModel library = new UmlModel();
    final RecordingListener listener = new RecordingListener();
    final UmlClass owner = library.add(new UmlClass(library.nextId(), "A"));
    final Property property = new Property("count", INT);
    owner.addAttribute(property);
    library.addListener(listener);
    listener.take();
    property.setName("total");
    property.setType(STRING);
    property.setVisibility(Visibility.PUBLIC);
    property.setStatic(true);
    property.setReadOnly(true);
    property.setDefaultValue("1");
    property.setText("x : int");
    final String event = RecordingListener.changed(owner);
    assertEquals(List.of(event, event, event, event, event, event, event), listener.take());
  }

  /**
   * The copy has the same properties, without owner.
   */
  @Test
  @DisplayName("The copy of an attribute has its properties and no owner")
  void testCopy() {
    final UmlClass owner = new UmlClass(1, "A");
    final Property property = new Property("count", INT);
    property.setVisibility(Visibility.PROTECTED);
    property.setStatic(true);
    property.setReadOnly(true);
    property.setDefaultValue("0");
    owner.addAttribute(property);
    final Property copy = property.copy();
    assertAll(
        () -> assertNotSame(property, copy),
        () -> assertNull(copy.getOwner()),
        () -> assertEquals("count", copy.getName()),
        () -> assertEquals(INT, copy.getType()),
        () -> assertEquals(Visibility.PROTECTED, copy.getVisibility()),
        () -> assertTrue(copy.isStatic()),
        () -> assertTrue(copy.isReadOnly()),
        () -> assertEquals("0", copy.getDefaultValue()));
  }

  /**
   * The text {@code visibility name : type} is parsed; the missing parts keep their value.
   */
  @Test
  @DisplayName("Feature: the text visibility name : type of an attribute is parsed")
  void testSetText() {
    final Property property = new Property("count", INT);
    property.setText(" + total : String ");
    assertAll(
        () -> assertEquals(Visibility.PUBLIC, property.getVisibility()),
        () -> assertEquals("total", property.getName()),
        () -> assertEquals(STRING, property.getType()));
    property.setText("size");
    assertAll(
        () -> assertEquals(Visibility.PUBLIC, property.getVisibility()),
        () -> assertEquals("size", property.getName()),
        () -> assertEquals(STRING, property.getType()));
    property.setText("#flag:boolean");
    assertAll(
        () -> assertEquals(Visibility.PROTECTED, property.getVisibility()),
        () -> assertEquals("flag", property.getName()),
        () -> assertEquals(new Type("boolean"), property.getType()));
  }

  /**
   * An invalid text is rejected and leaves the attribute unchanged.
   */
  @Test
  @DisplayName("Feature: an invalid text leaves the attribute unchanged")
  void testSetTextInvalid() {
    final Property property = new Property("count", INT);
    assertAll(
        () -> assertThrows(ModelException.class, () -> property.setText("   ")),
        () -> assertThrows(ModelException.class, () -> property.setText("+")),
        () -> assertThrows(ModelException.class, () -> property.setText("two words : int")),
        () -> assertThrows(ModelException.class, () -> property.setText("+ total :")),
        () -> assertThrows(ModelException.class, () -> property.setText("+ total : a b")),
        () -> assertEquals("count", property.getName()),
        () -> assertEquals(INT, property.getType()),
        () -> assertEquals(Visibility.PRIVATE, property.getVisibility()));
  }

  /**
   * The text of an attribute is {@code visibility name : type}, with {@code {readOnly}} for a constant (UML 2.5.1,
   * §9.5.4, decided by the maintainer on 2026-12-10); its text edited is its whole notation.
   */
  @Test
  @DisplayName("Attribute: an attribute is shown as visibility name : type, {readOnly} for a constant")
  void testToText() {
    final Property property = new Property("count", INT);
    assertEquals("- count : int", property.toText());
    assertEquals("- count", property.toTextWithoutType());
    property.setReadOnly(true);
    assertAll(
        () -> assertEquals("- count : int {readOnly}", property.toText()),
        () -> assertEquals("- count {readOnly}", property.toTextWithoutType()),
        () -> assertEquals("- count : int {readOnly}", property.toEditText()));
  }

  /**
   * The text of an attribute shows every part of §9.5.4: derived, multiplicity, default value and modifiers in the
   * order of the specification.
   */
  @Test
  @DisplayName("Attribute: [visibility] [/] name : type [multiplicity] = default {modifiers} is shown (§9.5.4)")
  void testToTextAll() {
    final Property property = new Property("books", new Type("Book"));
    property.setVisibility(Visibility.PUBLIC);
    property.setDerived(true);
    property.setMultiplicity(Multiplicity.ZERO_OR_MORE);
    property.setDefaultValue("none");
    property.setReadOnly(true);
    property.setDerivedUnion(true);
    property.setSubsetted(List.of("items"));
    property.setRedefined(List.of("stock"));
    property.setOrdered(true);
    property.setId(true);
    property.setConstraints(List.of("size() < 10"));
    assertAll(
        () -> assertEquals("+ /books : Book [0..*] = none {readOnly, union, subsets items, redefines stock, ordered,"
                           + " id, size() < 10}", property.toText()),
        () -> assertEquals("+ /books [0..*] = none {readOnly, union, subsets items, redefines stock, ordered, id,"
                           + " size() < 10}", property.toTextWithoutType()));
  }

  /**
   * The order and the uniqueness are shown only when they are not the default: unordered and unique (decided by the
   * maintainer on 2026-12-18).
   */
  @Test
  @DisplayName("Attribute: only ordered, nonunique or seq is shown, unordered and unique being the default")
  void testCollectionModifiers() {
    final Property property = new Property("items", INT);
    property.setMultiplicity(Multiplicity.ZERO_OR_MORE);
    assertEquals("- items : int [0..*]", property.toText());
    property.setOrdered(true);
    assertEquals("- items : int [0..*] {ordered}", property.toText());
    property.setUnique(false);
    assertEquals("- items : int [0..*] {seq}", property.toText());
    property.setOrdered(false);
    assertEquals("- items : int [0..*] {nonunique}", property.toText());
  }

  /**
   * The whole notation of §9.5.4 typed in the diagram is read.
   */
  @Test
  @DisplayName("Attribute: the text [visibility] [/] name : type [multiplicity] = default {modifiers} is parsed")
  void testSetTextAll() {
    final Property property = new Property("count", INT);
    property.setText("+ /books : Book [1..*] = none {readOnly, union, subsets items, redefines stock, ordered, id,"
                     + " size() < 10}");
    assertAll(
        () -> assertEquals(Visibility.PUBLIC, property.getVisibility()),
        () -> assertTrue(property.isDerived()),
        () -> assertEquals("books", property.getName()),
        () -> assertEquals(new Type("Book"), property.getType()),
        () -> assertEquals(Multiplicity.ONE_OR_MORE, property.getMultiplicity()),
        () -> assertEquals("none", property.getDefaultValue()),
        () -> assertTrue(property.isReadOnly()),
        () -> assertTrue(property.isDerivedUnion()),
        () -> assertEquals(List.of("items"), property.getSubsetted()),
        () -> assertEquals(List.of("stock"), property.getRedefined()),
        () -> assertTrue(property.isOrdered()),
        () -> assertTrue(property.isUnique()),
        () -> assertTrue(property.isId()),
        () -> assertEquals(List.of("size() < 10"), property.getConstraints()));
  }

  /**
   * The keywords of the order and the uniqueness are read, the last one winning.
   */
  @Test
  @DisplayName("Attribute: ordered, unordered, unique, nonunique, seq and sequence are read, the last one winning")
  void testSetTextCollection() {
    final Property property = new Property("items", INT);
    property.setText("items {seq}");
    assertAll(() -> assertTrue(property.isOrdered()), () -> assertFalse(property.isUnique()));
    property.setText("items {sequence, unordered, unique}");
    assertAll(() -> assertFalse(property.isOrdered()), () -> assertTrue(property.isUnique()));
    property.setText("items {ordered, nonunique}");
    assertAll(() -> assertTrue(property.isOrdered()), () -> assertFalse(property.isUnique()));
  }

  /**
   * The parts of the notation not typed take their default value, except the visibility and the type, kept as in
   * Slyum 5.x; the scope is not in the text.
   */
  @Test
  @DisplayName("Attribute: the parts not typed are reset, the visibility, the type and the scope kept")
  void testSetTextResets() {
    final Property property = new Property("count", INT);
    property.setText("# /count : int [*] = 1 {readOnly, nonunique, x > 0}");
    property.setStatic(true);
    property.setText("total");
    assertAll(
        () -> assertEquals(Visibility.PROTECTED, property.getVisibility()),
        () -> assertEquals(INT, property.getType()),
        () -> assertTrue(property.isStatic()),
        () -> assertFalse(property.isDerived()),
        () -> assertEquals(Multiplicity.ONE, property.getMultiplicity()),
        () -> assertEquals("", property.getDefaultValue()),
        () -> assertFalse(property.isReadOnly()),
        () -> assertTrue(property.isUnique()),
        () -> assertEquals(List.of(), property.getConstraints()));
  }

  /**
   * The text edited, typed again, gives the same attribute.
   */
  @Test
  @DisplayName("Attribute: the text edited, typed again, gives the same attribute")
  void testEditTextRoundTrip() {
    final Property property = new Property("count", INT);
    final String text = "~ /all : Item[] [2..5] = empty {union, subsets some, seq, id, ok}";
    property.setText(text);
    final Property again = new Property("other", STRING);
    again.setText(property.toEditText());
    assertAll(
        () -> assertEquals(text, property.toEditText()),
        () -> assertEquals(property.toText(), again.toText()));
  }

  /**
   * An invalid multiplicity, or a redefined or subsetted property without valid name, leaves the attribute unchanged.
   */
  @Test
  @DisplayName("Attribute: an invalid multiplicity or name of a redefined property leaves the attribute unchanged")
  void testSetTextInvalidModifiers() {
    final Property property = new Property("count", INT);
    assertAll(
        () -> assertThrows(ModelException.class, () -> property.setText("total : int [3..1]")),
        () -> assertThrows(ModelException.class, () -> property.setText("total : int {redefines}")),
        () -> assertThrows(ModelException.class, () -> property.setText("total : int {subsets a b}")),
        () -> assertEquals("- count : int", property.toText()));
  }


  /** A bound used by the tests. */
  private static final int FIVE = 5;

  /** The model of the test. */
  private final UmlModel model = new UmlModel();
  /** A class of the model. */
  private final UmlClass person = model.add(new UmlClass(model.nextId(), "Person"));
  /** Another class of the model. */
  private final UmlClass company = model.add(new UmlClass(model.nextId(), "Company"));

  /**
   * A new end has a classifier, no name, a private visibility and the multiplicity 1.
   */
  @Test
  @DisplayName("Association: a new end has no name, is private and of multiplicity 1")
  void testEndConstructor() {
    final Property role = new Property(person);
    assertAll(
        () -> assertNull(role.getAssociation()),
        () -> assertSame(person, role.getEndType()),
        () -> assertEquals("", role.getName()),
        () -> assertEquals(Visibility.PRIVATE, role.getVisibility()),
        () -> assertEquals(Multiplicity.ONE, role.getMultiplicity()),
        () -> assertThrows(NullPointerException.class, () -> new Property(null)));
  }

  /**
   * The name of an end is empty or valid.
   */
  @Test
  @DisplayName("Association: the role name of an end is empty or a valid name")
  void testEndName() {
    final Property role = new Property(person);
    role.setName("employee");
    final String named = role.getName();
    final ModelException exception = assertThrows(ModelException.class, () -> role.setName("an employee"));
    role.setName("");
    assertAll(
        () -> assertEquals("employee", named),
        () -> assertEquals(ValidationError.INVALID_NAME, exception.getError()),
        () -> assertEquals("", role.getName()));
  }

  /**
   * The setters change the end and reject {@code null}.
   */
  @Test
  @DisplayName("Association: the classifier, visibility and multiplicity of an end are changed")
  void testEndSetters() {
    final Property role = new Property(person);
    final Multiplicity many = new Multiplicity(1, FIVE);
    role.setEndType(company);
    role.setVisibility(Visibility.PUBLIC);
    role.setMultiplicity(many);
    assertAll(
        () -> assertSame(company, role.getEndType()),
        () -> assertEquals(Visibility.PUBLIC, role.getVisibility()),
        () -> assertEquals(many, role.getMultiplicity()),
        () -> assertThrows(NullPointerException.class, () -> role.setEndType(null)),
        () -> assertThrows(NullPointerException.class, () -> role.setVisibility(null)),
        () -> assertThrows(NullPointerException.class, () -> role.setMultiplicity(null)));
  }

  /**
   * The text of an end is its visibility and its name, or nothing without name.
   */
  @Test
  @DisplayName("Association: an end is shown as visibility name, nothing without name")
  void testEndToText() {
    final Property role = new Property(person);
    final String unnamed = role.toEndText();
    role.setName("employee");
    assertAll(
        () -> assertEquals("", unnamed),
        () -> assertEquals("-employee", role.toEndText()));
  }

  /**
   * A change of an end of an association of a model is notified as a change of the association; an end without
   * association notifies nobody.
   */
  @Test
  @DisplayName("A change of an end is notified as a change of its association")
  void testEndChangeNotified() {
    final Binary works = model.add(new Binary(model.nextId(), AggregationKind.NONE, person, company));
    final RecordingListener listener = new RecordingListener();
    model.addListener(listener);
    final Property role = works.getFirst();
    role.setName("employee");
    role.setEndType(person);
    role.setVisibility(Visibility.PUBLIC);
    role.setMultiplicity(Multiplicity.OPTIONAL);
    final String event = RecordingListener.changed(works);
    assertAll(
        () -> assertEquals(List.of(event, event, event, event), listener.take()),
        () -> assertDoesNotThrow(() -> new Property(person).setName("alone")));
  }

  /**
   * The classifier of an end of an association of a model is an element of the model; a rejected change leaves the
   * end unchanged.
   */
  @Test
  @DisplayName("Association: the classifier of an end of an association of a model is an element of the model")
  void testEndUnknownElement() {
    final Binary works = model.add(new Binary(model.nextId(), AggregationKind.NONE, person, company));
    final UmlClass outside = new UmlClass(model.nextId(), "Outside");
    final Property first = works.getFirst();
    final ModelException exception = assertThrows(ModelException.class, () -> first.setEndType(outside));
    assertAll(
        () -> assertEquals(ValidationError.UNKNOWN_ELEMENT, exception.getError()),
        () -> assertSame(person, works.getFirst().getEndType()));
  }

  /**
   * An end of an association not yet added to a model may take any classifier.
   */
  @Test
  @DisplayName("Association: an end of an association without model may take any classifier")
  void testEndWithoutModel() {
    final Binary works = new Binary(model.nextId(), AggregationKind.NONE, person, company);
    final UmlClass outside = new UmlClass(model.nextId(), "Outside");
    works.getFirst().setEndType(outside);
    assertSame(outside, works.getFirst().getEndType());
  }

  /**
   * An n-ary association joins distinct classifiers: an end cannot take the classifier of another end; it may keep
   * its own.
   */
  @Test
  @DisplayName("Association: an end of an n-ary association cannot take the classifier of another end")
  void testEndDistinctEndsOfMulti() {
    final UmlClass shop = model.add(new UmlClass(model.nextId(), "Shop"));
    final Multi multi = model.add(new Multi(model.nextId(), List.of(person, company, shop)));
    final Property first = multi.getMemberEnds().getFirst();
    final ModelException exception = assertThrows(ModelException.class, () -> first.setEndType(company));
    first.setEndType(person);
    assertAll(
        () -> assertEquals(ValidationError.DUPLICATE_ELEMENT, exception.getError()),
        () -> assertSame(person, first.getEndType()));
  }

  /**
   * The modifiers of a property (UML 2.5.1, §9.5.4) are held by the model, each change reported to its classifier;
   * the values are unique by default and nothing else is set.
   */
  @Test
  @DisplayName("Property: the modifiers of UML 2.5.1 are held, unique by default")
  void testModifiers() {
    final UmlModel library = new UmlModel();
    final RecordingListener listener = new RecordingListener();
    library.addListener(listener);
    final UmlClass owner = library.add(new UmlClass(library.nextId(), "Library"));
    final Property books = new Property("books", STRING);
    owner.addAttribute(books);
    final boolean[] defaults = {books.isDerived(), books.isDerivedUnion(), books.isOrdered(), books.isUnique(),
                                books.isId()};
    listener.take();
    books.setMultiplicity(Multiplicity.ZERO_OR_MORE);
    books.setDerived(true);
    books.setDerivedUnion(true);
    books.setOrdered(true);
    books.setUnique(false);
    books.setId(true);
    books.setRedefined(List.of("items"));
    books.setSubsetted(List.of("all", "owned"));
    books.setConstraints(List.of("  size < 100 "));
    final Property copy = books.copy();
    final List<String> spaced = List.of("two words");
    final List<String> blank = List.of(" ");
    assertAll(
        () -> assertEquals("[false, false, false, true, false]", Arrays.toString(defaults)),
        () -> assertEquals(List.of(), new Property("other", STRING).getRedefined()),
        () -> assertEquals(Multiplicity.ZERO_OR_MORE, copy.getMultiplicity()),
        () -> assertTrue(copy.isDerived()),
        () -> assertTrue(copy.isDerivedUnion()),
        () -> assertTrue(copy.isOrdered()),
        () -> assertFalse(copy.isUnique()),
        () -> assertTrue(copy.isId()),
        () -> assertEquals(List.of("items"), copy.getRedefined()),
        () -> assertEquals(List.of("all", "owned"), copy.getSubsetted()),
        () -> assertEquals(List.of("size < 100"), copy.getConstraints()),
        () -> assertEquals(List.of(), new Property("other", STRING).getConstraints()),
        () -> assertEquals(List.of(), new Property("other", STRING).getSubsetted()),
        () -> assertEquals(MODIFIER_CHANGES, listener.take().size()),
        () -> assertThrows(ModelException.class, () -> books.setRedefined(spaced)),
        () -> assertThrows(IllegalArgumentException.class, () -> books.setConstraints(blank)));
  }

  /**
   * An attribute has a type written and no classifier at an end; an association end is typed by its classifier, may
   * have no name, and its copy is an end of the same classifier, without association.
   */
  @Test
  @DisplayName("Property: an attribute is typed by a text, an association end by its classifier")
  void testAttributeOrEnd() {
    final UmlClass book = new UmlClass(1, "Book");
    final Property attribute = new Property("title", STRING);
    final Property end = new Property(book);
    end.setName("works");
    end.setMultiplicity(Multiplicity.ONE_OR_MORE);
    final Property copy = end.copy();
    assertAll(
        () -> assertFalse(attribute.isEnd()),
        () -> assertNull(attribute.getEndType()),
        () -> assertTrue(end.isEnd()),
        () -> assertNull(end.getType()),
        () -> assertTrue(copy.isEnd()),
        () -> assertSame(book, copy.getEndType()),
        () -> assertNull(copy.getAssociation()),
        () -> assertEquals("works", copy.getName()),
        () -> assertEquals(Multiplicity.ONE_OR_MORE, copy.getMultiplicity()),
        () -> assertThrows(IllegalStateException.class, () -> attribute.setEndType(book)),
        () -> assertThrows(IllegalStateException.class, () -> end.setType(STRING)),
        () -> assertThrows(ModelException.class, () -> attribute.setName("")));
  }

  /**
   * An attribute or an end is not an aggregation and is navigable by default; both values are copied, an attribute
   * having no other end.
   */
  @Test
  @DisplayName("Property: a property is not an aggregation and is navigable by default")
  void testAggregationDefaults() {
    final Property attribute = new Property("wheels", STRING);
    final boolean navigable = attribute.isNavigable();
    attribute.setAggregation(AggregationKind.COMPOSITION);
    attribute.setNavigable(false);
    final Property copy = attribute.copy();
    assertAll(
        () -> assertTrue(navigable),
        () -> assertEquals(AggregationKind.NONE, new Property("other", STRING).getAggregation()),
        () -> assertEquals(AggregationKind.COMPOSITION, copy.getAggregation()),
        () -> assertFalse(copy.isNavigable()),
        () -> assertNull(attribute.opposite()));
  }

  /**
   * An association end may have qualifiers, attributes of no classifier, copied with it.
   */
  @Test
  @DisplayName("Property: the qualifiers of an end are attributes of no classifier")
  void testQualifiers() {
    final UmlClass bank = new UmlClass(1, "Bank");
    final Property end = new Property(bank);
    end.setQualifiers(List.of(new Property("number", INT)));
    final Property owned = new Property("owned", INT);
    bank.addAttribute(owned);
    final Property copy = end.copy();
    final List<Property> anEnd = List.of(new Property(bank));
    final List<Property> anAttribute = List.of(owned);
    assertAll(
        () -> assertEquals("number", copy.getQualifiers().getFirst().getName()),
        () -> assertTrue(new Property("x", INT).getQualifiers().isEmpty()),
        () -> assertThrows(IllegalArgumentException.class, () -> end.setQualifiers(anEnd)),
        () -> assertThrows(IllegalArgumentException.class, () -> end.setQualifiers(anAttribute)));
  }

}
