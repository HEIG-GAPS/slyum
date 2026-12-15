package ch.heig.sipa.slyum.model.uml;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests of {@link InterfaceRealization} and of the specializations of a model ({@link Specialization}).
 */
final class InterfaceRealizationTest {

  /** The model of the test. */
  private final UmlModel model = new UmlModel();
  /** A class of the model. */
  private final UmlClass book = model.add(new UmlClass(model.nextId(), "Book"));
  /** Another class of the model. */
  private final UmlClass item = model.add(new UmlClass(model.nextId(), "Item"));
  /** An interface of the model. */
  private final Interface lendable = model.add(new Interface(model.nextId(), "Lendable"));
  /** Another interface of the model. */
  private final Interface named = model.add(new Interface(model.nextId(), "Named"));

  /**
   * The realization of an interface goes from a class to the interface, a dashed line with a hollow triangle and no
   * keyword (UML 2.5.1, §10.4.4).
   */
  @Test
  @DisplayName("Interface realization: a class realizes an interface, without keyword")
  void testConstructor() {
    final InterfaceRealization realization = new InterfaceRealization(model.nextId(), book, lendable);
    assertAll(
        () -> assertSame(book, realization.getSpecific()),
        () -> assertSame(lendable, realization.getGeneral()),
        () -> assertEquals(List.of(book), realization.getClients()),
        () -> assertEquals(List.of(lendable), realization.getSuppliers()),
        () -> assertEquals("", realization.getKeyword()),
        () -> assertEquals("", realization.getLabel()));
  }

  /**
   * The client of an interface realization stays a class and its supplier an interface (UML 2.5.1, §10.5.6): another
   * end, or the exchange of its ends, is refused.
   */
  @Test
  @DisplayName("Interface realization: it goes from a class to an interface, its ends cannot be exchanged")
  void testEnds() {
    final InterfaceRealization realization = model.add(new InterfaceRealization(model.nextId(), book, lendable));
    final ModelException reversed = assertThrows(ModelException.class, realization::reverse);
    realization.setSource(item);
    realization.setTarget(named);
    assertAll(
        () -> assertEquals(ValidationError.INTERFACE_REALIZATION_ENDS, reversed.getError()),
        () -> assertThrows(ModelException.class, () -> realization.setSource(lendable)),
        () -> assertThrows(ModelException.class, () -> realization.setTarget(book)),
        () -> assertSame(item, realization.getSpecific()),
        () -> assertSame(named, realization.getGeneral()));
  }

  /**
   * The label of an interface realization is its name: a keyword typed never changes its kind.
   */
  @Test
  @DisplayName("Interface realization: its label is its name, a keyword typed does not change its kind")
  void testRelabel() {
    final InterfaceRealization realization = model.add(new InterfaceRealization(model.nextId(), book, lendable));
    final Dependency relabelled = model.relabel(realization, " «use» ");
    assertAll(
        () -> assertSame(realization, relabelled),
        () -> assertEquals("«use»", realization.getName()));
  }

  /**
   * The parents of a classifier are the general classifiers of its generalizations and the interfaces it realizes; the
   * children of an interface include the classes that realize it.
   */
  @Test
  @DisplayName("Interface realization: the realized interfaces are parents, the realizing classes children")
  void testParents() {
    model.add(new Generalization(model.nextId(), book, item));
    model.add(new InterfaceRealization(model.nextId(), book, lendable));
    model.add(new Generalization(model.nextId(), lendable, named));
    assertAll(
        () -> assertEquals(List.of(item, lendable), model.generalsOf(book)),
        () -> assertEquals(List.of(book), model.specificsOf(lendable)),
        () -> assertEquals(List.of(lendable), model.specificsOf(named)));
  }

}
