package ch.heig.sipa.slyum.model.uml;

import java.util.ArrayList;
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
 * Tests of {@link Method}.
 */
final class MethodTest {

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
    final Method method = new Method("run", INT, Visibility.PUBLIC);
    final ModelException exception =
        assertThrows(ModelException.class, () -> new Method("a b", INT, Visibility.PUBLIC));
    assertAll(
        () -> assertFalse(method.isConstructor()),
        () -> assertEquals("run", method.getName()),
        () -> assertEquals(INT, method.getReturnType()),
        () -> assertEquals(Visibility.PUBLIC, method.getVisibility()),
        () -> assertFalse(method.isStatic()),
        () -> assertFalse(method.isAbstract()),
        () -> assertEquals(List.of(), method.getParameters()),
        () -> assertEquals(ParametersView.DEFAULT, method.getParametersView()),
        () -> assertEquals(ValidationError.INVALID_NAME, exception.getError()),
        () -> assertThrows(NullPointerException.class, () -> new Method("run", null, Visibility.PUBLIC)),
        () -> assertThrows(NullPointerException.class, () -> new Method("run", INT, null)));
  }

  /**
   * A constructor returns nothing, and its return type, its scope and its abstraction cannot change.
   */
  @Test
  @DisplayName("Feature: a constructor has no return type, is never static nor abstract")
  void testConstructorMethod() {
    final Method constructor = Method.constructor("Person", Visibility.PROTECTED);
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
    final Method method = new Method("run", INT, Visibility.PUBLIC);
    final List<Parameter> parameters = new ArrayList<>(List.of(A, B));
    method.setName("go");
    method.setReturnType(STRING);
    method.setVisibility(Visibility.PACKAGE);
    method.setStatic(true);
    method.setAbstract(true);
    method.setParameters(parameters);
    parameters.clear();
    method.setParametersView(ParametersView.NAME);
    final List<Parameter> copied = method.getParameters();
    assertAll(
        () -> assertEquals("go", method.getName()),
        () -> assertEquals(STRING, method.getReturnType()),
        () -> assertEquals(Visibility.PACKAGE, method.getVisibility()),
        () -> assertTrue(method.isStatic()),
        () -> assertTrue(method.isAbstract()),
        () -> assertEquals(List.of(A, B), copied),
        () -> assertEquals(ParametersView.NAME, method.getParametersView()),
        () -> assertThrows(ModelException.class, () -> method.setName("")),
        () -> assertThrows(NullPointerException.class, () -> method.setReturnType(null)),
        () -> assertThrows(NullPointerException.class, () -> method.setVisibility(null)),
        () -> assertThrows(NullPointerException.class, () -> method.setParametersView(null)),
        () -> assertThrows(UnsupportedOperationException.class, copied::clear));
  }

  /**
   * An abstract operation cannot belong to a concrete class; it can belong to an abstract class.
   */
  @Test
  @DisplayName("Feature: an abstract operation cannot be set in a concrete class")
  void testAbstractInConcreteClass() {
    final ClassEntity concrete = new ClassEntity(1, "A");
    final ClassEntity abstractClass = new ClassEntity(2, "B");
    abstractClass.setAbstract(true);
    final Method inConcrete = new Method("run", INT, Visibility.PUBLIC);
    final Method inAbstract = new Method("run", INT, Visibility.PUBLIC);
    concrete.addMethod(inConcrete);
    abstractClass.addMethod(inAbstract);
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
    final ClassModel model = new ClassModel();
    final RecordingListener listener = new RecordingListener();
    final ClassEntity owner = model.add(new ClassEntity(model.nextId(), "A"));
    owner.setAbstract(true);
    final Method method = new Method("run", INT, Visibility.PUBLIC);
    owner.addMethod(method);
    model.addListener(listener);
    method.setName("go");
    method.setReturnType(STRING);
    method.setVisibility(Visibility.PRIVATE);
    method.setStatic(true);
    method.setAbstract(true);
    method.setParameters(List.of(A));
    method.setParametersView(ParametersView.TYPE);
    method.setText("go()");
    final String event = RecordingListener.changed(owner);
    assertEquals(List.of(event, event, event, event, event, event, event, event), listener.take());
  }

  /**
   * The copy has the same properties, without owner.
   */
  @Test
  @DisplayName("The copy of an operation has its properties and no owner")
  void testCopy() {
    final Method method = new Method("run", INT, Visibility.PROTECTED);
    method.setStatic(true);
    method.setAbstract(true);
    method.setParameters(List.of(A, B));
    method.setParametersView(ParametersView.TYPE);
    final ClassEntity owner = new ClassEntity(1, "A");
    owner.setAbstract(true);
    owner.addMethod(method);
    final Method copy = method.copy();
    final Method constructorCopy = Method.constructor("A", Visibility.PUBLIC).copy();
    assertAll(
        () -> assertNotSame(method, copy),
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
    final Method method = new Method("run", INT, Visibility.PRIVATE);
    method.setText(" + go(a : int, , b : String) : String ");
    assertAll(
        () -> assertEquals(Visibility.PUBLIC, method.getVisibility()),
        () -> assertEquals("go", method.getName()),
        () -> assertEquals(List.of(A, B), method.getParameters()),
        () -> assertEquals(STRING, method.getReturnType()));
    method.setText("stop");
    assertAll(
        () -> assertEquals(Visibility.PUBLIC, method.getVisibility()),
        () -> assertEquals("stop", method.getName()),
        () -> assertEquals(List.of(A, B), method.getParameters()),
        () -> assertEquals(STRING, method.getReturnType()));
    method.setText("#halt() void");
    assertAll(
        () -> assertEquals(Visibility.PROTECTED, method.getVisibility()),
        () -> assertEquals("halt", method.getName()),
        () -> assertEquals(List.of(), method.getParameters()),
        () -> assertEquals(Type.VOID, method.getReturnType()));
    method.setText("go() : String");
    method.setText("go() :");
    final Type empty = method.getReturnType();
    method.setText("go() : String");
    method.setText("go() : void");
    assertAll(
        () -> assertEquals(Type.VOID, empty),
        () -> assertEquals(Type.VOID, method.getReturnType()));
  }

  /**
   * A text without closing parenthesis takes the parameters up to its end, the operation then without result.
   */
  @Test
  @DisplayName("Feature: an operation without closing parenthesis takes its parameters up to the end")
  void testSetTextUnclosed() {
    final Method method = new Method("run", INT, Visibility.PRIVATE);
    method.setText("go(a : int");
    final Method reversed = new Method("run", INT, Visibility.PRIVATE);
    reversed.setText("go)(a : int");
    assertAll(
        () -> assertEquals("go", method.getName()),
        () -> assertEquals(List.of(A), method.getParameters()),
        () -> assertEquals(Type.VOID, method.getReturnType()),
        () -> assertEquals("go)", reversed.getName()),
        () -> assertEquals(List.of(A), reversed.getParameters()));
  }

  /**
   * The text of a constructor never changes its return type.
   */
  @Test
  @DisplayName("Feature: the text of a constructor never gives it a return type")
  void testSetTextConstructor() {
    final Method constructor = Method.constructor("Person", Visibility.PUBLIC);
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
    final Method method = new Method("run", INT, Visibility.PRIVATE);
    assertAll(
        () -> assertThrows(ModelException.class, () -> method.setText("  ")),
        () -> assertThrows(ModelException.class, () -> method.setText("(a : int)")),
        () -> assertThrows(ModelException.class, () -> method.setText("go(a)")),
        () -> assertThrows(ModelException.class, () -> method.setText("go(a b : int)")),
        () -> assertEquals("run", method.getName()),
        () -> assertEquals(INT, method.getReturnType()),
        () -> assertEquals(List.of(), method.getParameters()),
        () -> assertEquals(Visibility.PRIVATE, method.getVisibility()));
  }

  /**
   * The text of an operation shows its parameters as asked, and its return type.
   */
  @Test
  @DisplayName("Feature: an operation is shown as visibility name(parameters) : return type")
  void testToText() {
    final Method method = new Method("go", STRING, Visibility.PUBLIC);
    method.setParameters(List.of(A, B));
    assertAll(
        () -> assertEquals("+ go (a : int, b : String) : String", method.toText(ParametersView.DEFAULT)),
        () -> assertEquals("+ go (a : int, b : String)", method.toTextWithoutType(ParametersView.TYPE_AND_NAME)),
        () -> assertEquals("+ go (a, b)", method.toTextWithoutType(ParametersView.NAME)),
        () -> assertEquals("+ go (int, String)", method.toTextWithoutType(ParametersView.TYPE)),
        () -> assertEquals("+ go ()", method.toTextWithoutType(ParametersView.NOTHING)),
        () -> assertEquals("+ go (a : int, b : String) : String", method.toEditText()));
  }

  /**
   * An operation without result shows nothing after its parentheses (UML 2.5.1, §9.6.4): the type {@code void} of
   * UML 1.4 is not shown.
   */
  @Test
  @DisplayName("Operation: an operation without result shows nothing after its parentheses")
  void testToTextWithoutResult() {
    final Method method = new Method("print", Type.VOID, Visibility.PUBLIC);
    assertAll(
        () -> assertEquals("+ print ()", method.toText(ParametersView.DEFAULT)),
        () -> assertEquals("+ print ()", method.toEditText()));
  }

  /**
   * A constructor is an operation with the stereotype «Create» returning its class (UML 2.5.1, §11.4.4, §22.3); the
   * class is hidden with the types, and unknown before the constructor is added to it. Its text edited has neither
   * the keyword nor the result.
   */
  @Test
  @DisplayName("Operation: a constructor is shown with «Create», returning its class")
  void testToTextConstructor() {
    final Method constructor = Method.constructor("Person", Visibility.PUBLIC);
    constructor.setParameters(List.of(A));
    final String alone = constructor.toText(ParametersView.DEFAULT);
    final ClassEntity person = new ClassEntity(1, "Person");
    person.addMethod(constructor);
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
    final ClassEntity shape = new ClassEntity(1, "Shape");
    shape.setAbstract(true);
    final Method area = new Method("area", new Type("double"), Visibility.PUBLIC);
    shape.addMethod(area);
    area.setAbstract(true);
    final InterfaceEntity runnable = new InterfaceEntity(2, "Runnable");
    final Method run = new Method("run", Type.VOID, Visibility.PUBLIC);
    runnable.addMethod(run);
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
    final InterfaceEntity runnable = new InterfaceEntity(1, "Runnable");
    final Method method = new Method("run", Type.VOID, Visibility.PUBLIC);
    runnable.addMethod(method);
    final ModelException exception = assertThrows(ModelException.class, () -> method.setAbstract(false));
    method.setAbstract(true);
    final boolean kept = method.isAbstract();
    runnable.removeMethod(method);
    method.setAbstract(false);
    assertAll(
        () -> assertEquals(ValidationError.CONCRETE_METHOD_IN_INTERFACE, exception.getError()),
        () -> assertTrue(kept),
        () -> assertFalse(method.isAbstract()));
  }
}
