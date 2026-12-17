package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.EdgeLayout;
import ch.heig.sipa.slyum.model.project.MultiLayout;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.model.project.Note;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml.AssociationClass;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.Constraint;
import ch.heig.sipa.slyum.model.uml.Dependency;
import ch.heig.sipa.slyum.model.uml.ClassifierDisplay;
import ch.heig.sipa.slyum.model.uml.Generalization;
import ch.heig.sipa.slyum.model.uml.Multi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link AddToDiagram}: an element of the model added to a diagram that does not show it, as "Add to current
 * view" of Slyum 5.x, with the relations whose classifiers are shown.
 *
 * <p>The model of the tests: Customer, Order, Product and Invoice; Order is linked to Customer (association, with the
 * association class Line), to Product (dependency) and to Invoice (generalization); the n-ary association Sale joins
 * Customer, Order and Product. The first diagram shows Customer and Product only; the second one shows Order, in its
 * own size and colour, and its dependency in its own colour.</p>
 */
final class AddToDiagramTest {

  /** Where a classifier is added. */
  private static final Point WHERE = new Point(300, 200);
  /** The colour of a classifier added that no other diagram shows. */
  private static final Rgb COLOR = AddToDiagram.NEW_COLOR;
  /** The bounds of Order in the second diagram. */
  private static final Rectangle ELSEWHERE = new Rectangle(10, 20, 220, 90);
  /** The colour of Order and of its dependency in the second diagram. */
  private static final Rgb OTHER_COLOR = Rgb.parse("#ffcc00");
  /** The place of a classifier already shown. */
  private static final double SHOWN_AT = 50;

  /** The project. */
  private Project project;
  /** The diagram that does not show Order. */
  private Diagram diagram;
  /** Customer. */
  private UmlClass customer;
  /** Order. */
  private UmlClass order;
  /** Product. */
  private UmlClass product;
  /** Invoice, shown by no diagram. */
  private UmlClass invoice;
  /** The association class of Order with Customer. */
  private AssociationClass line;
  /** The dependency of Order on Product. */
  private Dependency uses;
  /** The generalization of Order towards Invoice. */
  private Generalization specializes;
  /** The n-ary association of Customer, Order and Product. */
  private Multi sale;

  /**
   * Builds the project of the tests.
   */
  @BeforeEach
  void setUp() {
    project = new Project("Shop");
    final UmlModel model = project.getModel();
    customer = model.add(new UmlClass(model.nextId(), "Customer"));
    order = model.add(new UmlClass(model.nextId(), "Order"));
    product = model.add(new UmlClass(model.nextId(), "Product"));
    invoice = model.add(new UmlClass(model.nextId(), "Invoice"));
    line = model.add(new AssociationClass(model.nextId(), "Line", order, customer));
    uses = model.add(new Dependency(model.nextId(), order, product));
    specializes = model.add(new Generalization(model.nextId(), order, invoice));
    sale = model.add(new Multi(model.nextId(), List.of(customer, order, product)));
    diagram = project.addDiagram(new Diagram("Main"));
    for (final UmlClass shown : List.of(customer, product)) {
      diagram.putNode(shown.getId(), new NodeLayout(new Rectangle(SHOWN_AT, SHOWN_AT, AddToDiagram.NEW_WIDTH, 0),
                                                    AddToDiagram.NEW_COLOR, ClassifierDisplay.DEFAULT));
    }
  }

  /**
   * A classifier shown by no diagram is placed at the point given, with the size and the colour of a new classifier;
   * its relations whose classifiers are all shown are shown, the n-ary association once all of its are, an association
   * with its association class (issue 126 of GitLab); the others are not.
   */
  @Test
  @DisplayName("Add to diagram: a classifier comes with its relations to the classifiers shown, as Slyum 5.x")
  void testClassifier() {
    final AddToDiagram.Result result = AddToDiagram.add(project, diagram, order, WHERE, COLOR);
    final NodeLayout node = diagram.node(order.getId()).orElseThrow();
    assertAll(
        () -> assertEquals(AddToDiagram.Result.ADDED, result),
        () -> assertEquals(new Rectangle(WHERE.x(), WHERE.y(), AddToDiagram.NEW_WIDTH, 0), node.bounds()),
        () -> assertEquals(AddToDiagram.NEW_COLOR, node.color()),
        () -> assertEquals(EdgeLayout.of(AddToDiagram.NEW_LINK_COLOR), diagram.edge(line.getId()).orElseThrow()),
        () -> assertTrue(diagram.shows(uses.getId())),
        () -> assertTrue(diagram.multi(sale.getId()).isPresent()),
        () -> assertFalse(diagram.shows(specializes.getId()), "Invoice is not shown"),
        () -> assertEquals(new Point((WHERE.x() + SHOWN_AT) / 2, (WHERE.y() + SHOWN_AT) / 2 + AddToDiagram.CLASS_BELOW),
                           diagram.node(line.getId()).orElseThrow().bounds().location(),
                           "the association class comes with its association, under its classifiers"),
        () -> assertTrue(diagram.edge(Diagram.classLineKey(line.getId())).isPresent()));
  }

