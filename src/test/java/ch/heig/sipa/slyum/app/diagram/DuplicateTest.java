package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.EdgeLayout;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml14.AggregationKind;
import ch.heig.sipa.slyum.model.uml14.AssociationClass;
import ch.heig.sipa.slyum.model.uml14.Attribute;
import ch.heig.sipa.slyum.model.uml14.Binary;
import ch.heig.sipa.slyum.model.uml14.ClassEntity;
import ch.heig.sipa.slyum.model.uml14.ClassModel;
import ch.heig.sipa.slyum.model.uml14.Entity;
import ch.heig.sipa.slyum.model.uml14.EntityDisplay;
import ch.heig.sipa.slyum.model.uml14.EnumEntity;
import ch.heig.sipa.slyum.model.uml14.EnumValue;
import ch.heig.sipa.slyum.model.uml14.Method;
import ch.heig.sipa.slyum.model.uml14.Type;
import ch.heig.sipa.slyum.model.uml14.Visibility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Duplicate}: the classifiers selected copied into the model and shown shifted by the grid, as
 * "Duplicate" of Slyum 5.x.
 *
 * <p>The project of the tests: the abstract class Account (an attribute, an operation, a colour and a display of its
 * own) and the class Bank, joined by the association "holds" whose association class is Contract; the enumeration
 * Currency with a literal; the class Hidden, not shown.</p>
 */
final class DuplicateTest {

  /** The bounds of Account. */
  private static final Rectangle BOUNDS = new Rectangle(40, 60, 180, 90);
  /** The colour of Account. */
  private static final Rgb COLOR = Rgb.parse("#ffcc00");
  /** A grid larger than the default one. */
  private static final int LARGE_GRID = 25;

  /** The project. */
  private Project project;
  /** The diagram. */
  private Diagram diagram;
  /** Account. */
  private ClassEntity account;
  /** The association "holds". */
  private Binary holds;
  /** Its association class. */
  private AssociationClass contract;
  /** Currency. */
  private EnumEntity currency;
  /** Hidden, not shown. */
  private ClassEntity hidden;

  /**
   * Builds the project of the tests.
   */
  @BeforeEach
  void setUp() {
    project = new Project("Bank");
    final ClassModel model = project.getModel();
    account = model.add(new ClassEntity(model.nextId(), "Account"));
    account.setAbstract(true);
    account.addAttribute(new Attribute("balance", new Type("double")));
    account.addMethod(new Method("deposit", Type.VOID, Visibility.PUBLIC));
    final ClassEntity bank = model.add(new ClassEntity(model.nextId(), "Bank"));
    holds = model.add(new Binary(model.nextId(), AggregationKind.NONE, bank, account));
    contract = model.add(new AssociationClass(model.nextId(), "Contract", holds));
    currency = model.add(new EnumEntity(model.nextId(), "Currency"));
    currency.addValue(new EnumValue("CHF"));
    hidden = model.add(new ClassEntity(model.nextId(), "Hidden"));
    diagram = project.addDiagram(new Diagram("Main"));
    diagram.putNode(account.getId(), new NodeLayout(BOUNDS, COLOR, EntityDisplay.DEFAULT));
    for (final Entity shown : List.of(bank, contract, currency)) {
      diagram.putNode(shown.getId(), new NodeLayout(BOUNDS, Rgb.WHITE, EntityDisplay.DEFAULT));
    }
    diagram.putEdge(holds.getId(), EdgeLayout.of(Rgb.BLACK));
    diagram.putEdge(contract.getId(), EdgeLayout.of(Rgb.BLACK));
  }

  /**
   * Returns the classifier of an identifier.
   *
   * @param id the identifier.
   *
   * @return the classifier of the model.
   */
  private Entity entity(final int id) {
    return (Entity) project.getModel().find(id).orElseThrow();
  }

  /**
   * A class is copied with copies of its members, its abstraction and its name, without its relations; the copy is
   * shown with the colour and the display of the original, shifted by the grid, and selected in the order of the
   * originals; a relation and a classifier not shown are ignored.
   */
  @Test
  @DisplayName("Duplicate: a class is copied with its members, shifted by the grid, without its relations")
  void testClass() {
    final List<Integer> copies = Duplicate.duplicate(project, diagram, List.of(holds.getId(), account.getId(),
                                                                                 hidden.getId(), currency.getId()));
    final ClassEntity copy = (ClassEntity) entity(copies.getFirst());
    final NodeLayout node = diagram.node(copy.getId()).orElseThrow();
    final EnumEntity enumCopy = (EnumEntity) entity(copies.getLast());
    assertAll(
        () -> assertEquals(2, copies.size()),
        () -> assertEquals("Account", copy.getName()),
        () -> assertTrue(copy.isAbstract()),
        () -> assertEquals(List.of("balance"), copy.getAttributes().stream().map(Attribute::getName).toList()),
        () -> assertNotSame(account.getAttributes().getFirst(), copy.getAttributes().getFirst()),
        () -> assertEquals(List.of("deposit"), copy.getMethods().stream().map(Method::getName).toList()),
        () -> assertEquals(BOUNDS.translate(Diagram.DEFAULT_GRID, Diagram.DEFAULT_GRID), node.bounds()),
        () -> assertEquals(COLOR, node.color()),
        () -> assertEquals(EntityDisplay.DEFAULT, node.display()),
        () -> assertTrue(project.getModel().relationsOf(copy).isEmpty()),
        () -> assertEquals(List.of("CHF"), enumCopy.getValues().stream().map(EnumValue::getValue).toList()),
        () -> assertEquals(List.of(), Duplicate.duplicate(project, diagram, List.of(hidden.getId()))));
  }

  /**
   * An association class is copied as a class, as Slyum 5.x: its association is not copied.
   */
  @Test
  @DisplayName("Duplicate: an association class is copied as a class, as Slyum 5.x")
  void testAssociationClass() {
    final Entity copy = entity(Duplicate.duplicate(project, diagram, List.of(contract.getId())).getFirst());
    assertAll(() -> assertEquals(ClassEntity.class, copy.getClass()),
              () -> assertEquals("Contract", copy.getName()));
  }

  /**
   * The copy is shifted by the size of the grid, or by the default size when the grid is off.
   */
  @Test
  @DisplayName("Duplicate: the copy is shifted by the grid, by the default grid when it is off")
  void testGrid() {
    diagram.setGridSize(LARGE_GRID);
    final int large = Duplicate.duplicate(project, diagram, List.of(account.getId())).getFirst();
    diagram.setGridSize(0);
    final int none = Duplicate.duplicate(project, diagram, List.of(account.getId())).getFirst();
    assertAll(() -> assertEquals(BOUNDS.translate(LARGE_GRID, LARGE_GRID),
                                 diagram.node(large).orElseThrow().bounds()),
              () -> assertEquals(BOUNDS.translate(Diagram.DEFAULT_GRID, Diagram.DEFAULT_GRID),
                                 diagram.node(none).orElseThrow().bounds()));
  }

}
