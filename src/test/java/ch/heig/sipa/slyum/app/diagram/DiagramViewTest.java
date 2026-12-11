package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Dimension;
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
import ch.heig.sipa.slyum.model.uml.Attribute;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.ClassEntity;
import ch.heig.sipa.slyum.model.uml.ClassModel;
import ch.heig.sipa.slyum.model.uml.Dependency;
import ch.heig.sipa.slyum.model.uml.Entity;
import ch.heig.sipa.slyum.model.uml.EntityDisplay;
import ch.heig.sipa.slyum.model.uml.EnumEntity;
import ch.heig.sipa.slyum.model.uml.Inheritance;
import ch.heig.sipa.slyum.model.uml.InnerClass;
import ch.heig.sipa.slyum.model.uml.InterfaceEntity;
import ch.heig.sipa.slyum.model.uml.ModelException;
import ch.heig.sipa.slyum.model.uml.Multi;
import ch.heig.sipa.slyum.model.uml.Multiplicity;
import ch.heig.sipa.slyum.model.uml.Type;
import ch.heig.sipa.slyum.model.uml.UmlElement;
import ch.heig.sipa.slyum.model.uml.ValidationError;
import ch.heig.sipa.slyum.model.uml.ViewEntity;
import ch.heig.sipa.slyum.render.uml.ClassDiagramFigures;
import ch.heig.sipa.slyum.render.uml.DiagramStyle;
import ch.heig.sipa.slyum.render.uml.EntityFigure;
import ch.heig.sipa.slyum.render.uml.LinkFigure;
import ch.heig.sipa.slyum.render.uml.Routes;
import javafx.event.EventType;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.ContextMenuEvent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.input.ZoomEvent;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link DiagramView}, shown in a window: creation with each tool, selection, moving and resizing with the
 * mouse and the keyboard, links drawn by a drag or by two clicks (issue #123), inline edition, the context menu,
 * colours, hiding and deleting. The mouse and the keys are events fired on the canvas, at points of the diagram
 * (zoom 100 %).
 */
@ExtendWith(ApplicationExtension.class)
final class DiagramViewTest {

  /** The texts of the user interface, in English. */
  private static final ResourceBundle TEXTS = ResourceBundle.getBundle("ch.heig.sipa.slyum.app.messages",
                                                                       Locale.ROOT);
  /** The width of the classes of the tests. */
  private static final double WIDTH = 150;
  /** The abscissa of the first class. */
  private static final double LEFT = 20;
  /** The abscissa of the second class. */
  private static final double RIGHT = 400;
  /** The ordinate of the classes. */
  private static final double TOP = 40;
  /** A point of the diagram far from every element. */
  private static final double EMPTY = 700;
  /** A distance of a drag. */
  private static final double DRAG = 50;
  /** The colour chosen by the colour chooser of the tests. */
  private static final Rgb CHOSEN = Rgb.parse("#336699");
  /** The number of points of a route with one bend. */
  private static final int ONE_BEND = 3;
  /** The number of points of a route with two bends. */
  private static final int TWO_BENDS = 4;
  /** The size of the window. */
  private static final double WINDOW = 900;
  /** An identifier of no element of the model. */
  private static final int UNKNOWN_ID = 999;

  /** The keys of the actions recorded. */
  private final List<String> recorded = new ArrayList<>();
  /** The stage. */
  private Stage stage;
  /** The view shown last. */
  private DiagramView shown;

  /**
   * Keeps the stage.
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
   * Adds a classifier to a project and to a diagram.
   *
   * @param project the project.
   * @param diagram the diagram.
   * @param entity the classifier.
   * @param x the abscissa.
   * @param y the ordinate.
   * @param <E> the type of the classifier.
   *
   * @return the classifier.
   */
  private static <E extends Entity> E place(final Project project, final Diagram diagram, final E entity,
                                            final double x, final double y) {
    project.getModel().add(entity);
    diagram.putNode(entity.getId(), new NodeLayout(new Rectangle(x, y, WIDTH, 0), Rgb.WHITE, EntityDisplay.DEFAULT));
    return entity;
  }

  /**
   * Returns a project with a diagram of two classes {@code A} and {@code B}.
   *
   * @return the project.
   */
  private static Project twoClasses() {
    final Project project = new Project("Test");
    final Diagram diagram = project.addDiagram(new Diagram("Main"));
    final ClassModel model = project.getModel();
    place(project, diagram, new ClassEntity(model.nextId(), "A"), LEFT, TOP);
    place(project, diagram, new ClassEntity(model.nextId(), "B"), RIGHT, TOP);
    return project;
  }

  /**
   * Shows the view of the first diagram of a project in the window.
   *
   * @param robot the TestFX robot.
   * @param project the project.
   *
   * @return the view.
   */
  private DiagramView show(final FxRobot robot, final Project project) {
    final AtomicReference<DiagramView> view = new AtomicReference<>();
    robot.interact(() -> {
      FxTextMeasurer.loadBundledFont();
      view.set(new DiagramView(project, project.getDiagrams().getFirst(), DiagramStyle.DEFAULT, new FxTextMeasurer(),
                               TEXTS::getString, recorded::add,
                               (initial, chosen) -> chosen.accept(Optional.of(CHOSEN))));
      shown = view.get();
      stage.setScene(new Scene(view.get(), WINDOW, WINDOW));
      stage.show();
    });
    return view.get();
  }

  /**
   * Creates a mouse event.
   *
   * @param type the type.
   * @param point the point, in the canvas.
   * @param button the button.
   * @param clicks the number of clicks.
   * @param shift {@code true} if Shift is down.
   *
   * @return the event.
   */
  private static MouseEvent mouse(final EventType<MouseEvent> type, final Point point, final MouseButton button,
                                  final int clicks, final boolean shift) {
    return new MouseEvent(type, point.x(), point.y(), point.x(), point.y(), button, clicks, shift, false, false,
                          false, button == MouseButton.PRIMARY, false, button == MouseButton.SECONDARY, false, false,
                          false, null);
  }

  /**
   * Fires mouse events of the primary button on the canvas.
   *
   * @param robot the TestFX robot.
   * @param view the view.
   * @param shift {@code true} if Shift is down.
   * @param steps the types and points of the events, alternately.
   */
  private static void mouse(final FxRobot robot, final DiagramView view, final boolean shift, final Object... steps) {
    robot.interact(() -> {
      for (int index = 0; index < steps.length; index += 2) {
        @SuppressWarnings("unchecked")
        final EventType<MouseEvent> type = (EventType<MouseEvent>) steps[index];
        view.canvas().fireEvent(mouse(type, (Point) steps[index + 1], MouseButton.PRIMARY,
                                      type == MouseEvent.MOUSE_CLICKED ? 2 : 1, shift));
      }
    });
  }

  /**
   * Drags the mouse from a point to another.
   *
   * @param robot the TestFX robot.
   * @param view the view.
   * @param from the point where the button is pressed.
   * @param to the point where it is released.
   */
  private static void drag(final FxRobot robot, final DiagramView view, final Point from, final Point to) {
    mouse(robot, view, false, MouseEvent.MOUSE_PRESSED, from, MouseEvent.MOUSE_DRAGGED, from.middle(to),
          MouseEvent.MOUSE_DRAGGED, to, MouseEvent.MOUSE_RELEASED, to);
  }

  /**
   * Clicks a point (press and release).
   *
   * @param robot the TestFX robot.
   * @param view the view.
   * @param point the point.
   */
  private static void click(final FxRobot robot, final DiagramView view, final Point point) {
    mouse(robot, view, false, MouseEvent.MOUSE_PRESSED, point, MouseEvent.MOUSE_RELEASED, point);
  }

  /**
   * Double-clicks a point.
   *
   * @param robot the TestFX robot.
   * @param view the view.
   * @param point the point.
   */
  private static void doubleClick(final FxRobot robot, final DiagramView view, final Point point) {
    mouse(robot, view, false, MouseEvent.MOUSE_PRESSED, point, MouseEvent.MOUSE_RELEASED, point,
          MouseEvent.MOUSE_CLICKED, point);
  }

  /**
   * Presses a key on the canvas.
   *
   * @param robot the TestFX robot.
   * @param view the view.
   * @param code the key.
   * @param shift {@code true} if Shift is down.
   */
  private static void key(final FxRobot robot, final DiagramView view, final KeyCode code, final boolean shift) {
    robot.interact(() -> view.canvas().fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, shift, false, false,
                                                              false)));
  }

  /**
   * Returns the centre of a classifier.
   *
   * @param view the view.
   * @param entity the classifier.
   *
   * @return the centre of its figure.
   */
  private static Point center(final DiagramView view, final UmlElement entity) {
    return view.figures().entities().get(entity.getId()).bounds().center();
  }

  /**
   * Returns the centre of a line of a classifier.
   *
   * @param view the view.
   * @param entity the classifier.
   * @param index the index of the line ({@link EntityFigure#NAME}, a member).
   *
   * @return the centre of the line.
   */
  private static Point line(final DiagramView view, final UmlElement entity, final int index) {
    return view.figures().entities().get(entity.getId()).lines().stream().filter(item -> item.index() == index)
               .findFirst().orElseThrow().bounds().center();
  }

  /**
   * Returns the field of inline edition, a child of the content of the view.
   *
   * @return the field, or nothing if no edition is open.
   */
  private Optional<TextInputControl> editor() {
    return ((javafx.scene.layout.Pane) shown.getContent()).getChildren().stream()
        .filter(TextInputControl.class::isInstance).map(TextInputControl.class::cast).findFirst();
  }

  /**
   * Types a text in the field of edition and presses a key in it.
   *
   * @param robot the TestFX robot.
   * @param text the text.
   * @param code the key.
   * @param shortcut {@code true} if Shortcut is down.
   */
  private void typeAndPress(final FxRobot robot, final String text, final KeyCode code,
                                   final boolean shortcut) {
    final TextInputControl field = editor().orElseThrow();
    robot.interact(() -> {
      field.setText(text);
      field.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, shortcut, false, shortcut));
    });
  }

  /**
   * Opens the context menu at a point and fires one of its items.
   *
   * @param robot the TestFX robot.
   * @param view the view.
   * @param point the point, or {@code null} for the keyboard.
   * @param key the key of the text of the item, or {@code null} to fire none.
   *
   * @return the texts of the items of the menu, or nothing if no menu is shown.
   */
  private static List<String> context(final FxRobot robot, final DiagramView view, final Point point,
                                      final String key) {
    final Point at = point == null ? Point.ORIGIN : point;
    robot.interact(() -> view.canvas().fireEvent(new ContextMenuEvent(ContextMenuEvent.CONTEXT_MENU_REQUESTED, at.x(),
                                                                      at.y(), at.x(), at.y(), point == null, null)));
    final Optional<ContextMenu> menu = Window.getWindows().stream().filter(ContextMenu.class::isInstance)
                                             .map(ContextMenu.class::cast).filter(Window::isShowing).findFirst();
    if (menu.isEmpty()) {
      return List.of();
    }
    final List<MenuItem> items = menu.get().getItems();
    robot.interact(() -> {
      if (key != null) {
        items.stream().filter(item -> TEXTS.getString(key).equals(item.getText())).findFirst().orElseThrow().fire();
      }
      menu.get().hide();
    });
    return items.stream().map(MenuItem::getText).filter(Objects::nonNull).toList();
  }

  // *******************************************************************************************************************
  // Creation
  // *******************************************************************************************************************

  /**
   * Each tool of a classifier creates it where the user clicks, opens the edition of its name and goes back to the
   * cursor; a note gets the edition of its text.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The tools create a class, an interface, an enumeration and a note, and open the edition")
  void testCreate(final FxRobot robot) {
    final Project project = new Project("Test");
    project.addDiagram(new Diagram("Main"));
    final DiagramView view = show(robot, project);
    final List<String> kinds = new ArrayList<>();
    for (final Tool tool : List.of(Tool.CLASS, Tool.INTERFACE, Tool.ENUMERATION)) {
      robot.interact(() -> view.toolProperty().set(tool));
      final Point point = new Point(LEFT + kinds.size() * (WIDTH + DRAG), TOP);
      click(robot, view, point);
      typeAndPress(robot, "Name" + kinds.size(), KeyCode.ENTER, false);
      kinds.add(project.getModel().getEntities().getLast().getClass().getSimpleName() + " "
                + project.getModel().getEntities().getLast().getName());
    }
    robot.interact(() -> view.toolProperty().set(Tool.NOTE));
    click(robot, view, new Point(LEFT, EMPTY));
    typeAndPress(robot, "line 1\nline 2", KeyCode.ENTER, false);
    final boolean openAfterEnter = editor().isPresent();
    typeAndPress(robot, "line 1\nline 2", KeyCode.ENTER, true);
    assertAll(
        () -> assertEquals(List.of("ClassEntity Name0", "InterfaceEntity Name1", "EnumEntity Name2"), kinds),
        () -> assertTrue(openAfterEnter),
        () -> assertEquals("line 1\nline 2", view.diagram().getNotes().getFirst().text()),
        () -> assertEquals(Tool.CURSOR, view.toolProperty().get()),
        () -> assertEquals(List.of("action.add.class", "action.rename", "action.add.interface", "action.rename",
                                   "action.add.enumeration", "action.rename", "action.add.note",
                                   "action.edit.note"), recorded));
  }

  /**
   * A text rejected by the model keeps the field open with an error; Escape cancels the edition.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A text rejected by the model keeps the edition open; Escape cancels it")
  void testRejectedEdit(final FxRobot robot) {
    final Project project = twoClasses();
    final ClassEntity a = (ClassEntity) project.getModel().getEntities().getFirst();
    a.addAttribute(new Attribute("size", new Type("int")));
    final DiagramView view = show(robot, project);
    doubleClick(robot, view, line(view, a, 0));
    typeAndPress(robot, "+ : int", KeyCode.ENTER, false);
    final TextInputControl field = editor().orElseThrow();
    final boolean error = field.getStyleClass().contains("error");
    typeAndPress(robot, "ignored : int", KeyCode.ESCAPE, false);
    assertAll(
        () -> assertTrue(error),
        () -> assertNotNull(field.getTooltip()),
        () -> assertTrue(editor().isEmpty()),
        () -> assertEquals("size", a.getAttributes().getFirst().getName()),
        () -> assertEquals(List.of(), recorded));
  }

  /**
   * Issue #115: a classifier is widened when its texts no longer fit after an edition, never narrowed.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Issue #115: a classifier is widened to fit its new name, never narrowed")
  void testWiden(final FxRobot robot) {
    final Project project = twoClasses();
    final Entity a = project.getModel().getEntities().getFirst();
    final DiagramView view = show(robot, project);
    click(robot, view, center(view, a));
    key(robot, view, KeyCode.F2, false);
    typeAndPress(robot, "AVeryLongNameThatCannotFitInTheWidthOfTheClass", KeyCode.ENTER, false);
    final double widened = view.diagram().node(a.getId()).orElseThrow().bounds().width();
    key(robot, view, KeyCode.ENTER, false);
    typeAndPress(robot, "A", KeyCode.ENTER, false);
    assertAll(
        () -> assertTrue(widened > WIDTH),
        () -> assertEquals(widened, view.diagram().node(a.getId()).orElseThrow().bounds().width()));
  }

  // *******************************************************************************************************************
  // Selection, moving, resizing
  // *******************************************************************************************************************

  /**
   * A click selects, Shift adds or removes, a click on nothing clears, and a rubber band selects what it holds.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A click selects, Shift toggles, a rubber band selects what it holds")
  void testSelection(final FxRobot robot) {
    final Project project = twoClasses();
    final Entity a = project.getModel().getEntities().getFirst();
    final Entity b = project.getModel().getEntities().getLast();
    final DiagramView view = show(robot, project);
    click(robot, view, center(view, a));
    final List<UmlElement> one = view.selectedElements();
    mouse(robot, view, true, MouseEvent.MOUSE_PRESSED, center(view, b), MouseEvent.MOUSE_RELEASED, center(view, b));
    final int two = view.selection().size();
    mouse(robot, view, true, MouseEvent.MOUSE_PRESSED, center(view, b), MouseEvent.MOUSE_RELEASED, center(view, b));
    final int toggled = view.selection().size();
    click(robot, view, new Point(EMPTY, EMPTY));
    final int cleared = view.selection().size();
    drag(robot, view, new Point(1, 1), new Point(RIGHT - 1, EMPTY));
    final List<UmlElement> banded = view.selectedElements();
    mouse(robot, view, true, MouseEvent.MOUSE_PRESSED, new Point(EMPTY, EMPTY), MouseEvent.MOUSE_RELEASED,
          new Point(EMPTY, EMPTY));
    assertAll(
        () -> assertEquals(List.of(a), one),
        () -> assertEquals(2, two),
        () -> assertEquals(1, toggled),
        () -> assertEquals(0, cleared),
        () -> assertEquals(List.of(a), banded),
        () -> assertEquals(List.of(a), view.selectedElements()),
        () -> assertEquals(List.of(), recorded));
  }

  /**
   * A drag moves the selection on the grid and is recorded; a click does not; the arrows move it too.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A drag and the arrows move the selection on the grid")
  void testMove(final FxRobot robot) {
    final Project project = twoClasses();
    final Entity a = project.getModel().getEntities().getFirst();
    final DiagramView view = show(robot, project);
    final Point from = center(view, a);
    drag(robot, view, from, new Point(from.x() + DRAG, from.y() + DRAG));
    final Rectangle dragged = view.diagram().node(a.getId()).orElseThrow().bounds();
    click(robot, view, center(view, a));
    key(robot, view, KeyCode.RIGHT, false);
    key(robot, view, KeyCode.LEFT, false);
    key(robot, view, KeyCode.DOWN, false);
    key(robot, view, KeyCode.UP, true);
    final Rectangle moved = view.diagram().node(a.getId()).orElseThrow().bounds();
    key(robot, view, KeyCode.ESCAPE, false);
    key(robot, view, KeyCode.RIGHT, false);
    assertAll(
        () -> assertEquals(new Point(LEFT + DRAG, TOP + DRAG), dragged.location()),
        () -> assertEquals(new Point(LEFT + DRAG, TOP + DRAG + Diagram.DEFAULT_GRID
                                                  - Diagram.DEFAULT_GRID * Diagram.DEFAULT_GRID), moved.location()),
        () -> assertEquals(List.of("action.move", "action.move", "action.move", "action.move", "action.move"),
                           recorded),
        () -> assertTrue(view.selection().isEmpty()));
  }

  /**
   * The handle of a selected classifier resizes its width, and a note its size; the cursor shows the handle.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The handle resizes the width of a classifier and the size of a note")
  void testResize(final FxRobot robot) {
    final Project project = twoClasses();
    final Entity a = project.getModel().getEntities().getFirst();
    project.getDiagrams().getFirst().addNote(new Note(1, "n", new Rectangle(LEFT, EMPTY, WIDTH, DRAG), Rgb.WHITE,
                                                      List.of()));
    final DiagramView view = show(robot, project);
    click(robot, view, center(view, a));
    final Rectangle bounds = view.figures().entities().get(a.getId()).bounds();
    final Point corner = new Point(bounds.maxX(), bounds.maxY());
    robot.interact(() -> view.canvas().fireEvent(mouse(MouseEvent.MOUSE_MOVED, corner, MouseButton.NONE, 0, false)));
    final Cursor over = view.canvas().getCursor();
    drag(robot, view, corner, new Point(corner.x() + DRAG, corner.y() + DRAG));
    final Rectangle note = view.diagram().getNotes().getFirst().bounds();
    click(robot, view, note.center());
    drag(robot, view, new Point(note.maxX(), note.maxY()), new Point(note.maxX() + DRAG, note.maxY() + DRAG));
    robot.interact(() -> view.canvas().fireEvent(mouse(MouseEvent.MOUSE_MOVED, new Point(EMPTY, EMPTY),
                                                       MouseButton.NONE, 0, false)));
    assertAll(
        () -> assertEquals(Cursor.SE_RESIZE, over),
        () -> assertEquals(Cursor.DEFAULT, view.canvas().getCursor()),
        () -> assertEquals(WIDTH + DRAG, view.diagram().node(a.getId()).orElseThrow().bounds().width()),
        () -> assertEquals(DRAG + DRAG, view.diagram().getNotes().getFirst().bounds().height()),
        () -> assertEquals(List.of("action.resize", "action.resize"), recorded));
  }

  // *******************************************************************************************************************
  // Links
  // *******************************************************************************************************************

  /**
   * Each tool of a relation draws it by a drag from a classifier to another.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The tools of the relations draw them by a drag between two classifiers")
  void testLinkDrag(final FxRobot robot) {
    final Project project = twoClasses();
    final Entity a = project.getModel().getEntities().getFirst();
    final Entity b = project.getModel().getEntities().getLast();
    final DiagramView view = show(robot, project);
    final List<Tool> tools = List.of(Tool.ASSOCIATION, Tool.AGGREGATION, Tool.COMPOSITION, Tool.INHERITANCE,
                                     Tool.INNER_CLASS, Tool.DEPENDENCY, Tool.ASSOCIATION_CLASS);
    for (final Tool tool : tools) {
      robot.interact(() -> view.toolProperty().set(tool));
      drag(robot, view, center(view, a), center(view, b));
    }
    final List<String> kinds = project.getModel().getRelations().stream().map(relation -> relation.getClass()
        .getSimpleName() + (relation instanceof Binary binary ? " " + binary.getKind() : "")).toList();
    assertAll(
        () -> assertEquals(List.of("Binary NONE", "Binary AGGREGATION", "Binary COMPOSITION", "Inheritance",
                                   "InnerClass", "Dependency", "Binary NONE"), kinds),
        () -> assertInstanceOf(AssociationClass.class, project.getModel().getEntities().getLast()),
        () -> assertEquals(tools.size(), view.figures().links().size() - 1),
        () -> assertEquals(Tool.CURSOR, view.toolProperty().get()));
  }

  /**
   * Alpha 2 feedback: an association class is placed next to the middle of its association, whatever the points of
   * the gesture, so that its dashed line is seen joining the association: below an association rather horizontal,
   * to the right of one rather vertical (drawn by two clicks, issue #123), below the classifier of a reflexive one;
   * it never covers an end of its association.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Association class: placed next to the middle of its association, never on its ends")
  void testAssociationClassPlace(final FxRobot robot) {
    final Project project = twoClasses();
    final Diagram main = project.getDiagrams().getFirst();
    final Entity a = project.getModel().getEntities().getFirst();
    final Entity b = project.getModel().getEntities().getLast();
    final Entity c = place(project, main, new ClassEntity(project.getModel().nextId(), "C"), LEFT, EMPTY);
    final DiagramView view = show(robot, project);
    robot.interact(() -> view.toolProperty().set(Tool.ASSOCIATION_CLASS));
    drag(robot, view, center(view, a), center(view, b));
    final Rectangle below = view.figures().entities().get(project.getModel().getEntities().getLast().getId())
                                .bounds();
    robot.interact(() -> view.toolProperty().set(Tool.ASSOCIATION_CLASS));
    click(robot, view, center(view, a));
    click(robot, view, center(view, c));
    final Rectangle right = view.figures().entities().get(project.getModel().getEntities().getLast().getId())
                                .bounds();
    robot.interact(() -> view.toolProperty().set(Tool.ASSOCIATION_CLASS));
    click(robot, view, center(view, b));
    click(robot, view, center(view, b));
    final Rectangle reflexive = view.figures().entities().get(project.getModel().getEntities().getLast().getId())
                                    .bounds();
    final Rectangle boundsA = view.figures().entities().get(a.getId()).bounds();
    final Rectangle boundsB = view.figures().entities().get(b.getId()).bounds();
    final Rectangle boundsC = view.figures().entities().get(c.getId()).bounds();
    assertAll(
        () -> assertEquals(boundsA.center().middle(boundsB.center()).x(), below.center().x(), 1),
        () -> assertTrue(below.y() > boundsA.maxY() && below.y() > boundsB.maxY(), "below the association"),
        () -> assertTrue(right.x() > boundsA.maxX(), "right of the association"),
        () -> assertEquals(boundsA.center().middle(boundsC.center()).y(), right.center().y(), 1),
        () -> assertEquals(boundsB.center().x(), reflexive.center().x(), 1),
        () -> assertTrue(reflexive.y() > boundsB.maxY(), "below the classifier"),
        () -> assertTrue(Stream.of(below, right, reflexive).noneMatch(
            placed -> Stream.of(boundsA, boundsB, boundsC).anyMatch(placed::intersects))));
  }

  /**
   * Alpha 2 feedback: with the tool of the association classes, a drag from a class to a binary association, or the
   * other way round, makes the class its association class, its dashed line drawn; a second association class of the
   * association is refused and explained; a drag towards another kind of link creates nothing.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Association class: a class is attached to an association by a drag; one per association")
  void testAttachAssociationClass(final FxRobot robot) {
    final Project project = twoClasses();
    final Diagram main = project.getDiagrams().getFirst();
    final ClassModel model = project.getModel();
    final Entity a = model.getEntities().getFirst();
    final Entity b = model.getEntities().getLast();
    final Entity c = place(project, main, new ClassEntity(model.nextId(), "C"), LEFT, EMPTY);
    final Entity d = place(project, main, new ClassEntity(model.nextId(), "D"), RIGHT, EMPTY);
    final Binary association = model.add(new Binary(model.nextId(), AggregationKind.NONE, a, b));
    main.putEdge(association.getId(), EdgeLayout.of(Rgb.BLACK));
    final Dependency dependency = model.add(new Dependency(model.nextId(), c, d));
    main.putEdge(dependency.getId(), EdgeLayout.of(Rgb.BLACK));
    final DiagramView view = show(robot, project);
    final List<ModelException> refusals = new ArrayList<>();
    robot.interact(() -> view.setOnRefused(refusals::add));
    final Point middle = LinkFigure.middle(drawn(view, association.getId()));
    robot.interact(() -> view.toolProperty().set(Tool.ASSOCIATION_CLASS));
    drag(robot, view, center(view, c), middle);
    final UmlElement attached = model.find(c.getId()).orElseThrow();
    final List<Selected> selected = List.copyOf(view.selection());
    robot.interact(() -> view.toolProperty().set(Tool.ASSOCIATION_CLASS));
    drag(robot, view, middle.middle(drawn(view, association.getId()).getFirst()), center(view, d));
    robot.interact(() -> view.toolProperty().set(Tool.ASSOCIATION_CLASS));
    drag(robot, view, center(view, a), LinkFigure.middle(drawn(view, dependency.getId())));
    assertAll(
        () -> assertInstanceOf(AssociationClass.class, attached),
        () -> assertSame(association, ((AssociationClass) attached).getAssociation()),
        () -> assertTrue(view.figures().links().containsKey(c.getId()), "dashed line drawn"),
        () -> assertEquals(List.of(Selected.element(c.getId())), selected),
        () -> assertEquals(List.of("action.attach"), recorded),
        () -> assertEquals(List.of(ValidationError.ASSOCIATION_CLASS_TAKEN),
                           refusals.stream().map(ModelException::getError).toList()),
        () -> assertInstanceOf(ClassEntity.class, model.find(d.getId()).orElseThrow()),
        () -> assertEquals(2, model.getRelations().size()));
  }

  /**
   * Issue #123: a link is drawn by two clicks, the line following the pointer in between; a link to nothing, from
   * nothing or breaking a rule of UML is not created.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Issue #123: a link is drawn by two clicks; an invalid link is refused")
  void testLinkClick(final FxRobot robot) {
    final Project project = twoClasses();
    final Entity a = project.getModel().getEntities().getFirst();
    final Entity b = project.getModel().getEntities().getLast();
    final InterfaceEntity i = place(project, project.getDiagrams().getFirst(),
                                    new InterfaceEntity(project.getModel().nextId(), "I"), LEFT, EMPTY);
    final DiagramView view = show(robot, project);
    robot.interact(() -> view.toolProperty().set(Tool.ASSOCIATION));
    click(robot, view, center(view, a));
    robot.interact(() -> view.canvas().fireEvent(mouse(MouseEvent.MOUSE_MOVED, new Point(EMPTY, TOP),
                                                       MouseButton.NONE, 0, false)));
    click(robot, view, center(view, b));
    final int clicked = project.getModel().getRelations().size();
    robot.interact(() -> view.toolProperty().set(Tool.ASSOCIATION));
    drag(robot, view, center(view, a), new Point(EMPTY, EMPTY));
    robot.interact(() -> view.toolProperty().set(Tool.ASSOCIATION));
    drag(robot, view, new Point(EMPTY, EMPTY), center(view, a));
    robot.interact(() -> view.toolProperty().set(Tool.INHERITANCE));
    final AtomicReference<RuntimeException> thrown = new AtomicReference<>();
    robot.interact(() -> {
      try {
        view.canvas().fireEvent(mouse(MouseEvent.MOUSE_PRESSED, center(view, i), MouseButton.PRIMARY, 1, false));
        view.canvas().fireEvent(mouse(MouseEvent.MOUSE_DRAGGED, center(view, a), MouseButton.PRIMARY, 1, false));
        view.canvas().fireEvent(mouse(MouseEvent.MOUSE_RELEASED, center(view, a), MouseButton.PRIMARY, 1, false));
      } catch (final ModelException e) {
        thrown.set(e);
      }
    });
    assertAll(
        () -> assertEquals(1, clicked),
        () -> assertEquals(1, project.getModel().getRelations().size()),
        () -> assertInstanceOf(ModelException.class, thrown.get()),
        () -> assertEquals(List.of("action.add.association"), recorded));
  }

  /**
   * An element hidden from the diagram is added again, near the top left corner of the visible part of the diagram,
   * recorded and selected; an element dropped from the tree is added where it is dropped; an element shown is only
   * selected, and a drop of anything else is refused.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Add to diagram: an element is added to the visible part or where it is dropped, then selected")
  void testAddExisting(final FxRobot robot) {
    final Project project = twoClasses();
    final Diagram diagram = project.getDiagrams().getFirst();
    final Entity a = project.getModel().getEntities().getFirst();
    final Entity b = project.getModel().getEntities().getLast();
    final DiagramView view = show(robot, project);
    robot.interact(() -> {
      diagram.hide(a.getId());
      diagram.hide(b.getId());
    });
    final AtomicReference<AddToDiagram.Result> visible = new AtomicReference<>();
    final AtomicReference<AddToDiagram.Result> again = new AtomicReference<>();
    final List<Boolean> dropped = new ArrayList<>();
    robot.interact(() -> {
      visible.set(view.addExisting(a));
      dropped.add(view.drop(String.valueOf(b.getId()), new Point(EMPTY, EMPTY)));
      dropped.add(view.drop("B", new Point(EMPTY, EMPTY)));
      dropped.add(view.drop(String.valueOf(UNKNOWN_ID), new Point(EMPTY, EMPTY)));
      dropped.add(view.drop(b.getId(), new Point(EMPTY, EMPTY)));
      again.set(view.addExisting(a));
    });
    final double grid = diagram.getGridSize();
    assertAll(
        () -> assertEquals(AddToDiagram.Result.ADDED, visible.get()),
        () -> assertEquals(new Point(DiagramView.ADD_OFFSET, DiagramView.ADD_OFFSET).snap(grid),
                           diagram.node(a.getId()).orElseThrow().bounds().location()),
        () -> assertEquals(List.of(true, false, false, false), dropped),
        () -> assertEquals(new Point(EMPTY, EMPTY).snap(grid),
                           diagram.node(b.getId()).orElseThrow().bounds().location()),
        () -> assertEquals(AddToDiagram.Result.SHOWN, again.get()),
        () -> assertEquals(List.of(Selected.element(a.getId())), view.selection()),
        () -> assertEquals(List.of("action.add.existing", "action.add.existing"), recorded));
  }

  /**
   * A note of the project shown by another diagram is added to the visible part of the diagram, or where it is
   * dropped from the tree, recorded and selected; a note shown is only selected; a drop of an unknown note or of a
   * malformed one is refused (issue #116 of GitHub).
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Add to diagram: a note of another diagram is added to the visible part or where it is dropped")
  void testAddExistingNote(final FxRobot robot) {
    final Project project = twoClasses();
    final Diagram diagram = project.getDiagrams().getFirst();
    final Diagram other = project.addDiagram(new Diagram("Other"));
    other.addNote(new Note(1, "First", new Rectangle(0, 0, WIDTH, DRAG), Rgb.WHITE, List.of()));
    other.addNote(new Note(2, "Second", new Rectangle(0, 0, WIDTH, DRAG), Rgb.WHITE, List.of()));
    final DiagramView view = show(robot, project);
    final List<Object> results = new ArrayList<>();
    robot.interact(() -> {
      results.add(view.addExisting(other.getNotes().getFirst()));
      results.add(view.drop(DiagramView.NOTE_PREFIX + 2, new Point(EMPTY, EMPTY)));
      results.add(view.drop(DiagramView.NOTE_PREFIX + 2, new Point(EMPTY, EMPTY)));
      results.add(view.drop(DiagramView.NOTE_PREFIX + UNKNOWN_ID, new Point(EMPTY, EMPTY)));
      results.add(view.drop(DiagramView.NOTE_PREFIX + "x", new Point(EMPTY, EMPTY)));
    });
    assertAll(
        () -> assertEquals(List.of(AddToDiagram.Result.ADDED, true, false, false, false), results),
        () -> assertEquals(List.of("First", "Second"), diagram.getNotes().stream().map(Note::text).toList()),
        () -> assertEquals(new Point(EMPTY, EMPTY).snap(diagram.getGridSize()),
                           diagram.getNotes().getLast().bounds().location()),
        () -> assertEquals(List.of(Selected.note(1)), view.selection()),
        () -> assertEquals(List.of(diagram.getNotes().getLast()), view.selectedNotes()),
        () -> assertEquals(List.of("action.add.existing", "action.add.existing"), recorded));
  }

  /**
   * The roles and the cardinalities of an n-ary association are edited in place at its classes, as the text boxes of
   * Slyum 5.x (issue 126 of GitLab); a click on one of them selects the association.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("N-ary association: the roles and the cardinalities are edited in place at its classes")
  void testMultiLabels(final FxRobot robot) {
    final Project project = twoClasses();
    final ClassModel model = project.getModel();
    final Diagram diagram = project.getDiagrams().getFirst();
    final ClassEntity c = place(project, diagram, new ClassEntity(model.nextId(), "C"), LEFT, EMPTY);
    final Multi multi = new Multi(model.nextId(), List.of(model.getEntities().getFirst(),
                                                          model.getEntities().get(1), c));
    multi.getRoles().get(1).setName("buyer");
    model.add(multi);
    diagram.putMulti(multi.getId(), new MultiLayout(new Rectangle(EMPTY, EMPTY, DRAG, DRAG), Rgb.BLACK, Map.of()));
    final DiagramView view = show(robot, project);
    for (final LinkFigure.LabelKind kind : List.of(LinkFigure.LabelKind.ROLE, LinkFigure.LabelKind.MULTIPLICITY)) {
      final LinkFigure.Label label = view.figures().multiLines().get(multi.getId()).get(1).labels().stream()
                                         .filter(item -> item.kind() == kind).findFirst().orElseThrow();
      doubleClick(robot, view, label.bounds().center());
      typeAndPress(robot, kind == LinkFigure.LabelKind.ROLE ? "seller" : "0..*", KeyCode.ENTER, false);
    }
    assertAll(
        () -> assertEquals("seller", multi.getRoles().get(1).getName()),
        () -> assertEquals("0..*", multi.getRoles().get(1).getMultiplicity().toString()),
        () -> assertEquals(List.of(Selected.element(multi.getId())), view.selection()),
        () -> assertEquals(List.of("action.edit.role", "action.edit.multiplicity"), recorded));
  }

  /**
   * A role or a cardinality of an n-ary association is moved by a drag, as the label of a link (issue 126 of GitLab),
   * and keeps its place when the diamond moves; the other labels stay placed automatically.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("N-ary association: a cardinality is moved by a drag and stays when the diamond moves")
  void testMoveMultiLabel(final FxRobot robot) {
    final Project project = twoClasses();
    final ClassModel model = project.getModel();
    final Diagram diagram = project.getDiagrams().getFirst();
    final ClassEntity c = place(project, diagram, new ClassEntity(model.nextId(), "C"), LEFT, EMPTY);
    final Entity b = model.getEntities().get(1);
    final Multi multi = model.add(new Multi(model.nextId(), List.of(model.getEntities().getFirst(), b, c)));
    diagram.putMulti(multi.getId(), new MultiLayout(new Rectangle(EMPTY, EMPTY, DRAG, DRAG), Rgb.BLACK, Map.of()));
    final DiagramView view = show(robot, project);
    final LinkFigure.Label label = view.figures().multiLines().get(multi.getId()).get(1).labels().stream()
                                       .filter(item -> item.kind() == LinkFigure.LabelKind.MULTIPLICITY).findFirst()
                                       .orElseThrow();
    drag(robot, view, label.bounds().center(), label.bounds().center().translate(DRAG, DRAG));
    final Rectangle moved = label.bounds().translate(DRAG, DRAG);
    final Rectangle saved = diagram.multi(multi.getId()).orElseThrow().lines().get(b.getId()).multiplicities()
                                   .getFirst();
    final Point diamond = view.figures().diamonds().get(multi.getId()).center();
    drag(robot, view, diamond, diamond.translate(DRAG, 0));
    assertAll(
        () -> assertEquals(moved.location(), saved.location()),
        () -> assertEquals(moved.location(), view.figures().multiLines().get(multi.getId()).get(1).labels().stream()
                                                 .filter(item -> item.kind() == LinkFigure.LabelKind.MULTIPLICITY)
                                                 .findFirst().orElseThrow().bounds().location()),
        () -> assertEquals(List.of("action.label", "action.move"), recorded));
  }

  /**
   * As Slyum 5.x, the shadow of a new classifier follows the pointer, snapped to the grid, while the tool of a
   * classifier is chosen; it is hidden when the pointer leaves the diagram, with another tool, and never shown with
   * the cursor (issue 126 of GitLab).
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Slyum 5: the shadow of a new classifier follows the pointer while the tool of a classifier is chosen")
  void testGhost(final FxRobot robot) {
    final DiagramView view = show(robot, twoClasses());
    final Point point = new Point(EMPTY + 3, TOP + 3);
    mouse(robot, view, false, MouseEvent.MOUSE_MOVED, point);
    final boolean cursor = view.ghost().isEmpty();
    robot.interact(() -> view.toolProperty().set(Tool.INTERFACE));
    mouse(robot, view, false, MouseEvent.MOUSE_MOVED, point);
    final Optional<Rectangle> ghost = view.ghost();
    mouse(robot, view, false, MouseEvent.MOUSE_EXITED, point);
    final boolean exited = view.ghost().isEmpty();
    mouse(robot, view, false, MouseEvent.MOUSE_EXITED, point);
    mouse(robot, view, false, MouseEvent.MOUSE_MOVED, point);
    robot.interact(() -> view.toolProperty().set(Tool.NOTE));
    final boolean otherTool = view.ghost().isEmpty();
    mouse(robot, view, false, MouseEvent.MOUSE_MOVED, point);
    assertAll(
        () -> assertTrue(cursor),
        () -> assertEquals(Optional.of(Rectangle.of(point.snap(Diagram.DEFAULT_GRID),
                                                    new Dimension(Ghost.WIDTH, Ghost.HEIGHT))), ghost),
        () -> assertTrue(exited),
        () -> assertTrue(otherTool),
        () -> assertTrue(view.ghost().isEmpty()));
  }

  /**
   * A click on the background ends the tool of the n-ary associations (issue 126 of GitLab): with fewer than three
   * classes chosen it gives them up, with three or more it creates their association.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("N-ary association: a click on the background creates it from three classes, gives up with fewer")
  void testMultiBackground(final FxRobot robot) {
    final Project project = twoClasses();
    final Diagram diagram = project.getDiagrams().getFirst();
    final Entity a = project.getModel().getEntities().getFirst();
    final Entity b = project.getModel().getEntities().getLast();
    final ClassEntity c = place(project, diagram, new ClassEntity(project.getModel().nextId(), "C"), LEFT, EMPTY);
    final DiagramView view = show(robot, project);
    robot.interact(() -> view.toolProperty().set(Tool.MULTI));
    click(robot, view, center(view, a));
    click(robot, view, new Point(EMPTY, TOP));
    final Tool given = view.toolProperty().get();
    final boolean none = project.getModel().getRelations().isEmpty();
    robot.interact(() -> view.toolProperty().set(Tool.MULTI));
    for (final UmlElement clicked : List.of(a, b, c)) {
      click(robot, view, center(view, clicked));
    }
    click(robot, view, new Point(EMPTY, TOP));
    assertAll(
        () -> assertEquals(Tool.CURSOR, given),
        () -> assertTrue(none),
        () -> assertEquals(List.of(a, b, c), ((Multi) project.getModel().getRelations().getFirst()).getEntities()),
        () -> assertEquals(Tool.CURSOR, view.toolProperty().get()));
  }

  /**
   * As Slyum 5.x, the tool of the n-ary associations joins the classes clicked (a second click leaves one out; an
   * interface is ignored); Enter creates the association once three classes are chosen, its diamond
   * at their centre, and selects it; Escape gives up the classes chosen.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("N-ary association: the classes clicked are joined by Enter, at least three; Escape cancels")
  void testMulti(final FxRobot robot) {
    final Project project = twoClasses();
    final Diagram diagram = project.getDiagrams().getFirst();
    final Entity a = project.getModel().getEntities().getFirst();
    final Entity b = project.getModel().getEntities().getLast();
    final ClassEntity c = place(project, diagram, new ClassEntity(project.getModel().nextId(), "C"), LEFT, EMPTY);
    final InterfaceEntity i = place(project, diagram, new InterfaceEntity(project.getModel().nextId(), "I"), RIGHT,
                                    EMPTY);
    final DiagramView view = show(robot, project);
    robot.interact(() -> view.toolProperty().set(Tool.MULTI));
    click(robot, view, center(view, a));
    key(robot, view, KeyCode.ESCAPE, false);
    final Tool escaped = view.toolProperty().get();
    key(robot, view, KeyCode.M, false);
    for (final UmlElement clicked : List.of(a, b, i, b, b)) {
      click(robot, view, center(view, clicked));
    }
    key(robot, view, KeyCode.ENTER, false);
    final boolean waiting = project.getModel().getRelations().isEmpty() && view.toolProperty().get() == Tool.MULTI;
    click(robot, view, center(view, c));
    key(robot, view, KeyCode.ENTER, false);
    final Multi multi = (Multi) project.getModel().getRelations().getFirst();
    assertAll(
        () -> assertEquals(Tool.CURSOR, escaped),
        () -> assertTrue(waiting, "waits for a third class"),
        () -> assertEquals(List.of(a, b, c), multi.getEntities()),
        () -> assertTrue(diagram.getMultis().containsKey(multi.getId())),
        () -> assertTrue(view.figures().diamonds().containsKey(multi.getId())),
        () -> assertEquals(List.of(Selected.element(multi.getId())), view.selection()),
        () -> assertEquals(Tool.CURSOR, view.toolProperty().get()),
        () -> assertEquals(List.of("action.add.multi"), recorded));
  }

  /**
   * A note is attached to a classifier by the tool of the links of the notes; nothing happens from a classifier.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A note is attached to a classifier by a link")
  void testNoteLink(final FxRobot robot) {
    final Project project = twoClasses();
    final Entity a = project.getModel().getEntities().getFirst();
    final Entity b = project.getModel().getEntities().getLast();
    project.getDiagrams().getFirst().addNote(new Note(2, "n", new Rectangle(LEFT, EMPTY, WIDTH, DRAG), Rgb.WHITE,
                                                      List.of()));
    final DiagramView view = show(robot, project);
    final Point note = view.diagram().getNotes().getFirst().bounds().center();
    robot.interact(() -> view.toolProperty().set(Tool.NOTE_LINK));
    drag(robot, view, note, center(view, a));
    robot.interact(() -> view.toolProperty().set(Tool.NOTE_LINK));
    drag(robot, view, center(view, b), center(view, a));
    robot.interact(() -> view.toolProperty().set(Tool.NOTE_LINK));
    drag(robot, view, note, new Point(note.x() + WIDTH, note.y()));
    assertAll(
        () -> assertEquals(List.of(a.getId()), view.diagram().getNotes().getFirst().links().stream()
                                                    .map(Note.Link::elementId).toList()),
        () -> assertEquals(List.of("action.add.note_link"), recorded));
  }

  /**
   * Alpha 2 feedback: the labels of a link, its name, its roles and its multiplicities, are moved by a drag and stay
   * where they are left, recorded once; a label of an end not moved stays placed automatically, a label moved follows
   * its classifier, and a press without move records nothing.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Link: its name, roles and multiplicities are moved by a drag and follow their classifier")
  void testMoveLabels(final FxRobot robot) {
    final Project project = twoClasses();
    final ClassModel model = project.getModel();
    final Entity a = model.getEntities().getFirst();
    final Entity b = model.getEntities().getLast();
    final Binary binary = new Binary(model.nextId(), AggregationKind.NONE, a, b);
    binary.setName("owns");
    binary.getRoles().getFirst().setMultiplicity(Multiplicity.parse("1"));
    binary.getRoles().getLast().setName("item");
    binary.getRoles().getLast().setMultiplicity(Multiplicity.parse("0..*"));
    model.add(binary);
    project.getDiagrams().getFirst().putEdge(binary.getId(), EdgeLayout.of(Rgb.BLACK));
    final DiagramView view = show(robot, project);
    final Rectangle first = label(view, binary, LinkFigure.LabelKind.MULTIPLICITY, 0).bounds();
    click(robot, view, label(view, binary, LinkFigure.LabelKind.NAME, 0).bounds().center());
    final List<String> clicked = List.copyOf(recorded);
    for (final LinkFigure.LabelKind kind : List.of(LinkFigure.LabelKind.NAME, LinkFigure.LabelKind.ROLE,
                                                   LinkFigure.LabelKind.MULTIPLICITY)) {
      final Point from = label(view, binary, kind, kind == LinkFigure.LabelKind.NAME ? 0 : 1).bounds().center();
      drag(robot, view, from, from.translate(0, DRAG));
    }
    final Rectangle name = label(view, binary, LinkFigure.LabelKind.NAME, 0).bounds();
    final Rectangle moved = label(view, binary, LinkFigure.LabelKind.MULTIPLICITY, 1).bounds();
    final EdgeLayout edge = view.diagram().edge(binary.getId()).orElseThrow();
    robot.interact(() -> {
      view.selection().setAll(Selected.element(b.getId()));
      view.moveSelection(DRAG, 0);
    });
    final Rectangle followed = label(view, binary, LinkFigure.LabelKind.MULTIPLICITY, 1).bounds();
    assertAll(
        () -> assertEquals(List.of(), clicked),
        () -> assertEquals(List.of("action.label", "action.label", "action.label"), recorded),
        () -> assertEquals(first, label(view, binary, LinkFigure.LabelKind.MULTIPLICITY, 0).bounds()),
        () -> assertEquals(name, edge.label()),
        () -> assertEquals(List.of(Rectangle.EMPTY, moved), edge.multiplicities()),
        () -> assertEquals(2, edge.roles().size()),
        () -> assertEquals(moved.translate(DRAG, 0), followed));
  }

  /**
   * Returns a label of a link drawn by a view.
   *
   * @param view the view.
   * @param link the link.
   * @param kind the kind of the label.
   * @param end the index of its end, 0 for the name.
   *
   * @return the label.
   */
  private static LinkFigure.Label label(final DiagramView view, final UmlElement link, final LinkFigure.LabelKind kind,
                                        final int end) {
    return view.figures().links().get(link.getId()).labels().stream()
               .filter(label -> label.kind() == kind && label.end() == end).findFirst().orElseThrow();
  }

  /**
   * The labels of a binary association and of a dependency are edited in place: name, role, multiplicity.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The name, the roles and the multiplicities of a link are edited in place")
  void testLinkLabels(final FxRobot robot) {
    final Project project = twoClasses();
    final ClassModel model = project.getModel();
    final Entity a = model.getEntities().getFirst();
    final Entity b = model.getEntities().getLast();
    final Binary binary = new Binary(model.nextId(), AggregationKind.NONE, a, b);
    binary.setName("owns");
    binary.getRoles().getFirst().setName("owner");
    binary.getRoles().getFirst().setMultiplicity(Multiplicity.parse("1"));
    model.add(binary);
    project.getDiagrams().getFirst().putEdge(binary.getId(), EdgeLayout.of(Rgb.BLACK));
    final DiagramView view = show(robot, project);
    for (final LinkFigure.LabelKind kind : List.of(LinkFigure.LabelKind.NAME, LinkFigure.LabelKind.ROLE,
                                                   LinkFigure.LabelKind.MULTIPLICITY)) {
      final LinkFigure.Label label = view.figures().links().get(binary.getId()).labels().stream()
                                         .filter(item -> item.kind() == kind).findFirst().orElseThrow();
      doubleClick(robot, view, label.bounds().center());
      typeAndPress(robot, kind == LinkFigure.LabelKind.MULTIPLICITY ? "0..*" : "x" + kind.ordinal(), KeyCode.ENTER,
                   false);
    }
    doubleClick(robot, view, view.figures().links().get(binary.getId()).points().getFirst()
                                 .middle(view.figures().links().get(binary.getId()).points().getLast()));
    final boolean lineEdit = editor().isPresent();
    assertAll(
        () -> assertEquals("x0", binary.getName()),
        () -> assertEquals("x1", binary.getRoles().getFirst().getName()),
        () -> assertEquals("0..*", binary.getRoles().getFirst().getMultiplicity().toString()),
        () -> assertFalse(lineEdit),
        () -> assertEquals(List.of("action.rename", "action.edit.role", "action.edit.multiplicity"), recorded));
  }

  /**
   * The label of a dependency is edited in place.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The label of a dependency is edited in place")
  void testDependencyLabel(final FxRobot robot) {
    final Project project = twoClasses();
    final ClassModel model = project.getModel();
    final Dependency dependency = new Dependency(model.nextId(), model.getEntities().getFirst(),
                                                 model.getEntities().getLast());
    model.add(dependency);
    project.getDiagrams().getFirst().putEdge(dependency.getId(), EdgeLayout.of(Rgb.BLACK));
    final DiagramView view = show(robot, project);
    final LinkFigure.Label label = view.figures().links().get(dependency.getId()).labels().getFirst();
    doubleClick(robot, view, label.bounds().center());
    typeAndPress(robot, "create", KeyCode.ENTER, false);
    assertEquals("create", dependency.getLabel());
  }

  /**
   * Moving both ends of a routed link moves its grips; moving one end drops its route; a diamond moves.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Moving the classifiers moves the routes of their links, or the end at a moved one; a diamond moves")
  void testReroute(final FxRobot robot) {
    final Project project = twoClasses();
    final ClassModel model = project.getModel();
    final Diagram diagram = project.getDiagrams().getFirst();
    final Entity a = model.getEntities().getFirst();
    final Entity b = model.getEntities().getLast();
    final Entity c = place(project, diagram, new ClassEntity(model.nextId(), "C"), RIGHT, EMPTY);
    final Inheritance inheritance = new Inheritance(model.nextId(), (ClassEntity) a, (ClassEntity) b);
    final InnerClass inner = new InnerClass(model.nextId(), a, c);
    final Multi multi = new Multi(model.nextId(), List.of(a, b, c));
    model.add(inheritance);
    model.add(inner);
    model.add(multi);
    final Point grip = new Point(RIGHT, EMPTY / 2);
    final List<Point> route = List.of(grip, grip.translate(DRAG, DRAG));
    final Rectangle role = new Rectangle(EMPTY, EMPTY, DRAG, DRAG);
    diagram.putEdge(inheritance.getId(), EdgeLayout.of(Rgb.BLACK).withPoints(route));
    diagram.putEdge(inner.getId(), EdgeLayout.of(Rgb.BLACK).withPoints(route)
                                             .withLabels(null, List.of(role, role), List.of()));
    diagram.addNote(new Note(1, "n", new Rectangle(EMPTY, EMPTY, WIDTH, DRAG), Rgb.WHITE,
                             List.of(new Note.Link(a.getId(), EdgeLayout.of(Rgb.BLACK).withPoints(route)))));
    diagram.putMulti(multi.getId(), new MultiLayout(new Rectangle(EMPTY, EMPTY, DRAG, DRAG), Rgb.BLACK, Map.of()));
    final DiagramView view = show(robot, project);
    robot.interact(() -> {
      view.selection().setAll(Selected.element(a.getId()), Selected.element(b.getId()),
                              Selected.element(multi.getId()));
      view.moveSelection(DRAG, 0);
      view.moveSelection(0, 0);
    });
    final List<Point> noteRoute = diagram.getNotes().getFirst().links().getFirst().route().points();
    robot.interact(() -> {
      view.selection().setAll(Selected.note(0));
      view.moveSelection(0, DRAG);
    });
    assertAll(
        () -> assertEquals(List.of(grip, grip.translate(DRAG + DRAG, DRAG)), noteRoute),
        () -> assertEquals(List.of(grip.translate(0, DRAG), grip.translate(DRAG + DRAG, DRAG)),
                           diagram.getNotes().getFirst().links().getFirst().route().points()),
        () -> assertEquals(List.of(role.translate(DRAG, 0), role),
                           diagram.edge(inner.getId()).orElseThrow().roles()),
        () -> assertEquals(route.stream().map(point -> point.translate(DRAG, 0)).toList(),
                           diagram.edge(inheritance.getId()).orElseThrow().points()),
        () -> assertEquals(List.of(grip.translate(DRAG, 0), route.getLast()),
                           diagram.edge(inner.getId()).orElseThrow().points()),
        () -> assertEquals(EMPTY + DRAG, diagram.multi(multi.getId()).orElseThrow().bounds().x()));
  }

  // *******************************************************************************************************************
  // Keyboard, context menu, zoom
  // *******************************************************************************************************************

  /**
   * The letters choose the tools, Escape goes back to the cursor, the keys with a modifier are left to the menus.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("DESIGN.md §10: the letters choose the tools; Escape goes back to the cursor")
  void testKeys(final FxRobot robot) {
    final DiagramView view = show(robot, twoClasses());
    final List<Tool> chosen = new ArrayList<>();
    for (final Tool tool : Tool.values()) {
      key(robot, view, tool.key(), false);
      chosen.add(view.toolProperty().get());
    }
    final Cursor crosshair = view.canvas().getCursor();
    key(robot, view, KeyCode.ESCAPE, false);
    robot.interact(() -> view.canvas().fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.C, false, false,
                                                              true, false)));
    key(robot, view, KeyCode.DIGIT1, false);
    key(robot, view, KeyCode.F2, false);
    assertAll(
        () -> assertEquals(List.of(Tool.values()), chosen),
        () -> assertEquals(Cursor.CROSSHAIR, crosshair),
        () -> assertEquals(Tool.CURSOR, view.toolProperty().get()),
        () -> assertEquals(Cursor.DEFAULT, view.canvas().getCursor()),
        () -> assertTrue(editor().isEmpty()));
  }

  /**
   * The context menu of a class adds its members, of an enumeration its literals; it adjusts the width, colours,
   * hides and deletes; without selection it is not shown.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The context menu adds members and literals, adjusts, colours, hides and deletes")
  void testContextMenu(final FxRobot robot) {
    final Project project = twoClasses();
    final ClassModel model = project.getModel();
    final ClassEntity a = (ClassEntity) model.getEntities().getFirst();
    final Entity b = model.getEntities().getLast();
    final EnumEntity e = place(project, project.getDiagrams().getFirst(), new EnumEntity(model.nextId(), "E"), LEFT,
                               EMPTY);
    final DiagramView view = show(robot, project);
    final List<String> nothing = context(robot, view, new Point(EMPTY, EMPTY), null);
    final List<String> items = context(robot, view, center(view, a), "menu.add.attribute");
    typeAndPress(robot, "- size : int", KeyCode.ENTER, false);
    context(robot, view, center(view, a), "menu.add.method");
    typeAndPress(robot, "+ grow(by : int) : void", KeyCode.ENTER, false);
    final List<String> enumItems = context(robot, view, center(view, e), "menu.add.value");
    typeAndPress(robot, "RED", KeyCode.ENTER, false);
    context(robot, view, null, "menu.adjust.width");
    context(robot, view, center(view, b), "menu.color");
    final Rgb coloured = view.diagram().node(b.getId()).orElseThrow().color();
    context(robot, view, center(view, b), "menu.color.reset");
    final Rgb reset = view.diagram().node(b.getId()).orElseThrow().color();
    context(robot, view, center(view, b), "menu.hide");
    final boolean hidden = !view.diagram().shows(b.getId()) && model.find(b.getId()).isPresent();
    context(robot, view, center(view, e), "menu.delete");
    assertAll(
        () -> assertEquals(List.of(), nothing),
        () -> assertEquals(List.of("Add an attribute", "Add an operation", "Compartments", "Abstract",
                                   "Adjust the width", "Duplicate", "Arrange", "New note", "Colour…", "Default colour",
                                   "Hide from this diagram", "Delete"), items),
        () -> assertEquals("Add a literal", enumItems.getFirst()),
        () -> assertEquals("- size : int", a.getAttributes().getFirst().toText()),
        () -> assertEquals("grow", a.getMethods().getFirst().getName()),
        () -> assertEquals(CHOSEN, coloured),
        () -> assertEquals(DiagramView.NEW_COLOR, reset),
        () -> assertTrue(hidden),
        () -> assertTrue(model.find(e.getId()).isEmpty()),
        () -> assertTrue(recorded.containsAll(List.of("action.add.attribute", "action.edit.attribute",
                                                      "action.add.method", "action.edit.method", "action.add.value",
                                                      "action.edit.value", "action.adjust.width", "action.color",
                                                      "action.hide", "action.delete"))));
  }

  /**
   * As the menu "View" of Slyum 5.x, the context menu of a class chooses the compartments it shows in the diagram
   * (issue 126 of GitLab): those of the project, checked by default, or one of four choices, applied to the classes
   * and interfaces selected; the other elements selected are left as they are.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The context menu of a class chooses its compartments: the project's or one of four, as Slyum 5.x")
  void testCompartmentsMenu(final FxRobot robot) {
    final Project project = twoClasses();
    final ClassModel model = project.getModel();
    final Entity a = model.getEntities().getFirst();
    final EnumEntity e = place(project, project.getDiagrams().getFirst(), new EnumEntity(model.nextId(), "E"), LEFT,
                               EMPTY);
    final DiagramView view = show(robot, project);
    final double tall = view.figures().entities().get(a.getId()).bounds().height();
    final List<String> choices = new ArrayList<>();
    final List<Boolean> checked = new ArrayList<>();
    robot.interact(() -> view.selection().setAll(Selected.element(a.getId()), Selected.element(e.getId())));
    compartment(robot, view, center(view, a), "display.entities.NOTHING", choices, checked);
    final EntityDisplay hidden = view.diagram().node(a.getId()).orElseThrow().display();
    final double small = view.figures().entities().get(a.getId()).bounds().height();
    final List<Boolean> after = new ArrayList<>();
    compartment(robot, view, center(view, a), "display.entities.DEFAULT", new ArrayList<>(), after);
    assertAll(
        () -> assertEquals(List.of("As the project", "Attributes and operations", "Attributes only",
                                   "Operations only", "Name only"), choices),
        () -> assertEquals(List.of(true, false, false, false, false), checked),
        () -> assertEquals(Optional.of(ViewEntity.NOTHING), hidden.compartments()),
        () -> assertTrue(small < tall),
        () -> assertEquals(List.of(false, false, false, false, true), after),
        () -> assertTrue(view.diagram().node(a.getId()).orElseThrow().display().useDefault()),
        () -> assertEquals(EntityDisplay.DEFAULT, view.diagram().node(e.getId()).orElseThrow().display()),
        () -> assertEquals(List.of("action.compartments", "action.compartments"), recorded));
  }

  /**
   * Opens the context menu at a point and chooses an item of its menu of the compartments.
   *
   * @param robot the TestFX robot.
   * @param view the view.
   * @param point the point, in the diagram.
   * @param key the key of the text of the item chosen.
   * @param texts receives the texts of the items.
   * @param selected receives the states of the items before the choice.
   */
  private static void compartment(final FxRobot robot, final DiagramView view, final Point point, final String key,
                                  final List<String> texts, final List<Boolean> selected) {
    robot.interact(() -> view.canvas().fireEvent(new ContextMenuEvent(ContextMenuEvent.CONTEXT_MENU_REQUESTED,
                                                                      point.x(), point.y(), point.x(), point.y(),
                                                                      false, null)));
    final ContextMenu menu = Window.getWindows().stream().filter(ContextMenu.class::isInstance)
                                   .map(ContextMenu.class::cast).filter(Window::isShowing).findFirst().orElseThrow();
    final Menu compartments = menu.getItems().stream().filter(Menu.class::isInstance).map(Menu.class::cast)
                                  .filter(item -> TEXTS.getString("menu.compartments").equals(item.getText()))
                                  .findFirst().orElseThrow();
    for (final MenuItem item : compartments.getItems()) {
      texts.add(item.getText());
      selected.add(((RadioMenuItem) item).isSelected());
    }
    robot.interact(() -> {
      compartments.getItems().stream().filter(item -> TEXTS.getString(key).equals(item.getText())).findFirst()
                  .orElseThrow().fire();
      menu.hide();
    });
  }

  /**
   * The context menu and the command duplicate the selected classifiers: the copies are recorded and selected; nothing
   * is recorded when no classifier is selected.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Duplicate: the selected classifiers are copied, recorded and selected, as Slyum 5.x")
  void testDuplicate(final FxRobot robot) {
    final Project project = twoClasses();
    final ClassModel model = project.getModel();
    final Entity a = model.getEntities().getFirst();
    final DiagramView view = show(robot, project);
    robot.interact(() -> view.selection().clear());
    robot.interact(view.actions()::duplicateSelection);
    final List<String> before = List.copyOf(recorded);
    context(robot, view, center(view, a), "menu.duplicate");
    final List<Selected> selected = List.copyOf(view.selection());
    final Entity copy = (Entity) model.find(selected.getFirst().id()).orElseThrow();
    assertAll(
        () -> assertEquals(List.of(), before),
        () -> assertEquals(1, selected.size()),
        () -> assertEquals("A", copy.getName()),
        () -> assertNotSame(copy, a),
        () -> assertTrue(view.diagram().node(copy.getId()).isPresent()),
        () -> assertEquals(List.of("action.duplicate"), recorded));
  }

  /**
   * The colours of the links, the diamonds and the notes are chosen and reset; notes are hidden and deleted.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Issue #117: the colours of the links, diamonds and notes are chosen and reset")
  void testColors(final FxRobot robot) {
    final Project project = twoClasses();
    final ClassModel model = project.getModel();
    final Diagram diagram = project.getDiagrams().getFirst();
    final Entity a = model.getEntities().getFirst();
    final Entity b = model.getEntities().getLast();
    final Entity c = place(project, diagram, new ClassEntity(model.nextId(), "C"), RIGHT, EMPTY);
    final Binary binary = new Binary(model.nextId(), AggregationKind.NONE, a, b);
    final Multi multi = new Multi(model.nextId(), List.of(a, b, c));
    model.add(binary);
    model.add(multi);
    diagram.putEdge(binary.getId(), EdgeLayout.of(Rgb.BLACK));
    diagram.putMulti(multi.getId(), new MultiLayout(new Rectangle(EMPTY, EMPTY, DRAG, DRAG), Rgb.BLACK, Map.of()));
    diagram.addNote(new Note(1, "n", new Rectangle(LEFT, EMPTY, WIDTH, DRAG), Rgb.WHITE, List.of()));
    diagram.addNote(new Note(2, "m", new Rectangle(LEFT, EMPTY + EMPTY, WIDTH, DRAG), Rgb.WHITE, List.of()));
    final DiagramView view = show(robot, project);
    robot.interact(() -> {
      view.selectAll();
      view.actions().chooseColor();
    });
    final List<Rgb> chosen = List.of(diagram.edge(binary.getId()).orElseThrow().color(),
                                     diagram.multi(multi.getId()).orElseThrow().color(),
                                     diagram.getNotes().getFirst().color());
    robot.interact(view.actions()::resetColor);
    final List<Rgb> reset = List.of(diagram.edge(binary.getId()).orElseThrow().color(),
                                    diagram.multi(multi.getId()).orElseThrow().color(),
                                    diagram.getNotes().getFirst().color());
    robot.interact(() -> {
      view.selection().setAll(Selected.note(0));
      view.actions().hideSelection();
      view.selection().setAll(Selected.note(0));
      view.actions().deleteSelection();
      view.selection().clear();
      view.actions().chooseColor();
    });
    assertAll(
        () -> assertEquals(List.of(CHOSEN), chosen.stream().distinct().toList()),
        () -> assertEquals(List.of(DiagramView.NEW_LINK_COLOR, DiagramView.NEW_LINK_COLOR,
                                   DiagramView.NEW_NOTE_COLOR), reset),
        () -> assertEquals(List.of(), diagram.getNotes()));
  }

  /**
   * The context menu offers the recent colours, as Slyum 5.x: one of them colours the selection; without recent
   * colour, the menu has no such item; without selection, a colour changes nothing.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The context menu colours the selection with a recent colour")
  void testRecentColors(final FxRobot robot) {
    final Project project = twoClasses();
    final Entity b = project.getModel().getEntities().getLast();
    final DiagramView view = show(robot, project);
    final Rgb recent = Rgb.parse("#cc3300");
    robot.interact(() -> view.recentColors().setAll(recent, CHOSEN));
    final Point point = center(view, b);
    robot.interact(() -> view.canvas().fireEvent(new ContextMenuEvent(ContextMenuEvent.CONTEXT_MENU_REQUESTED,
                                                                      point.x(), point.y(), point.x(), point.y(),
                                                                      false, null)));
    final ContextMenu menu = Window.getWindows().stream().filter(ContextMenu.class::isInstance)
                                   .map(ContextMenu.class::cast).filter(Window::isShowing).findFirst().orElseThrow();
    final Menu colors = menu.getItems().stream().filter(Menu.class::isInstance).map(Menu.class::cast)
                            .filter(item -> TEXTS.getString("menu.color.recent").equals(item.getText())).findFirst()
                            .orElseThrow();
    final List<String> texts = colors.getItems().stream().map(MenuItem::getText).toList();
    final boolean icons = colors.getItems().getFirst().getGraphic() != null
                          && menu.getItems().getFirst().getGraphic() != null;
    robot.interact(() -> {
      colors.getItems().getFirst().fire();
      menu.hide();
    });
    final Rgb coloured = view.diagram().node(b.getId()).orElseThrow().color();
    robot.interact(() -> {
      view.recentColors().clear();
      view.selection().clear();
      view.actions().applyColor(CHOSEN);
    });
    final List<String> without = context(robot, view, point, null);
    assertAll(
        () -> assertEquals(TEXTS.getString("menu.color.recent"), colors.getText()),
        () -> assertEquals(List.of("#cc3300", "#336699"), texts),
        () -> assertTrue(icons),
        () -> assertEquals(recent, coloured),
        () -> assertFalse(without.contains(TEXTS.getString("menu.color.recent"))),
        () -> assertEquals(recent, view.diagram().node(b.getId()).orElseThrow().color()));
  }

  /**
   * A pinch of a touchpad multiplies the zoom by its factor, within the bounds of the zoom.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("DESIGN.md §7: a pinch of a touchpad zooms")
  void testPinch(final FxRobot robot) {
    final DiagramView view = show(robot, twoClasses());
    final double factor = 1.5;
    robot.interact(() -> view.fireEvent(new ZoomEvent(ZoomEvent.ZOOM, 0, 0, 0, 0, false, false, false, false, false,
                                                      false, factor, factor, null)));
    assertEquals(factor, view.zoomProperty().get());
  }

  /**
   * The zoom changes with the menus and with Shortcut and the wheel, within its bounds, and fits the drawing.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The zoom stays within its bounds and fits the drawing")
  void testZoom(final FxRobot robot) {
    final Project empty = new Project("Empty");
    empty.addDiagram(new Diagram("Main"));
    final DiagramView view = show(robot, twoClasses());
    final List<Double> zooms = new ArrayList<>();
    robot.interact(() -> {
      for (int index = 0; index < Diagram.DEFAULT_GRID; index++) {
        view.zoomBy(DiagramView.ZOOM_STEP);
      }
      zooms.add(view.zoomProperty().get());
      view.zoomToFit();
      zooms.add(view.zoomProperty().get());
      view.fireEvent(new ScrollEvent(ScrollEvent.SCROLL, 0, 0, 0, 0, false, true, false, true, false, false, 0, -1,
                                     0, -1, ScrollEvent.HorizontalTextScrollUnits.NONE, 0,
                                     ScrollEvent.VerticalTextScrollUnits.NONE, 0, 0, null));
      zooms.add(view.zoomProperty().get());
      view.show(empty, empty.getDiagrams().getFirst());
      view.zoomToFit();
      zooms.add(view.zoomProperty().get());
    });
    assertAll(
        () -> assertEquals(DiagramView.MAX_ZOOM, zooms.get(0)),
        () -> assertTrue(zooms.get(1) <= 1),
        () -> assertTrue(zooms.get(2) < zooms.get(1)),
        () -> assertEquals(1, zooms.getLast()));
  }

  /**
   * Revealing an element selects it if the diagram shows it; the selection of everything holds the links; a new
   * style redraws.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("An element is revealed if the diagram shows it; select all holds the links")
  void testReveal(final FxRobot robot) {
    final Project project = twoClasses();
    final ClassModel model = project.getModel();
    final Entity a = model.getEntities().getFirst();
    final Binary binary = new Binary(model.nextId(), AggregationKind.NONE, a, model.getEntities().getLast());
    model.add(binary);
    project.getDiagrams().getFirst().putEdge(binary.getId(), EdgeLayout.of(Rgb.BLACK));
    final DiagramView view = show(robot, project);
    robot.interact(() -> {
      view.reveal(a.getId());
      view.reveal(Integer.MAX_VALUE);
    });
    final List<UmlElement> revealed = view.selectedElements();
    robot.interact(() -> {
      view.selectAll();
      view.setDiagramStyle(new DiagramStyle(DiagramStyle.DEFAULT.font(), DiagramStyle.DEFAULT.text(),
                                            DiagramStyle.DEFAULT.border(), DiagramStyle.DEFAULT.background(), 0));
    });
    assertAll(
        () -> assertEquals(List.of(a), revealed),
        () -> assertEquals(2, view.figures().entities().size()),
        () -> assertEquals(List.of(a.getId(), model.getEntities().getLast().getId(), binary.getId()),
                           view.selection().stream().map(Selected::id).toList()),
        () -> assertNotEquals(0, view.canvas().getWidth()));
  }

  /**
   * A note is edited in place on several lines; the stereotype of an interface and a diamond are not editable.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A note is edited on several lines, in a large field; a stereotype and a diamond are not editable")
  void testEditNote(final FxRobot robot) {
    final Project project = twoClasses();
    final ClassModel model = project.getModel();
    final Diagram diagram = project.getDiagrams().getFirst();
    final InterfaceEntity i = place(project, diagram, new InterfaceEntity(model.nextId(), "I"), LEFT, EMPTY);
    final Multi multi = new Multi(model.nextId(), List.of(model.getEntities().getFirst(),
                                                          model.getEntities().get(1), i));
    model.add(multi);
    diagram.putMulti(multi.getId(), new MultiLayout(new Rectangle(EMPTY, EMPTY, DRAG, DRAG), Rgb.BLACK, Map.of()));
    diagram.addNote(new Note(1, "n", new Rectangle(RIGHT, EMPTY, WIDTH, DRAG), Rgb.WHITE, List.of()));
    final DiagramView view = show(robot, project);
    doubleClick(robot, view, line(view, i, EntityFigure.STEREOTYPE));
    final boolean stereotype = editor().isPresent();
    doubleClick(robot, view, view.figures().diamonds().get(multi.getId()).center());
    final boolean diamond = editor().isPresent();
    doubleClick(robot, view, diagram.getNotes().getFirst().bounds().center());
    final TextInputControl field = editor().orElseThrow();
    final boolean area = field instanceof TextArea;
    robot.interact(() -> view.canvas().requestFocus());
    assertAll(
        () -> assertFalse(stereotype),
        () -> assertFalse(diamond),
        () -> assertTrue(area),
        () -> assertEquals(InlineEdits.NOTE_EDITOR_WIDTH, field.getPrefWidth()),
        () -> assertEquals(InlineEdits.NOTE_EDITOR_HEIGHT, field.getPrefHeight()),
        () -> assertTrue(editor().isEmpty()),
        () -> assertEquals(List.of("action.edit.note"), recorded));
  }

  // *******************************************************************************************************************
  // Routes of the links and grid
  // *******************************************************************************************************************

  /**
   * Returns the route of a link as drawn.
   *
   * @param view the view.
   * @param id the identifier of the link.
   *
   * @return its points.
   */
  private static List<Point> drawn(final DiagramView view, final int id) {
    return view.figures().links().get(id).points();
  }

  /**
   * As in Slyum 5.x, a drag on a link moves its segment as a whole, by steps of the grid, without adding a bend (issue
   * 126 of GitLab); a bend is added by the context menu, moved by its handle, and removed when dropped on a classifier
   * of the link; a click without move changes nothing.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A drag on a link moves its segment, a bend is added by the menu, moved, and removed on a classifier")
  void testBend(final FxRobot robot) {
    final Project project = twoClasses();
    final ClassModel model = project.getModel();
    final Entity a = model.getEntities().getFirst();
    final Entity b = model.getEntities().getLast();
    final Binary association = new Binary(model.nextId(), AggregationKind.NONE, a, b);
    model.add(association);
    project.getDiagrams().getFirst().putEdge(association.getId(), EdgeLayout.of(Rgb.BLACK));
    final DiagramView view = show(robot, project);
    final List<Point> before = drawn(view, association.getId());
    final Point middle = LinkFigure.middle(before);
    click(robot, view, middle);
    click(robot, view, middle);
    final boolean unchanged = view.diagram().edge(association.getId()).orElseThrow().points().isEmpty();
    final double step = 2.0 * Diagram.DEFAULT_GRID;
    drag(robot, view, middle, middle.translate(0, step));
    final List<Point> shifted = drawn(view, association.getId());
    final int stored = view.diagram().edge(association.getId()).orElseThrow().points().size();
    context(robot, view, LinkFigure.middle(shifted), "menu.bend.add");
    final List<Point> bent = view.diagram().edge(association.getId()).orElseThrow().points();
    final Point moved = bent.get(1).translate(DRAG, DRAG);
    drag(robot, view, bent.get(1), moved);
    final Point placed = view.diagram().edge(association.getId()).orElseThrow().points().get(1);
    drag(robot, view, moved, center(view, b));
    assertAll(
        () -> assertTrue(unchanged),
        () -> assertEquals(List.of(before.getFirst().translate(0, step), before.getLast().translate(0, step)),
                           shifted),
        () -> assertEquals(2, stored),
        () -> assertEquals(ONE_BEND, bent.size()),
        () -> assertEquals(moved.snap(Diagram.DEFAULT_GRID), placed),
        () -> assertEquals(2, view.diagram().edge(association.getId()).orElseThrow().points().size()),
        () -> assertEquals(List.of("action.bend", "action.bend.add", "action.bend", "action.bend"), recorded));
  }

  /**
   * A click selects the dashed line of an association class itself, not its class: a drag moves it like a relation,
   * without bend, its context menu adds a bend, and it is coloured alone; it is neither hidden nor deleted alone, nor
   * edited.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The line of an association class is selected, moved and coloured alone, never deleted alone")
  void testAssociationClassBend(final FxRobot robot) {
    final Project project = twoClasses();
    final DiagramView view = show(robot, project);
    robot.interact(() -> view.toolProperty().set(Tool.ASSOCIATION_CLASS));
    drag(robot, view, center(view, project.getModel().getEntities().getFirst()),
         center(view, project.getModel().getEntities().get(1)));
    final int id = project.getModel().getEntities().getLast().getId();
    final Point middle = LinkFigure.middle(drawn(view, id));
    click(robot, view, middle);
    final List<Selected> selected = List.copyOf(view.selection());
    drag(robot, view, middle, middle.translate(DRAG + DRAG, 0));
    final int bent = view.diagram().edge(id).orElseThrow().points().size();
    final List<String> items = context(robot, view, LinkFigure.middle(drawn(view, id).subList(0, 2)),
                                       "menu.bend.add");
    key(robot, view, KeyCode.F2, false);
    final boolean edited = editor().isPresent();
    robot.interact(() -> {
      view.actions().applyColor(CHOSEN);
      view.actions().deleteSelection();
      view.selection().setAll(Selected.line(id));
      view.actions().hideSelection();
    });
    final Diagram diagram = view.diagram();
    assertAll(
        () -> assertEquals(List.of(Selected.line(id)), selected),
        () -> assertEquals(2, bent),
        () -> assertEquals(ONE_BEND, diagram.edge(id).orElseThrow().points().size()),
        () -> assertTrue(items.contains(TEXTS.getString("menu.bend.add"))),
        () -> assertFalse(items.contains(TEXTS.getString("menu.delete"))),
        () -> assertFalse(items.contains(TEXTS.getString("menu.hide"))),
        () -> assertFalse(edited),
        () -> assertEquals(CHOSEN, diagram.edge(id).orElseThrow().color()),
        () -> assertEquals(DiagramView.NEW_COLOR, diagram.node(id).orElseThrow().color()),
        () -> assertTrue(project.getModel().find(id).isPresent()),
        () -> assertTrue(diagram.shows(id)),
        () -> assertTrue(recorded.contains("action.bend")));
  }

  /**
   * Colouring an association class colours its class only, its dashed line keeps its colour.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The colour of an association class leaves its dashed line unchanged")
  void testAssociationClassColor(final FxRobot robot) {
    final Project project = twoClasses();
    final DiagramView view = show(robot, project);
    robot.interact(() -> view.toolProperty().set(Tool.ASSOCIATION_CLASS));
    drag(robot, view, center(view, project.getModel().getEntities().getFirst()),
         center(view, project.getModel().getEntities().get(1)));
    final int id = project.getModel().getEntities().getLast().getId();
    final Rgb line = view.diagram().edge(id).orElseThrow().color();
    robot.interact(() -> {
      view.selection().setAll(Selected.element(id));
      view.actions().applyColor(CHOSEN);
    });
    final Diagram diagram = view.diagram();
    assertAll(
        () -> assertEquals(CHOSEN, diagram.node(id).orElseThrow().color()),
        () -> assertEquals(line, diagram.edge(id).orElseThrow().color()));
  }

  /**
   * Returns the route of the line of a note as drawn.
   *
   * @param view the view.
   * @param link the position of the line among the lines of the first note.
   *
   * @return its points.
   */
  private static List<Point> noteLine(final DiagramView view, final int link) {
    return view.figures().noteLines().get(new ClassDiagramFigures.NoteLine(0, link)).points();
  }

  /**
   * The lines of a note, to a classifier, to a link and to a diamond, are selected by a click and moved by a drag,
   * without bend; the context menu adds and removes a bend and deletes a line, the note staying; a line is coloured;
   * a selection of a line that is no longer drawn is dropped.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The lines of a note are selected, moved, bent by the menu, coloured and deleted")
  void testNoteLines(final FxRobot robot) {
    final Project project = twoClasses();
    final ClassModel model = project.getModel();
    final Diagram diagram = project.getDiagrams().getFirst();
    final Entity a = model.getEntities().getFirst();
    final Entity b = model.getEntities().getLast();
    final InterfaceEntity i = place(project, diagram, new InterfaceEntity(model.nextId(), "I"), LEFT, EMPTY);
    final Binary association = new Binary(model.nextId(), AggregationKind.NONE, a, b);
    model.add(association);
    diagram.putEdge(association.getId(), EdgeLayout.of(Rgb.BLACK));
    final Multi multi = new Multi(model.nextId(), List.of(a, b, i));
    model.add(multi);
    diagram.putMulti(multi.getId(), new MultiLayout(new Rectangle(EMPTY, EMPTY, DRAG, DRAG), Rgb.BLACK, Map.of()));
    diagram.addNote(new Note(1, "n", new Rectangle(LEFT, EMPTY / 2, WIDTH, DRAG), Rgb.WHITE, List.of(
        new Note.Link(a.getId(), EdgeLayout.of(Rgb.BLACK)),
        new Note.Link(association.getId(), EdgeLayout.of(Rgb.BLACK)),
        new Note.Link(multi.getId(), EdgeLayout.of(Rgb.BLACK)))));
    final DiagramView view = show(robot, project);
    final List<Selected> selected = new ArrayList<>();
    final List<Integer> bent = new ArrayList<>();
    for (int link = 0; link < diagram.getNotes().getFirst().links().size(); link++) {
      final Point middle = LinkFigure.middle(noteLine(view, link));
      click(robot, view, middle);
      selected.addAll(view.selection());
      final Point from = noteLine(view, link).getFirst();
      final Point to = noteLine(view, link).getLast();
      final double length = from.distance(to);
      drag(robot, view, middle, middle.translate((from.y() - to.y()) / length * DRAG,
                                                 (to.x() - from.x()) / length * DRAG));
      bent.add(diagram.getNotes().getFirst().links().get(link).route().points().size());
    }
    context(robot, view, LinkFigure.middle(noteLine(view, 0)), "menu.bend.add");
    final int added = diagram.getNotes().getFirst().links().getFirst().route().points().size();
    final Point first = LinkFigure.middle(noteLine(view, 0).subList(0, 2));
    context(robot, view, first, "menu.bend.remove");
    final int straight = diagram.getNotes().getFirst().links().getFirst().route().points().size();
    robot.interact(view.actions()::chooseColor);
    final Rgb chosen = diagram.getNotes().getFirst().links().getFirst().route().color();
    final List<String> items = context(robot, view, LinkFigure.middle(noteLine(view, 0)), "menu.delete");
    robot.interact(() -> {
      view.selection().setAll(Selected.noteLine(0, 1), Selected.line(a.getId()));
      view.refresh();
    });
    assertAll(
        () -> assertEquals(List.of(Selected.noteLine(0, 0), Selected.noteLine(0, 1), Selected.noteLine(0, 2)),
                           selected),
        () -> assertEquals(List.of(2, 2, 2), bent),
        () -> assertEquals(ONE_BEND, added),
        () -> assertEquals(2, straight),
        () -> assertEquals(CHOSEN, chosen),
        () -> assertFalse(items.contains(TEXTS.getString("menu.hide"))),
        () -> assertEquals(List.of(association.getId(), multi.getId()),
                           diagram.getNotes().getFirst().links().stream().map(Note.Link::elementId).toList()),
        () -> assertEquals(List.of(Selected.noteLine(0, 1)), view.selection()),
        () -> assertTrue(recorded.containsAll(List.of("action.bend", "action.bend.remove", "action.color",
                                                      "action.delete"))));
  }

  /**
   * The end of the line of an association class at its association slides along the association.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The line of an association class slides along its association")
  void testAssociationClassSlide(final FxRobot robot) {
    final Project project = twoClasses();
    final DiagramView view = show(robot, project);
    robot.interact(() -> view.toolProperty().set(Tool.ASSOCIATION_CLASS));
    drag(robot, view, center(view, project.getModel().getEntities().getFirst()),
         center(view, project.getModel().getEntities().get(1)));
    final int id = project.getModel().getEntities().getLast().getId();
    final int association = ((AssociationClass) project.getModel().find(id).orElseThrow()).getAssociation().getId();
    final List<Point> line = drawn(view, association);
    final Point start = drawn(view, id).getFirst();
    click(robot, view, LinkFigure.middle(drawn(view, id)));
    drag(robot, view, start, start.translate(-DRAG, 0));
    final Point slid = drawn(view, id).getFirst();
    assertAll(
        () -> assertTrue(slid.x() < start.x() - DRAG / 2, "slid along the association, on the grid"),
        () -> assertEquals(0, LinkFigure.closest(slid, line.getFirst(), line.getLast()).distance(slid)),
        () -> assertTrue(recorded.contains("action.bend")));
  }

  /**
   * The context menu of a link adds a bend where it was opened (or in the middle from the keyboard), and removes the
   * bend closest to it; a route without bend keeps its ends.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The context menu of a link adds and removes bends")
  void testBendMenu(final FxRobot robot) {
    final Project project = twoClasses();
    final ClassModel model = project.getModel();
    final Binary association = new Binary(model.nextId(), AggregationKind.NONE, model.getEntities().getFirst(),
                                          model.getEntities().getLast());
    model.add(association);
    project.getDiagrams().getFirst().putEdge(association.getId(), EdgeLayout.of(Rgb.BLACK));
    final DiagramView view = show(robot, project);
    final int id = association.getId();
    final Point middle = LinkFigure.middle(drawn(view, id));
    final List<String> items = context(robot, view, middle, "menu.bend.add");
    final int added = view.diagram().edge(id).orElseThrow().points().size();
    context(robot, view, null, "menu.bend.add");
    final int twice = view.diagram().edge(id).orElseThrow().points().size();
    context(robot, view, middle, "menu.bend.remove");
    context(robot, view, middle, "menu.bend.remove");
    final List<Point> straight = view.diagram().edge(id).orElseThrow().points();
    robot.interact(() -> view.removeBend(Selected.element(id), middle));
    assertAll(
        () -> assertTrue(items.containsAll(List.of("Add a bend", "Remove the bend"))),
        () -> assertFalse(items.contains("Automatic route")),
        () -> assertEquals(ONE_BEND, added),
        () -> assertEquals(TWO_BENDS, twice),
        () -> assertEquals(2, straight.size()),
        () -> assertEquals(straight, view.diagram().edge(id).orElseThrow().points()),
        () -> assertEquals(List.of("action.bend.add", "action.bend.add", "action.bend.remove", "action.bend.remove"),
                           recorded));
  }

  /**
   * As the "Autopath" of Slyum 5.x, a new generalization is routed with right angles, and the context menu routes
   * the selected generalizations again.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A generalization is routed automatically when drawn, and again from its context menu")
  void testAutopath(final FxRobot robot) {
    final Project project = twoClasses();
    final Entity a = project.getModel().getEntities().getFirst();
    final Entity b = project.getModel().getEntities().getLast();
    final DiagramView view = show(robot, project);
    robot.interact(() -> view.toolProperty().set(Tool.INHERITANCE));
    drag(robot, view, center(view, a), center(view, b));
    final int id = project.getModel().getRelations().getFirst().getId();
    final List<Point> created = view.diagram().edge(id).orElseThrow().points();
    final List<Point> expected = Routes.autopath(view.figures().entities().get(a.getId()).bounds(),
                                                 view.figures().entities().get(b.getId()).bounds(),
                                                 view.diagram().getGridSize());
    robot.interact(() -> {
      view.diagram().putEdge(id, view.diagram().edge(id).orElseThrow().withPoints(List.of()));
      view.refresh();
    });
    final List<String> items = context(robot, view, LinkFigure.middle(drawn(view, id)), "menu.autopath");
    final List<Point> routed = view.diagram().edge(id).orElseThrow().points();
    recorded.clear();
    robot.interact(() -> {
      view.selection().setAll(Selected.element(a.getId()));
      view.autopath();
    });
    assertAll(
        () -> assertEquals(expected, created),
        () -> assertTrue(items.contains("Automatic route")),
        () -> assertEquals(expected, routed),
        () -> assertEquals(List.of(), recorded));
  }

  /**
   * A press on the diagram closes the context menu.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A press on the diagram closes its context menu")
  void testMenuHidden(final FxRobot robot) {
    final Project project = twoClasses();
    final DiagramView view = show(robot, project);
    final Point point = center(view, project.getModel().getEntities().getFirst());
    robot.interact(() -> view.canvas().fireEvent(new ContextMenuEvent(ContextMenuEvent.CONTEXT_MENU_REQUESTED,
                                                                      point.x(), point.y(), point.x(), point.y(),
                                                                      false, null)));
    final boolean menuShown = Window.getWindows().stream().anyMatch(window -> window instanceof ContextMenu
                                                                              && window.isShowing());
    click(robot, view, new Point(EMPTY, EMPTY));
    assertAll(
        () -> assertTrue(menuShown),
        () -> assertFalse(Window.getWindows().stream().anyMatch(window -> window instanceof ContextMenu
                                                                          && window.isShowing())));
  }

  /**
   * Returns the colour of a pixel of the canvas.
   *
   * @param robot the TestFX robot.
   * @param view the view.
   * @param x the abscissa of the pixel.
   * @param y the ordinate of the pixel.
   *
   * @return the colour, as ARGB.
   */
  private static int pixel(final FxRobot robot, final DiagramView view, final int x, final int y) {
    final AtomicReference<Integer> argb = new AtomicReference<>();
    robot.interact(() -> argb.set(view.canvas().snapshot(null, null).getPixelReader().getArgb(x, y)));
    return argb.get();
  }

  /**
   * As in Slyum 5.x, the grid is drawn as dots where the elements snap, in a colour depending on the background; it
   * can be hidden, its spacing changes (recorded once), and dots closer than a few pixels are not drawn.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The grid is drawn as dots, can be hidden, and its spacing changes")
  void testGrid(final FxRobot robot) {
    final DiagramView view = show(robot, twoClasses());
    final int dot = (int) EMPTY;
    final int background = DiagramStyle.DEFAULT.background().argb();
    final int light = pixel(robot, view, dot, dot);
    final int between = pixel(robot, view, dot + Diagram.DEFAULT_GRID / 2, dot + Diagram.DEFAULT_GRID / 2);
    robot.interact(() -> view.setGridVisible(false));
    final int hidden = pixel(robot, view, dot, dot);
    final boolean visible = view.isGridVisible();
    robot.interact(() -> {
      view.setGridVisible(true);
      view.zoomProperty().set(DiagramView.MIN_ZOOM);
    });
    final int dense = pixel(robot, view, dot, dot);
    robot.interact(() -> {
      view.zoomProperty().set(1);
      view.setDiagramStyle(new DiagramStyle(DiagramStyle.DEFAULT.font(), Rgb.WHITE, Rgb.WHITE, Rgb.BLACK,
                                            DiagramStyle.DEFAULT_JUMPS));
    });
    final int dark = pixel(robot, view, dot, dot);
    robot.interact(() -> {
      view.setGridSize(0);
      view.setGridSize(0);
    });
    final int none = pixel(robot, view, dot, dot);
    assertAll(
        () -> assertEquals(DiagramView.GRID_ON_LIGHT.argb(), light),
        () -> assertEquals(background, between),
        () -> assertEquals(background, hidden),
        () -> assertFalse(visible),
        () -> assertEquals(background, dense),
        () -> assertEquals(DiagramView.GRID_ON_DARK.argb(), dark),
        () -> assertEquals(Rgb.BLACK.argb(), none),
        () -> assertEquals(0, view.diagram().getGridSize()),
        () -> assertEquals(List.of("action.grid"), recorded));
  }

  /**
   * The preferences of the settings: a new class takes the colour chosen, a new generalization is not routed when the
   * automatic route is off, the dots of the grid take the colour chosen, and a link refused is explained by the
   * handler set.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Preferences: the colour of the new classes, the route of the generalizations, the grid, the refusals")
  void testPreferences(final FxRobot robot) {
    final Project project = twoClasses();
    final Entity a = project.getModel().getEntities().getFirst();
    final Entity b = project.getModel().getEntities().getLast();
    final InterfaceEntity i = place(project, project.getDiagrams().getFirst(),
                                    new InterfaceEntity(project.getModel().nextId(), "I"), LEFT, EMPTY);
    final DiagramView view = show(robot, project);
    final List<ModelException> refused = new ArrayList<>();
    final ViewPreferences preferences = new ViewPreferences(CHOSEN, Rgb.BLACK, 1, false);
    robot.interact(() -> {
      view.setPreferences(preferences);
      view.setOnRefused(refused::add);
      view.toolProperty().set(Tool.INHERITANCE);
    });
    drag(robot, view, center(view, b), center(view, a));
    robot.interact(() -> view.toolProperty().set(Tool.INHERITANCE));
    drag(robot, view, center(view, i), center(view, a));
    robot.interact(() -> view.toolProperty().set(Tool.CLASS));
    click(robot, view, new Point(EMPTY, TOP));
    robot.interact(view::commitEdit);
    final Entity created = project.getModel().getEntities().getLast();
    final Inheritance inheritance = project.getModel().elementsOf(Inheritance.class).getFirst();
    final int dot = view.diagram().getGridSize();
    assertAll(
        () -> assertSame(preferences, view.preferences()),
        () -> assertEquals(CHOSEN, view.diagram().node(created.getId()).orElseThrow().color()),
        () -> assertTrue(view.diagram().edge(inheritance.getId()).orElseThrow().points().isEmpty()),
        () -> assertEquals(1, refused.size()),
        () -> assertEquals(Rgb.BLACK.argb(), pixel(robot, view, dot, dot)),
        () -> assertThrows(NullPointerException.class, () -> view.setOnRefused(null)),
        () -> assertThrows(NullPointerException.class, () -> view.setPreferences(null)));
  }

}
