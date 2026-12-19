package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.app.diagram.DiagramView;
import ch.heig.sipa.slyum.app.diagram.Tool;
import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.uml.AggregationKind;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.Element;
import ch.heig.sipa.slyum.persistence.ProjectFormat;
import ch.heig.sipa.slyum.persistence.Settings;
import ch.heig.sipa.slyum.persistence.SettingsStore;
import ch.heig.sipa.slyum.model.project.Project;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.input.DataFormat;
import javafx.scene.input.Dragboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.util.WaitForAsyncUtils;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Scenarios of the window and of the actions of the main window ({@link MainWindow}), with the windows of the system
 * replaced ({@link FakeNatives}): a project file dropped on the window, the closing of the window by the system, its
 * placement on a screen, the full screen, the shortcuts of the search, the tool bar, the deletion
 * of the selection and the palette of the colour chooser.
 */
@ExtendWith(ApplicationExtension.class)
final class MainWindowActionsTest {

  /** A point of the diagram where the classes are created. */
  private static final double X = 100;
  /** A point of the diagram, away from the classes, where a note is created. */
  private static final double NOTE = 300;
  /** A position of the window on no screen. */
  private static final Rectangle LOST_WINDOW = new Rectangle(100_000, 100_000, 1000, 700);
  /** The width of the window placed at its default size. */
  private static final double DEFAULT_WIDTH = 1280;

  /** The temporary folder of the test: data folder and files. */
  @TempDir
  private Path folder;
  /** The replaced windows of the system. */
  private final FakeNatives natives = new FakeNatives();
  /** The stage provided by TestFX. */
  private Stage stage;

  /**
   * Keeps the stage; each test builds its window.
   *
   * @param primaryStage the stage provided by TestFX.
   */
  @Start
  void start(final Stage primaryStage) {
    stage = primaryStage;
  }

  // *******************************************************************************************************************
  // Helpers
  // *******************************************************************************************************************

  /**
   * Shows the main window of Linux with an empty project.
   *
   * @param robot the TestFX robot.
   *
   * @return the window.
   */
  private MainWindow window(final FxRobot robot) {
    return UiSupport.window(robot, stage, UiSupport.context(folder, natives, AppContext.OsKind.LINUX,
                                                            FakeUpdater.NONE), null);
  }

  /**
   * Returns the view of the selected diagram.
   *
   * @param robot the TestFX robot.
   *
   * @return the view.
   */
  private static DiagramView view(final FxRobot robot) {
    return (DiagramView) robot.lookup("#diagrams").queryAs(TabPane.class).getSelectionModel().getSelectedItem()
                              .getContent();
  }

  /**
   * Creates a class at {@link #X} in the selected diagram and applies its name; the class stays selected.
   *
   * @param robot the TestFX robot.
   *
   * @return the view of the diagram.
   */
  private static DiagramView createClass(final FxRobot robot) {
    final DiagramView view = view(robot);
    robot.interact(() -> view.toolProperty().set(Tool.CLASS));
    MainWindowTest.click(robot, view, X, X);
    robot.interact(view::commitEdit);
    return view;
  }

  /**
   * Returns the names of the classifiers of the tree of the project.
   *
   * @param robot the TestFX robot.
   *
   * @return the names shown.
   */
  @SuppressWarnings("unchecked")
  private static List<String> classifiers(final FxRobot robot) {
    final TreeView<Object> tree = robot.lookup("#tree").queryAs(TreeView.class);
    return tree.getRoot().getChildren().get(1).getChildren().stream()
               .map(item -> ((Element) item.getValue()).getName()).toList();
  }

  /**
   * Adds to the window a label from which a drag of some content starts, at the left of the window.
   *
   * @param robot the TestFX robot.
   * @param content the content of the drag.
   *
   * @return the label.
   */
  private Label dragSource(final FxRobot robot, final Map<DataFormat, Object> content) {
    final Label source = new Label("Source");
    source.setOnDragDetected(event -> {
      final Dragboard dragboard = source.startDragAndDrop(TransferMode.COPY);
      dragboard.setContent(content);
      event.consume();
    });
    robot.interact(() -> ((BorderPane) stage.getScene().getRoot()).setLeft(source));
    WaitForAsyncUtils.waitForFxEvents();
    return source;
  }

