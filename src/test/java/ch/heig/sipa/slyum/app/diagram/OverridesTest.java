package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.model.uml.ClassEntity;
import ch.heig.sipa.slyum.model.uml.ClassModel;
import ch.heig.sipa.slyum.model.uml.Inheritance;
import ch.heig.sipa.slyum.model.uml.InterfaceEntity;
import ch.heig.sipa.slyum.model.uml.Method;
import ch.heig.sipa.slyum.model.uml.Parameter;
import ch.heig.sipa.slyum.model.uml.Type;
import ch.heig.sipa.slyum.model.uml.Visibility;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Overrides}: the operations a child may redefine, and their addition or removal.
 */
final class OverridesTest {

  /** The type of the real numbers. */
  private static final Type DOUBLE = new Type("double");
  /** The type of the whole numbers. */
  private static final Type INT = new Type("int");

  /** The model of the tests. */
  private final ClassModel model = new ClassModel();
  /** An interface, ancestor of the parent. */
  private final InterfaceEntity drawable = model.add(new InterfaceEntity(model.nextId(), "Drawable"));
  /** Another interface, ancestor of the parent through two paths. */
  private final InterfaceEntity named = model.add(new InterfaceEntity(model.nextId(), "Named"));
  /** An abstract class, the parent. */
  private final ClassEntity shape = model.add(new ClassEntity(model.nextId(), "Shape"));
  /** A concrete class, the child. */
  private final ClassEntity circle = model.add(new ClassEntity(model.nextId(), "Circle"));
  /** The generalization of the child. */
  private final Inheritance inheritance;

  /**
   * Builds the hierarchy: {@code Circle → Shape → Drawable → Named} and {@code Shape → Named}; the parent has an
   * abstract operation, a concrete one, a static one and a constructor; the interfaces one operation each, one of the
   * same signature as an operation of the parent.
   */
  OverridesTest() {
    shape.setAbstract(true);
    final Method area = new Method("area", DOUBLE, Visibility.PUBLIC);
    area.setAbstract(true);
    shape.addMethod(area);
    final Method move = new Method("move", Type.VOID, Visibility.PUBLIC);
    move.setParameters(List.of(new Parameter("dx", DOUBLE)));
    shape.addMethod(move);
    final Method count = new Method("count", INT, Visibility.PUBLIC);
    count.setStatic(true);
    shape.addMethod(count);
    shape.addMethod(Method.constructor("Shape", Visibility.PUBLIC));
    drawable.addMethod(new Method("draw", Type.VOID, Visibility.PUBLIC));
    drawable.addMethod(new Method("area", DOUBLE, Visibility.PUBLIC));
    named.addMethod(new Method("name", new Type("String"), Visibility.PUBLIC));
    model.add(new Inheritance(model.nextId(), shape, drawable));
    model.add(new Inheritance(model.nextId(), shape, named));
    model.add(new Inheritance(model.nextId(), drawable, named));
    inheritance = model.add(new Inheritance(model.nextId(), circle, shape));
  }

  /**
   * The candidates are the operations of the parent then of its ancestors, each signature once, without constructor
   * nor operation of class scope.
   */
  @Test
  @DisplayName("Overrides: the operations of the ancestors, once each, without constructors nor static operations")
  void testCandidates() {
    circle.addMethod(new Method("draw", Type.VOID, Visibility.PUBLIC));
    final List<Overrides.Candidate> candidates = Overrides.of(model, inheritance);
    assertAll(
        () -> assertEquals(List.of("area", "move", "draw", "name"),
                           candidates.stream().map(candidate -> candidate.method().getName()).toList()),
        () -> assertEquals(List.of(shape, shape, drawable, named),
                           candidates.stream().map(Overrides.Candidate::owner).toList()),
        () -> assertEquals(List.of(false, false, true, false),
                           candidates.stream().map(Overrides.Candidate::present).toList()));
  }

  /**
   * The operations chosen are copied into the child, concrete in a concrete class; the operations not chosen are
   * removed from the child; nothing else changes.
   */
  @Test
  @DisplayName("Overrides: the operations chosen are implemented in the child, the others removed from it")
  void testApply() {
    circle.addMethod(new Method("draw", Type.VOID, Visibility.PUBLIC));
    final List<Overrides.Candidate> candidates = Overrides.of(model, inheritance);
    final Method area = candidates.getFirst().method();
    final Method name = candidates.getLast().method();
    final boolean changed = Overrides.apply(circle, candidates, List.of(area, name));
    final boolean again = Overrides.apply(circle, candidates, List.of(area, name));
    assertAll(
        () -> assertTrue(changed),
        () -> assertFalse(again),
        () -> assertEquals(List.of("area", "name"), circle.getMethods().stream().map(Method::getName).toList()),
        () -> assertFalse(circle.getMethods().getFirst().isAbstract()),
        () -> assertTrue(area.isAbstract()));
  }

  /**
   * In an abstract class, the copy of a concrete operation stays concrete.
   */
  @Test
  @DisplayName("Overrides: a concrete operation stays concrete in an abstract child")
  void testConcreteInAbstractChild() {
    circle.setAbstract(true);
    final List<Overrides.Candidate> candidates = Overrides.of(model, inheritance);
    final Method move = candidates.get(1).method();
    Overrides.apply(circle, candidates, List.of(move));
    assertAll(
        () -> assertEquals(List.of("move"), circle.getMethods().stream().map(Method::getName).toList()),
        () -> assertFalse(circle.getMethods().getFirst().isAbstract()));
  }

  /**
   * In an abstract class or an interface, the copy of an abstract operation stays abstract.
   */
  @Test
  @DisplayName("Overrides: an abstract operation stays abstract in an abstract child")
  void testAbstractChild() {
    circle.setAbstract(true);
    final List<Overrides.Candidate> candidates = Overrides.of(model, inheritance);
    Overrides.apply(circle, candidates, List.of(candidates.getFirst().method()));
    final InterfaceEntity shown = model.add(new InterfaceEntity(model.nextId(), "Shown"));
    final Inheritance extension = model.add(new Inheritance(model.nextId(), shown, drawable));
    final List<Overrides.Candidate> inherited = Overrides.of(model, extension);
    Overrides.apply(shown, inherited, List.of(inherited.getFirst().method()));
    assertAll(
        () -> assertTrue(circle.getMethods().getFirst().isAbstract()),
        () -> assertTrue(shown.getMethods().getFirst().isAbstract()));
  }

}
