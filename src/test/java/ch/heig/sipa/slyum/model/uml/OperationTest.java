package ch.heig.sipa.slyum.model.uml;

import java.util.ArrayList;
import java.util.Arrays;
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
 * Tests of {@link Operation}.
 */
final class OperationTest {

  /** The type {@code int}. */
  private static final Type INT = new Type("int");
  /** The type {@code String}. */
  private static final Type STRING = new Type("String");
  /** A parameter {@code a : int}. */
  private static final Parameter A = new Parameter("a", INT);
  /** A parameter {@code b : String}. */
  private static final Parameter B = new Parameter("b", STRING);

  /**
   * An operation has a valid name, a return type and a visibility; it is of instance scope, concrete, without
   * parameter.
   */
  @Test
  @DisplayName("Feature: a new operation has a valid name, a return type and a visibility")
  void testConstructor() {
    final Operation operation = new Operation("run", INT, Visibility.PUBLIC);
    final ModelException exception =
        assertThrows(ModelException.class, () -> new Operation("a b", INT, Visibility.PUBLIC));
    assertAll(
        () -> assertFalse(operation.isConstructor()),
        () -> assertEquals("run", operation.getName()),
        () -> assertEquals(INT, operation.getReturnType()),
        () -> assertEquals(Visibility.PUBLIC, operation.getVisibility()),
        () -> assertFalse(operation.isStatic()),
        () -> assertFalse(operation.isAbstract()),
        () -> assertEquals(List.of(), operation.getParameters()),
        () -> assertEquals(ParametersView.DEFAULT, operation.getParametersView()),
        () -> assertEquals(ValidationError.INVALID_NAME, exception.getError()),
        () -> assertThrows(NullPointerException.class, () -> new Operation("run", null, Visibility.PUBLIC)),
        () -> assertThrows(NullPointerException.class, () -> new Operation("run", INT, null)));
  }

  /**
   * A constructor returns nothing, and its return type, its scope and its abstraction cannot change.
   */
  @Test
  @DisplayName("Feature: a constructor has no return type, is never static nor abstract")
  void testConstructorMethod() {
    final Operation constructor = Operation.constructor("Person", Visibility.PROTECTED);
    constructor.setReturnType(INT);
    constructor.setStatic(true);
    constructor.setAbstract(true);
    constructor.forceAbstract(true);
    assertAll(
        () -> assertTrue(constructor.isConstructor()),
        () -> assertEquals(Type.VOID, constructor.getReturnType()),
        () -> assertEquals(Visibility.PROTECTED, constructor.getVisibility()),
        () -> assertFalse(constructor.isStatic()),
        () -> assertFalse(constructor.isAbstract()),
        () -> assertThrows(NullPointerException.class, () -> constructor.setReturnType(null)));
  }

  /**
   * The setters change the operation and reject invalid values.
   */
  @Test
  @DisplayName("Feature: the properties of an operation are changed and checked")
  void testSetters() {
    final Operation operation = new Operation("run", INT, Visibility.PUBLIC);
    final List<Parameter> parameters = new ArrayList<>(List.of(A, B));
    operation.setName("go");
    operation.setReturnType(STRING);
    operation.setVisibility(Visibility.PACKAGE);
    operation.setStatic(true);
    operation.setAbstract(true);
    operation.setParameters(parameters);
    parameters.clear();
    operation.setParametersView(ParametersView.NAME);
    final List<Parameter> copied = operation.getParameters();
    assertAll(
        () -> assertEquals("go", operation.getName()),
        () -> assertEquals(STRING, operation.getReturnType()),
        () -> assertEquals(Visibility.PACKAGE, operation.getVisibility()),
        () -> assertTrue(operation.isStatic()),
        () -> assertTrue(operation.isAbstract()),
        () -> assertEquals(List.of(A, B), copied),
        () -> assertEquals(ParametersView.NAME, operation.getParametersView()),
        () -> assertThrows(ModelException.class, () -> operation.setName("")),
        () -> assertThrows(NullPointerException.class, () -> operation.setReturnType(null)),
        () -> assertThrows(NullPointerException.class, () -> operation.setVisibility(null)),
        () -> assertThrows(NullPointerException.class, () -> operation.setParametersView(null)),
        () -> assertThrows(UnsupportedOperationException.class, copied::clear));
  }

