package ch.heig.sipa.slyum.model.project;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.uml.ClassifierDisplay;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Diagram}: its properties, the layouts of its nodes, links and n-ary associations, its notes, and the
 * notifications of its changes.
 */
final class DiagramTest {

  /** The last identifier given to a note of the tests. */
  private static final AtomicInteger NOTES = new AtomicInteger();
  /** The identifier of a classifier. */
  private static final int NODE = 1;
  /** The identifier of a relation. */
  private static final int EDGE = 2;
  /** The identifier of an n-ary association. */
  private static final int MULTI = 3;
  /** The identifier of an element that is not shown. */
  private static final int HIDDEN = 4;
  /** The size of the grid of the tests. */
  private static final int GRID = 20;
  /** The size of the nodes of the tests. */
  private static final double SIZE = 40;
  /** The bounds of the nodes of the tests. */
  private static final Rectangle BOUNDS = new Rectangle(0, 0, SIZE, SIZE);
  /** The layout of a node. */
  private static final NodeLayout NODE_LAYOUT = new NodeLayout(BOUNDS, Rgb.WHITE, ClassifierDisplay.DEFAULT);
  /** The layout of a link. */
  private static final EdgeLayout EDGE_LAYOUT = EdgeLayout.of(Rgb.BLACK);
  /** The layout of an n-ary association. */
  private static final MultiLayout MULTI_LAYOUT = new MultiLayout(BOUNDS, Rgb.BLACK, Map.of(NODE, EDGE_LAYOUT));

  /**
   * Creates a diagram that records its notifications.
   *
   * @param changes receives the diagram at each notification.
   *
   * @return the diagram.
   */
  private static Diagram recorded(final List<Diagram> changes) {
    final Diagram diagram = new Diagram("Main");
    diagram.addListener(changes::add);
    return diagram;
  }

  /**
   * Returns a note linked to elements.
   *
   * @param text the text.
   * @param ids the identifiers of the elements.
   *
   * @return the note.
   */
  private static Note note(final String text, final int... ids) {
    final List<Note.Link> links = new ArrayList<>();
    for (final int id : ids) {
      links.add(new Note.Link(id, EDGE_LAYOUT));
    }
    return new Note(NOTES.incrementAndGet(), text, BOUNDS, Rgb.WHITE, links);
  }

  /**
   * The name, the state and the grid change and notify the listeners; a negative grid is rejected.
   */
  @Test
  @DisplayName("Diagram: the name, the version, the state and the grid change and notify; a negative grid is rejected")
  void testProperties() {
    final List<Diagram> changes = new ArrayList<>();
    final Diagram diagram = recorded(changes);
    final boolean openByDefault = diagram.isOpen();
    final int defaultGrid = diagram.getGridSize();
    final String versionByDefault = diagram.getVersion();
    diagram.setName("Overview");
    diagram.setVersion("1.2");
    diagram.setOpen(false);
    diagram.setGridSize(GRID);
    diagram.setGridSize(0);
    assertAll(
        () -> assertTrue(openByDefault),
        () -> assertEquals(Diagram.DEFAULT_GRID, defaultGrid),
        () -> assertEquals("Overview", diagram.getName()),
        () -> assertEquals("", versionByDefault),
        () -> assertEquals("1.2", diagram.getVersion()),
        () -> assertFalse(diagram.isOpen()),
        () -> assertEquals(0, diagram.getGridSize()),
        () -> assertEquals(2 + 2 + 1, changes.size()),
        () -> assertThrows(IllegalArgumentException.class, () -> diagram.setGridSize(-1)),
        () -> assertThrows(NullPointerException.class, () -> new Diagram(null)),
        () -> assertThrows(NullPointerException.class, () -> diagram.setName(null)),
        () -> assertThrows(NullPointerException.class, () -> diagram.setVersion(null)),
        () -> assertThrows(NullPointerException.class, () -> diagram.addListener(null)));
  }

  /**
   * A diagram has a type, the UML class diagram by default.
   */
  @Test
  @DisplayName("Diagram: a diagram has a type, fixed at its creation, the UML class diagram by default")
  void testType() {
    assertAll(
        () -> assertSame(DiagramType.UML_CLASS, new Diagram("Main").getType()),
        () -> assertSame(DiagramType.UML_CLASS, new Diagram("Main", DiagramType.UML_CLASS).getType()),
        () -> assertThrows(NullPointerException.class, () -> new Diagram("Main", null)),
        () -> assertThrows(NullPointerException.class, () -> new Diagram(null, DiagramType.DEFAULT)));
  }

