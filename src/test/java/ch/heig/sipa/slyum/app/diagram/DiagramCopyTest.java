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
import ch.heig.sipa.slyum.model.uml.ClassifierDisplay;
import ch.heig.sipa.slyum.model.uml.Dependency;
import ch.heig.sipa.slyum.model.uml.Element;
import ch.heig.sipa.slyum.model.uml.Multi;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link DiagramCopy}: the elements of a diagram, or of a part of it, shown by
 * another diagram (issue 127 of GitLab).
 *
 * <p>The diagram of the tests shows Customer, Order and Product, the association class Line of Order and Customer,
 * the n-ary association of the three classes, a note attached to Order and to Product; a dependency of Order on
 * Product is hidden.</p>
 */
final class DiagramCopyTest {

  /** The colour of everything. */
  private static final Rgb COLOR = Rgb.parse("#123456");
  /** The size and the distance of the elements. */
  private static final double SIZE = 100;
  /** The number of elements shown: four classifiers and the n-ary association. */
  private static final int SHOWN = 5;
  /** A route with labels. */
  private static final EdgeLayout ROUTE = new EdgeLayout(
      COLOR, List.of(new Point(0, 0), new Point(SIZE, SIZE)), new Rectangle(1, 2, SIZE, SIZE),
      List.of(new Rectangle(2, 1, 1, 1)), List.of(new Rectangle(1, 1, 1, 1)));

