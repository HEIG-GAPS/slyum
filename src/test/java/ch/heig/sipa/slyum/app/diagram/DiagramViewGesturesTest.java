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
import ch.heig.sipa.slyum.model.uml.Property;
import ch.heig.sipa.slyum.model.uml.ParametersView;
import ch.heig.sipa.slyum.model.uml.Reception;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.Classifier;
import ch.heig.sipa.slyum.model.uml.ClassifierDisplay;
import ch.heig.sipa.slyum.model.uml.Generalization;
import ch.heig.sipa.slyum.model.uml.Interface;
import ch.heig.sipa.slyum.model.uml.Multi;
import ch.heig.sipa.slyum.model.uml.Multiplicity;
import ch.heig.sipa.slyum.model.uml.Type;
import ch.heig.sipa.slyum.model.uml.Element;
import ch.heig.sipa.slyum.model.uml.ValidationError;
import ch.heig.sipa.slyum.render.uml.ClassDiagramFigures;
import ch.heig.sipa.slyum.render.uml.DiagramStyle;
import ch.heig.sipa.slyum.render.uml.ClassifierFigure;
import ch.heig.sipa.slyum.render.uml.LabelPlaces;
import ch.heig.sipa.slyum.render.uml.LinkFigure;
import javafx.event.EventType;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.ContextMenuEvent;
import javafx.scene.input.DataFormat;
import javafx.scene.input.DragEvent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link DiagramView} that complete {@link DiagramViewTest}: the drag and drop from outside the diagram, the
 * mouse with other buttons or modifiers, the wheel, the links refused before reaching the model, the moves and the
 * routes, and the keyboard in the fields of edition. The mouse and the keys are events fired on the canvas, at points
 * of the diagram (zoom 100 %), except the drag and drop, made by the robot.
 */
@ExtendWith(ApplicationExtension.class)
final class DiagramViewGesturesTest {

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
  private static final double EMPTY = 600;
  /** A distance of a drag. */
  private static final double DRAG = 50;
  /** A distance of a move that is not on the grid. */
  private static final double OFF_GRID = 7;
  /** The size of the window. */
  private static final double WINDOW = 800;
  /** An identifier of no element of the model. */
  private static final int UNKNOWN_ID = 999;
  /** The number of points of a route with one bend. */
  private static final int ONE_BEND = 3;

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
  private static <E extends Classifier> E place(final Project project, final Diagram diagram, final E entity,
                                                final double x, final double y) {
    project.getModel().add(entity);
    diagram.putNode(entity.getId(), new NodeLayout(new Rectangle(x, y, WIDTH, 0), Rgb.WHITE,
                                                   ClassifierDisplay.DEFAULT));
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
    final UmlModel model = project.getModel();
    place(project, diagram, new UmlClass(model.nextId(), "A"), LEFT, TOP);
    place(project, diagram, new UmlClass(model.nextId(), "B"), RIGHT, TOP);
    return project;
  }

