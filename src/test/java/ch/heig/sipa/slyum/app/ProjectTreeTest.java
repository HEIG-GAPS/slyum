package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.DiagramType;
import ch.heig.sipa.slyum.model.project.Note;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.model.uml.ClassifierDisplay;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml.AggregationKind;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.Element;
import javafx.scene.Scene;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.util.WaitForAsyncUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link ProjectTree}: the diagrams, the classifiers and the relations of a project, sorted by name, with a
 * text for the elements without a name; a diagram opens on a click or Enter, an element is revealed when it is
 * selected; a diagram is renamed with a double-click, F2 or its context menu, deleted by its context menu, and the
 * group of the diagrams adds one (issue 126 of GitLab); a diagram shows the tag of its type after its name.
 */
@ExtendWith(ApplicationExtension.class)
final class ProjectTreeTest {

  /** The size of the window. */
  private static final double SIZE = 400;
  /** The text of the group of the diagrams, in English. */
  private static final String TEXT_DIAGRAMS = "Diagrams";

  /** The diagrams opened. */
  private final List<Diagram> opened = new ArrayList<>();
  /** The actions on the diagrams asked by the tree. */
  private final FakeDiagramActions actions = new FakeDiagramActions();
  /** The elements revealed. */
  private final List<Object> revealed = new ArrayList<>();
  /** The elements added to the current diagram. */
  private final List<Object> added = new ArrayList<>();
  /** The tree. */
  private ProjectTree tree;

  /**
   * Shows an empty tree in a window.
   *
   * @param stage the stage provided by TestFX.
   */
  @Start
  void start(final Stage stage) {
    tree = new ProjectTree(new Messages(Languages.ENGLISH), opened::add, actions, revealed::add, added::add,
                           added::add);
    stage.setScene(new Scene(tree, SIZE, SIZE));
    stage.show();
  }

  /**
   * Returns a project without name: a diagram, two classes, an association without name, a note with a text on two
   * lines and an empty note.
   *
   * @return the project.
   */
  private static Project project() {
    final Project project = new Project("");
    project.addDiagram(new Diagram("Main"));
    final UmlModel model = project.getModel();
    final UmlClass b = new UmlClass(model.nextId(), "B");
    final UmlClass a = new UmlClass(model.nextId(), "A");
    model.add(b);
    model.add(a);
    model.add(new Binary(model.nextId(), AggregationKind.NONE, a, b));
    final Diagram main = project.getDiagrams().getFirst();
    main.addNote(new Note(1, "Remember\nthis", new Rectangle(0, 0, 1, 1), Rgb.WHITE, List.of()));
    main.addNote(new Note(2, " ", new Rectangle(0, 0, 1, 1), Rgb.WHITE, List.of()));
    return project;
  }

