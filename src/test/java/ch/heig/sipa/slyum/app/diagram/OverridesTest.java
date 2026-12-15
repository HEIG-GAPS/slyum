package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.Generalization;
import ch.heig.sipa.slyum.model.uml.Interface;
import ch.heig.sipa.slyum.model.uml.InterfaceRealization;
import ch.heig.sipa.slyum.model.uml.Operation;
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
  private final UmlModel model = new UmlModel();
  /** An interface, ancestor of the parent. */
  private final Interface drawable = model.add(new Interface(model.nextId(), "Drawable"));
  /** Another interface, ancestor of the parent through two paths. */
  private final Interface named = model.add(new Interface(model.nextId(), "Named"));
  /** An abstract class, the parent. */
  private final UmlClass shape = model.add(new UmlClass(model.nextId(), "Shape"));
  /** A concrete class, the child. */
  private final UmlClass circle = model.add(new UmlClass(model.nextId(), "Circle"));
  /** The generalization of the child. */
  private final Generalization generalization;

  /**
   * Builds the hierarchy: {@code Circle → Shape → Drawable → Named} and {@code Shape → Named}; the parent has an
   * abstract operation, a concrete one, a static one and a constructor; the interfaces one operation each, one of the
   * same signature as an operation of the parent.
   */
  OverridesTest() {
    shape.setAbstract(true);
    final Operation area = new Operation("area", DOUBLE, Visibility.PUBLIC);
    area.setAbstract(true);
    shape.addOperation(area);
    final Operation move = new Operation("move", Type.VOID, Visibility.PUBLIC);
    move.setParameters(List.of(new Parameter("dx", DOUBLE)));
    shape.addOperation(move);
    final Operation count = new Operation("count", INT, Visibility.PUBLIC);
    count.setStatic(true);
    shape.addOperation(count);
    shape.addOperation(Operation.constructor("Shape", Visibility.PUBLIC));
    drawable.addOperation(new Operation("draw", Type.VOID, Visibility.PUBLIC));
    drawable.addOperation(new Operation("area", DOUBLE, Visibility.PUBLIC));
    named.addOperation(new Operation("name", new Type("String"), Visibility.PUBLIC));
    model.add(new InterfaceRealization(model.nextId(), shape, drawable));
    model.add(new InterfaceRealization(model.nextId(), shape, named));
    model.add(new Generalization(model.nextId(), drawable, named));
    generalization = model.add(new Generalization(model.nextId(), circle, shape));
  }

  /**
   * The candidates are the operations of the parent then of its ancestors, each signature once, without constructor
   * nor operation of class scope.
   */
  @Test
  @DisplayName("Overrides: the operations of the ancestors, once each, without constructors nor static operations")
  void testCandidates() {
    circle.addOperation(new Operation("draw", Type.VOID, Visibility.PUBLIC));
    final List<Overrides.Candidate> candidates = Overrides.of(model, generalization);
    assertAll(
        () -> assertEquals(List.of("area", "move", "draw", "name"),
                           candidates.stream().map(candidate -> candidate.operation().getName()).toList()),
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
    circle.addOperation(new Operation("draw", Type.VOID, Visibility.PUBLIC));
    final List<Overrides.Candidate> candidates = Overrides.of(model, generalization);
    final Operation area = candidates.getFirst().operation();
    final Operation name = candidates.getLast().operation();
    final boolean changed = Overrides.apply(circle, candidates, List.of(area, name));
    final boolean again = Overrides.apply(circle, candidates, List.of(area, name));
    assertAll(
        () -> assertTrue(changed),
        () -> assertFalse(again),
        () -> assertEquals(List.of("area", "name"), circle.getOperations().stream().map(Operation::getName).toList()),
        () -> assertFalse(circle.getOperations().getFirst().isAbstract()),
        () -> assertTrue(area.isAbstract()));
  }

  /**
   * In an abstract class, the copy of a concrete operation stays concrete.
   */
  @Test
  @DisplayName("Overrides: a concrete operation stays concrete in an abstract child")
  void testConcreteInAbstractChild() {
    circle.setAbstract(true);
    final List<Overrides.Candidate> candidates = Overrides.of(model, generalization);
    final Operation move = candidates.get(1).operation();
    Overrides.apply(circle, candidates, List.of(move));
    assertAll(
        () -> assertEquals(List.of("move"), circle.getOperations().stream().map(Operation::getName).toList()),
        () -> assertFalse(circle.getOperations().getFirst().isAbstract()));
  }

  /**
   * In an abstract class or an interface, the copy of an abstract operation stays abstract.
   */
  @Test
  @DisplayName("Overrides: an abstract operation stays abstract in an abstract child")
  void testAbstractChild() {
    circle.setAbstract(true);
    final List<Overrides.Candidate> candidates = Overrides.of(model, generalization);
    Overrides.apply(circle, candidates, List.of(candidates.getFirst().operation()));
    final Interface shown = model.add(new Interface(model.nextId(), "Shown"));
    final Generalization extension = model.add(new Generalization(model.nextId(), shown, drawable));
    final List<Overrides.Candidate> inherited = Overrides.of(model, extension);
    Overrides.apply(shown, inherited, List.of(inherited.getFirst().operation()));
    assertAll(
        () -> assertTrue(circle.getOperations().getFirst().isAbstract()),
        () -> assertTrue(shown.getOperations().getFirst().isAbstract()));
  }

}