  /**
   * A diagram shows a model of its project, the first one by default.
   */
  @Test
  @DisplayName("Diagram: a diagram shows a model of its project, the first one by default")
  void testModel() {
    assertAll(
        () -> assertEquals(UmlModel.DEFAULT_ID, new Diagram("Main").getModelId()),
        () -> assertEquals(UmlModel.DEFAULT_ID, new Diagram("Main", DiagramType.UML_CLASS).getModelId()),
        () -> assertEquals(2, new Diagram("Other", DiagramType.UML_CLASS, 2).getModelId()));
  }

  /**
   * A listener removed is no longer notified.
   */
  @Test
  @DisplayName("Diagram: a listener removed is no longer notified")
  void testRemoveListener() {
    final List<Diagram> changes = new ArrayList<>();
    final Diagram diagram = new Diagram("Main");
    final Consumer<Diagram> listener = changes::add;
    diagram.addListener(listener);
    diagram.removeListener(listener);
    diagram.setOpen(false);
    assertTrue(changes.isEmpty());
  }

  /**
   * The layouts of the nodes, links and n-ary associations are put, found and copied.
   */
  @Test
  @DisplayName("Diagram: the layouts of the nodes, links and n-ary associations are put, found and copied")
  void testLayouts() {
    final List<Diagram> changes = new ArrayList<>();
    final Diagram diagram = recorded(changes);
    diagram.putNode(NODE, NODE_LAYOUT);
    diagram.putEdge(EDGE, EDGE_LAYOUT);
    diagram.putMulti(MULTI, MULTI_LAYOUT);
    final Map<Integer, NodeLayout> nodes = diagram.getNodes();
    assertAll(
        () -> assertEquals(Map.of(NODE, NODE_LAYOUT), nodes),
        () -> assertEquals(Map.of(EDGE, EDGE_LAYOUT), diagram.getEdges()),
        () -> assertEquals(Map.of(MULTI, MULTI_LAYOUT), diagram.getMultis()),
        () -> assertSame(NODE_LAYOUT, diagram.node(NODE).orElseThrow()),
        () -> assertSame(EDGE_LAYOUT, diagram.edge(EDGE).orElseThrow()),
        () -> assertSame(MULTI_LAYOUT, diagram.multi(MULTI).orElseThrow()),
        () -> assertTrue(diagram.node(EDGE).isEmpty()),
        () -> assertTrue(diagram.edge(NODE).isEmpty()),
        () -> assertTrue(diagram.multi(NODE).isEmpty()),
        () -> assertEquals(2 + 1, changes.size()),
        () -> assertThrows(UnsupportedOperationException.class, nodes::clear),
        () -> assertThrows(NullPointerException.class, () -> diagram.putNode(NODE, null)),
        () -> assertThrows(NullPointerException.class, () -> diagram.putEdge(EDGE, null)),
        () -> assertThrows(NullPointerException.class, () -> diagram.putMulti(MULTI, null)));
  }

  /**
   * A diagram shows the elements of its nodes, links and n-ary associations only.
   */
  @Test
  @DisplayName("Diagram: it shows the elements of its nodes, links and n-ary associations only")
  void testShows() {
    final Diagram diagram = new Diagram("Main");
    diagram.putNode(NODE, NODE_LAYOUT);
    diagram.putEdge(EDGE, EDGE_LAYOUT);
    diagram.putMulti(MULTI, MULTI_LAYOUT);
    assertAll(
        () -> assertTrue(diagram.shows(NODE)),
        () -> assertTrue(diagram.shows(EDGE)),
        () -> assertTrue(diagram.shows(MULTI)),
        () -> assertFalse(diagram.shows(HIDDEN)));
  }

  /**
   * Hiding an element removes its layout, whatever its kind; the lines of the notes attached to it are kept, so that
   * they appear again with it (issue #116 of GitHub).
   */
  @Test
  @DisplayName("Diagram: hiding an element removes its layout and keeps the lines of the notes attached to it")
  void testHide() {
    final List<Diagram> changes = new ArrayList<>();
    final Diagram diagram = recorded(changes);
    diagram.putNode(NODE, NODE_LAYOUT);
    diagram.putEdge(EDGE, EDGE_LAYOUT);
    diagram.putMulti(MULTI, MULTI_LAYOUT);
    diagram.addNote(note("Linked", NODE, EDGE));
    final int before = changes.size();
    assertAll(
        () -> assertTrue(diagram.hide(NODE)),
        () -> assertTrue(diagram.hide(EDGE)),
        () -> assertTrue(diagram.hide(MULTI)),
        () -> assertEquals(List.of(NODE, EDGE), diagram.getNotes().getFirst().links().stream()
                                                       .map(Note.Link::elementId).toList()),
        () -> assertFalse(diagram.shows(NODE) || diagram.shows(EDGE) || diagram.shows(MULTI)),
        () -> assertEquals(before + 2 + 1, changes.size()));
  }