  // *******************************************************************************************************************
  // Scenarios
  // *******************************************************************************************************************

  /**
   * A project file dropped on the window is opened; a drop of something else is refused.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the project is not opened in time.
   */
  @Test
  @DisplayName("A project file dropped on the window is opened; another content is not accepted")
  void testDrop(final FxRobot robot) throws Exception {
    window(robot);
    final Path file = folder.resolve("Dropped.slyum");
    final Project project = new Project("Dropped");
    project.addDiagram(new ch.heig.sipa.slyum.model.project.Diagram("Main"));
    project.getModel().add(new UmlClass(project.getModel().nextId(), "Dropped"));
    ProjectFormat.save(project, file);
    final Node tree = robot.lookup("#tree").query();
    final Label text = dragSource(robot, Map.of(DataFormat.PLAIN_TEXT, "Dropped"));
    robot.drag(text, MouseButton.PRIMARY).dropTo(tree);
    WaitForAsyncUtils.waitForFxEvents();
    final String refused = stage.getTitle();
    final Label files = dragSource(robot, Map.of(DataFormat.FILES, List.of(file.toFile())));
    robot.drag(files, MouseButton.PRIMARY).dropTo(tree);
    UiSupport.await(() -> "Dropped.slyum – Slyum 6".equals(stage.getTitle()));
    assertAll(
        () -> assertEquals("Untitled project – Slyum 6", refused),
        () -> assertEquals(List.of("Dropped"), classifiers(robot)));
  }

  /**
   * The window closed by the system (its close button) closes like the menu; another window closed is not asked when
   * an update is installed.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The close button of a window closes it; an update then ignores it")
  void testCloseRequest(final FxRobot robot) {
    final MainWindow main = window(robot);
    UiSupport.menu(robot, "menu.file.newWindow");
    final Window second = Window.getWindows().stream().filter(Window::isShowing).filter(other -> other != stage)
                                .findFirst().orElseThrow();
    robot.interact(() -> second.fireEvent(new WindowEvent(second, WindowEvent.WINDOW_CLOSE_REQUEST)));
    final boolean secondShowing = second.isShowing();
    final Path installer = folder.resolve("slyum.dmg");
    robot.interact(() -> main.install(installer));
    assertAll(
        () -> assertFalse(secondShowing),
        () -> assertTrue(natives.questions().isEmpty()),
        () -> assertEquals(List.of(installer.toUri().toString()), natives.opened()),
        () -> assertFalse(stage.isShowing()));
  }

  /**
   * A window saved on a screen that no longer exists opens centred at its default size.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the settings cannot be written.
   */
  @Test
  @DisplayName("A window left on a screen that no longer exists opens centred at its default size")
  void testLostWindow(final FxRobot robot) throws Exception {
    final Settings defaults = Settings.DEFAULT;
    new SettingsStore(folder.resolve("settings")).save(defaults.withWindow(LOST_WINDOW, false, defaults.panels()));
    window(robot);
    assertEquals(DEFAULT_WIDTH, stage.getWidth());
  }