  /**
   * Creates the view of the first diagram of a project, not shown yet.
   *
   * @param project the project.
   *
   * @return the view.
   */
  private DiagramView create(final Project project) {
    FxTextMeasurer.loadBundledFont();
    shown = new DiagramView(project, project.getDiagrams().getFirst(), DiagramStyle.DEFAULT, new FxTextMeasurer(),
                            TEXTS::getString, recorded::add,
                            (initial, chosen) -> chosen.accept(Optional.of(Rgb.BLACK)));
    return shown;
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
      view.set(create(project));
      stage.setScene(new Scene(view.get(), WINDOW, WINDOW));
      stage.show();
    });
    return view.get();
  }

  /**
   * Fires a mouse event on the canvas.
   *
   * @param robot the TestFX robot.
   * @param view the view.
   * @param type the type.
   * @param point the point, in the canvas.
   * @param button the button.
   * @param clicks the number of clicks.
   * @param shortcut {@code true} if Shortcut is down (Control and Meta, whatever the system).
   */
  private static void mouse(final FxRobot robot, final DiagramView view, final EventType<MouseEvent> type,
                            final Point point, final MouseButton button, final int clicks, final boolean shortcut) {
    robot.interact(() -> view.canvas().fireEvent(new MouseEvent(
        type, point.x(), point.y(), point.x(), point.y(), button, clicks, false, shortcut, false, shortcut,
        button == MouseButton.PRIMARY, false, button == MouseButton.SECONDARY, false, false, false, null)));
  }

  /**
   * Clicks a point with the primary button (press and release).
   *
   * @param robot the TestFX robot.
   * @param view the view.
   * @param point the point.
   */
  private static void click(final FxRobot robot, final DiagramView view, final Point point) {
    mouse(robot, view, MouseEvent.MOUSE_PRESSED, point, MouseButton.PRIMARY, 1, false);
    mouse(robot, view, MouseEvent.MOUSE_RELEASED, point, MouseButton.PRIMARY, 1, false);
  }

  /**
   * Double-clicks a point with the primary button.
   *
   * @param robot the TestFX robot.
   * @param view the view.
   * @param point the point.
   */
  private static void doubleClick(final FxRobot robot, final DiagramView view, final Point point) {
    click(robot, view, point);
    mouse(robot, view, MouseEvent.MOUSE_CLICKED, point, MouseButton.PRIMARY, 2, false);
  }

  /**
   * Drags the mouse from a point to another with the primary button.
   *
   * @param robot the TestFX robot.
   * @param view the view.
   * @param from the point where the button is pressed.
   * @param to the point where it is released.
   */
  private static void drag(final FxRobot robot, final DiagramView view, final Point from, final Point to) {
    mouse(robot, view, MouseEvent.MOUSE_PRESSED, from, MouseButton.PRIMARY, 1, false);
    mouse(robot, view, MouseEvent.MOUSE_DRAGGED, from.middle(to), MouseButton.PRIMARY, 1, false);
    mouse(robot, view, MouseEvent.MOUSE_DRAGGED, to, MouseButton.PRIMARY, 1, false);
    mouse(robot, view, MouseEvent.MOUSE_RELEASED, to, MouseButton.PRIMARY, 1, false);
  }

  /**
   * Presses a key on a node.
   *
   * @param robot the TestFX robot.
   * @param target the node: the canvas or a field of edition.
   * @param code the key.
   * @param alt {@code true} if Alt is down.
   */
  private static void key(final FxRobot robot, final Node target, final KeyCode code, final boolean alt) {
    robot.interact(() -> target.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, alt,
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
  private static Point center(final DiagramView view, final Element entity) {
    return view.figures().entities().get(entity.getId()).bounds().center();
  }

  /**
   * Returns the centre of a line of a classifier.
   *
   * @param view the view.
   * @param entity the classifier.
   * @param index the index of the line ({@link ClassifierFigure#NAME}, a member).
   *
   * @return the centre of the line.
   */
  private static Point line(final DiagramView view, final Element entity, final int index) {
    return view.figures().entities().get(entity.getId()).lines().stream().filter(item -> item.index() == index)
               .findFirst().orElseThrow().bounds().center();
  }

  /**
   * Returns the fields of inline edition, children of the content of the view.
   *
   * @return the fields, in the order of their opening.
   */
  private List<TextInputControl> editors() {
    return ((Pane) shown.getContent()).getChildren().stream().filter(TextInputControl.class::isInstance)
                                      .map(TextInputControl.class::cast).toList();
  }

  /**
   * Returns the field of inline edition opened first.
   *
   * @return the field, or nothing if no edition is open.
   */
  private Optional<TextInputControl> editor() {
    return editors().stream().findFirst();
  }

  /**
   * Adds a note to a diagram, attached to elements by lines without bends.
   *
   * @param diagram the diagram.
   * @param bounds the bounds of the note.
   * @param elements the identifiers of the elements the note is attached to.
   */
  private static void note(final Diagram diagram, final Rectangle bounds, final int... elements) {
    final List<Note.Link> links = new ArrayList<>();
    for (final int element : elements) {
      links.add(new Note.Link(element, EdgeLayout.of(Rgb.BLACK)));
    }
    diagram.addNote(new Note(diagram.getNotes().size() + 1, "n", bounds, Rgb.WHITE, links));
  }

  /**
   * Adds the classes {@code C} to a project of two classes, with an n-ary association of the three classes whose
   * diamond is far from the classes.
   *
   * @param project the project of {@link #twoClasses}.
   *
   * @return the association.
   */
  private static Multi diamond(final Project project) {
    final Diagram diagram = project.getDiagrams().getFirst();
    final UmlModel model = project.getModel();
    final Classifier c = place(project, diagram, new UmlClass(model.nextId(), "C"), RIGHT, EMPTY);
    final Multi multi = new Multi(model.nextId(), List.of(model.getClassifiers().getFirst(),
                                                          model.getClassifiers().get(1), c));
    model.add(multi);
    diagram.putMulti(multi.getId(), new MultiLayout(new Rectangle(EMPTY, EMPTY, DRAG, DRAG), Rgb.BLACK, Map.of()));
    return multi;
  }

  // *******************************************************************************************************************
  // Drag and drop
  // *******************************************************************************************************************

  /**
   * Drags a content from a label of the window to the diagram, as the tree of the project does.
   *
   * @param robot the TestFX robot.
   * @param format the format of the content.
   * @param content the content.
   *
   * @return the transfer modes accepted by the canvas, at each drop on it: {@code null} for a drop refused.
   */
  private List<TransferMode> dragFromOutside(final FxRobot robot, final DataFormat format, final Object content) {
    final List<TransferMode> received = new ArrayList<>();
    final Label source = new Label("B");
    source.setMinSize(WIDTH, WIDTH);
    source.setOnDragDetected(event -> {
      final Dragboard dragboard = source.startDragAndDrop(TransferMode.COPY);
      dragboard.setContent(Map.of(format, content));
      event.consume();
    });
    final AtomicReference<DiagramView> view = new AtomicReference<>();
    robot.interact(() -> {
      view.set(create(twoClasses()));
      view.get().setPrefSize(WINDOW - WIDTH, WINDOW);
      view.get().canvas().addEventFilter(DragEvent.ANY, event -> {
        if (event.getEventType() == DragEvent.DRAG_DROPPED) {
          received.add(event.getAcceptedTransferMode());
        }
      });
      stage.setScene(new Scene(new HBox(source, view.get()), WINDOW, WINDOW));
      stage.show();
    });
    final Bounds canvas = view.get().canvas().localToScreen(view.get().canvas().getBoundsInLocal());
    robot.drag(source, MouseButton.PRIMARY).moveTo(new Point2D(canvas.getMinX() + EMPTY / 2,
                                                               canvas.getMinY() + EMPTY / 2)).drop();
    return received;
  }

  /**
   * An element of the model dragged from outside the diagram, as from the tree of the project, is accepted, so that
   * it is dropped on the diagram; another content is refused.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Drag and drop: the diagram accepts an element of the model and refuses any other content")
  void testDragAndDrop(final FxRobot robot) {
    final List<TransferMode> element = dragFromOutside(robot, DiagramView.ELEMENT, "1");
    final List<TransferMode> text = dragFromOutside(robot, DataFormat.PLAIN_TEXT, "B");
    assertAll(
        () -> assertEquals(List.of(TransferMode.COPY), element),
        () -> assertEquals(Collections.singletonList(null), text));
  }

  /**
   * An element that the diagram shows already is not added again when it is dropped: it is selected only.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Drag and drop: an element shown already is selected, not added again")
  void testDropShown(final FxRobot robot) {
    final Project project = twoClasses();
    final Classifier a = project.getModel().getClassifiers().getFirst();
    final DiagramView view = show(robot, project);
    final AtomicReference<Boolean> dropped = new AtomicReference<>();
    robot.interact(() -> dropped.set(view.drop(String.valueOf(a.getId()), new Point(EMPTY, EMPTY))));
    assertAll(
        () -> assertFalse(dropped.get()),
        () -> assertEquals(new Point(LEFT, TOP), view.diagram().node(a.getId()).orElseThrow().bounds().location()),
        () -> assertEquals(List.of(Selected.element(a.getId())), view.selection()),
        () -> assertEquals(List.of(), recorded));
  }

  // *******************************************************************************************************************
  // Mouse
  // *******************************************************************************************************************

  /**
   * A press of the secondary button selects nothing and starts no gesture: it is left to the context menu.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A press of another button than the primary one starts no gesture")
  void testSecondaryPress(final FxRobot robot) {
    final Project project = twoClasses();
    final Classifier a = project.getModel().getClassifiers().getFirst();
    final DiagramView view = show(robot, project);
    final Point from = center(view, a);
    mouse(robot, view, MouseEvent.MOUSE_PRESSED, from, MouseButton.SECONDARY, 1, false);
    mouse(robot, view, MouseEvent.MOUSE_DRAGGED, from.translate(DRAG, DRAG), MouseButton.SECONDARY, 1, false);
    mouse(robot, view, MouseEvent.MOUSE_RELEASED, from.translate(DRAG, DRAG), MouseButton.SECONDARY, 1, false);
    assertAll(
        () -> assertEquals(List.of(), view.selection()),
        () -> assertEquals(new Point(LEFT, TOP), view.diagram().node(a.getId()).orElseThrow().bounds().location()),
        () -> assertEquals(List.of(), recorded));
  }

  /**
   * Shortcut extends the selection by a click, as Shift does.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A click with Shortcut extends the selection, as with Shift")
  void testShortcutSelection(final FxRobot robot) {
    final Project project = twoClasses();
    final Classifier a = project.getModel().getClassifiers().getFirst();
    final Classifier b = project.getModel().getClassifiers().getLast();
    final DiagramView view = show(robot, project);
    click(robot, view, center(view, a));
    mouse(robot, view, MouseEvent.MOUSE_PRESSED, center(view, b), MouseButton.PRIMARY, 1, true);
    mouse(robot, view, MouseEvent.MOUSE_RELEASED, center(view, b), MouseButton.PRIMARY, 1, true);
    assertEquals(List.of(Selected.element(a.getId()), Selected.element(b.getId())), view.selection());
  }

  /**
   * The cursor of resizing is shown over a handle only with the cursor tool; a click that is not a double-click of the
   * primary button with the cursor opens no edition.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Only a double-click of the primary button with the cursor tool edits; the handles need the cursor")
  void testClicksAndMoves(final FxRobot robot) {
    final Project project = twoClasses();
    final Classifier a = project.getModel().getClassifiers().getFirst();
    final DiagramView view = show(robot, project);
    click(robot, view, center(view, a));
    final Rectangle bounds = view.figures().entities().get(a.getId()).bounds();
    final Point corner = new Point(bounds.maxX(), bounds.maxY());
    final Point name = line(view, a, ClassifierFigure.NAME);
    robot.interact(() -> view.toolProperty().set(Tool.CLASS));
    mouse(robot, view, MouseEvent.MOUSE_MOVED, corner, MouseButton.NONE, 0, false);
    final Cursor withTool = view.canvas().getCursor();
    mouse(robot, view, MouseEvent.MOUSE_CLICKED, name, MouseButton.PRIMARY, 2, false);
    final boolean editedWithTool = editor().isPresent();
    robot.interact(() -> view.toolProperty().set(Tool.CURSOR));
    mouse(robot, view, MouseEvent.MOUSE_CLICKED, name, MouseButton.SECONDARY, 2, false);
    mouse(robot, view, MouseEvent.MOUSE_CLICKED, name, MouseButton.PRIMARY, 1, false);
    assertAll(
        () -> assertEquals(Cursor.CROSSHAIR, withTool),
        () -> assertFalse(editedWithTool),
        () -> assertTrue(editor().isEmpty()),
        () -> assertEquals(List.of(), recorded));
  }

  /**
   * The wheel zooms only with Shortcut, in or out by its direction; a scroll without vertical move does nothing.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("DESIGN.md §7: Shortcut and the wheel zoom in; the wheel alone or without move does not zoom")
  void testWheel(final FxRobot robot) {
    final DiagramView view = show(robot, twoClasses());
    final List<Double> zooms = new ArrayList<>();
    for (final double[] scroll : new double[][] {{0, 1}, {1, 0}, {1, 1}}) {
      final boolean shortcut = scroll[0] > 0;
      robot.interact(() -> {
        view.fireEvent(new ScrollEvent(ScrollEvent.SCROLL, 0, 0, 0, 0, false, shortcut, false, shortcut, false, false,
                                       0, scroll[1], 0, scroll[1], ScrollEvent.HorizontalTextScrollUnits.NONE, 0,
                                       ScrollEvent.VerticalTextScrollUnits.NONE, 0, 0, null));
        zooms.add(view.zoomProperty().get());
      });
    }
    assertEquals(List.of(1.0, 1.0, DiagramView.ZOOM_STEP), zooms);
  }

  /**
   * A drawing without height, as a diamond of no height whose classes are not shown, is shown at 100 % by the zoom
   * that fits the drawing.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The zoom that fits a drawing without height is 100 %")
  void testZoomToFitFlat(final FxRobot robot) {
    final Project project = new Project("Flat");
    final Diagram diagram = project.addDiagram(new Diagram("Main"));
    final UmlModel model = project.getModel();
    final List<Classifier> ends = new ArrayList<>();
    for (final String name : List.of("A", "B", "C")) {
      final UmlClass entity = new UmlClass(model.nextId(), name);
      model.add(entity);
      ends.add(entity);
    }
    final Multi multi = new Multi(model.nextId(), ends);
    model.add(multi);
    diagram.putMulti(multi.getId(), new MultiLayout(new Rectangle(LEFT, TOP, WIDTH, 0), Rgb.BLACK, Map.of()));
    final DiagramView view = show(robot, project);
    robot.interact(() -> {
      view.zoomBy(DiagramView.ZOOM_STEP);
      view.zoomToFit();
    });
    assertAll(
        () -> assertEquals(0, view.figures().bounds().height()),
        () -> assertEquals(1, view.zoomProperty().get()));
  }

  /**
   * Without grid, a drag moves the selection by the exact distance of the pointer.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Without grid, a drag moves the selection exactly with the pointer")
  void testMoveWithoutGrid(final FxRobot robot) {
    final Project project = twoClasses();
    final Classifier a = project.getModel().getClassifiers().getFirst();
    final DiagramView view = show(robot, project);
    robot.interact(() -> view.setGridSize(0));
    final Point from = center(view, a);
    drag(robot, view, from, from.translate(OFF_GRID, OFF_GRID));
    assertAll(
        () -> assertEquals(new Point(LEFT + OFF_GRID, TOP + OFF_GRID),
                           view.diagram().node(a.getId()).orElseThrow().bounds().location()),
        () -> assertEquals(List.of("action.grid", "action.move"), recorded));
  }

  /**
   * A rubber band selects only what it holds entirely: neither the diamond nor the note outside it.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A rubber band leaves out the diamonds and the notes it does not hold")
  void testRubberBandOutside(final FxRobot robot) {
    final Project project = twoClasses();
    final Classifier a = project.getModel().getClassifiers().getFirst();
    diamond(project);
    note(project.getDiagrams().getFirst(), new Rectangle(LEFT, EMPTY, WIDTH, DRAG));
    final DiagramView view = show(robot, project);
    final Rectangle bounds = view.figures().entities().get(a.getId()).bounds();
    drag(robot, view, new Point(1, 1), new Point(bounds.maxX() + 1, bounds.maxY() + 1));
    assertEquals(List.of(Selected.element(a.getId())), view.selection());
  }

  /**
   * A resizing whose selection is cleared during the drag, as by an undo, changes nothing.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A resizing whose selection is cleared during the drag changes nothing")
  void testResizeCleared(final FxRobot robot) {
    final Project project = twoClasses();
    final Classifier a = project.getModel().getClassifiers().getFirst();
    final DiagramView view = show(robot, project);
    click(robot, view, center(view, a));
    final Rectangle bounds = view.figures().entities().get(a.getId()).bounds();
    final Point corner = new Point(bounds.maxX(), bounds.maxY());
    mouse(robot, view, MouseEvent.MOUSE_PRESSED, corner, MouseButton.PRIMARY, 1, false);
    robot.interact(() -> view.show(project, project.getDiagrams().getFirst()));
    mouse(robot, view, MouseEvent.MOUSE_DRAGGED, corner.translate(DRAG, DRAG), MouseButton.PRIMARY, 1, false);
    assertAll(
        () -> assertEquals(List.of(), view.selection()),
        () -> assertEquals(WIDTH, view.diagram().node(a.getId()).orElseThrow().bounds().width()));
  }

  // *******************************************************************************************************************
  // Links
  // *******************************************************************************************************************

  /**
   * A relation needs a classifier at both ends: drawn from a note, or to a diamond, it is not created, nor is an
   * association class from a note to a diamond; a note is attached to an element, never to another note.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A relation or an association class needs two classifiers; a note is never linked to a note")
  void testLinksRefused(final FxRobot robot) {
    final Project project = twoClasses();
    final Diagram diagram = project.getDiagrams().getFirst();
    final Classifier a = project.getModel().getClassifiers().getFirst();
    final Multi multi = diamond(project);
    note(diagram, new Rectangle(LEFT, EMPTY, WIDTH, DRAG));
    note(diagram, new Rectangle(LEFT, EMPTY + DRAG + DRAG, WIDTH, DRAG));
    final DiagramView view = show(robot, project);
    final Point first = view.figures().notes().getFirst().bounds().center();
    final Point second = view.figures().notes().getLast().bounds().center();
    final Point diamond = view.figures().diamonds().get(multi.getId()).center();
    robot.interact(() -> view.toolProperty().set(Tool.ASSOCIATION));
    drag(robot, view, first, center(view, a));
    robot.interact(() -> view.toolProperty().set(Tool.ASSOCIATION));
    drag(robot, view, center(view, a), diamond);
    robot.interact(() -> view.toolProperty().set(Tool.ASSOCIATION_CLASS));
    drag(robot, view, first, diamond);
    robot.interact(() -> view.toolProperty().set(Tool.NOTE_LINK));
    drag(robot, view, first, second);
    assertAll(
        () -> assertEquals(List.of(multi), project.getModel().getRelationships()),
        () -> assertTrue(diagram.getNotes().stream().allMatch(note -> note.links().isEmpty())),
        () -> assertEquals(Tool.CURSOR, view.toolProperty().get()),
        () -> assertEquals(List.of(), recorded));
  }

  /**
   * An association class of a reflexive association, drawn by two clicks on the same class, is placed under the
   * point of the second click.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The association class of a reflexive association is placed under the second click")
  void testReflexiveAssociationClass(final FxRobot robot) {
    final Project project = twoClasses();
    final Classifier a = project.getModel().getClassifiers().getFirst();
    final DiagramView view = show(robot, project);
    final Point point = center(view, a);
    robot.interact(() -> view.toolProperty().set(Tool.ASSOCIATION_CLASS));
    click(robot, view, point);
    click(robot, view, point);
    final AssociationClass created = assertInstanceOf(AssociationClass.class,
                                                      project.getModel().getClassifiers().getLast());
    final Rectangle bounds = view.diagram().node(created.getId()).orElseThrow().bounds();
    assertAll(
        () -> assertEquals(a, created.getAssociation().getSource()),
        () -> assertEquals(a, created.getAssociation().getTarget()),
        () -> assertEquals(point.x(), bounds.center().x(), 1),
        () -> assertTrue(bounds.y() > point.y()),
        () -> assertEquals(List.of("action.add.association_class"), recorded));
  }

  // *******************************************************************************************************************
  // Moves and routes
  // *******************************************************************************************************************

  /**
   * An association class moved by the keyboard drags the end of its dashed line; the line, selected with it, does
   * not move by itself.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Moving an association class moves the end of its line, which does not move by itself")
  void testMoveAssociationClass(final FxRobot robot) {
    final Project project = twoClasses();
    final Diagram diagram = project.getDiagrams().getFirst();
    final UmlModel model = project.getModel();
    final AssociationClass c = place(project, diagram, new AssociationClass(
        model.nextId(), "C", model.getClassifiers().getFirst(), model.getClassifiers().getLast()), RIGHT, EMPTY);
    diagram.putEdge(c.getId(), EdgeLayout.of(Rgb.BLACK));
    final List<Point> route = List.of(new Point(RIGHT, TOP + DRAG), new Point(RIGHT, EMPTY));
    final int line = Diagram.classLineKey(c.getId());
    diagram.putEdge(line, EdgeLayout.of(Rgb.BLACK).withPoints(route));
    final DiagramView view = show(robot, project);
    robot.interact(() -> view.selection().setAll(Selected.line(line), Selected.element(c.getId())));
    key(robot, view.canvas(), KeyCode.RIGHT, false);
    final double step = diagram.getGridSize();
    assertAll(
        () -> assertEquals(new Point(RIGHT + step, EMPTY), diagram.node(c.getId()).orElseThrow().bounds().location()),
        () -> assertEquals(List.of(route.getFirst(), route.getLast().translate(step, 0)),
                           diagram.edge(line).orElseThrow().points()),
        () -> assertEquals(List.of("action.move"), recorded));
  }

  /**
   * A role of the association of an association class is edited in place, as the role of an association.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Association class: a role of its association is edited in place")
  void testAssociationClassRole(final FxRobot robot) {
    final Project project = twoClasses();
    final Diagram diagram = project.getDiagrams().getFirst();
    final UmlModel model = project.getModel();
    final AssociationClass c = place(project, diagram, new AssociationClass(
        model.nextId(), "C", model.getClassifiers().getFirst(), model.getClassifiers().getLast()), RIGHT, EMPTY);
    c.getAssociation().getFirst().setName("buyer");
    diagram.putEdge(c.getId(), EdgeLayout.of(Rgb.BLACK));
    final DiagramView view = show(robot, project);
    final LinkFigure.Label role = view.figures().links().get(c.getId()).labels().stream()
                                      .filter(label -> label.kind() == LinkFigure.LabelKind.ROLE).findFirst()
                                      .orElseThrow();
    doubleClick(robot, view, role.bounds().center());
    final TextInputControl field = editor().orElseThrow();
    robot.interact(() -> {
      field.setText("seller");
      field.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ENTER, false, false, false, false));
    });
    assertAll(
        () -> assertEquals("seller", c.getAssociation().getFirst().getName()),
        () -> assertEquals(List.of("action.edit.role"), recorded));
  }

  /**
   * The line of the association of an association class is shaped as the line of an association: a drag of its
   * segment moves the segment, its class staying in place; the context menu of its class offers no bend.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Association class: the line of its association is shaped by a drag, its class staying in place")
  void testAssociationClassLineBent(final FxRobot robot) {
    final Project project = twoClasses();
    final Diagram diagram = project.getDiagrams().getFirst();
    final UmlModel model = project.getModel();
    final AssociationClass c = place(project, diagram, new AssociationClass(
        model.nextId(), "C", model.getClassifiers().getFirst(), model.getClassifiers().getLast()), RIGHT, EMPTY);
    diagram.putEdge(c.getId(), EdgeLayout.of(Rgb.BLACK));
    final DiagramView view = show(robot, project);
    final Rectangle box = diagram.node(c.getId()).orElseThrow().bounds();
    final Point middle = LinkFigure.middle(view.figures().links().get(c.getId()).points());
    drag(robot, view, middle, middle.translate(0, DRAG));
    final List<Point> route = diagram.edge(c.getId()).orElseThrow().points();
    final Point inBox = view.figures().entities().get(c.getId()).bounds().center();
    robot.interact(() -> view.canvas().fireEvent(new ContextMenuEvent(ContextMenuEvent.CONTEXT_MENU_REQUESTED,
                                                                      inBox.x(), inBox.y(), inBox.x(), inBox.y(),
                                                                      false, null)));
    final List<String> items = Window.getWindows().stream().filter(ContextMenu.class::isInstance)
        .map(ContextMenu.class::cast).filter(Window::isShowing).findFirst().orElseThrow().getItems().stream()
        .map(MenuItem::getText).filter(Objects::nonNull).toList();
    assertAll(
        () -> assertTrue(route.stream().allMatch(point -> point.y() > middle.y()), "the segment is moved"),
        () -> assertFalse(route.isEmpty()),
        () -> assertEquals(box, diagram.node(c.getId()).orElseThrow().bounds()),
        () -> assertFalse(items.contains(TEXTS.getString("menu.bend.add"))));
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
    drag(robot, view, center(view, project.getModel().getClassifiers().getFirst()),
         center(view, project.getModel().getClassifiers().get(1)));
    final int id = project.getModel().getClassifiers().getLast().getId();
    final List<Point> line = view.figures().links().get(id).points();
    final int dashed = Diagram.classLineKey(id);
    final Point start = view.figures().links().get(dashed).points().getFirst();
    click(robot, view, LinkFigure.middle(view.figures().links().get(dashed).points()));
    drag(robot, view, start, start.translate(-DRAG, 0));
    final Point slid = view.figures().links().get(dashed).points().getFirst();
    assertAll(
        () -> assertTrue(slid.x() < start.x() - DRAG / 2, "slid along the association, on the grid"),
        () -> assertEquals(0, LinkFigure.closest(slid, line.getFirst(), line.getLast()).distance(slid)),
        () -> assertTrue(recorded.contains("action.bend")));
  }

  /**
   * The bend removed is the one closest to the point, whatever its position in the route; an element without route
   * keeps none.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The bend closest to the point is removed; an element without route is left alone")
  void testRemoveClosestBend(final FxRobot robot) {
    final Project project = twoClasses();
    final Diagram diagram = project.getDiagrams().getFirst();
    final UmlModel model = project.getModel();
    final Classifier a = model.getClassifiers().getFirst();
    final Binary association = new Binary(model.nextId(), AggregationKind.NONE, a, model.getClassifiers().getLast());
    model.add(association);
    final Point near = new Point(RIGHT - DRAG, EMPTY);
    final List<Point> route = List.of(new Point(LEFT + WIDTH, TOP), new Point(LEFT + WIDTH + DRAG, EMPTY), near,
                                      new Point(RIGHT, TOP));
    diagram.putEdge(association.getId(), EdgeLayout.of(Rgb.BLACK).withPoints(route));
    final DiagramView view = show(robot, project);
    robot.interact(() -> {
      view.removeBend(Selected.element(a.getId()), near);
      view.removeBend(Selected.element(association.getId()), near);
    });
    assertAll(
        () -> assertEquals(List.of(route.get(0), route.get(1), route.get(ONE_BEND)),
                           diagram.edge(association.getId()).orElseThrow().points()),
        () -> assertEquals(List.of("action.bend.remove"), recorded));
  }

  /**
   * Returns a project with a binary association between its two classes, whose roles have a name and a multiplicity.
   *
   * @param project the project of two classes.
   * @param edge the layout of the association.
   *
   * @return the association, shown in the diagram with the layout.
   */
  private static Binary association(final Project project, final EdgeLayout edge) {
    final UmlModel model = project.getModel();
    final Binary association = new Binary(model.nextId(), AggregationKind.NONE, model.getClassifiers().getFirst(),
                                          model.getClassifiers().getLast());
    model.add(association);
    association.getFirst().setName("owner");
    association.getSecond().setName("items");
    association.getSecond().setMultiplicity(Multiplicity.ZERO_OR_MORE);
    project.getDiagrams().getFirst().putEdge(association.getId(), edge);
    return association;
  }

  /**
   * As Slyum 5.x, a drag on a link that is not selected selects it and moves its segment, by steps of the grid; the
   * labels placed by the user follow it, those of an end as that end (issue 126 of GitLab); a drag on a label moves the
   * label, not the segment.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A drag on a link selects it and moves its segment; the labels placed follow their end")
  void testMoveSegment(final FxRobot robot) {
    final Project project = twoClasses();
    final Binary association = association(project, EdgeLayout.of(Rgb.BLACK));
    final DiagramView view = show(robot, project);
    final List<Point> before = view.figures().links().get(association.getId()).points();
    final Rectangle role = new Rectangle(before.getFirst().x() + OFF_GRID, before.getFirst().y() - DRAG, DRAG,
                                         OFF_GRID + OFF_GRID);
    robot.interact(() -> {
      final Diagram diagram = view.diagram();
      diagram.putEdge(association.getId(), diagram.edge(association.getId()).orElseThrow()
                                                  .withLabels(null, List.of(role), List.of()));
      view.refresh();
    });
    final Point middle = LinkFigure.middle(before);
    final double step = 2.0 * Diagram.DEFAULT_GRID;
    drag(robot, view, middle, middle.translate(0, step));
    final List<Point> after = view.figures().links().get(association.getId()).points();
    final EdgeLayout edge = view.diagram().edge(association.getId()).orElseThrow();
    final LinkFigure.Label label = view.figures().links().get(association.getId()).labels().stream()
                                       .filter(item -> item.kind() == LinkFigure.LabelKind.MULTIPLICITY)
                                       .findFirst().orElseThrow();
    final Point labelAt = label.bounds().center();
    drag(robot, view, labelAt, labelAt.translate(DRAG, 0));
    assertAll(
        () -> assertEquals(List.of(Selected.element(association.getId())), view.selection()),
        () -> assertEquals(List.of(before.getFirst().translate(0, step), before.getLast().translate(0, step)), after),
        () -> assertEquals(role.translate(0, step), edge.roles().getFirst()),
        () -> assertEquals(after, view.figures().links().get(association.getId()).points()),
        () -> assertEquals(List.of("action.bend", "action.label"), recorded));
  }

  /**
   * After a route was moved, a label of the link that crosses its line or hides behind an element is moved to the
   * closest free place (issue 126 of GitLab); a press on a diamond, on a classifier or on a label moves no segment.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("After a route moved, its labels neither cross its line nor hide behind an element")
  void testFreedLabels(final FxRobot robot) {
    final Project project = twoClasses();
    final Binary association = association(project, EdgeLayout.of(Rgb.BLACK));
    final Multi multi = diamond(project);
    final DiagramView view = show(robot, project);
    final List<Point> before = view.figures().links().get(association.getId()).points();
    final Point middle = LinkFigure.middle(before);
    final Classifier a = project.getModel().getClassifiers().getFirst();
    final Rectangle crossing = new Rectangle(middle.x(), middle.y() - OFF_GRID, DRAG, OFF_GRID + OFF_GRID);
    final Rectangle hidden = view.figures().entities().get(a.getId()).bounds().translate(OFF_GRID, OFF_GRID)
                                 .resize(new ch.heig.sipa.slyum.geometry.Dimension(DRAG, OFF_GRID + OFF_GRID));
    robot.interact(() -> {
      final Diagram diagram = view.diagram();
      diagram.putEdge(association.getId(), diagram.edge(association.getId()).orElseThrow()
                                                  .withLabels(crossing, List.of(hidden), List.of()));
      view.refresh();
    });
    drag(robot, view, middle, middle.translate(0, DRAG / 2));
    final LinkFigure link = view.figures().links().get(association.getId());
    final List<Rectangle> obstacles = new ArrayList<>(view.figures().entities().values().stream()
                                                          .map(ClassifierFigure::bounds).toList());
    final boolean diamondSegment = new LineDrags(view).startSegment(middle, new ClassDiagramFigures.MultiHit(
        multi.getId()));
    final boolean entitySegment = new LineDrags(view).startSegment(middle, new ClassDiagramFigures.EntityHit(
        a.getId(), Optional.empty()));
    final boolean labelSegment = new LineDrags(view).startSegment(middle, new ClassDiagramFigures.LinkHit(
        association.getId(), Optional.of(link.labels().getFirst())));
    assertAll(
        () -> assertTrue(link.labels().stream().allMatch(
            label -> LabelPlaces.isFree(label.bounds(), link.points(), obstacles))),
        () -> assertEquals(List.of("action.bend"), recorded),
        () -> assertFalse(diamondSegment),
        () -> assertFalse(entitySegment),
        () -> assertFalse(labelSegment));
  }

  /**
   * As Slyum 5.x, a selected link shows the boxes of its labels, the empty ones included (issue 126 of GitLab): a
   * double-click on the empty box of a role edits it in place; without selection, the empty boxes are neither drawn nor
   * found, and a note selected first does not hide them.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A selected link shows the boxes of its labels, an empty role is edited in its box by a double-click")
  void testLabelBoxes(final FxRobot robot) {
    final Project project = twoClasses();
    final UmlModel model = project.getModel();
    final Binary association = new Binary(model.nextId(), AggregationKind.NONE, model.getClassifiers().getFirst(),
                                          model.getClassifiers().getLast());
    model.add(association);
    final Diagram diagram = project.getDiagrams().getFirst();
    diagram.putEdge(association.getId(), EdgeLayout.of(Rgb.BLACK));
    note(diagram, new Rectangle(LEFT, EMPTY, WIDTH, DRAG));
    final DiagramView view = show(robot, project);
    final LinkFigure link = view.figures().links().get(association.getId());
    final Point slot = link.slots().stream().filter(label -> label.kind() == LinkFigure.LabelKind.ROLE)
                           .findFirst().orElseThrow().bounds().center();
    final int x = (int) Math.round(slot.x());
    final int y = (int) Math.round(slot.y());
    final AtomicReference<Integer> before = new AtomicReference<>();
    robot.interact(() -> before.set(view.canvas().snapshot(null, null).getPixelReader().getArgb(x, y)));
    doubleClick(robot, view, slot);
    final boolean editedUnselected = editor().isPresent();
    robot.interact(() -> view.selection().setAll(Selected.note(0), Selected.element(association.getId())));
    final AtomicReference<Integer> after = new AtomicReference<>();
    robot.interact(() -> after.set(view.canvas().snapshot(null, null).getPixelReader().getArgb(x, y)));
    mouse(robot, view, MouseEvent.MOUSE_CLICKED, slot, MouseButton.PRIMARY, 2, false);
    final TextInputControl field = editor().orElseThrow();
    robot.interact(() -> field.setText("owner"));
    key(robot, field, KeyCode.ENTER, false);
    assertAll(
        () -> assertFalse(editedUnselected),
        () -> assertTrue(link.labels().stream().noneMatch(label -> label.text().isEmpty())),
        () -> assertNotEquals(before.get(), after.get(), "box drawn"),
        () -> assertEquals("owner", association.getFirst().getName()),
        () -> assertTrue(editor().isEmpty()),
        () -> assertEquals(List.of("action.edit.role"), recorded));
  }

  /**
   * The selection of a note is dropped when the note no longer exists.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The selection of a removed note is dropped")
  void testRemovedNote(final FxRobot robot) {
    final Project project = twoClasses();
    note(project.getDiagrams().getFirst(), new Rectangle(LEFT, EMPTY, WIDTH, DRAG));
    final DiagramView view = show(robot, project);
    robot.interact(() -> {
      view.selection().setAll(Selected.note(0));
      view.diagram().removeNote(0);
      view.refresh();
    });
    assertEquals(List.of(), view.selection());
  }

  // *******************************************************************************************************************
  // Edition and keyboard
  // *******************************************************************************************************************

  /**
   * A member is added only to a classifier of the model.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A member is added only to a classifier of the model")
  void testAddMemberUnknown(final FxRobot robot) {
    final DiagramView view = show(robot, twoClasses());
    robot.interact(() -> view.addMember(UNKNOWN_ID, "attribute"));
    assertAll(
        () -> assertTrue(editor().isEmpty()),
        () -> assertEquals(List.of(), recorded));
  }

  /**
   * A double-click on the background or on the line of a note opens no edition.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The background and the line of a note have no text to edit")
  void testNothingToEdit(final FxRobot robot) {
    final Project project = twoClasses();
    final Classifier a = project.getModel().getClassifiers().getFirst();
    note(project.getDiagrams().getFirst(), new Rectangle(RIGHT, EMPTY, WIDTH, DRAG), a.getId());
    final DiagramView view = show(robot, project);
    final List<Point> line = view.figures().noteLines().values().iterator().next().points();
    doubleClick(robot, view, new Point(EMPTY, TOP));
    final boolean background = editor().isPresent();
    doubleClick(robot, view, LinkFigure.middle(line));
    assertAll(
        () -> assertFalse(background),
        () -> assertTrue(editor().isEmpty()));
  }

  /**
   * In a note, Enter starts a new line and the other keys type; only Shortcut+Enter applies the text. In a field of
   * one line, a letter types.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Enter does not close the edition of a note; a letter never closes an edition")
  void testEditorKeys(final FxRobot robot) {
    final Project project = twoClasses();
    final Classifier a = project.getModel().getClassifiers().getFirst();
    note(project.getDiagrams().getFirst(), new Rectangle(LEFT, EMPTY, WIDTH, DRAG));
    final DiagramView view = show(robot, project);
    robot.interact(() -> view.selection().setAll(Selected.note(0)));
    key(robot, view.canvas(), KeyCode.F2, false);
    final TextInputControl area = editor().orElseThrow();
    key(robot, area, KeyCode.ENTER, false);
    key(robot, area, KeyCode.A, false);
    final boolean areaOpen = editor().isPresent();
    key(robot, area, KeyCode.ESCAPE, false);
    doubleClick(robot, view, line(view, a, ClassifierFigure.NAME));
    final TextInputControl field = editor().orElseThrow();
    key(robot, field, KeyCode.A, false);
    assertAll(
        () -> assertInstanceOf(TextArea.class, area),
        () -> assertTrue(areaOpen),
        () -> assertInstanceOf(TextField.class, field),
        () -> assertEquals(List.of(field), editors()),
        () -> assertEquals(List.of(), recorded));
  }

  /**
   * A field whose text was rejected stays open when another element is edited; Escape in it, once the other edition
   * is closed, changes nothing.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Escape in a rejected field left open, once no edition is open, changes nothing")
  void testEscapeWithoutEdition(final FxRobot robot) {
    final Project project = twoClasses();
    final UmlClass a = (UmlClass) project.getModel().getClassifiers().getFirst();
    final UmlClass b = (UmlClass) project.getModel().getClassifiers().getLast();
    a.addAttribute(new Property("size", new Type("int")));
    b.addAttribute(new Property("count", new Type("int")));
    final DiagramView view = show(robot, project);
    doubleClick(robot, view, line(view, a, 0));
    final TextInputControl rejected = editor().orElseThrow();
    robot.interact(() -> rejected.setText("+ : int"));
    key(robot, rejected, KeyCode.ENTER, false);
    doubleClick(robot, view, line(view, b, 0));
    final TextInputControl other = editors().getLast();
    key(robot, other, KeyCode.ESCAPE, false);
    key(robot, rejected, KeyCode.ESCAPE, false);
    assertAll(
        () -> assertTrue(rejected.getStyleClass().contains("error")),
        () -> assertFalse(editors().contains(other)),
        () -> assertEquals("size", a.getAttributes().getFirst().getName()),
        () -> assertEquals("count", b.getAttributes().getFirst().getName()),
        () -> assertEquals(List.of(), recorded));
  }

  /**
   * A reception is edited in the diagram as an operation, without its keyword (§10.3.4).
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Reception: a reception is edited in the diagram, visibility name (parameters)")
  void testEditReception(final FxRobot robot) {
    final Project project = twoClasses();
    final UmlClass a = (UmlClass) project.getModel().getClassifiers().getFirst();
    final Reception ring = new Reception("Ring");
    a.addReception(ring);
    final DiagramView view = show(robot, project);
    doubleClick(robot, view, line(view, a, 0));
    final TextInputControl field = editor().orElseThrow();
    final String edited = field.getText();
    robot.interact(() -> field.setText("# Fire (level : int)"));
    key(robot, field, KeyCode.ENTER, false);
    assertAll(
        () -> assertEquals("+ Ring ()", edited),
        () -> assertEquals("«signal» # Fire (level : int)", ring.toText(ParametersView.DEFAULT)),
        () -> assertEquals(List.of("action.edit.reception"), recorded));
  }

  /**
   * The letters with Alt or Shortcut are left to the menus: they choose no tool.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("DESIGN.md §10: a letter with Alt or Shortcut chooses no tool")
  void testModifiedLetter(final FxRobot robot) {
    final DiagramView view = show(robot, twoClasses());
    key(robot, view.canvas(), Tool.CLASS.key(), true);
    final Tool withAlt = view.toolProperty().get();
    robot.interact(() -> view.canvas().fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", Tool.CLASS.key(), false,
                                                              true, false, true)));
    assertAll(
        () -> assertEquals(Tool.CURSOR, withAlt),
        () -> assertEquals(Tool.CURSOR, view.toolProperty().get()));
  }

  /**
   * A class dragged to an association with the tool of the association classes becomes its association class, the
   * association leaving the model: the line of the association becomes the line of the association class, and its
   * dashed line is added only to the diagrams that show the ends of the association.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Association class: the line of an attached class is added only where the association is shown too")
  void testAttachElsewhere(final FxRobot robot) {
    final Project project = twoClasses();
    final Diagram diagram = project.getDiagrams().getFirst();
    final UmlModel model = project.getModel();
    final Binary association = new Binary(model.nextId(), AggregationKind.NONE, model.getClassifiers().getFirst(),
                                          model.getClassifiers().getLast());
    model.add(association);
    diagram.putEdge(association.getId(), EdgeLayout.of(Rgb.BLACK));
    final UmlClass c = place(project, diagram, new UmlClass(model.nextId(), "C"), RIGHT, EMPTY);
    final Diagram alone = project.addDiagram(new Diagram("Alone"));
    alone.putNode(c.getId(), new NodeLayout(new Rectangle(LEFT, TOP, WIDTH, 0), Rgb.WHITE, ClassifierDisplay.DEFAULT));
    final Diagram empty = project.addDiagram(new Diagram("Empty"));
    final DiagramView view = show(robot, project);
    final Point middle = LinkFigure.middle(view.figures().links().get(association.getId()).points());
    robot.interact(() -> view.toolProperty().set(Tool.ASSOCIATION_CLASS));
    drag(robot, view, center(view, c), middle);
    assertAll(
        () -> assertInstanceOf(AssociationClass.class, model.find(c.getId()).orElseThrow()),
        () -> assertFalse(model.contains(association)),
        () -> assertTrue(diagram.edge(association.getId()).isEmpty()),
        () -> assertTrue(diagram.edge(c.getId()).isPresent()),
        () -> assertTrue(diagram.edge(Diagram.classLineKey(c.getId())).isPresent()),
        () -> assertTrue(alone.getEdges().isEmpty()),
        () -> assertTrue(empty.getEdges().isEmpty()),
        () -> assertEquals(List.of("action.attach"), recorded));
  }

  /**
   * F2 opens the edition of the text of a selected note and of the name of a selected interface, under its
   * stereotype; a selected relation has no edition from the keyboard.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("F2 edits a note and the name of an interface; a relation has no edition from the keyboard")
  void testF2(final FxRobot robot) {
    final Project project = twoClasses();
    final Diagram diagram = project.getDiagrams().getFirst();
    final UmlModel model = project.getModel();
    final Interface i = place(project, diagram, new Interface(model.nextId(), "I"), LEFT, EMPTY);
    final Binary association = new Binary(model.nextId(), AggregationKind.NONE, model.getClassifiers().getFirst(),
                                          model.getClassifiers().get(1));
    model.add(association);
    diagram.putEdge(association.getId(), EdgeLayout.of(Rgb.BLACK));
    note(diagram, new Rectangle(RIGHT, EMPTY, WIDTH, DRAG));
    final DiagramView view = show(robot, project);
    final List<Optional<TextInputControl>> opened = new ArrayList<>();
    for (final Selected selected : List.of(Selected.note(0), Selected.element(association.getId()),
                                           Selected.element(i.getId()))) {
      robot.interact(() -> view.selection().setAll(selected));
      key(robot, view.canvas(), KeyCode.F2, false);
      opened.add(editor());
      editor().ifPresent(field -> key(robot, field, KeyCode.ESCAPE, false));
    }
    assertAll(
        () -> assertInstanceOf(TextArea.class, opened.get(0).orElseThrow()),
        () -> assertTrue(opened.get(1).isEmpty()),
        () -> assertEquals("I", opened.get(2).orElseThrow().getText()));
  }

  /**
   * A selection of several elements with an association class, by Select All or by a rubber band, moves every
   * classifier by the same offset: the line of the association class, identified as its class, does not select the
   * class a second time.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("An association class selected with other elements moves with them, by the same offset")
  void testMoveWithAssociationClass(final FxRobot robot) {
    final Project project = twoClasses();
    final DiagramView view = show(robot, project);
    robot.interact(() -> view.toolProperty().set(Tool.ASSOCIATION_CLASS));
    drag(robot, view, center(view, project.getModel().getClassifiers().getFirst()),
         center(view, project.getModel().getClassifiers().get(1)));
    robot.interact(() -> view.toolProperty().set(Tool.CURSOR));
    final Diagram diagram = view.diagram();
    final List<Integer> ids = project.getModel().getClassifiers().stream().map(Element::getId).toList();
    final List<Point> before = ids.stream().map(id -> diagram.node(id).orElseThrow().bounds().location()).toList();
    robot.interact(() -> {
      view.selectAll();
      view.moveSelection(DRAG, 0);
    });
    final List<Point> all = ids.stream().map(id -> diagram.node(id).orElseThrow().bounds().location()).toList();
    final List<Selected> selected = List.copyOf(view.selection());
    robot.interact(view.selection()::clear);
    drag(robot, view, new Point(1, 1), new Point(WINDOW - 1, WINDOW - 1));
    robot.interact(() -> view.moveSelection(DRAG, 0));
    final List<Point> band = ids.stream().map(id -> diagram.node(id).orElseThrow().bounds().location()).toList();
    assertAll(
        () -> assertEquals(selected.size(), Set.copyOf(selected).size(), "no element selected twice"),
        () -> assertEquals(before.stream().map(point -> point.translate(DRAG, 0)).toList(), all),
        () -> assertEquals(all.stream().map(point -> point.translate(DRAG, 0)).toList(), band));
  }

  /**
   * After Select All, the dashed line of an association class, with a route of its own, moves as a whole with the
   * association, horizontally as vertically: its end on the association follows the association, it is not projected
   * again from its old place on the association moved along its own direction.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The line of an association class moves with its association in every direction")
  void testMoveAssociationClassLine(final FxRobot robot) {
    final Project project = twoClasses();
    final DiagramView view = show(robot, project);
    robot.interact(() -> view.toolProperty().set(Tool.ASSOCIATION_CLASS));
    drag(robot, view, center(view, project.getModel().getClassifiers().getFirst()),
         center(view, project.getModel().getClassifiers().get(1)));
    robot.interact(() -> view.toolProperty().set(Tool.CURSOR));
    final int id = Diagram.classLineKey(project.getModel().getClassifiers().getLast().getId());
    final List<Point> before = view.figures().links().get(id).points();
    robot.interact(() -> {
      view.diagram().putEdge(id, view.diagram().edge(id).orElseThrow().withPoints(before));
      view.selectAll();
      view.moveSelection(DRAG, 0);
    });
    final List<Point> horizontal = view.figures().links().get(id).points();
    robot.interact(() -> view.moveSelection(0, DRAG));
    final List<Point> vertical = view.figures().links().get(id).points();
    assertAll(
        () -> assertEquals(before.stream().map(point -> point.translate(DRAG, 0)).toList(), horizontal),
        () -> assertEquals(horizontal.stream().map(point -> point.translate(0, DRAG)).toList(), vertical));
  }

  /**
   * An element placed off the grid, as by an older version, comes onto the grid at its first move: its corner follows
   * the pointer, snapped to the grid; a small move does not move it.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Grid: an element moved off the grid comes onto the grid, a small move keeps it in place")
  void testMoveOntoGrid(final FxRobot robot) {
    final Project project = twoClasses();
    final Classifier a = project.getModel().getClassifiers().getFirst();
    final Diagram diagram = project.getDiagrams().getFirst();
    diagram.putNode(a.getId(), diagram.node(a.getId()).orElseThrow().withBounds(
        diagram.node(a.getId()).orElseThrow().bounds().translate(OFF_GRID, OFF_GRID)));
    final DiagramView view = show(robot, project);
    final Point from = center(view, a);
    drag(robot, view, from, from.translate(DRAG, 1));
    final Point moved = view.diagram().node(a.getId()).orElseThrow().bounds().location();
    final Point again = center(view, a);
    drag(robot, view, again, again.translate(1, 1));
    assertAll(
        () -> assertEquals(new Point(LEFT + DRAG + Diagram.DEFAULT_GRID, TOP + Diagram.DEFAULT_GRID), moved),
        () -> assertEquals(moved, view.diagram().node(a.getId()).orElseThrow().bounds().location()));
  }

  /**
   * An element dragged above and left of the origin of the diagram stops at the origin, where the scroll bars reach
   * it; the keyboard does not take it further either.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Origin: an element cannot be moved above nor left of the origin of the diagram")
  void testMoveBeyondOrigin(final FxRobot robot) {
    final Project project = twoClasses();
    final Classifier a = project.getModel().getClassifiers().getFirst();
    final DiagramView view = show(robot, project);
    final Point from = center(view, a);
    drag(robot, view, from, from.translate(-RIGHT, -RIGHT));
    final Point dragged = view.diagram().node(a.getId()).orElseThrow().bounds().location();
    robot.interact(() -> view.moveSelection(-DRAG, -DRAG));
    assertAll(
        () -> assertEquals(Point.ORIGIN, dragged),
        () -> assertEquals(Point.ORIGIN, view.diagram().node(a.getId()).orElseThrow().bounds().location()));
  }

  /**
   * However large the diagram and the zoom, the canvas keeps the size of the viewport, so that it never exceeds the
   * size of a texture of the graphics card; scrolled, it follows the visible part, where a click still finds the
   * element under the pointer.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The canvas keeps the size of the viewport and follows the scroll, however large the diagram")
  void testCanvasOfViewport(final FxRobot robot) {
    final Project project = twoClasses();
    final Classifier far = project.getModel().getClassifiers().getLast();
    final Diagram diagram = project.getDiagrams().getFirst();
    diagram.putNode(far.getId(), diagram.node(far.getId()).orElseThrow().withBounds(
        diagram.node(far.getId()).orElseThrow().bounds().translate(WINDOW * WINDOW, WINDOW * WINDOW)));
    final DiagramView view = show(robot, project);
    robot.interact(() -> {
      view.setHvalue(1);
      view.setVvalue(1);
    });
    final Canvas canvas = view.canvas();
    final Rectangle bounds = view.figures().entities().get(far.getId()).bounds();
    mouse(robot, view, MouseEvent.MOUSE_PRESSED, new Point(bounds.center().x() - canvas.getLayoutX(),
                                                           bounds.center().y() - canvas.getLayoutY()),
          MouseButton.PRIMARY, 1, false);
    assertAll(
        () -> assertTrue(canvas.getWidth() <= view.getViewportBounds().getWidth()),
        () -> assertTrue(canvas.getHeight() <= view.getViewportBounds().getHeight()),
        () -> assertTrue(canvas.getLayoutX() > 0),
        () -> assertEquals(List.of(Selected.element(far.getId())), view.selection()));
  }

  // *******************************************************************************************************************
  // Ends of the relations
  // *******************************************************************************************************************

  /**
   * Returns the end of a link drawn.
   *
   * @param view the view.
   * @param id the identifier of the link.
   *
   * @return the last point of its route.
   */
  private static Point lastOf(final DiagramView view, final int id) {
    return view.figures().links().get(id).points().getLast();
  }

  /**
   * An end of a selected association dropped on another class attaches the association to it, its straight route
   * following; dropped on the class of the other end, it makes a loop; dropped back on a class, the route is straight
   * again (issue 127 of GitLab).
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Relation moved: an end dropped on another class attaches the association to it, its route straight")
  void testMoveEnd(final FxRobot robot) {
    final Project project = twoClasses();
    final UmlModel model = project.getModel();
    final Classifier a = model.getClassifiers().getFirst();
    final Classifier b = model.getClassifiers().getLast();
    final Binary association = association(project, EdgeLayout.of(Rgb.BLACK));
    final int id = association.getId();
    final Classifier c = place(project, project.getDiagrams().getFirst(), new UmlClass(model.nextId(), "C"), RIGHT,
                               EMPTY);
    final DiagramView view = show(robot, project);
    robot.interact(() -> view.reveal(id));
    final List<List<Classifier>> ends = new ArrayList<>();
    final List<Integer> sizes = new ArrayList<>();
    for (final Classifier target : List.of(c, a, b)) {
      drag(robot, view, lastOf(view, id), center(view, target));
      ends.add(association.getClassifiers());
      sizes.add(view.diagram().edge(id).orElseThrow().points().size());
    }
    drag(robot, view, view.figures().links().get(id).points().getFirst(), center(view, c));
    assertAll(
        () -> assertEquals(List.of(List.of(a, c), List.of(a, a), List.of(a, b)), ends),
        () -> assertEquals(List.of(0, 0, 0), sizes, "placed automatically"),
        () -> assertEquals(List.of(c, b), association.getClassifiers()),
        () -> assertEquals(Collections.nCopies(2 + 2, "action.move.end"), recorded));
  }

  /**
   * An end of a route with bends dropped on another class keeps the bends; dropped on the class it is on, or a bend
   * dropped on a class, changes the route only.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Relation moved: the bends are kept; a bend, or an end dropped on its own class, moves the route only")
  void testMoveEndBent(final FxRobot robot) {
    final Project project = twoClasses();
    final UmlModel model = project.getModel();
    final Classifier a = model.getClassifiers().getFirst();
    final Classifier b = model.getClassifiers().getLast();
    final Point bend = new Point(LEFT + DRAG, EMPTY / 2);
    final Binary association = association(project, EdgeLayout.of(Rgb.BLACK).withPoints(
        List.of(new Point(LEFT + DRAG, TOP), bend, new Point(RIGHT, TOP + DRAG))));
    final int id = association.getId();
    final Classifier c = place(project, project.getDiagrams().getFirst(), new UmlClass(model.nextId(), "C"), RIGHT,
                               EMPTY);
    final DiagramView view = show(robot, project);
    robot.interact(() -> view.reveal(id));
    drag(robot, view, lastOf(view, id), center(view, b));
    final List<Classifier> same = association.getClassifiers();
    drag(robot, view, lastOf(view, id), center(view, c));
    final List<Point> route = view.diagram().edge(id).orElseThrow().points();
    drag(robot, view, route.get(1), center(view, b));
    final List<Classifier> bendMoved = association.getClassifiers();
    drag(robot, view, lastOf(view, id), center(view, a));
    assertAll(
        () -> assertEquals(List.of(a, b), same),
        () -> assertEquals(List.of(a, c), bendMoved),
        () -> assertEquals(List.of(a, a), association.getClassifiers()),
        () -> assertEquals(List.of(), view.diagram().edge(id).orElseThrow().points(), "a loop, placed automatically"),
        () -> assertEquals(ONE_BEND, route.size()),
        () -> assertEquals(bend.y(), route.get(1).y(), DRAG),
        () -> assertEquals(List.of("action.bend", "action.move.end", "action.bend", "action.move.end"), recorded));
  }

  /**
   * An end dropped on a classifier that the rules of the relation refuse puts the route back, explains the refusal and
   * records nothing; the line of a note is not attached to another classifier.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Relation moved: a refused end puts the route back and explains why; the line of a note is not moved")
  void testMoveEndRefused(final FxRobot robot) {
    final Project project = twoClasses();
    final UmlModel model = project.getModel();
    final Diagram diagram = project.getDiagrams().getFirst();
    final Classifier contract = place(project, diagram, new Interface(model.nextId(), "I"), RIGHT, EMPTY);
    final UmlClass a = (UmlClass) model.getClassifiers().getFirst();
    final UmlClass b = (UmlClass) model.getClassifiers().get(1);
    final Generalization generalization = model.add(new Generalization(model.nextId(), a, b));
    diagram.putEdge(generalization.getId(), EdgeLayout.of(Rgb.BLACK));
    note(diagram, new Rectangle(LEFT, EMPTY, DRAG, DRAG), a.getId());
    final DiagramView view = show(robot, project);
    final List<ValidationError> refusals = new ArrayList<>();
    robot.interact(() -> {
      view.setOnRefused(refusal -> refusals.add(refusal.getError()));
      view.reveal(generalization.getId());
    });
    drag(robot, view, lastOf(view, generalization.getId()), center(view, contract));
    final List<String> afterRefusal = List.copyOf(recorded);
    robot.interact(() -> view.selection().setAll(Selected.noteLine(0, 0)));
    drag(robot, view, view.lineOf(Selected.noteLine(0, 0)).orElseThrow().points().getLast(), center(view, b));
    assertAll(
        () -> assertEquals(List.of(ValidationError.CLASS_INHERITS_INTERFACE), refusals),
        () -> assertEquals(List.of(a, b), generalization.getClassifiers()),
        () -> assertEquals(EdgeLayout.of(Rgb.BLACK), diagram.edge(generalization.getId()).orElseThrow()),
        () -> assertEquals(List.of(), afterRefusal),
        () -> assertEquals(a.getId(), diagram.getNotes().getFirst().links().getFirst().elementId()));
  }

  /**
   * Revealing a relation outside of the visible part of the diagram scrolls to the middle of its route, as for a
   * classifier (issue 127 of GitLab).
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Tree: a relation selected is brought into view, as a classifier")
  void testRevealRelation(final FxRobot robot) {
    final Project project = twoClasses();
    final UmlModel model = project.getModel();
    final Diagram diagram = project.getDiagrams().getFirst();
    final Classifier far = place(project, diagram, new UmlClass(model.nextId(), "C"), WINDOW * 2, WINDOW * 2);
    final Classifier farther = place(project, diagram, new UmlClass(model.nextId(), "D"), WINDOW * 2,
                                     WINDOW * ONE_BEND);
    final Binary relation = model.add(new Binary(model.nextId(), AggregationKind.NONE, far, farther));
    diagram.putEdge(relation.getId(), EdgeLayout.of(Rgb.BLACK));
    final DiagramView view = show(robot, project);
    final double before = view.getVvalue();
    robot.interact(() -> view.reveal(relation.getId()));
    final Point middle = LinkFigure.middle(view.figures().links().get(relation.getId()).points());
    final Canvas canvas = view.canvas();
    assertAll(
        () -> assertEquals(0, before),
        () -> assertTrue(new Rectangle(canvas.getLayoutX(), canvas.getLayoutY(), canvas.getWidth(), canvas.getHeight())
                             .contains(middle)));
  }

  /**
   * Scrolled to a fraction of a pixel, the canvas still lies on whole pixels of the screen, so that its image is not
   * resampled and the diagram stays sharp.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("DESIGN.md: the canvas lies on whole pixels of the screen, the diagram sharp when scrolled")
  void testCanvasOnPixels(final FxRobot robot) {
    final DiagramView view = show(robot, twoClasses());
    final double fraction = 0.3333;
    final List<Point2D> origins = new ArrayList<>();
    robot.interact(() -> {
      while (view.zoomProperty().get() < DiagramView.MAX_ZOOM) {
        view.zoomBy(DiagramView.ZOOM_STEP);
      }
      view.layout();
      view.setHvalue(fraction);
      view.setVvalue(fraction);
      view.layout();
      origins.add(view.canvas().localToScene(0, 0));
      origins.add(new Point2D(view.canvas().getLayoutX(), view.canvas().getLayoutY()));
    });
    final Point2D scene = origins.getFirst();
    assertAll(
        () -> assertTrue(origins.getLast().getX() > 0),
        () -> assertTrue(origins.getLast().getY() > 0),
        () -> assertEquals(Math.rint(scene.getX()), scene.getX()),
        () -> assertEquals(Math.rint(scene.getY()), scene.getY()));
  }

}