  /**
   * The tree shows the project, its diagrams, its elements sorted by name and its notes by the first line of their
   * text (issue #116 of GitHub), named when they have no name or no text.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The tree shows the diagrams, the elements sorted by name and the notes, unnamed ones with a text")
  void testContent(final FxRobot robot) {
    robot.interact(() -> {
      tree.show(project());
      tree.getRoot().getChildren().forEach(group -> group.setExpanded(true));
    });
    WaitForAsyncUtils.waitForFxEvents();
    final List<String> texts = robot.lookup(".tree-cell").queryAllAs(TreeCell.class).stream()
                                    .filter(cell -> cell.getText() != null)
                                    .sorted(java.util.Comparator.comparingInt(TreeCell::getIndex))
                                    .map(TreeCell::getText).toList();
    assertAll(
        () -> assertEquals(List.of("Untitled project", "Diagrams", "Main", "Classifiers", "A", "B", "Relations",
                                   "Unnamed relation", "Notes", "Remember", "Empty note"),
                           texts),
        () -> assertEquals(1, tree.getRoot().getChildren().get(2).getChildren().size()));
  }

  /**
   * A click or Enter on a diagram opens it, a double-click renames it (issue 126 of GitLab); on another item,
   * nothing; another button does nothing; selecting an element reveals it.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A diagram opens on a click or Enter and is renamed by a double-click; a selected element is revealed")
  void testActivate(final FxRobot robot) {
    final Project project = project();
    robot.interact(() -> tree.show(project));
    final TreeItem<Object> diagrams = tree.getRoot().getChildren().getFirst();
    robot.interact(() -> {
      tree.getSelectionModel().select(diagrams.getChildren().getFirst());
      tree.fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED, 0, 0, 0, 0, MouseButton.PRIMARY, 2, false, false,
                                    false, false, true, false, false, false, false, false, null));
      tree.fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED, 0, 0, 0, 0, MouseButton.PRIMARY, 1, false, false,
                                    false, false, true, false, false, false, false, false, null));
      tree.fireEvent(new MouseEvent(MouseEvent.MOUSE_CLICKED, 0, 0, 0, 0, MouseButton.SECONDARY, 2, false, false,
                                    false, false, false, false, true, false, false, false, null));
      tree.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ENTER, false, false, false, false));
      tree.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.SPACE, false, false, false, false));
      tree.getSelectionModel().select(diagrams);
      tree.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ENTER, false, false, false, false));
      tree.getSelectionModel().select(tree.getRoot().getChildren().get(1).getChildren().getFirst());
      tree.getSelectionModel().clearSelection();
      tree.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ENTER, false, false, false, false));
    });
    assertAll(
        () -> assertEquals(List.of(project.getDiagrams().getFirst(), project.getDiagrams().getFirst()), opened),
        () -> assertEquals(List.of(project.getDiagrams().getFirst()), actions.renamed()),
        () -> assertEquals(List.of("A"), revealed.stream().map(element -> ((Element) element).getName()).toList()));
  }

  /**
   * F2 or the context menu of a diagram renames it, its context menu duplicates or deletes it, the deletion disabled
   * for the last diagram; F2 on another item does nothing; the group of the diagrams has the context menu that adds one
   * (issue 126 of GitLab); a classifier or a note has the context menu that adds it to the current diagram, the other
   * groups none.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A diagram is renamed with F2 or its menu, deleted by its menu; the group of the diagrams adds one")
  void testRename(final FxRobot robot) {
    final Project project = project();
    robot.interact(() -> tree.show(project));
    final TreeItem<Object> diagrams = tree.getRoot().getChildren().getFirst();
    robot.interact(() -> {
      tree.getSelectionModel().select(diagrams.getChildren().getFirst());
      tree.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.F2, false, false, false, false));
      tree.getSelectionModel().select(diagrams);
      tree.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.F2, false, false, false, false));
    });
    WaitForAsyncUtils.waitForFxEvents();
    final List<TreeCell<?>> cells = robot.lookup(".tree-cell").queryAllAs(TreeCell.class).stream()
                                         .<TreeCell<?>>map(cell -> cell).toList();
    final TreeCell<?> diagramCell = cells.stream().filter(cell -> cell.getItem() instanceof Diagram).findFirst()
                                         .orElseThrow();
    final TreeCell<?> groupCell = cells.stream().filter(cell -> TEXT_DIAGRAMS.equals(cell.getItem())).findFirst()
                                       .orElseThrow();
    final javafx.scene.control.ContextMenu menu = diagramCell.getContextMenu();
    final List<Boolean> disabled = new ArrayList<>();
    robot.interact(() -> {
      menu.getItems().forEach(javafx.scene.control.MenuItem::fire);
      groupCell.getContextMenu().getItems().getFirst().fire();
      actions.setDeletable(false);
      menu.show(diagramCell, 0, 0);
      disabled.add(menu.getItems().getLast().isDisable());
      menu.hide();
      actions.setDeletable(true);
      menu.show(diagramCell, 0, 0);
      disabled.add(menu.getItems().getLast().isDisable());
      menu.hide();
    });
    assertAll(
        () -> assertEquals(List.of(project.getDiagrams().getFirst(), project.getDiagrams().getFirst()),
                           actions.renamed()),
        () -> assertEquals(List.of(project.getDiagrams().getFirst()), actions.duplicated()),
        () -> assertEquals(List.of(project.getDiagrams().getFirst()), actions.deleted()),
        () -> assertEquals(1, actions.added()),
        () -> assertEquals(List.of(true, false), disabled),
        () -> assertEquals(List.of("Rename the diagram…", "Duplicate the diagram", "Delete the diagram…"),
                           menu.getItems().stream().map(item -> item.getText().replace("_", "")).toList()),
        () -> assertEquals("New diagram", groupCell.getContextMenu().getItems().getFirst().getText().replace("_", "")),
        () -> assertTrue(cells.stream().filter(cell -> !(cell.getItem() instanceof Diagram))
                              .filter(cell -> !(cell.getItem() instanceof Element || cell.getItem() instanceof Note))
                              .filter(cell -> cell != groupCell)
                              .allMatch(cell -> cell.getContextMenu() == null)));
  }

  /**
   * As Slyum 5.x, the context menu of a classifier adds it to the current diagram, and so do the one of a note
   * (issue #116 of GitHub) and the one of a relation, to show it again once hidden (issue 127 of GitLab).
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Tree: the context menu of a classifier, a relation or a note adds it to the current diagram")
  void testAddToDiagram(final FxRobot robot) {
    final Project project = project();
    robot.interact(() -> {
      tree.show(project);
      tree.getRoot().getChildren().forEach(group -> group.setExpanded(true));
    });
    WaitForAsyncUtils.waitForFxEvents();
    final List<TreeCell<?>> cells = robot.lookup(".tree-cell").queryAllAs(TreeCell.class).stream()
                                         .<TreeCell<?>>map(cell -> cell).toList();
    final List<TreeCell<?>> addable = cells.stream().filter(cell -> cell.getItem() instanceof Element
                                                                    || cell.getItem() instanceof Note).toList();
    robot.interact(() -> addable.forEach(cell -> cell.getContextMenu().getItems().getFirst().fire()));
    assertAll(
        () -> assertEquals(project.getModel().getElements().size() + project.getNotes().size(), added.size()),
        () -> assertTrue(added.containsAll(project.getModel().getElements())),
        () -> assertTrue(added.containsAll(project.getNotes())),
        () -> assertEquals("Add to the current diagram",
                           addable.getFirst().getContextMenu().getItems().getFirst().getText()));
  }

  /**
   * A diagram shows the tag of its type after its name, in the secondary style, and its accessible text names the
   * type; the groups have neither.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Tree: a diagram shows its notation and type as a tag after its name, named in its accessible text")
  void testDiagramType(final FxRobot robot) {
    robot.interact(() -> tree.show(project()));
    WaitForAsyncUtils.waitForFxEvents();
    final List<TreeCell<?>> cells = robot.lookup(".tree-cell").queryAllAs(TreeCell.class).stream()
                                         .filter(cell -> cell.getText() != null)
                                         .<TreeCell<?>>map(cell -> cell).toList();
    final TreeCell<?> main = cells.stream().filter(cell -> "Main".equals(cell.getText())).findFirst().orElseThrow();
    final Label tag = (Label) main.getGraphic();
    assertAll(
        () -> assertEquals("[UML · classes]", tag.getText()),
        () -> assertEquals(ContentDisplay.RIGHT, main.getContentDisplay()),
        () -> assertTrue(tag.getStyleClass().contains("diagram-type")),
        () -> assertEquals("Main, class diagram, UML", main.getAccessibleText()),
        () -> assertTrue(cells.stream().filter(cell -> cell != main)
                              .filter(cell -> !(cell.getItem() instanceof Element || cell.getItem() instanceof Note))
                              .allMatch(cell -> cell.getGraphic() == null && cell.getAccessibleText() == null)));
  }

  /**
   * The tag and the accessible text of a diagram are translated, the UML keywords kept.
   */
  @Test
  @DisplayName("Tree: the tag of the type of a diagram is translated, the name of the notation is not")
  void testDiagramTypeLanguages() {
    final Diagram diagram = new Diagram("Domaine", DiagramType.UML_CLASS);
    final ProjectTree french = new ProjectTree(new Messages(Languages.FRENCH), opened::add, actions,
                                               revealed::add, added::add, added::add);
    final ProjectTree german = new ProjectTree(new Messages(Languages.GERMAN), opened::add, actions,
                                               revealed::add, added::add, added::add);
    final ProjectTree italian = new ProjectTree(new Messages(Languages.ITALIAN), opened::add, actions,
                                                revealed::add, added::add, added::add);
    assertAll(
        () -> assertEquals("[UML · classes]", french.tag(DiagramType.UML_CLASS)),
        () -> assertEquals("Domaine, diagramme de classes, UML", french.accessibleText(diagram)),
        () -> assertEquals("[UML · Klassen]", german.tag(DiagramType.UML_CLASS)),
        () -> assertEquals("Domaine, Klassendiagramm, UML", german.accessibleText(diagram)),
        () -> assertEquals("[UML · classi]", italian.tag(DiagramType.UML_CLASS)),
        () -> assertEquals("Domaine, diagramma delle classi, UML", italian.accessibleText(diagram)));
  }