  /**
   * The full screen is entered and left from the View menu.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The View menu enters and leaves the full screen")
  void testFullScreen(final FxRobot robot) {
    window(robot);
    UiSupport.menu(robot, "menu.view.fullScreen");
    final boolean full = stage.isFullScreen();
    UiSupport.menu(robot, "menu.view.fullScreen");
    assertAll(() -> assertTrue(full),
              () -> assertFalse(stage.isFullScreen()));
  }

  /**
   * Ctrl+Shift+G shows the previous result of the search outside macOS; another key in the field of the search does
   * nothing.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("DESIGN.md §10: Ctrl+Shift+G shows the previous result; another key in the search field does nothing")
  void testSearchKeys(final FxRobot robot) {
    window(robot);
    createClass(robot);
    UiSupport.type(robot, "search", "Class");
    final TextField search = robot.lookup("#search").queryAs(TextField.class);
    robot.interact(() -> {
      view(robot).selection().clear();
      search.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.A, false, false, false, false));
    });
    final boolean selectedByKey = !view(robot).selection().isEmpty();
    robot.interact(() -> stage.getScene().getAccelerators().get(KeyCombination.valueOf("Shortcut+Shift+G")).run());
    assertAll(() -> assertFalse(selectedByKey),
              () -> assertEquals("Result 1 of 1", UiSupport.text(robot, "status")));
  }

  /**
   * The tool bar duplicates the selection; the Diagram menu adjusts its width; deleting nothing changes nothing;
   * deleting an element shown by this diagram only asks nothing.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The tool bar duplicates; deleting an element shown by this diagram only asks nothing")
  void testSelection(final FxRobot robot) {
    window(robot);
    createClass(robot);
    final Button duplicate = robot.lookup(node -> "toolbar.menu.edit.duplicate".equals(node.getId()))
                                  .queryAs(Button.class);
    robot.interact(duplicate::fire);
    final int duplicated = classifiers(robot).size();
    UiSupport.menu(robot, "menu.diagram.adjustWidth");
    UiSupport.menu(robot, "menu.edit.selectNone");
    UiSupport.menu(robot, "menu.edit.delete");
    final int afterNothing = classifiers(robot).size();
    UiSupport.menu(robot, "menu.diagram.new");
    createClass(robot);
    UiSupport.menu(robot, "menu.edit.delete");
    robot.interact(() -> view(robot).project().setTitleBlock(false));
    UiSupport.menu(robot, "menu.file.print");
    assertAll(
        () -> assertEquals(2, duplicated),
        () -> assertEquals(2, afterNothing),
        () -> assertEquals(2, classifiers(robot).size()),
        () -> assertTrue(natives.questions().isEmpty()),
        () -> assertEquals(1, natives.printer().pages().size()));
  }

  /**
   * The colour chooser shows its palette at once: a swatch colours the selection and becomes a recent colour; the
   * default colour gives the selection back its default colour and is no recent colour.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The palette of the colour chooser colours the selection or gives back its default colour")
  void testColorPalette(final FxRobot robot) {
    window(robot);
    final DiagramView view = createClass(robot);
    final int id = view.selectedElements().getFirst().getId();
    final Rgb initial = view.diagram().node(id).orElseThrow().color();
    final Rgb swatch = ColorPalette.colorAt(1, 3);
    natives.answer(alert -> alert.getDialogPane().getContent().lookupAll(".color-swatch").stream()
        .map(ToggleButton.class::cast).filter(button -> swatch.equals(button.getUserData())).findFirst()
        .orElseThrow().fire(), true);
    UiSupport.menu(robot, "menu.edit.color");
    final Rgb coloured = view.diagram().node(id).orElseThrow().color();
    natives.answer(alert -> ((ToggleButton) alert.getDialogPane().getContent().lookup(".color-default")).fire(),
                   true);
    UiSupport.menu(robot, "menu.edit.color");
    assertAll(
        () -> assertEquals(swatch, coloured),
        () -> assertEquals(initial, view.diagram().node(id).orElseThrow().color()),
        () -> assertEquals(List.of(swatch), view.recentColors()));
  }

  /**
   * Copy and Paste of the Edit menu act on the diagram, or on the text of the field that has the focus; the Diagram
   * menu and the tab duplicate the diagram, the copy opened; a class pasted into a new diagram is the same one, and is
   * marked in the tree while the current diagram does not show it; another project forgets the copy.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Copy, paste and duplicate show the same elements; the tree marks those the diagram does not show")
  void testCopyAndDuplicate(final FxRobot robot) {
    window(robot);
    final DiagramView view = createClass(robot);
    final ProjectTree tree = robot.lookup("#tree").queryAs(ProjectTree.class);
    final Element element = view.selectedElements().getFirst();
    final TabPane tabs = robot.lookup("#diagrams").queryAs(TabPane.class);
    robot.interact(view.canvas()::requestFocus);
    UiSupport.menu(robot, "menu.edit.copy");
    final List<Boolean> absent = new ArrayList<>();
    absent.add(tree.isAbsent(element));
    UiSupport.menu(robot, "menu.diagram.duplicate");
    final DiagramView copy = view(robot);
    absent.add(tree.isAbsent(element));
    robot.interact(() -> tabs.getSelectionModel().getSelectedItem().getContextMenu().getItems().getLast().fire());
    robot.interact(() -> view(robot).actions().hideSelection());
    robot.interact(() -> {
      view(robot).selectAll();
      view(robot).actions().hideSelection();
    });
    absent.add(tree.isAbsent(element));
    robot.interact(view(robot).canvas()::requestFocus);
    UiSupport.menu(robot, "menu.edit.paste");
    absent.add(tree.isAbsent(element));
    final TextField search = robot.lookup("#search").queryAs(TextField.class);
    robot.interact(() -> {
      search.requestFocus();
      search.setText("ab");
      search.selectAll();
    });
    UiSupport.menu(robot, "menu.edit.copy");
    robot.interact(search::end);
    UiSupport.menu(robot, "menu.edit.paste");
    assertAll(
        () -> assertEquals(List.of(false, false, true, false), absent),
        () -> assertEquals("abab", search.getText()),
        () -> assertEquals(2 + 1, tabs.getTabs().size()),
        () -> assertEquals(view.diagram().getName() + " 2", copy.diagram().getName()),
        () -> assertEquals(view.diagram().getNodes().keySet(), view(robot).diagram().getNodes().keySet()),
        () -> assertEquals(1, classifiers(robot).size(), "one class in the tree"));
  }

  /**
   * Hiding a relation from the diagram, showing it again and undoing it leave the group of the relations expanded and
   * the one of the classifiers collapsed, as the user left them (issue 127 of GitLab); another project gets the default
   * state of the groups.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Tree: hiding a relation, showing it again or undoing it leaves the groups as the user left them")
  void testGroupsKept(final FxRobot robot) {
    window(robot);
    final DiagramView view = createClass(robot);
    final ProjectTree tree = robot.lookup("#tree").queryAs(ProjectTree.class);
    final UmlModel model = view.project().getModel();
    final UmlClass end = (UmlClass) view.selectedElements().getFirst();
    final Binary relation = new Binary(model.nextId(), AggregationKind.NONE, end, end);
    robot.interact(() -> {
      model.add(relation);
      view.addExisting(relation);
      tree.getRoot().getChildren().get(1).setExpanded(false);
      tree.getRoot().getChildren().get(2).setExpanded(true);
      view.reveal(relation.getId());
      view.actions().hideSelection();
    });
    final List<Boolean> states = new ArrayList<>(List.of(tree.isAbsent(relation)));
    states.addAll(expanded(tree));
    robot.interact(() -> view.addExisting(relation));
    states.add(tree.isAbsent(relation));
    states.addAll(expanded(tree));
    UiSupport.menu(robot, "menu.edit.undo");
    states.addAll(expanded(tree));
    robot.interact(tree::reset);
    robot.interact(() -> tree.show(view.project()));
    assertAll(
        () -> assertEquals(List.of(true, true, false, true, false,
                                   false, true, false, true, false,
                                   true, false, true, false), states),
        () -> assertEquals(List.of(true, true, false, false), expanded(tree)));
  }

  /**
   * Returns the state of the groups of the tree.
   *
   * @param tree the tree.
   *
   * @return for each group, whether it is expanded.
   */
  private static List<Boolean> expanded(final ProjectTree tree) {
    return tree.getRoot().getChildren().stream().map(TreeItem::isExpanded).toList();
  }