  /**
   * A relation of the classifier that the diagram already shows, an n-ary association whose diamond stayed in the
   * diagram, is not shown again: it keeps its layout.
   */
  @Test
  @DisplayName("Add to diagram: a relation of the classifier already shown keeps its layout")
  void testRelationAlreadyShown() {
    final MultiLayout shown = new MultiLayout(ELSEWHERE, OTHER_COLOR, Map.of());
    diagram.putMulti(sale.getId(), shown);
    final AddToDiagram.Result result = AddToDiagram.add(project, diagram, order, WHERE, COLOR);
    assertAll(
        () -> assertEquals(AddToDiagram.Result.ADDED, result),
        () -> assertEquals(shown, diagram.multi(sale.getId()).orElseThrow()));
  }

  /**
   * A classifier keeps the size, the colour and the display it has in another diagram, and its links their colour.
   */
  @Test
  @DisplayName("Add to diagram: a classifier and its links keep their size and colour of another diagram")
  void testOtherDiagram() {
    final Diagram other = project.addDiagram(new Diagram("Other"));
    other.putNode(order.getId(), new NodeLayout(ELSEWHERE, OTHER_COLOR, ClassifierDisplay.DEFAULT));
    other.putEdge(uses.getId(), EdgeLayout.of(OTHER_COLOR));
    other.putMulti(sale.getId(), new MultiLayout(Rectangle.EMPTY, OTHER_COLOR, Map.of()));
    AddToDiagram.add(project, diagram, order, WHERE, COLOR);
    assertAll(
        () -> assertEquals(new NodeLayout(new Rectangle(WHERE.x(), WHERE.y(), ELSEWHERE.width(), ELSEWHERE.height()),
                                          OTHER_COLOR, ClassifierDisplay.DEFAULT), diagram.node(order.getId()).get()),
        () -> assertEquals(OTHER_COLOR, diagram.edge(uses.getId()).orElseThrow().color()),
        () -> assertEquals(OTHER_COLOR, diagram.multi(sale.getId()).orElseThrow().color()));
  }

  /**
   * An association class comes with the line of its association and its dashed line when the diagram shows both ends
   * of its association, without them otherwise; adding the missing end shows them; an association class whose class
   * the diagram does not show stays hidden.
   */
  @Test
  @DisplayName("Add to diagram: an association class comes with its lines when the ends of its association are shown")
  void testAssociationClass() {
    final AssociationClass other = project.getModel().add(new AssociationClass(project.getModel().nextId(), "Other",
                                                                               customer, product));
    final AddToDiagram.Result added = AddToDiagram.add(project, diagram, line, WHERE, COLOR);
    final boolean withoutEnd = diagram.edge(line.getId()).isPresent()
                               || diagram.edge(Diagram.classLineKey(line.getId())).isPresent();
    AddToDiagram.add(project, diagram, order, WHERE, COLOR);
    assertAll(
        () -> assertEquals(AddToDiagram.Result.ADDED, added),
        () -> assertFalse(withoutEnd),
        () -> assertEquals(new Point(WHERE.x(), WHERE.y()), diagram.node(line.getId()).orElseThrow().bounds()
            .location(), "the class shown keeps its place"),
        () -> assertTrue(diagram.edge(line.getId()).isPresent()),
        () -> assertTrue(diagram.edge(Diagram.classLineKey(line.getId())).isPresent()),
        () -> assertFalse(diagram.shows(other.getId()), "an association class not shown stays hidden"));
  }

  /**
   * A relation is added only when the diagram shows all its classifiers; an element shown is not added again.
   */
  @Test
  @DisplayName("Add to diagram: a relation needs its classifiers shown; an element shown is not added twice")
  void testRelation() {
    final AddToDiagram.Result missing = AddToDiagram.add(project, diagram, uses, WHERE, COLOR);
    final AddToDiagram.Result shownClassifier = AddToDiagram.add(project, diagram, customer, WHERE, COLOR);
    AddToDiagram.add(project, diagram, order, WHERE, COLOR);
    diagram.hide(uses.getId());
    final AddToDiagram.Result added = AddToDiagram.add(project, diagram, uses, WHERE, COLOR);
    final AddToDiagram.Result shownRelation = AddToDiagram.add(project, diagram, uses, WHERE, COLOR);
    diagram.hide(sale.getId());
    final AddToDiagram.Result multi = AddToDiagram.add(project, diagram, sale, WHERE, COLOR);
    assertAll(
        () -> assertEquals(AddToDiagram.Result.MISSING_ENDS, missing),
        () -> assertEquals(AddToDiagram.Result.SHOWN, shownClassifier),
        () -> assertEquals(new Rectangle(SHOWN_AT, SHOWN_AT, AddToDiagram.NEW_WIDTH, 0),
                           diagram.node(customer.getId()).orElseThrow().bounds()),
        () -> assertEquals(AddToDiagram.Result.ADDED, added),
        () -> assertEquals(AddToDiagram.Result.SHOWN, shownRelation),
        () -> assertEquals(AddToDiagram.Result.ADDED, multi),
        () -> assertTrue(diagram.multi(sale.getId()).isPresent()));
  }