  /**
   * An abstract operation cannot belong to a concrete class; it can belong to an abstract class.
   */
  @Test
  @DisplayName("Feature: an abstract operation cannot be set in a concrete class")
  void testAbstractInConcreteClass() {
    final UmlClass concrete = new UmlClass(1, "A");
    final UmlClass abstractClass = new UmlClass(2, "B");
    abstractClass.setAbstract(true);
    final Operation inConcrete = new Operation("run", INT, Visibility.PUBLIC);
    final Operation inAbstract = new Operation("run", INT, Visibility.PUBLIC);
    concrete.addOperation(inConcrete);
    abstractClass.addOperation(inAbstract);
    final ModelException exception = assertThrows(ModelException.class, () -> inConcrete.setAbstract(true));
    inAbstract.setAbstract(true);
    inConcrete.setAbstract(false);
    assertAll(
        () -> assertEquals(ValidationError.ABSTRACT_METHOD_IN_CONCRETE_CLASS, exception.getError()),
        () -> assertFalse(inConcrete.isAbstract()),
        () -> assertTrue(inAbstract.isAbstract()));
  }

  /**
   * Each change of an operation owned by a classifier of a model is notified as a change of the classifier.
   */
  @Test
  @DisplayName("A change of an operation is notified as a change of its classifier")
  void testChangeNotified() {
    final UmlModel model = new UmlModel();
    final RecordingListener listener = new RecordingListener();
    final UmlClass owner = model.add(new UmlClass(model.nextId(), "A"));
    owner.setAbstract(true);
    final Operation operation = new Operation("run", INT, Visibility.PUBLIC);
    owner.addOperation(operation);
    model.addListener(listener);
    operation.setName("go");
    operation.setReturnType(STRING);
    operation.setVisibility(Visibility.PRIVATE);
    operation.setStatic(true);
    operation.setAbstract(true);
    operation.setParameters(List.of(A));
    operation.setParametersView(ParametersView.TYPE);
    operation.setText("go()");
    final String event = RecordingListener.changed(owner);
    assertEquals(List.of(event, event, event, event, event, event, event, event), listener.take());
  }

  /**
   * The copy has the same properties, without owner.
   */
  @Test
  @DisplayName("The copy of an operation has its properties and no owner")
  void testCopy() {
    final Operation operation = new Operation("run", INT, Visibility.PROTECTED);
    operation.setStatic(true);
    operation.setAbstract(true);
    operation.setParameters(List.of(A, B));
    operation.setParametersView(ParametersView.TYPE);
    final UmlClass owner = new UmlClass(1, "A");
    owner.setAbstract(true);
    owner.addOperation(operation);
    final Operation copy = operation.copy();
    final Operation constructorCopy = Operation.constructor("A", Visibility.PUBLIC).copy();
    assertAll(
        () -> assertNotSame(operation, copy),
        () -> assertNull(copy.getOwner()),
        () -> assertEquals("run", copy.getName()),
        () -> assertEquals(INT, copy.getReturnType()),
        () -> assertEquals(Visibility.PROTECTED, copy.getVisibility()),
        () -> assertTrue(copy.isStatic()),
        () -> assertTrue(copy.isAbstract()),
        () -> assertFalse(copy.isConstructor()),
        () -> assertEquals(List.of(A, B), copy.getParameters()),
        () -> assertEquals(ParametersView.TYPE, copy.getParametersView()),
        () -> assertTrue(constructorCopy.isConstructor()));
  }

  /**
   * The text {@code visibility name(parameters) : type} is parsed; the missing parts keep their value, but the return
   * type once the parentheses are typed: without type after them, the operation has no result (UML 2.5.1, §9.6.4).
   */
  @Test
  @DisplayName("Feature: the text visibility name(parameters) : type of an operation is parsed")
  void testSetText() {
    final Operation operation = new Operation("run", INT, Visibility.PRIVATE);
    operation.setText(" + go(a : int, , b : String) : String ");
    assertAll(
        () -> assertEquals(Visibility.PUBLIC, operation.getVisibility()),
        () -> assertEquals("go", operation.getName()),
        () -> assertEquals(List.of(A, B), operation.getParameters()),
        () -> assertEquals(STRING, operation.getReturnType()));
    operation.setText("stop");
    assertAll(
        () -> assertEquals(Visibility.PUBLIC, operation.getVisibility()),
        () -> assertEquals("stop", operation.getName()),
        () -> assertEquals(List.of(A, B), operation.getParameters()),
        () -> assertEquals(STRING, operation.getReturnType()));
    operation.setText("#halt() void");
    assertAll(
        () -> assertEquals(Visibility.PROTECTED, operation.getVisibility()),
        () -> assertEquals("halt", operation.getName()),
        () -> assertEquals(List.of(), operation.getParameters()),
        () -> assertEquals(Type.VOID, operation.getReturnType()));
    operation.setText("go() : String");
    operation.setText("go() :");
    final Type empty = operation.getReturnType();
    operation.setText("go() : String");
    operation.setText("go() : void");
    assertAll(
        () -> assertEquals(Type.VOID, empty),
        () -> assertEquals(Type.VOID, operation.getReturnType()));
  }

