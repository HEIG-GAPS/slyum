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
import ch.heig.sipa.slyum.model.uml.AggregationKind;
import ch.heig.sipa.slyum.model.uml.AssociationClass;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.ClassEntity;
import ch.heig.sipa.slyum.model.uml.ClassModel;
import ch.heig.sipa.slyum.model.uml.Dependency;
import ch.heig.sipa.slyum.model.uml.EntityDisplay;
import ch.heig.sipa.slyum.model.uml.Inheritance;
import ch.heig.sipa.slyum.model.uml.Multi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
  private ClassEntity customer;
  /** Order. */
  private ClassEntity order;
  /** Product. */
  private ClassEntity product;
  /** Invoice, shown by no diagram. */
  private ClassEntity invoice;
  /** The association of Order with Customer. */
  private Binary places;
  /** Its association class. */
  private AssociationClass line;
  /** The dependency of Order on Product. */
  private Dependency uses;
  /** The generalization of Order towards Invoice. */
  private Inheritance specializes;
  /** The n-ary association of Customer, Order and Product. */
  private Multi sale;

  /**
   * Builds the project of the tests.
   */
  @BeforeEach
  void setUp() {
    project = new Project("Shop");
    final ClassModel model = project.getModel();
    customer = model.add(new ClassEntity(model.nextId(), "Customer"));
    order = model.add(new ClassEntity(model.nextId(), "Order"));
    product = model.add(new ClassEntity(model.nextId(), "Product"));
    invoice = model.add(new ClassEntity(model.nextId(), "Invoice"));
    places = model.add(new Binary(model.nextId(), AggregationKind.NONE, order, customer));
    line = model.add(new AssociationClass(model.nextId(), "Line", places));
    uses = model.add(new Dependency(model.nextId(), order, product));
    specializes = model.add(new Inheritance(model.nextId(), order, invoice));
    sale = model.add(new Multi(model.nextId(), List.of(customer, order, product)));
    diagram = project.addDiagram(new Diagram("Main"));
    for (final ClassEntity shown : List.of(customer, product)) {
      diagram.putNode(shown.getId(), new NodeLayout(new Rectangle(SHOWN_AT, SHOWN_AT, AddToDiagram.NEW_WIDTH, 0),
                                                    AddToDiagram.NEW_COLOR, EntityDisplay.DEFAULT));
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
        () -> assertEquals(EdgeLayout.of(AddToDiagram.NEW_LINK_COLOR), diagram.edge(places.getId()).orElseThrow()),
        () -> assertTrue(diagram.shows(uses.getId())),
        () -> assertTrue(diagram.multi(sale.getId()).isPresent()),
        () -> assertFalse(diagram.shows(specializes.getId()), "Invoice is not shown"),
        () -> assertEquals(new Point((WHERE.x() + SHOWN_AT) / 2, (WHERE.y() + SHOWN_AT) / 2 + AddToDiagram.CLASS_BELOW),
                           diagram.node(line.getId()).orElseThrow().bounds().location(),
                           "the association class comes with its association, under its classifiers"),
        () -> assertTrue(diagram.edge(line.getId()).isPresent()));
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
    other.putNode(order.getId(), new NodeLayout(ELSEWHERE, OTHER_COLOR, EntityDisplay.DEFAULT));
    other.putEdge(uses.getId(), EdgeLayout.of(OTHER_COLOR));
    other.putMulti(sale.getId(), new MultiLayout(Rectangle.EMPTY, OTHER_COLOR, Map.of()));
    AddToDiagram.add(project, diagram, order, WHERE, COLOR);
    assertAll(
        () -> assertEquals(new NodeLayout(new Rectangle(WHERE.x(), WHERE.y(), ELSEWHERE.width(), ELSEWHERE.height()),
                                          OTHER_COLOR, EntityDisplay.DEFAULT), diagram.node(order.getId()).get()),
        () -> assertEquals(OTHER_COLOR, diagram.edge(uses.getId()).orElseThrow().color()),
        () -> assertEquals(OTHER_COLOR, diagram.multi(sale.getId()).orElseThrow().color()));
  }

  /**
   * An association class comes with its dashed line when its association is shown; an association comes with the
   * line of its association class when the class is shown.
   */
  @Test
  @DisplayName("Add to diagram: an association class comes with its line when its association is shown")
  void testAssociationClass() {
    AddToDiagram.add(project, diagram, order, WHERE, COLOR);
    AddToDiagram.add(project, diagram, line, WHERE, COLOR);
    final boolean classLine = diagram.edge(line.getId()).isPresent();
    diagram.hide(places.getId());
    diagram.hide(line.getId());
    AddToDiagram.add(project, diagram, line, WHERE, COLOR);
    final boolean withoutAssociation = diagram.edge(line.getId()).isPresent();
    final AddToDiagram.Result association = AddToDiagram.add(project, diagram, places, WHERE, COLOR);
    assertAll(
        () -> assertTrue(classLine),
        () -> assertFalse(withoutAssociation),
        () -> assertEquals(AddToDiagram.Result.ADDED, association),
        () -> assertTrue(diagram.edge(line.getId()).isPresent()));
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
   * A relation created is shown by every diagram that shows its classifiers, with its association class; a diagram
   * that shows the association already gets its association class; a diagram missing a classifier gets nothing.
   */
  @Test
  @DisplayName("Add to diagram: a relation created appears in every diagram showing its classifiers")
  void testSpread() {
    AddToDiagram.add(project, diagram, order, WHERE, COLOR);
    diagram.hide(line.getId());
    final Diagram partial = project.addDiagram(new Diagram("Partial"));
    partial.putNode(customer.getId(), new NodeLayout(ELSEWHERE, OTHER_COLOR, EntityDisplay.DEFAULT));
    final Diagram complete = project.addDiagram(new Diagram("Complete"));
    for (final ClassEntity shown : List.of(customer, order)) {
      complete.putNode(shown.getId(), new NodeLayout(ELSEWHERE, OTHER_COLOR, EntityDisplay.DEFAULT));
    }
    AddToDiagram.spread(project, places);
    assertAll(
        () -> assertTrue(diagram.node(line.getId()).isPresent(), "the association shown gets its class"),
        () -> assertTrue(diagram.edge(line.getId()).isPresent()),
        () -> assertTrue(complete.edge(places.getId()).isPresent()),
        () -> assertTrue(complete.node(line.getId()).isPresent()),
        () -> assertFalse(partial.shows(places.getId())));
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

}