  /**
   * A relation or an association class created is shown by every diagram that shows its classifiers, the lines of
   * the association class with its class; a diagram missing a classifier gets nothing.
   */
  @Test
  @DisplayName("Add to diagram: a relation created appears in every diagram showing its classifiers")
  void testSpread() {
    AddToDiagram.add(project, diagram, order, WHERE, COLOR);
    diagram.hide(line.getId());
    final AddToDiagram.Result relation = AddToDiagram.add(project, diagram, uses, WHERE, COLOR);
    final Diagram partial = project.addDiagram(new Diagram("Partial"));
    partial.putNode(customer.getId(), new NodeLayout(ELSEWHERE, OTHER_COLOR, ClassifierDisplay.DEFAULT));
    final Diagram complete = project.addDiagram(new Diagram("Complete"));
    for (final UmlClass shown : List.of(customer, order)) {
      complete.putNode(shown.getId(), new NodeLayout(ELSEWHERE, OTHER_COLOR, ClassifierDisplay.DEFAULT));
    }
    final EdgeLayout kept = EdgeLayout.of(OTHER_COLOR);
    complete.putEdge(line.getId(), kept);
    final Dependency later = project.getModel().add(new Dependency(project.getModel().nextId(), customer, order));
    AddToDiagram.spread(project, uses);
    AddToDiagram.spread(project, line);
    AddToDiagram.spread(project, later);
    assertAll(
        () -> assertEquals(AddToDiagram.Result.SHOWN, relation),
        () -> assertSame(kept, complete.edge(line.getId()).orElseThrow(), "a line shown keeps its layout"),
        () -> assertTrue(complete.edge(later.getId()).isPresent()),
        () -> assertTrue(diagram.edge(later.getId()).isPresent()),
        () -> assertFalse(partial.shows(later.getId())),
        () -> assertTrue(diagram.node(line.getId()).isPresent(), "the diagram showing the ends gets the class"),
        () -> assertTrue(diagram.edge(line.getId()).isPresent()),
        () -> assertTrue(diagram.edge(Diagram.classLineKey(line.getId())).isPresent()),
        () -> assertTrue(complete.edge(line.getId()).isPresent()),
        () -> assertTrue(complete.node(line.getId()).isPresent()),
        () -> assertFalse(complete.shows(uses.getId()), "Product is not shown"),
        () -> assertFalse(partial.shows(line.getId())));
  }

  /**
   * A note of the project is shown by another diagram with its size, its colour, its text and its lines, straight,
   * at the point given; a note shown already is not added twice (issue #116 of GitHub).
   */
  @Test
  @DisplayName("Add to diagram: a note shown by a diagram is shown by another one with its lines")
  void testNote() {
    final Diagram other = project.addDiagram(new Diagram("Other"));
    final Note.Link routed = new Note.Link(order.getId(), new EdgeLayout(
        OTHER_COLOR, List.of(new Point(1, 1), new Point(2, 2)), null, List.of(), List.of()));
    other.addNote(new Note(1, "Shared", ELSEWHERE, OTHER_COLOR, List.of(routed)));
    final AddToDiagram.Result added = AddToDiagram.addNote(project, diagram, 1, WHERE);
    final AddToDiagram.Result shown = AddToDiagram.addNote(project, diagram, 1, WHERE);
    assertAll(
        () -> assertEquals(AddToDiagram.Result.ADDED, added),
        () -> assertEquals(AddToDiagram.Result.SHOWN, shown),
        () -> assertEquals(List.of(new Note(1, "Shared", Rectangle.of(WHERE, ELSEWHERE.size()), OTHER_COLOR,
                                            List.of(new Note.Link(order.getId(), EdgeLayout.of(OTHER_COLOR))))),
                           diagram.getNotes()));
  }

  /**
   * A relation whose classifier is hidden keeps its place in the diagram, but is not shown there; nor is an element
   * that the diagrams do not draw, such as a constraint.
   */
  @Test
  @DisplayName("Add to diagram: a relation is shown with its classifiers only, even if the diagram keeps its route")
  void testShown() {
    AddToDiagram.add(project, diagram, order, WHERE, COLOR);
    final boolean before = AddToDiagram.isShown(diagram, uses);
    diagram.hide(order.getId());
    final Constraint constraint = new Constraint(project.getModel().nextId(), "xor", List.of(customer));
    assertAll(
        () -> assertTrue(before),
        () -> assertTrue(diagram.shows(uses.getId())),
        () -> assertFalse(AddToDiagram.isShown(diagram, uses)),
        () -> assertEquals(AddToDiagram.Result.MISSING_ENDS, AddToDiagram.add(project, diagram, uses, WHERE, COLOR)),
        () -> assertTrue(AddToDiagram.isShown(diagram, sale), "the diamond stays"),
        () -> assertTrue(AddToDiagram.isShown(diagram, customer)),
        () -> assertFalse(AddToDiagram.isShown(diagram, constraint)));
  }

}
