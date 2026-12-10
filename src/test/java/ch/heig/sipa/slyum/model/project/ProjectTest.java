package ch.heig.sipa.slyum.model.project;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.uml.AggregationKind;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.ClassDisplay;
import ch.heig.sipa.slyum.model.uml.ClassEntity;
import ch.heig.sipa.slyum.model.uml.EntityDisplay;
import ch.heig.sipa.slyum.model.uml.ParametersView;
import ch.heig.sipa.slyum.model.uml.ViewEntity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Project}: its properties, its diagrams and the notifications of its changes.
 */
final class ProjectTest {

  /** The size of the nodes of the tests. */
  private static final double SIZE = 50;
  /** The number of notifications of a change of the name, the description and the display. */
  private static final int PROPERTY_CHANGES = 5;

  /**
   * Creates a project that records its notifications.
   *
   * @param changes receives the project at each notification.
   *
   * @return the project.
   */
  private static Project recorded(final List<Project> changes) {
    final Project project = new Project("Library");
    project.addListener(changes::add);
    return project;
  }

  /**
   * The name, the description and the display change and notify the listeners.
   */
  @Test
  @DisplayName("Project: the name, the description, the authors, the title block and the display change and notify")
  void testProperties() {
    final List<Project> changes = new ArrayList<>();
    final Project project = recorded(changes);
    final ClassDisplay display = new ClassDisplay(ViewEntity.NOTHING, ParametersView.NAME, false, false);
    project.setName("Shop");
    final boolean titleBlockByDefault = project.hasTitleBlock();
    project.setDescription("A shop");
    project.setAuthors("A. Fictitious");
    project.setTitleBlock(false);
    project.setDisplay(display);
    assertAll(
        () -> assertEquals("Shop", project.getName()),
        () -> assertEquals("A shop", project.getDescription()),
        () -> assertEquals("A. Fictitious", project.getAuthors()),
        () -> assertTrue(titleBlockByDefault),
        () -> assertFalse(project.hasTitleBlock()),
        () -> assertSame(display, project.getDisplay()),
        () -> assertEquals(PROPERTY_CHANGES, changes.size()),
        () -> assertSame(project, changes.getFirst()),
        () -> assertThrows(NullPointerException.class, () -> new Project(null)),
        () -> assertThrows(NullPointerException.class, () -> project.setName(null)),
        () -> assertThrows(NullPointerException.class, () -> project.setDescription(null)),
        () -> assertThrows(NullPointerException.class, () -> project.setAuthors(null)),
        () -> assertThrows(NullPointerException.class, () -> project.setDisplay(null)),
        () -> assertThrows(NullPointerException.class, () -> project.addListener(null)));
  }

  /**
   * A listener removed is no longer notified.
   */
  @Test
  @DisplayName("Project: a listener removed is no longer notified")
  void testRemoveListener() {
    final List<Project> changes = new ArrayList<>();
    final Project project = new Project("Library");
    final Consumer<Project> listener = changes::add;
    project.addListener(listener);
    project.removeListener(listener);
    project.setName("Shop");
    assertTrue(changes.isEmpty());
  }

  /**
   * The diagrams are added once, removed, and their changes notify the project while they belong to it.
   */
  @Test
  @DisplayName("Project: a diagram is added once, removed, and its changes notify the project")
  void testDiagrams() {
    final List<Project> changes = new ArrayList<>();
    final Project project = recorded(changes);
    final Diagram diagram = project.addDiagram(new Diagram("Main"));
    final int added = changes.size();
    diagram.setName("Overview");
    final int changed = changes.size();
    final boolean removed = project.removeDiagram(diagram);
    final int afterRemoval = changes.size();
    diagram.setName("Detached");
    final List<Diagram> diagrams = project.getDiagrams();
    assertAll(
        () -> assertEquals(1, added),
        () -> assertEquals(2, changed),
        () -> assertTrue(removed),
        () -> assertEquals(afterRemoval, changes.size()),
        () -> assertFalse(project.removeDiagram(diagram)),
        () -> assertTrue(diagrams.isEmpty()),
        () -> assertThrows(UnsupportedOperationException.class, () -> diagrams.add(diagram)));
  }

  /**
   * A diagram cannot be added twice.
   */
  @Test
  @DisplayName("Project: a diagram cannot be added twice")
  void testDuplicateDiagram() {
    final Project project = new Project("Library");
    final Diagram diagram = project.addDiagram(new Diagram("Main"));
    assertThrows(IllegalArgumentException.class, () -> project.addDiagram(diagram));
  }

  /**
   * A diagram moves to a position of the list; a position outside the list or a diagram of another project is
   * rejected.
   */
  @Test
  @DisplayName("Project: a diagram moves in the list, but not outside it nor from another project")
  void testMoveDiagram() {
    final List<Project> changes = new ArrayList<>();
    final Project project = recorded(changes);
    final Diagram first = project.addDiagram(new Diagram("First"));
    final Diagram second = project.addDiagram(new Diagram("Second"));
    project.moveDiagram(second, 0);
    final Diagram other = new Diagram("Other");
    assertAll(
        () -> assertEquals(List.of(second, first), project.getDiagrams()),
        () -> assertEquals(2 + 1, changes.size()),
        () -> assertThrows(IndexOutOfBoundsException.class, () -> project.moveDiagram(first, 2)),
        () -> assertThrows(IndexOutOfBoundsException.class, () -> project.moveDiagram(first, -1)),
        () -> assertThrows(IllegalArgumentException.class, () -> project.moveDiagram(other, 0)));
  }