  /**
   * Detaching an element, removed from the model, removes the lines of the notes attached to it and notifies; an
   * element attached to no note changes nothing.
   */
  @Test
  @DisplayName("Diagram: detaching an element removes the lines of the notes attached to it and notifies")
  void testDetach() {
    final List<Diagram> changes = new ArrayList<>();
    final Diagram diagram = recorded(changes);
    diagram.addNote(note("Linked", HIDDEN, NODE));
    diagram.addNote(note("Other", NODE));
    final int before = changes.size();
    assertAll(
        () -> assertTrue(diagram.detach(HIDDEN)),
        () -> assertEquals(List.of(NODE), diagram.getNotes().getFirst().links().stream()
                                                 .map(Note.Link::elementId).toList()),
        () -> assertEquals(1, diagram.getNotes().get(1).links().size()),
        () -> assertEquals(before + 1, changes.size()),
        () -> assertFalse(diagram.detach(HIDDEN)),
        () -> assertEquals(before + 1, changes.size()));
  }

  /**
   * Hiding an element neither shown nor attached changes nothing and does not notify.
   */
  @Test
  @DisplayName("Diagram: hiding an element neither shown nor attached does not notify")
  void testHideNothing() {
    final List<Diagram> changes = new ArrayList<>();
    final Diagram diagram = recorded(changes);
    diagram.addNote(note("Free"));
    final int before = changes.size();
    assertAll(
        () -> assertFalse(diagram.hide(HIDDEN)),
        () -> assertEquals(before, changes.size()));
  }

  /**
   * The notes are added at the end, replaced and removed, and notify the listeners.
   */
  @Test
  @DisplayName("Diagram: a note is added once, replaced by a note of its identifier, removed, and notifies")
  void testNotes() {
    final List<Diagram> changes = new ArrayList<>();
    final Diagram diagram = recorded(changes);
    final Note first = note("First");
    final Note second = note("Second");
    final int firstIndex = diagram.addNote(first);
    final int secondIndex = diagram.addNote(second);
    final Note replacement = first.withText("Replaced");
    diagram.setNote(firstIndex, replacement);
    final Note removed = diagram.removeNote(secondIndex);
    final List<Note> notes = diagram.getNotes();
    assertAll(
        () -> assertEquals(0, firstIndex),
        () -> assertEquals(1, secondIndex),
        () -> assertSame(second, removed),
        () -> assertEquals(List.of(replacement), diagram.getNotes()),
        () -> assertEquals(2 + 2, changes.size()),
        () -> assertThrows(UnsupportedOperationException.class, notes::clear),
        () -> assertThrows(NullPointerException.class, () -> diagram.addNote(null)),
        () -> assertThrows(NullPointerException.class, () -> diagram.setNote(0, null)),
        () -> assertThrows(IndexOutOfBoundsException.class, () -> diagram.removeNote(1)),
        () -> assertEquals(OptionalInt.of(0), diagram.indexOfNote(first.id())),
        () -> assertEquals(OptionalInt.empty(), diagram.indexOfNote(second.id())),
        () -> assertThrows(IllegalArgumentException.class, () -> diagram.addNote(first)),
        () -> assertThrows(IllegalArgumentException.class, () -> diagram.setNote(0, second)));
  }

  /**
   * The route of a link keeps its points.
   */
  @Test
  @DisplayName("Diagram: the route of a link put in the diagram keeps its points")
  void testRoute() {
    final Diagram diagram = new Diagram("Main");
    final List<Point> route = List.of(Point.ORIGIN, new Point(SIZE, SIZE));
    diagram.putEdge(EDGE, EDGE_LAYOUT.withPoints(route));
    assertEquals(route, diagram.edge(EDGE).orElseThrow().points());
  }

  /**
   * The order of drawing of the classifiers changes, and only a real change is notified.
   */
  @Test
  @DisplayName("Order: the classifiers of a diagram are brought to the front or sent to the back")
  void testOrder() {
    final List<Diagram> changes = new ArrayList<>();
    final Diagram diagram = recorded(changes);
    diagram.putNode(NODE, NODE_LAYOUT);
    diagram.putNode(HIDDEN, NODE_LAYOUT);
    changes.clear();
    final boolean front = diagram.order(Set.of(NODE), ZOrder.FRONT);
    final boolean again = diagram.order(Set.of(NODE), ZOrder.FRONT);
    assertAll(
        () -> assertTrue(front),
        () -> assertFalse(again),
        () -> assertEquals(List.of(HIDDEN, NODE), List.copyOf(diagram.getNodes().keySet())),
        () -> assertSame(NODE_LAYOUT, diagram.node(NODE).orElseThrow()),
        () -> assertEquals(1, changes.size()));
  }

}
