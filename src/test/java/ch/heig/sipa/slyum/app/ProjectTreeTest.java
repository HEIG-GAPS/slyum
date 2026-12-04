package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.DiagramType;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml14.AggregationKind;
import ch.heig.sipa.slyum.model.uml14.Binary;
import ch.heig.sipa.slyum.model.uml14.ClassEntity;
import ch.heig.sipa.slyum.model.uml14.ClassModel;
import ch.heig.sipa.slyum.model.uml14.UmlElement;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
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

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link ProjectTree}: the diagrams, the classifiers and the relations of a project, sorted by name, with a
 * text for the elements without a name; a diagram opens on a double-click or Enter, an element is revealed when it is
 * selected; a diagram is renamed with F2 or its context menu; a diagram shows the tag of its type after its name.
 */
@ExtendWith(ApplicationExtension.class)
final class ProjectTreeTest {

  /** The size of the window. */
  private static final double SIZE = 400;

  /** The diagrams opened. */
  private final List<Diagram> opened = new ArrayList<>();
  /** The diagrams to rename. */
  private final List<Diagram> renamed = new ArrayList<>();
  /** The elements revealed. */
  private final List<UmlElement> revealed = new ArrayList<>();
  /** The elements added to the current diagram. */
  private final List<UmlElement> added = new ArrayList<>();
  /** The tree. */
  private ProjectTree tree;

  /**
   * Shows an empty tree in a window.
   *
   * @param stage the stage provided by TestFX.
   */
  @Start
  void start(final Stage stage) {
    tree = new ProjectTree(new Messages(Languages.ENGLISH), opened::add, renamed::add, revealed::add, added::add);
    stage.setScene(new Scene(tree, SIZE, SIZE));
    stage.show();
  }

  /**
   * Returns a project without name: a diagram, two classes (one without name) and an association without name.
   *
   * @return the project.
   */
  private static Project project() {
    final Project project = new Project("");
    project.addDiagram(new Diagram("Main"));
    final ClassModel model = project.getModel();
    final ClassEntity b = new ClassEntity(model.nextId(), "B");
    final ClassEntity a = new ClassEntity(model.nextId(), "A");
    model.add(b);
    model.add(a);
    model.add(new Binary(model.nextId(), AggregationKind.NONE, a, b));
    return project;
  }

  /**
   * The tree shows the project, its diagrams and its elements sorted by name, named when they have no name.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The tree shows the diagrams and the elements sorted by name, unnamed ones with a text")
  void testContent(final FxRobot robot) {
    robot.interact(() -> {
      tree.show(project());
      tree.getRoot().getChildren().getLast().setExpanded(true);
    });
    WaitForAsyncUtils.waitForFxEvents();
    final List<String> texts = robot.lookup(".tree-cell").queryAllAs(TreeCell.class).stream()
                                    .filter(cell -> cell.getText() != null)
                                    .sorted(java.util.Comparator.comparingInt(TreeCell::getIndex))
                                    .map(TreeCell::getText).toList();
    assertAll(
        () -> assertEquals(List.of("Untitled project", "Diagrams", "Main", "Classifiers", "A", "B", "Relations",
                                   "Unnamed relation"),
                           texts),
        () -> assertEquals(1, tree.getRoot().getChildren().getLast().getChildren().size()));
  }

  /**
   * A double-click or Enter on a diagram opens it; on another item, nothing; selecting an element reveals it.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A diagram opens on a double-click or Enter; a selected element is revealed")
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
        () -> assertEquals(List.of("A"), revealed.stream().map(UmlElement::getName).toList()));
  }

  /**
   * F2 or the context menu of a diagram renames it; F2 on another item does nothing; a classifier or a relation has
   * the context menu that adds it to the current diagram, a group none.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A diagram is renamed with F2 or its context menu")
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
    robot.interact(() -> diagramCell.getContextMenu().getItems().getFirst().fire());
    assertAll(
        () -> assertEquals(List.of(project.getDiagrams().getFirst(), project.getDiagrams().getFirst()), renamed),
        () -> assertEquals("Rename the diagram…",
                           diagramCell.getContextMenu().getItems().getFirst().getText().replace("_", "")),
        () -> assertTrue(cells.stream().filter(cell -> !(cell.getItem() instanceof Diagram))
                              .filter(cell -> !(cell.getItem() instanceof UmlElement))
                              .allMatch(cell -> cell.getContextMenu() == null)));
  }

  /**
   * As Slyum 5.x, the context menu of a classifier or of a relation adds it to the current diagram.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Tree: the context menu of a classifier or a relation adds it to the current diagram")
  void testAddToDiagram(final FxRobot robot) {
    final Project project = project();
    robot.interact(() -> {
      tree.show(project);
      tree.getRoot().getChildren().getLast().setExpanded(true);
    });
    WaitForAsyncUtils.waitForFxEvents();
    final List<TreeCell<?>> elements = robot.lookup(".tree-cell").queryAllAs(TreeCell.class).stream()
                                            .filter(cell -> cell.getItem() instanceof UmlElement)
                                            .<TreeCell<?>>map(cell -> cell).toList();
    robot.interact(() -> elements.forEach(cell -> cell.getContextMenu().getItems().getFirst().fire()));
    assertAll(
        () -> assertEquals(project.getModel().getElements().size(), added.size()),
        () -> assertTrue(added.containsAll(project.getModel().getElements())),
        () -> assertEquals("Add to the current diagram",
                           elements.getFirst().getContextMenu().getItems().getFirst().getText()));
  }

  /**
   * A diagram shows the tag of its type after its name, in the secondary style, and its accessible text names the
   * type; the other items have neither.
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
        () -> assertEquals("[UML 1.4 · classes]", tag.getText()),
        () -> assertTrue(tag.getStyleClass().contains("diagram-type")),
        () -> assertEquals("Main, class diagram, UML 1.4", main.getAccessibleText()),
        () -> assertTrue(cells.stream().filter(cell -> cell != main)
                              .allMatch(cell -> cell.getGraphic() == null && cell.getAccessibleText() == null)));
  }

  /**
   * The tag and the accessible text of a diagram are translated, the UML keywords kept.
   */
  @Test
  @DisplayName("Tree: the tag of the type of a diagram is translated, the name of the notation is not")
  void testDiagramTypeLanguages() {
    final Diagram diagram = new Diagram("Domaine", DiagramType.UML14_CLASS);
    final ProjectTree french = new ProjectTree(new Messages(Languages.FRENCH), opened::add, renamed::add,
                                               revealed::add, added::add);
    final ProjectTree german = new ProjectTree(new Messages(Languages.GERMAN), opened::add, renamed::add,
                                               revealed::add, added::add);
    final ProjectTree italian = new ProjectTree(new Messages(Languages.ITALIAN), opened::add, renamed::add,
                                                revealed::add, added::add);
    assertAll(
        () -> assertEquals("[UML 1.4 · classes]", french.tag(DiagramType.UML14_CLASS)),
        () -> assertEquals("Domaine, diagramme de classes, UML 1.4", french.accessibleText(diagram)),
        () -> assertEquals("[UML 1.4 · Klassen]", german.tag(DiagramType.UML14_CLASS)),
        () -> assertEquals("Domaine, Klassendiagramm, UML 1.4", german.accessibleText(diagram)),
        () -> assertEquals("[UML 1.4 · classi]", italian.tag(DiagramType.UML14_CLASS)),
        () -> assertEquals("Domaine, diagramma delle classi, UML 1.4", italian.accessibleText(diagram)));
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

}