  /** The project. */
  private Project project;
  /** The diagram copied. */
  private Diagram diagram;
  /** The diagram into which the copy is pasted. */
  private Diagram target;
  /** Customer. */
  private UmlClass customer;
  /** Order. */
  private UmlClass order;
  /** Product. */
  private UmlClass product;
  /** Line. */
  private AssociationClass line;
  /** The dependency hidden. */
  private Dependency uses;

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
    line = model.add(new AssociationClass(model.nextId(), "Line", order, customer));
    final Multi sale = model.add(new Multi(model.nextId(), List.of(customer, order, product)));
    uses = model.add(new Dependency(model.nextId(), order, product));
    diagram = project.addDiagram(new Diagram("Main"));
    target = project.addDiagram(new Diagram("Other"));
    double x = 0;
    for (final UmlClass shown : List.of(customer, order, product, line)) {
      diagram.putNode(shown.getId(), new NodeLayout(new Rectangle(x, 0, SIZE, SIZE), COLOR,
                                                    ClassifierDisplay.DEFAULT));
      x += SIZE;
    }
    diagram.putEdge(line.getId(), ROUTE);
    diagram.putEdge(Diagram.classLineKey(line.getId()), EdgeLayout.of(COLOR));
    diagram.putMulti(sale.getId(), new MultiLayout(new Rectangle(0, SIZE, SIZE, SIZE), COLOR,
                                                   Map.of(order.getId(), ROUTE)));
    diagram.addNote(new Note(project.nextId(), "Why", new Rectangle(0, 2 * SIZE, SIZE, SIZE), COLOR,
                             List.of(new Note.Link(order.getId(), ROUTE),
                                     new Note.Link(product.getId(), EdgeLayout.of(COLOR)))));
  }

  /**
   * Copies a part of the diagram and pastes it into the other one.
   *
   * @param chosen the classifiers chosen.
   *
   * @return what is selected in the other diagram.
   */
  private List<Selected> paste(final UmlClass... chosen) {
    return DiagramCopy.paste(project, part(chosen), target);
  }

  /**
   * Copies a part of the diagram, with its note.
   *
   * @param chosen the classifiers chosen.
   *
   * @return the part.
   */
  private Diagram part(final UmlClass... chosen) {
    return DiagramCopy.part(project, diagram, Stream.of(chosen).map(UmlClass::getId).toList(), diagram.getNotes());
  }

  /**
   * A diagram copied shows the same elements, at the same places, nothing being added to the model nor to the notes of
   * the project; the layout of the copy then changes alone.
   */
  @Test
  @DisplayName("Copy of a diagram: the same elements at the same places, nothing added to the project")
  void testAll() {
    final List<Element> elements = project.getModel().getElements();
    DiagramCopy.all(diagram, target);
    final boolean same = diagram.getNodes().equals(target.getNodes()) && diagram.getEdges().equals(target.getEdges())
                         && diagram.getMultis().equals(target.getMultis());
    target.hide(order.getId());
    assertAll(
        () -> assertTrue(same),
        () -> assertEquals(elements, project.getModel().getElements()),
        () -> assertEquals(diagram.getNotes(), target.getNotes()),
        () -> assertEquals(1, project.getNotes().size()),
        () -> assertTrue(diagram.shows(order.getId())));
  }

  /**
   * A whole selection pasted into an empty diagram shows the same elements with their layouts, the relation hidden
   * where it was copied staying hidden; everything is selected.
   */
  @Test
  @DisplayName("Paste: the same elements, with their layouts; a relation hidden in the original stays hidden")
  void testPaste() {
    final int elements = project.getModel().getElements().size();
    final List<Selected> selected = paste(customer, order, product, line);
    assertAll(
        () -> assertEquals(elements, project.getModel().getElements().size()),
        () -> assertEquals(diagram.getNodes(), target.getNodes()),
        () -> assertEquals(diagram.getEdges(), target.getEdges()),
        () -> assertEquals(diagram.getMultis(), target.getMultis()),
        () -> assertEquals(diagram.getNotes(), target.getNotes()),
        () -> assertFalse(target.shows(uses.getId())),
        () -> assertEquals(SHOWN + 1, selected.size(), "four classifiers, the n-ary association and the note"));
  }

  /**
   * A part leaves out the relations whose ends are not all chosen; pasted again, it changes nothing and is selected.
   */
  @Test
  @DisplayName("Paste: a part has no relation without all its ends; pasted twice, it is shown once")
  void testPart() {
    final Diagram part = part(order, line);
    DiagramCopy.paste(project, part, target);
    final Map<Integer, NodeLayout> once = target.getNodes();
    final List<Selected> again = DiagramCopy.paste(project, part, target);
    assertAll(
        () -> assertEquals(Set.of(order.getId(), line.getId()), part.getNodes().keySet()),
        () -> assertTrue(part.getEdges().isEmpty()),
        () -> assertTrue(part.getMultis().isEmpty()),
        () -> assertEquals(once, target.getNodes()),
        () -> assertEquals(List.of(Selected.element(order.getId()), Selected.element(line.getId()), Selected.note(0)),
                           again));
  }

  /**
   * What the diagram shows already keeps its place: the lines towards it are straight; what is placed is shifted by
   * the grid, of the default size without grid, when its place is taken.
   */
  @Test
  @DisplayName("Paste: what is shown keeps its place, the rest is shifted by the grid if its place is taken")
  void testPlaces() {
    final NodeLayout elsewhere = new NodeLayout(new Rectangle(SIZE, 0, 1, 1), Rgb.WHITE, ClassifierDisplay.DEFAULT);
    target.setGridSize(0);
    target.putNode(customer.getId(), elsewhere);
    paste(customer, order, product, line);
    final double grid = Diagram.DEFAULT_GRID;
    final Note note = target.getNotes().getFirst();
    assertAll(
        () -> assertEquals(elsewhere, target.node(customer.getId()).orElseThrow()),
        () -> assertEquals(new Rectangle(SIZE + grid, grid, SIZE, SIZE),
                           target.node(order.getId()).orElseThrow().bounds()),
        () -> assertEquals(EdgeLayout.of(COLOR), target.edge(line.getId()).orElseThrow()),
        () -> assertEquals(new MultiLayout(Rectangle.EMPTY, COLOR, Map.of()),
                           target.getMultis().values().iterator().next()),
        () -> assertEquals(ROUTE.translate(grid, grid), note.links().getFirst().route()),
        () -> assertEquals(new Rectangle(grid, 2 * SIZE + grid, SIZE, SIZE), note.bounds()));
  }

  /**
   * As when a classifier is added from the tree, the relations between what is pasted and what the diagram showed
   * before appear, an association class with them.
   */
  @Test
  @DisplayName("Paste: the relations to the classifiers shown before appear, with their association class")
  void testJoin() {
    for (final UmlClass shown : List.of(customer, product)) {
      target.putNode(shown.getId(), diagram.node(shown.getId()).orElseThrow());
    }
    paste(order);
    assertAll(
        () -> assertTrue(target.edge(uses.getId()).isPresent()),
        () -> assertEquals(1, target.getMultis().size()),
        () -> assertTrue(target.node(line.getId()).isPresent()),
        () -> assertTrue(target.edge(Diagram.classLineKey(line.getId())).isPresent()));
  }

  /**
   * What was deleted from the project since it was copied is not pasted; a note has its text and its attachments of
   * now.
   */
  @Test
  @DisplayName("Paste: what was deleted since the copy is ignored, a note has its present text")
  void testDeleted() {
    final Diagram part = part(customer, order, product, line);
    final int note = diagram.getNotes().getFirst().id();
    project.setNoteText(note, "Because");
    project.getModel().remove(product);
    final List<Selected> selected = DiagramCopy.paste(project, part, target);
    final String text = target.getNotes().getFirst().text();
    target.removeNote(0);
    project.removeNote(note);
    DiagramCopy.paste(project, part, target);
    assertAll(
        () -> assertEquals(Set.of(customer.getId(), order.getId(), line.getId()), target.getNodes().keySet()),
        () -> assertFalse(selected.contains(Selected.element(product.getId()))),
        () -> assertEquals("Because", text),
        () -> assertTrue(target.getNotes().isEmpty()));
  }

  /**
   * The lines that the diagram shows already keep their route: pasting everything again changes nothing, and an n-ary
   * association whose diamond stayed in the diagram is not shown again with the class that joins it.
   */
  @Test
  @DisplayName("Paste: the relations shown already keep their route")
  void testLinesShown() {
    final Diagram part = part(customer, order, product, line);
    DiagramCopy.paste(project, part, target);
    final int sale = target.getMultis().keySet().iterator().next();
    final MultiLayout moved = new MultiLayout(new Rectangle(1, 1, 1, 1), Rgb.WHITE, Map.of());
    target.putEdge(line.getId(), EdgeLayout.of(Rgb.WHITE));
    target.putMulti(sale, moved);
    DiagramCopy.paste(project, part, target);
    final Diagram other = project.addDiagram(new Diagram("Third"));
    other.putNode(customer.getId(), diagram.node(customer.getId()).orElseThrow());
    other.putNode(product.getId(), diagram.node(product.getId()).orElseThrow());
    other.putMulti(sale, moved);
    DiagramCopy.paste(project, part(order), other);
    assertAll(
        () -> assertEquals(EdgeLayout.of(Rgb.WHITE), target.edge(line.getId()).orElseThrow()),
        () -> assertEquals(moved, target.multi(sale).orElseThrow()),
        () -> assertEquals(moved, other.multi(sale).orElseThrow()));
  }

  /**
   * An identifier given to a class since the copy, after an undo, is no line any more: the line is ignored.
   */
  @Test
  @DisplayName("Paste: a line whose identifier is now the one of a class is ignored")
  void testReusedIdentifier() {
    final Diagram part = part(customer, order);
    part.putEdge(product.getId(), ROUTE);
    DiagramCopy.paste(project, part, target);
    assertTrue(target.edge(product.getId()).isEmpty());
  }

}