  /**
   * A text without closing parenthesis takes the parameters up to its end, the operation then without result.
   */
  @Test
  @DisplayName("Feature: an operation without closing parenthesis takes its parameters up to the end")
  void testSetTextUnclosed() {
    final Operation operation = new Operation("run", INT, Visibility.PRIVATE);
    operation.setText("go(a : int");
    final Operation reversed = new Operation("run", INT, Visibility.PRIVATE);
    reversed.setText("go)(a : int");
    assertAll(
        () -> assertEquals("go", operation.getName()),
        () -> assertEquals(List.of(A), operation.getParameters()),
        () -> assertEquals(Type.VOID, operation.getReturnType()),
        () -> assertEquals("go)", reversed.getName()),
        () -> assertEquals(List.of(A), reversed.getParameters()));
  }

  /**
   * The text of a constructor never changes its return type.
   */
  @Test
  @DisplayName("Feature: the text of a constructor never gives it a return type")
  void testSetTextConstructor() {
    final Operation constructor = Operation.constructor("Person", Visibility.PUBLIC);
    constructor.setText("Person(a : int) : int");
    assertAll(
        () -> assertEquals(Type.VOID, constructor.getReturnType()),
        () -> assertEquals(List.of(A), constructor.getParameters()));
  }

  /**
   * An invalid text is rejected and leaves the operation unchanged.
   */
  @Test
  @DisplayName("Feature: an invalid text leaves the operation unchanged")
  void testSetTextInvalid() {
    final Operation operation = new Operation("run", INT, Visibility.PRIVATE);
    assertAll(
        () -> assertThrows(ModelException.class, () -> operation.setText("  ")),
        () -> assertThrows(ModelException.class, () -> operation.setText("(a : int)")),
        () -> assertThrows(ModelException.class, () -> operation.setText("go(a)")),
        () -> assertThrows(ModelException.class, () -> operation.setText("go(a b : int)")),
        () -> assertEquals("run", operation.getName()),
        () -> assertEquals(INT, operation.getReturnType()),
        () -> assertEquals(List.of(), operation.getParameters()),
        () -> assertEquals(Visibility.PRIVATE, operation.getVisibility()));
  }

  /**
   * The text of an operation shows its parameters as asked, and its return type.
   */
  @Test
  @DisplayName("Feature: an operation is shown as visibility name(parameters) : return type")
  void testToText() {
    final Operation operation = new Operation("go", STRING, Visibility.PUBLIC);
    operation.setParameters(List.of(A, B));
    assertAll(
        () -> assertEquals("+ go (a : int, b : String) : String", operation.toText(ParametersView.DEFAULT)),
        () -> assertEquals("+ go (a : int, b : String)", operation.toTextWithoutType(ParametersView.TYPE_AND_NAME)),
        () -> assertEquals("+ go (a, b)", operation.toTextWithoutType(ParametersView.NAME)),
        () -> assertEquals("+ go (int, String)", operation.toTextWithoutType(ParametersView.TYPE)),
        () -> assertEquals("+ go ()", operation.toTextWithoutType(ParametersView.NOTHING)),
        () -> assertEquals("+ go (a : int, b : String) : String", operation.toEditText()));
  }

  /**
   * An operation without result shows nothing after its parentheses (UML 2.5.1, §9.6.4): the type {@code void} of
   * UML 1.4 is not shown.
   */
  @Test
  @DisplayName("Operation: an operation without result shows nothing after its parentheses")
  void testToTextWithoutResult() {
    final Operation operation = new Operation("print", Type.VOID, Visibility.PUBLIC);
    assertAll(
        () -> assertEquals("+ print ()", operation.toText(ParametersView.DEFAULT)),
        () -> assertEquals("+ print ()", operation.toEditText()));
  }

