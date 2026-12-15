package ch.heig.sipa.slyum.model.project;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.uml.AggregationKind;
import ch.heig.sipa.slyum.model.uml.AssociationClass;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.ClassDisplay;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.ClassifierDisplay;
import ch.heig.sipa.slyum.model.uml.ModelException;
import ch.heig.sipa.slyum.model.uml.ParametersView;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.ValidationError;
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
  /** The third identifier, of a model or of an element. */
  private static final int THIRD = 3;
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
    final UmlClass entity = project.getModel().add(new UmlClass(1, "Book"));
    diagram.putNode(entity.getId(),
                    new NodeLayout(new Rectangle(0, 0, SIZE, SIZE), Rgb.WHITE, ClassifierDisplay.DEFAULT));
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
    final UmlClass book = project.getModel().add(new UmlClass(1, "Book"));
    final UmlClass author = project.getModel().add(new UmlClass(2, "Author"));
    final Binary writes = project.getModel().add(new Binary(3, AggregationKind.NONE, book, author));
    for (final Diagram diagram : List.of(first, second)) {
      for (final UmlClass entity : List.of(book, author)) {
        diagram.putNode(entity.getId(), new NodeLayout(new Rectangle(0, 0, SIZE, SIZE), Rgb.WHITE,
                                                       ClassifierDisplay.DEFAULT));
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
   * an element changes every copy, a copy keeping its own lines; the project keeps the last copy changed; removing it
   * removes every copy (issue #116 of GitHub).
   */
  @Test
  @DisplayName("Project: the copies of a note in the diagrams share its text and its attachments")
  void testSharedNotes() {
    final Project project = new Project("Library");
    final Diagram first = project.addDiagram(new Diagram("Overview"));
    final Diagram second = project.addDiagram(new Diagram("Detail"));
    final Diagram third = project.addDiagram(new Diagram("Other"));
    final int none = project.nextId();
    final Note.Link routed = new Note.Link(2, new EdgeLayout(Rgb.BLACK, List.of(new Point(1, 1), new Point(2, 2)),
                                                             null, List.of(), List.of()));
    first.addNote(new Note(none, "Note", new Rectangle(0, 0, SIZE, SIZE), Rgb.WHITE, List.of(routed)));
    second.addNote(new Note(none, "Note", new Rectangle(SIZE, 0, SIZE, SIZE), Rgb.BLACK, List.of()));
    third.addNote(new Note(none + 1, "Other", new Rectangle(0, 0, SIZE, SIZE), Rgb.WHITE, List.of()));
    project.setNoteText(none, "Shared");
    project.attachNote(none, 2, Rgb.WHITE);
    final List<Note.Link> attached = second.getNotes().getFirst().links();
    final int next = project.nextId();
    assertAll(
        () -> assertEquals(1, none),
        () -> assertEquals(none + 2, next),
        () -> assertEquals(List.of("Shared", "Other"), project.getNotes().stream().map(Note::text).toList()),
        () -> assertEquals(Rgb.BLACK, project.note(none).orElseThrow().color()),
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

  /**
   * A project holds one model at its creation, the one the application edits, and may hold others, each with an
   * identifier of its own; a diagram shows one of them.
   */
  @Test
  @DisplayName("Project: a project holds one or several models, each diagram showing one of them")
  void testModels() {
    final List<Project> changes = new ArrayList<>();
    final Project project = new Project("Library");
    project.addListener(changes::add);
    final UmlModel first = project.getModel();
    final UmlModel second = project.addModel(new UmlModel(2));
    final Diagram overview = project.addDiagram(new Diagram("Overview"));
    final Diagram detail = project.addDiagram(new Diagram("Detail", DiagramType.UML_CLASS, 2));
    second.setName("Archive");
    final UmlModel taken = new UmlModel(2);
    final Diagram lost = new Diagram("Lost", DiagramType.UML_CLASS, THIRD);
    assertAll(
        () -> assertEquals(List.of(first, second), project.getModels()),
        () -> assertEquals(UmlModel.DEFAULT_ID, first.getId()),
        () -> assertSame(first, project.modelOf(overview)),
        () -> assertSame(second, project.modelOf(detail)),
        () -> assertEquals(List.of(project, project, project, project), changes),
        () -> assertThrows(IllegalArgumentException.class, () -> project.addModel(second)),
        () -> assertThrows(IllegalArgumentException.class, () -> project.addModel(taken)),
        () -> assertThrows(IllegalArgumentException.class, () -> project.addDiagram(lost)),
        () -> assertThrows(IllegalArgumentException.class, () -> project.modelOf(lost)));
  }

  /**
   * A model is removed when no diagram shows it; the last model of a project is kept.
   */
  @Test
  @DisplayName("Project: a model is removed when no diagram shows it, never the last one")
  void testRemoveModel() {
    final Project project = new Project("Library");
    final UmlModel first = project.getModel();
    final UmlModel second = project.addModel(new UmlModel(2));
    final UmlModel third = project.addModel(new UmlModel(3));
    project.addDiagram(new Diagram("Detail", DiagramType.UML_CLASS, 2));
    final boolean removed = project.removeModel(third);
    final List<Project> changes = new ArrayList<>();
    project.addListener(changes::add);
    third.setName("Forgotten");
    final Project alone = new Project("Alone");
    final UmlModel last = alone.getModel();
    assertAll(
        () -> assertTrue(removed),
        () -> assertFalse(project.removeModel(third)),
        () -> assertEquals(List.of(), changes),
        () -> assertEquals(List.of(first, second), project.getModels()),
        () -> assertThrows(IllegalStateException.class, () -> project.removeModel(second)),
        () -> assertThrows(IllegalStateException.class, () -> alone.removeModel(last)));
  }

  /**
   * The elements of every model and the notes share one space of identifiers: a new identifier is above every one of
   * them, and an element whose identifier is used elsewhere in the project is refused.
   */
  @Test
  @DisplayName("Project: the identifiers of the elements and of the notes are unique in the project")
  void testIdentifiers() {
    final Project project = new Project("Library");
    final UmlModel first = project.getModel();
    final UmlClass book = first.add(new UmlClass(first.nextId(), "Book"));
    final UmlModel second = project.addModel(new UmlModel(2));
    final UmlClass reader = second.add(new UmlClass(second.nextId(), "Reader"));
    final Diagram diagram = project.addDiagram(new Diagram("Overview"));
    final int noteId = project.nextId();
    diagram.addNote(new Note(noteId, "Note", new Rectangle(0, 0, SIZE, SIZE), Rgb.WHITE, List.of()));
    final UmlModel clashing = new UmlModel(3);
    clashing.add(new UmlClass(book.getId(), "Copy"));
    final UmlClass shelf = new UmlClass(noteId, "Shelf");
    final UmlClass copy = new UmlClass(book.getId(), "Copy");
    final ModelException taken = assertThrows(ModelException.class, () -> second.add(shelf));
    assertAll(
        () -> assertEquals(1, book.getId()),
        () -> assertEquals(2, reader.getId()),
        () -> assertEquals(THIRD, noteId),
        () -> assertEquals(THIRD + 1, first.nextId()),
        () -> assertEquals(ValidationError.DUPLICATE_ELEMENT, taken.getError()),
        () -> assertThrows(ModelException.class, () -> second.add(copy)),
        () -> assertThrows(IllegalArgumentException.class, () -> project.addModel(clashing)));
  }

  /**
   * A note hidden from every diagram stays in the project (decided by the maintainer on 2026-12-11): its text and its
   * attachments still change, an element removed is detached from it, the next identifier stays above it; removing it
   * from the project removes it.
   */
  @Test
  @DisplayName("Project: a note hidden from every diagram stays in the project until it is removed")
  void testHiddenNote() {
    final Project project = new Project("Library");
    final UmlModel model = project.getModel();
    final UmlClass book = model.add(new UmlClass(model.nextId(), "Book"));
    final UmlClass shelf = model.add(new UmlClass(model.nextId(), "Shelf"));
    final Diagram diagram = project.addDiagram(new Diagram("Overview"));
    final int id = project.nextId();
    diagram.addNote(new Note(id, "Note", new Rectangle(0, 0, SIZE, SIZE), Rgb.WHITE,
                             List.of(new Note.Link(book.getId(), EdgeLayout.of(Rgb.BLACK)))));
    diagram.removeNote(0);
    final boolean kept = project.note(id).isPresent();
    project.setNoteText(id, "Hidden");
    project.attachNote(id, shelf.getId(), Rgb.BLACK);
    project.attachNote(id, shelf.getId(), Rgb.BLACK);
    model.remove(book);
    project.detachNote(id, THIRD);
    final Note hidden = project.note(id).orElseThrow();
    final int next = project.nextId();
    final List<Project> changes = new ArrayList<>();
    project.addListener(changes::add);
    project.removeNote(id);
    project.removeNote(id);
    final Note added = new Note(next, "Added", new Rectangle(0, 0, SIZE, SIZE), Rgb.WHITE, List.of());
    project.addNote(added);
    assertAll(
        () -> assertTrue(kept),
        () -> assertEquals("Hidden", hidden.text()),
        () -> assertEquals(List.of(shelf.getId()), hidden.links().stream().map(Note.Link::elementId).toList()),
        () -> assertEquals(id + 1, next),
        () -> assertTrue(diagram.getNotes().isEmpty()),
        () -> assertEquals(List.of(added), project.getNotes()),
        () -> assertEquals(List.of(project, project), changes));
  }

  /**
   * The project remembers the diagram selected, a diagram of the project, without reporting a change; removing the
   * diagram forgets it.
   */
  @Test
  @DisplayName("Project: the diagram selected is remembered without being a change")
  void testSelectedDiagram() {
    final Project project = new Project("Library");
    final Diagram overview = project.addDiagram(new Diagram("Overview"));
    final Diagram detail = project.addDiagram(new Diagram("Detail"));
    final List<Project> changes = new ArrayList<>();
    project.addListener(changes::add);
    project.setSelectedDiagram(detail);
    final Diagram selected = project.getSelectedDiagram().orElseThrow();
    project.removeDiagram(overview);
    final boolean kept = project.getSelectedDiagram().isPresent();
    project.removeDiagram(detail);
    assertAll(
        () -> assertSame(detail, selected),
        () -> assertTrue(kept),
        () -> assertTrue(project.getSelectedDiagram().isEmpty()),
        () -> assertEquals(List.of(project, project), changes),
        () -> assertThrows(IllegalArgumentException.class, () -> project.setSelectedDiagram(overview)));
  }

  /**
   * A class made the association class of a binary association takes its place in every diagram: the line of the
   * association becomes its line, the notes attached to the association are attached to it, in the diagrams and in
   * the notes of the project; a refused attachment changes nothing.
   */
  @Test
  @DisplayName("Project: a class attached to an association takes its line and its notes in every diagram")
  void testAttach() {
    final Project project = new Project("School");
    final UmlModel model = project.getModel();
    final UmlClass student = model.add(new UmlClass(model.nextId(), "Student"));
    final UmlClass course = model.add(new UmlClass(model.nextId(), "Course"));
    final UmlClass enrolment = model.add(new UmlClass(model.nextId(), "Enrolment"));
    final Binary follows = model.add(new Binary(model.nextId(), AggregationKind.NONE, student, course));
    final Diagram main = project.addDiagram(new Diagram("Main"));
    final Diagram other = project.addDiagram(new Diagram("Other"));
    final EdgeLayout route = EdgeLayout.of(Rgb.BLACK).withPoints(List.of(new Point(1, 1), new Point(2, 2)));
    main.putEdge(follows.getId(), route);
    final Note.Link toAssociation = new Note.Link(follows.getId(), EdgeLayout.of(Rgb.BLACK));
    final Note.Link toStudent = new Note.Link(student.getId(), EdgeLayout.of(Rgb.BLACK));
    main.addNote(new Note(project.nextId(), "Linked", Rectangle.EMPTY, Rgb.WHITE, List.of(toAssociation, toStudent)));
    main.addNote(new Note(project.nextId(), "Free", Rectangle.EMPTY, Rgb.WHITE, List.of(toStudent)));
    final ModelException refused = assertThrows(ModelException.class, () -> project.attach(student, follows));
    final boolean unchanged = main.edge(follows.getId()).isPresent();
    final AssociationClass attached = project.attach(enrolment, follows);
    assertAll(
        () -> assertEquals(ValidationError.ASSOCIATION_CLASS_CYCLE, refused.getError()),
        () -> assertTrue(unchanged),
        () -> assertSame(attached, model.find(enrolment.getId()).orElseThrow()),
        () -> assertEquals(route, main.edge(enrolment.getId()).orElseThrow()),
        () -> assertTrue(other.getEdges().isEmpty()),
        () -> assertEquals(List.of(enrolment.getId(), student.getId()), main.getNotes().getFirst().links().stream()
            .map(Note.Link::elementId).toList()),
        () -> assertEquals(List.of(student.getId()), main.getNotes().getLast().links().stream()
            .map(Note.Link::elementId).toList()),
        () -> assertTrue(project.getNotes().stream().noneMatch(note -> note.isAttachedTo(follows.getId()))));
  }

  /**
   * The dashed line of an association class has the opposite of its identifier as key, and hiding the association
   * class hides its node and both its lines.
   */
  @Test
  @DisplayName("Diagram: the dashed line of an association class is hidden with it")
  void testClassLine() {
    final Diagram diagram = new Diagram("Main");
    final int id = 2 + 1;
    diagram.putEdge(id, EdgeLayout.of(Rgb.BLACK));
    diagram.putEdge(Diagram.classLineKey(id), EdgeLayout.of(Rgb.BLACK));
    final boolean hidden = diagram.hide(id);
    diagram.putEdge(Diagram.classLineKey(id), EdgeLayout.of(Rgb.BLACK));
    assertAll(
        () -> assertEquals(-id, Diagram.classLineKey(id)),
        () -> assertTrue(hidden),
        () -> assertTrue(diagram.hide(id), "the dashed line alone"),
        () -> assertTrue(diagram.getEdges().isEmpty()),
        () -> assertFalse(diagram.hide(id)));
  }

}