  /**
   * The context menu of the tree deletes a class and a note that no diagram shows from the project, at once and
   * undoable (issue 127 of GitLab).
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Tree: an element or a note that no diagram shows is deleted from the project by its context menu")
  void testDeleteOrphans(final FxRobot robot) {
    window(robot);
    final DiagramView view = createClass(robot);
    final ProjectTree tree = robot.lookup("#tree").queryAs(ProjectTree.class);
    final Element element = view.selectedElements().getFirst();
    robot.interact(() -> view.actions().addNoteTo(element.getId()));
    robot.interact(view::commitEdit);
    final boolean shown = tree.isOrphan(element);
    robot.interact(() -> {
      view.selectAll();
      view.actions().hideSelection();
      tree.getRoot().getChildren().forEach(group -> group.setExpanded(true));
    });
    final boolean orphan = tree.isOrphan(element);
    for (int count = 0; count < 2; count++) {
      WaitForAsyncUtils.waitForFxEvents();
      final ProjectTreeCell cell = robot.lookup(".tree-cell:orphan").queryAs(ProjectTreeCell.class);
      robot.interact(() -> cell.getContextMenu().getItems().getLast().fire());
    }
    final Project project = view.project();
    final int left = project.getModel().getElements().size() + project.getNotes().size();
    UiSupport.menu(robot, "menu.edit.undo");
    UiSupport.menu(robot, "menu.edit.undo");
    assertAll(
        () -> assertFalse(shown),
        () -> assertTrue(orphan),
        () -> assertEquals(0, left),
        () -> assertEquals(1, classifiers(robot).size()),
        () -> assertEquals(1, view(robot).project().getNotes().size()));
  }

  /**
   * A note is attached to a class with the tool of the links of the notes in the window, from the note or from the
   * class, by a drag or by two clicks.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Note link: a note created in the window is attached to a class, from either, by a drag or two clicks")
  void testNoteLink(final FxRobot robot) {
    window(robot);
    final DiagramView view = createClass(robot);
    final int id = view.selectedElements().getFirst().getId();
    robot.interact(() -> view.toolProperty().set(Tool.NOTE));
    MainWindowTest.click(robot, view, NOTE, NOTE);
    final List<Integer> lines = new ArrayList<>();
    for (final boolean drag : new boolean[] {false, true}) {
      for (final boolean fromNote : new boolean[] {true, false}) {
        final Point note = view.figures().notes().getFirst().bounds().center();
        final Point entity = view.figures().entities().get(id).bounds().center();
        noteLink(robot, view, drag, fromNote ? note : entity, fromNote ? entity : note);
        lines.add(view(robot).figures().noteLines().size());
        if (lines.getLast() > 0) {
          UiSupport.menu(robot, "menu.edit.undo");
        }
      }
    }
    assertEquals(List.of(1, 1, 1, 1), lines);
  }

  /**
   * Joins two points with the tool of the links of the notes.
   *
   * @param robot the TestFX robot.
   * @param view the view.
   * @param drag {@code true} for a drag, {@code false} for two clicks.
   * @param from the first point.
   * @param to the second point.
   */
  private static void noteLink(final FxRobot robot, final DiagramView view, final boolean drag, final Point from,
                               final Point to) {
    robot.interact(() -> view.toolProperty().set(Tool.NOTE_LINK));
    final Point2D first = view.canvas().localToScene(from.x(), from.y());
    final Point2D second = view.canvas().localToScene(to.x(), to.y());
    if (drag) {
      robot.interact(() -> {
        view.canvas().fireEvent(MainWindowTest.mouse(MouseEvent.MOUSE_PRESSED, first.getX(), first.getY()));
        view.canvas().fireEvent(MainWindowTest.mouse(MouseEvent.MOUSE_DRAGGED, second.getX(), second.getY()));
        view.canvas().fireEvent(MainWindowTest.mouse(MouseEvent.MOUSE_RELEASED, second.getX(), second.getY()));
      });
    } else {
      MainWindowTest.click(robot, view, first.getX(), first.getY());
      MainWindowTest.click(robot, view, second.getX(), second.getY());
    }
    WaitForAsyncUtils.waitForFxEvents();
  }

}