  /**
   * A constructor is an operation with the stereotype «Create» returning its class (UML 2.5.1, §11.4.4, §22.3); the
   * class is hidden with the types, and unknown before the constructor is added to it. Its text edited has neither
   * the keyword nor the result.
   */
  @Test
  @DisplayName("Operation: a constructor is shown with «Create», returning its class")
  void testToTextConstructor() {
    final Operation constructor = Operation.constructor("Person", Visibility.PUBLIC);
    constructor.setParameters(List.of(A));
    final String alone = constructor.toText(ParametersView.DEFAULT);
    final UmlClass person = new UmlClass(1, "Person");
    person.addOperation(constructor);
    assertAll(
        () -> assertEquals("«Create» + Person (a : int)", alone),
        () -> assertEquals("«Create» + Person (a : int) : Person", constructor.toText(ParametersView.DEFAULT)),
        () -> assertEquals("«Create» + Person (a : int)", constructor.toTextWithoutType(ParametersView.DEFAULT)),
        () -> assertEquals("+ Person (a : int)", constructor.toEditText()));
  }

  /**
   * An abstract operation of a class is followed by {@code {abstract}} (decided by the maintainer on 2026-12-10); an
   * operation of an interface, always abstract, is not (decided on 2026-12-11).
   */
  @Test
  @DisplayName("Operation: an abstract operation is shown with {abstract}, but in an interface")
  void testToTextAbstract() {
    final UmlClass shape = new UmlClass(1, "Shape");
    shape.setAbstract(true);
    final Operation area = new Operation("area", new Type("double"), Visibility.PUBLIC);
    shape.addOperation(area);
    area.setAbstract(true);
    final Interface runnable = new Interface(2, "Runnable");
    final Operation run = new Operation("run", Type.VOID, Visibility.PUBLIC);
    runnable.addOperation(run);
    assertAll(
        () -> assertEquals("+ area () : double {abstract}", area.toText(ParametersView.DEFAULT)),
        () -> assertEquals("+ area () {abstract}", area.toTextWithoutType(ParametersView.DEFAULT)),
        () -> assertEquals("+ area () : double", area.toEditText()),
        () -> assertTrue(run.isAbstract()),
        () -> assertEquals("+ run ()", run.toText(ParametersView.DEFAULT)));
  }

  /**
   * An operation of an interface stays abstract; it may be made concrete once detached.
   */
  @Test
  @DisplayName("Feature: an operation of an interface cannot be made concrete")
  void testConcreteInInterface() {
    final Interface runnable = new Interface(1, "Runnable");
    final Operation operation = new Operation("run", Type.VOID, Visibility.PUBLIC);
    runnable.addOperation(operation);
    final ModelException exception = assertThrows(ModelException.class, () -> operation.setAbstract(false));
    operation.setAbstract(true);
    final boolean kept = operation.isAbstract();
    runnable.removeOperation(operation);
    operation.setAbstract(false);
    assertAll(
        () -> assertEquals(ValidationError.CONCRETE_METHOD_IN_INTERFACE, exception.getError()),
        () -> assertTrue(kept),
        () -> assertFalse(operation.isAbstract()));
  }

  /**
   * The properties of an operation (UML 2.5.1, §9.6.4) are held by the model and copied; the result is unique and of
   * multiplicity one by default.
   */
  @Test
  @DisplayName("Operation: the properties of UML 2.5.1 are held, the result unique and of multiplicity 1 by default")
  void testProperties() {
    final Operation find = new Operation("find", new Type("Book"), Visibility.PUBLIC);
    final boolean[] defaults = {find.isQuery(), find.isResultOrdered(), find.isResultUnique()};
    final Multiplicity multiplicity = find.getResultMultiplicity();
    find.setQuery(true);
    find.setResultMultiplicity(Multiplicity.ZERO_OR_MORE);
    find.setResultOrdered(true);
    find.setResultUnique(false);
    find.setRedefined(List.of("search"));
    find.setRaisedExceptions(List.of(new Type("NotFound")));
    find.setConstraints(List.of("title <> ''"));
    final Operation copy = find.copy();
    final List<String> empty = List.of("");
    assertAll(
        () -> assertEquals("[false, false, true]", Arrays.toString(defaults)),
        () -> assertEquals(Multiplicity.ONE, multiplicity),
        () -> assertTrue(copy.isQuery()),
        () -> assertEquals(Multiplicity.ZERO_OR_MORE, copy.getResultMultiplicity()),
        () -> assertTrue(copy.isResultOrdered()),
        () -> assertFalse(copy.isResultUnique()),
        () -> assertEquals(List.of("search"), copy.getRedefined()),
        () -> assertEquals(List.of(new Type("NotFound")), copy.getRaisedExceptions()),
        () -> assertEquals(List.of("title <> ''"), copy.getConstraints()),
        () -> assertThrows(NullPointerException.class, () -> find.setResultMultiplicity(null)),
        () -> assertThrows(ModelException.class, () -> find.setRedefined(empty)),
        () -> assertThrows(IllegalArgumentException.class, () -> find.setConstraints(empty)));
  }

}