  /**
   * An item that is no longer shown leaves its cell without tag nor accessible text.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Tree: a cell emptied loses the tag and the accessible text of its diagram")
  void testEmptiedCell(final FxRobot robot) {
    robot.interact(() -> tree.show(project()));
    robot.interact(() -> tree.setRoot(null));
    WaitForAsyncUtils.waitForFxEvents();
    assertTrue(robot.lookup(".tree-cell").queryAllAs(TreeCell.class).stream()
                    .allMatch(cell -> cell.getGraphic() == null && cell.getAccessibleText() == null));
  }


  /**
   * An element of the model or a note shows the icon of its kind before its name, named by its accessible text (issue
   * 126 of GitLab): the icon of the tool that creates it.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Tree: an element or a note shows the icon of its kind, named by its accessible text")
  void testKinds(final FxRobot robot) {
    robot.interact(() -> {
      tree.show(project());
      tree.getRoot().getChildren().forEach(group -> group.setExpanded(true));
    });
    WaitForAsyncUtils.waitForFxEvents();
    final List<TreeCell<?>> cells = robot.lookup(".tree-cell").queryAllAs(TreeCell.class).stream()
                                         .filter(cell -> cell.getItem() instanceof Element
                                                         || cell.getItem() instanceof Note)
                                         .<TreeCell<?>>map(cell -> cell).toList();
    assertAll(
        () -> assertEquals(2 + 1 + 2, cells.size()),
        () -> assertTrue(cells.stream().allMatch(cell -> cell.getGraphic() instanceof ImageView
                                                         && cell.getContentDisplay() == ContentDisplay.LEFT)),
        () -> assertTrue(cells.stream().anyMatch(cell -> "A, Class".equals(cell.getAccessibleText()))),
        () -> assertTrue(cells.stream().anyMatch(cell -> "Unnamed relation, Association"
            .equals(cell.getAccessibleText()))),
        () -> assertTrue(cells.stream().anyMatch(cell -> "Remember, Note".equals(cell.getAccessibleText()))));
  }

  /**
   * The elements and the notes that the current diagram does not show are marked, by the state of their cell, their
   * tooltip and their accessible text (issue 127 of GitLab), apart from those that no diagram shows; without current
   * diagram, only the latter are.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Tree: the elements and the notes that the current diagram does not show are marked")
  void testAbsent(final FxRobot robot) {
    final Project project = project();
    final Diagram main = project.getDiagrams().getFirst();
    final Element shown = project.getModel().getClassifiers().getFirst();
    main.putNode(shown.getId(), new NodeLayout(new Rectangle(0, 0, 1, 1), Rgb.WHITE, ClassifierDisplay.DEFAULT));
    final Diagram other = project.addDiagram(new Diagram("Other"));
    other.putNode(project.getModel().getClassifiers().getLast().getId(),
                  new NodeLayout(new Rectangle(0, 0, 1, 1), Rgb.WHITE, ClassifierDisplay.DEFAULT));
    main.removeNote(0);
    robot.interact(() -> {
      tree.mark(main);
      tree.show(project);
      tree.getRoot().getChildren().forEach(group -> group.setExpanded(true));
      tree.mark(main);
    });
    WaitForAsyncUtils.waitForFxEvents();
    final Set<String> marked = robot.lookup(".tree-cell:absent").queryAllAs(TreeCell.class).stream()
                                    .map(TreeCell::getAccessibleText).collect(Collectors.toSet());
    final Set<String> tips = robot.lookup(".tree-cell:absent").queryAllAs(TreeCell.class).stream()
                                  .map(cell -> cell.getTooltip().getText()).collect(Collectors.toSet());
    robot.interact(() -> tree.mark(null));
    WaitForAsyncUtils.waitForFxEvents();
    final Set<String> orphans = robot.lookup(".tree-cell:orphan").queryAllAs(TreeCell.class).stream()
                                     .map(TreeCell::getAccessibleText).collect(Collectors.toSet());
    final Element hidden = project.getModel().getClassifiers().getLast();
    final boolean before = tree.isOrphan(hidden);
    robot.interact(() -> {
      other.hide(hidden.getId());
      tree.mark(null);
    });
    assertAll(
        () -> assertFalse(before),
        () -> assertTrue(tree.isOrphan(hidden), "hidden from the last diagram that showed it"),
        () -> assertEquals(Set.of("A, Class, not shown in the current diagram",
                                  "Unnamed relation, Association, in no diagram",
                                  "Remember, Note, in no diagram"), marked),
        () -> assertEquals(Set.of("Not shown in the current diagram", "In no diagram"), tips),
        () -> assertEquals(Set.of("Unnamed relation, Association, in no diagram", "Remember, Note, in no diagram"),
                           orphans),
        () -> assertTrue(robot.lookup(".tree-cell:absent").queryAll().isEmpty()));
  }

  /**
   * Showing the project again keeps the items whose values did not change, and reveals no element; an element added
   * changes its group only.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Tree: showing the project again keeps the unchanged items and reveals nothing")
  void testShowAgain(final FxRobot robot) {
    final Project project = project();
    final List<TreeItem<Object>> before = new ArrayList<>();
    robot.interact(() -> {
      tree.show(project);
      tree.getRoot().getChildren().forEach(group -> before.addAll(group.getChildren()));
      tree.getSelectionModel().select(before.get(1));
      revealed.clear();
      project.getModel().add(new UmlClass(project.getModel().nextId(), "C"));
      tree.show(project);
    });
    final List<TreeItem<Object>> groups = tree.getRoot().getChildren();
    assertAll(
        () -> assertEquals(before.getFirst(), groups.getFirst().getChildren().getFirst()),
        () -> assertEquals(2 + 1, groups.get(1).getChildren().size()),
        () -> assertEquals(before.get(2 + 1), groups.get(2).getChildren().getFirst()),
        () -> assertTrue(revealed.isEmpty()),
        () -> assertTrue(tree.getSelectionModel().isEmpty()));
  }

}