  /**
   * The changes of the model notify the project, and an element removed from the model is hidden from every diagram.
   */
  @Test
  @DisplayName("Project: the changes of the model notify it, an element removed is hidden from the diagrams")
  void testModel() {
    final List<Project> changes = new ArrayList<>();
    final Project project = recorded(changes);
    final Diagram diagram = project.addDiagram(new Diagram("Main"));
    final ClassEntity entity = project.getModel().add(new ClassEntity(1, "Book"));
    diagram.putNode(entity.getId(), new NodeLayout(new Rectangle(0, 0, SIZE, SIZE), Rgb.WHITE, EntityDisplay.DEFAULT));
    final int beforeChange = changes.size();
    entity.setName("Novel");
    final int afterChange = changes.size();
    project.getModel().remove(entity);
    assertAll(
        () -> assertEquals(beforeChange + 1, afterChange),
        () -> assertTrue(changes.size() > afterChange),
        () -> assertFalse(diagram.shows(entity.getId())),
        () -> assertTrue(project.getModel().getElements().isEmpty()));
  }

  /**
   * Removing a classifier removes its relations too, and every diagram forgets them all, with the lines of the notes
   * attached to them: no layout of a missing element is left, so the "Clean diagram" command of Slyum 5 is not needed.
   */
  @Test
  @DisplayName("Project: a classifier removed leaves no layout of it nor of its relations in any diagram")
  void testRemovedLeavesNoLayout() {
    final Project project = new Project("Library");
    final Diagram first = project.addDiagram(new Diagram("Main"));
    final Diagram second = project.addDiagram(new Diagram("Detail"));
    final ClassEntity book = project.getModel().add(new ClassEntity(1, "Book"));
    final ClassEntity author = project.getModel().add(new ClassEntity(2, "Author"));
    final Binary writes = project.getModel().add(new Binary(3, AggregationKind.NONE, book, author));
    for (final Diagram diagram : List.of(first, second)) {
      for (final ClassEntity entity : List.of(book, author)) {
        diagram.putNode(entity.getId(), new NodeLayout(new Rectangle(0, 0, SIZE, SIZE), Rgb.WHITE,
                                                       EntityDisplay.DEFAULT));
      }
      diagram.putEdge(writes.getId(), EdgeLayout.of(Rgb.BLACK));
      diagram.addNote(new Note(1, "Note", new Rectangle(SIZE, SIZE, SIZE, SIZE), Rgb.WHITE,
                               List.of(new Note.Link(writes.getId(), EdgeLayout.of(Rgb.BLACK)),
                                       new Note.Link(author.getId(), EdgeLayout.of(Rgb.BLACK)))));
    }
    project.getModel().remove(book);
    assertAll(List.of(first, second).stream().map(diagram -> () -> assertAll(
        () -> assertEquals(List.of(author.getId()), List.copyOf(diagram.getNodes().keySet())),
        () -> assertTrue(diagram.getEdges().isEmpty()),
        () -> assertEquals(List.of(author.getId()),
                           diagram.getNotes().getFirst().links().stream().map(Note.Link::elementId).toList()))));
  }


  /**
   * The copies of a note in the diagrams share its text and its attachments: changing the text, attaching or detaching
   * an element changes every copy, a copy keeping its own lines; removing it removes every copy (issue #116 of
   * GitHub).
   */
  @Test
  @DisplayName("Project: the copies of a note in the diagrams share its text and its attachments")
  void testSharedNotes() {
    final Project project = new Project("Library");
    final Diagram first = project.addDiagram(new Diagram("Overview"));
    final Diagram second = project.addDiagram(new Diagram("Detail"));
    final Diagram third = project.addDiagram(new Diagram("Other"));
    final int none = project.nextNoteId();
    final Note.Link routed = new Note.Link(2, new EdgeLayout(Rgb.BLACK, List.of(new Point(1, 1), new Point(2, 2)),
                                                             null, List.of(), List.of()));
    first.addNote(new Note(none, "Note", new Rectangle(0, 0, SIZE, SIZE), Rgb.WHITE, List.of(routed)));
    second.addNote(new Note(none, "Note", new Rectangle(SIZE, 0, SIZE, SIZE), Rgb.BLACK, List.of()));
    third.addNote(new Note(none + 1, "Other", new Rectangle(0, 0, SIZE, SIZE), Rgb.WHITE, List.of()));
    project.setNoteText(none, "Shared");
    project.attachNote(none, 2, Rgb.WHITE);
    final List<Note.Link> attached = second.getNotes().getFirst().links();
    final int next = project.nextNoteId();
    assertAll(
        () -> assertEquals(1, none),
        () -> assertEquals(none + 2, next),
        () -> assertEquals(List.of("Shared", "Other"), project.getNotes().stream().map(Note::text).toList()),
        () -> assertEquals(Rgb.WHITE, project.note(none).orElseThrow().color()),
        () -> assertTrue(project.note(none + 2).isEmpty()),
        () -> assertEquals("Shared", second.getNotes().getFirst().text()),
        () -> assertEquals(List.of(routed), first.getNotes().getFirst().links()),
        () -> assertEquals(List.of(new Note.Link(2, EdgeLayout.of(Rgb.WHITE))), attached),
        () -> assertEquals("Other", third.getNotes().getFirst().text()));
    project.detachNote(none, 2);
    final boolean detached = first.getNotes().getFirst().links().isEmpty()
                             && second.getNotes().getFirst().links().isEmpty();
    project.removeNote(none);
    assertAll(
        () -> assertTrue(detached),
        () -> assertTrue(first.getNotes().isEmpty() && second.getNotes().isEmpty()),
        () -> assertEquals(1, third.getNotes().size()));
  }

}
