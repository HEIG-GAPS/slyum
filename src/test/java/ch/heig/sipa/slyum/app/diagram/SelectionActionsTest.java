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
import ch.heig.sipa.slyum.model.project.ZOrder;
import ch.heig.sipa.slyum.model.uml.AggregationKind;
import ch.heig.sipa.slyum.model.uml.Property;
import ch.heig.sipa.slyum.model.uml.Reception;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.Dependency;
import ch.heig.sipa.slyum.model.uml.Classifier;
import ch.heig.sipa.slyum.model.uml.ClassifierDisplay;
import ch.heig.sipa.slyum.model.uml.Enumeration;
import ch.heig.sipa.slyum.model.uml.EnumerationLiteral;
import ch.heig.sipa.slyum.model.uml.Generalization;
import ch.heig.sipa.slyum.model.uml.Nesting;
import ch.heig.sipa.slyum.model.uml.Interface;
import ch.heig.sipa.slyum.model.uml.InterfaceRealization;
import ch.heig.sipa.slyum.model.uml.Operation;
import ch.heig.sipa.slyum.model.uml.ModelException;
import ch.heig.sipa.slyum.model.uml.Multi;
import ch.heig.sipa.slyum.model.uml.Relationship;
import ch.heig.sipa.slyum.model.uml.Type;
import ch.heig.sipa.slyum.model.uml.Element;
import ch.heig.sipa.slyum.model.uml.ValidationError;
import ch.heig.sipa.slyum.model.uml.Visibility;
import ch.heig.sipa.slyum.render.uml.DiagramStyle;
import ch.heig.sipa.slyum.render.uml.ClassifierFigure;
import ch.heig.sipa.slyum.render.uml.LinkFigure;
import javafx.scene.Scene;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.input.ContextMenuEvent;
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
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link SelectionActions} and of their items in the context menu ({@link DiagramMenu}): the alignment, the
 * order of drawing, the reversal of a relation, a note attached, the flags and the order of a member, the zoom on the
 * selection and the overrides of a generalization.
 */
@ExtendWith(ApplicationExtension.class)
final class SelectionActionsTest {

  /** The texts of the user interface, in English. */
  private static final ResourceBundle TEXTS = ResourceBundle.getBundle("ch.heig.sipa.slyum.app.messages",
                                                                       Locale.ROOT);
  /** The width of the classes of the tests. */
  private static final double WIDTH = 150;
  /** The abscissa of the first class. */
  private static final double LEFT = 20;
  /** The abscissa of the second class. */
  private static final double RIGHT = 400;
  /** The ordinate of the first class. */
  private static final double TOP = 40;
  /** The ordinate of the second class. */
  private static final double LOWER = 200;
  /** The number of items of the menu of an attribute: static, up, down; also the index of the constructor. */
  private static final int MEMBER_ITEMS = 3;
  /** The size of the window. */
  private static final double WINDOW = 900;

  /** The keys of the actions recorded. */
  private final List<String> recorded = new ArrayList<>();
  /** The refusals explained by the view. */
  private final List<ModelException> refusals = new ArrayList<>();
  /** The stage. */
  private Stage stage;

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
   * Adds a classifier to a project and to its first diagram.
   *
   * @param project the project.
   * @param entity the classifier.
   * @param x the abscissa.
   * @param y the ordinate.
   * @param <E> the type of the classifier.
   *
   * @return the classifier.
   */
  private static <E extends Classifier> E place(final Project project, final E entity, final double x, final double y) {
    project.getModel().add(entity);
    project.getDiagrams().getFirst().putNode(entity.getId(), new NodeLayout(new Rectangle(x, y, WIDTH, 0), Rgb.WHITE,
                                                                            ClassifierDisplay.DEFAULT));
    return entity;
  }

  /**
   * Adds a relation to a project and to its first diagram.
   *
   * @param project the project.
   * @param relation the relation.
   * @param <R> the type of the relation.
   *
   * @return the relation.
   */
  private static <R extends Relationship> R link(final Project project, final R relation) {
    project.getModel().add(relation);
    project.getDiagrams().getFirst().putEdge(relation.getId(), EdgeLayout.of(Rgb.BLACK));
    return relation;
  }

  /**
   * Returns a project with a diagram of two classes {@code A} (top left) and {@code B} (lower right).
   *
   * @return the project.
   */
  private static Project twoClasses() {
    final Project project = new Project("Test");
    project.addDiagram(new Diagram("Main"));
    final UmlModel model = project.getModel();
    place(project, new UmlClass(model.nextId(), "A"), LEFT, TOP);
    place(project, new UmlClass(model.nextId(), "B"), RIGHT, LOWER);
    return project;
  }

  /**
   * Shows the view of the first diagram of a project in the window, its refusals recorded.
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
                               (initial, chosen) -> chosen.accept(Optional.of(Rgb.BLACK))));
      view.get().setOnRefused(refusals::add);
      stage.setScene(new Scene(view.get(), WINDOW, WINDOW));
      stage.show();
    });
    return view.get();
  }

  /**
   * Returns the centre of the figure of a classifier.
   *
   * @param view the view.
   * @param entity the classifier.
   *
   * @return the centre.
   */
  private static Point center(final DiagramView view, final Element entity) {
    return view.figures().entities().get(entity.getId()).bounds().center();
  }

  /**
   * Returns the centre of a line of a classifier.
   *
   * @param view the view.
   * @param entity the classifier.
   * @param index the index of the line.
   *
   * @return the centre of the line.
   */
  private static Point line(final DiagramView view, final Element entity, final int index) {
    return view.figures().entities().get(entity.getId()).lines().stream().filter(item -> item.index() == index)
               .findFirst().orElseThrow().bounds().center();
  }

  /**
   * Returns the middle of a link.
   *
   * @param view the view.
   * @param relationship the relation.
   *
   * @return the middle of its route.
   */
  private static Point middle(final DiagramView view, final Relationship relationship) {
    return LinkFigure.middle(view.figures().links().get(relationship.getId()).points());
  }

  /**
   * Opens the context menu at a point, fires the item of a text (in a sub-menu when a sub-menu is named), closes the
   * menu and returns the texts of its items, and of the items checked.
   *
   * @param robot the TestFX robot.
   * @param view the view.
   * @param point the point, or {@code null} for the menu of the selection, opened from the keyboard.
   * @param subMenu the key of the sub-menu holding the item, or {@code null}.
   * @param key the key of the item fired, or {@code null}.
   *
   * @return the texts of the items, the checked ones followed by {@code [x]}.
   */
  private static List<String> context(final FxRobot robot, final DiagramView view, final Point point,
                                      final String subMenu, final String key) {
    final Point at = point == null ? Point.ORIGIN : point;
    robot.interact(() -> view.canvas().fireEvent(new ContextMenuEvent(ContextMenuEvent.CONTEXT_MENU_REQUESTED,
                                                                      at.x(), at.y(), at.x(), at.y(), point == null,
                                                                      null)));
    final ContextMenu menu = Window.getWindows().stream().filter(ContextMenu.class::isInstance)
                                   .map(ContextMenu.class::cast).filter(Window::isShowing).findFirst().orElseThrow();
    final List<MenuItem> items = subMenu == null ? menu.getItems()
        : menu.getItems().stream().filter(Menu.class::isInstance).map(Menu.class::cast)
              .filter(item -> plain(subMenu).equals(item.getText())).findFirst().orElseThrow().getItems();
    final List<String> texts = menu.getItems().stream().map(MenuItem::getText).filter(Objects::nonNull)
                                   .map(text -> text + (menuChecked(menu, text) ? " [x]" : "")).toList();
    robot.interact(() -> {
      if (key != null) {
        items.stream().filter(item -> plain(key).equals(item.getText())).findFirst().orElseThrow().fire();
      }
      menu.hide();
    });
    return texts;
  }

  /**
   * Tells whether the item of a text of a menu is a check item checked.
   *
   * @param menu the menu.
   * @param text the text of the item.
   *
   * @return {@code true} if checked.
   */
  private static boolean menuChecked(final ContextMenu menu, final String text) {
    return menu.getItems().stream().filter(item -> text.equals(item.getText()))
               .anyMatch(item -> item instanceof CheckMenuItem check && check.isSelected());
  }

  /**
   * Returns a text of the interface without its mnemonic.
   *
   * @param key the key of the text.
   *
   * @return the text.
   */
  private static String plain(final String key) {
    return TEXTS.getString(key).replace("_", "");
  }

  // *******************************************************************************************************************
  // Arrangement
  // *******************************************************************************************************************

  /**
   * The selected classifiers and notes are aligned, from the menu of the arrangement; alone, nothing moves.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Align: the selected classifiers and notes are aligned, from the context menu")
  void testAlign(final FxRobot robot) {
    final Project project = twoClasses();
    final Classifier a = project.getModel().getClassifiers().getFirst();
    final Classifier b = project.getModel().getClassifiers().getLast();
    link(project, new Binary(project.getModel().nextId(), AggregationKind.NONE, a, b));
    project.getDiagrams().getFirst().addNote(new Note(1, "N", new Rectangle(RIGHT, TOP, WIDTH, WIDTH),
                                                      Rgb.WHITE, List.of()));
    final DiagramView view = show(robot, project);
    robot.interact(() -> {
      view.selection().setAll(Selected.element(a.getId()));
      view.actions().align(Align.LEFT);
    });
    final List<String> alone = List.copyOf(recorded);
    robot.interact(() -> view.selection().setAll(Selected.element(a.getId()), Selected.element(b.getId()),
                                                 Selected.note(0)));
    context(robot, view, center(view, a), "menu.arrange", "menu.align.LEFT");
    final Diagram diagram = view.diagram();
    assertAll(
        () -> assertEquals(List.of(), alone),
        () -> assertEquals(LEFT, diagram.node(b.getId()).orElseThrow().bounds().x()),
        () -> assertEquals(LEFT, diagram.getNotes().getFirst().bounds().x()),
        () -> assertEquals(List.of("action.align"), recorded));
  }

  /**
   * The links in the selection, chosen as elements or as lines, are not aligned: only the classifiers move.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Align: the links of the selection are left in place, only the classifiers are aligned")
  void testAlignWithLinks(final FxRobot robot) {
    final Project project = twoClasses();
    final Classifier a = project.getModel().getClassifiers().getFirst();
    final Classifier b = project.getModel().getClassifiers().getLast();
    final Binary binary = link(project, new Binary(project.getModel().nextId(), AggregationKind.NONE, a, b));
    final DiagramView view = show(robot, project);
    robot.interact(() -> {
      view.selection().setAll(Selected.element(binary.getId()), Selected.line(binary.getId()),
                              Selected.element(a.getId()), Selected.element(b.getId()));
      view.actions().align(Align.LEFT);
    });
    assertAll(
        () -> assertEquals(LEFT, view.diagram().node(b.getId()).orElseThrow().bounds().x()),
        () -> assertEquals(List.of("action.align"), recorded));
  }

  /**
   * The colour chooser starts from the colour of the first selected figure, a note or a link selected as an element,
   * and colours it.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Colour: a note or a link selected is coloured from its own colour")
  void testColorOfNoteAndLink(final FxRobot robot) {
    final Project project = twoClasses();
    final Classifier a = project.getModel().getClassifiers().getFirst();
    final Classifier b = project.getModel().getClassifiers().getLast();
    final Dependency uses = link(project, new Dependency(project.getModel().nextId(), a, b));
    final Diagram diagram = project.getDiagrams().getFirst();
    diagram.putEdge(uses.getId(), EdgeLayout.of(Rgb.WHITE));
    diagram.addNote(new Note(2, "N", new Rectangle(RIGHT, TOP, WIDTH, WIDTH), Rgb.WHITE, List.of()));
    final DiagramView view = show(robot, project);
    robot.interact(() -> {
      view.selection().setAll(Selected.note(0));
      view.actions().chooseColor();
      view.selection().setAll(Selected.element(uses.getId()));
      view.actions().chooseColor();
    });
    assertAll(
        () -> assertEquals(Rgb.BLACK, view.diagram().getNotes().getFirst().color()),
        () -> assertEquals(Rgb.BLACK, view.diagram().edge(uses.getId()).orElseThrow().color()));
  }

  /**
   * The selected classifiers are brought to the front, from the menu of the arrangement; an order that changes
   * nothing records nothing.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Order: the selected classifiers are brought to the front, a change of nothing is not recorded")
  void testOrder(final FxRobot robot) {
    final Project project = twoClasses();
    final Classifier a = project.getModel().getClassifiers().getFirst();
    final Classifier b = project.getModel().getClassifiers().getLast();
    final DiagramView view = show(robot, project);
    context(robot, view, center(view, a), "menu.arrange", "menu.order.FRONT");
    robot.interact(() -> view.actions().order(ZOrder.FRONT));
    assertAll(
        () -> assertEquals(List.of(b.getId(), a.getId()), List.copyOf(view.diagram().getNodes().keySet())),
        () -> assertEquals(List.of("action.order"), recorded));
  }

  /**
   * Each relation between two classifiers is reversed, its route turned around; an n-ary association is not; a
   * reversal refused by the model is explained.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Reverse: the ends of a relation are exchanged; an n-ary association is not; a refusal is explained")
  void testReverse(final FxRobot robot) {
    final Project project = twoClasses();
    final UmlModel model = project.getModel();
    final UmlClass a = (UmlClass) model.getClassifiers().getFirst();
    final UmlClass b = (UmlClass) model.getClassifiers().getLast();
    final Interface i = place(project, new Interface(model.nextId(), "I"), LEFT, LOWER);
    final UmlClass c = place(project, new UmlClass(model.nextId(), "C"), RIGHT, TOP);
    final Generalization generalization = link(project, new Generalization(model.nextId(), b, a));
    final Binary binary = link(project, new Binary(model.nextId(), AggregationKind.COMPOSITION, a, c));
    final Dependency dependency = link(project, new Dependency(model.nextId(), b, c));
    final Nesting inner = link(project, new Nesting(model.nextId(), i, c));
    final InterfaceRealization realization = link(project, new InterfaceRealization(model.nextId(), c, i));
    final Multi multi = model.add(new Multi(model.nextId(), List.of(a, b, c)));
    final DiagramView view = show(robot, project);
    robot.interact(() -> view.selection().setAll(Selected.element(generalization.getId())));
    context(robot, view, null, null, "menu.reverse");
    for (final Relationship relationship : List.of(binary, dependency, inner, realization, multi)) {
      robot.interact(() -> {
        view.selection().setAll(Selected.element(relationship.getId()));
        view.actions().reverseSelection();
      });
    }
    robot.interact(() -> {
      view.selection().clear();
      view.actions().reverseSelection();
    });
    assertAll(
        () -> assertSame(a, generalization.getSpecific()),
        () -> assertSame(c, binary.getFirst().getEndType()),
        () -> assertSame(c, dependency.getSource()),
        () -> assertSame(c, inner.getNestedClassifier()),
        () -> assertSame(c, realization.getSpecific()),
        () -> assertEquals(ValidationError.INTERFACE_REALIZATION_ENDS, refusals.getFirst().getError()),
        () -> assertEquals(List.of(a, b, c), multi.getClassifiers()),
        () -> assertEquals(List.of("action.reverse", "action.reverse", "action.reverse", "action.reverse"),
                           recorded));
  }

  /**
   * A note attached to a classifier or to a link is added at its right, linked to it, selected and edited.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Note: a new note is attached to a classifier or to a link, from the context menu")
  void testNoteAttached(final FxRobot robot) {
    final Project project = twoClasses();
    final Classifier a = project.getModel().getClassifiers().getFirst();
    final Classifier b = project.getModel().getClassifiers().getLast();
    final Dependency uses = link(project, new Dependency(project.getModel().nextId(), a, b));
    final DiagramView view = show(robot, project);
    context(robot, view, center(view, a), null, "menu.note.attached");
    robot.interact(view::commitEdit);
    context(robot, view, middle(view, uses), null, "menu.note.attached");
    robot.interact(view::commitEdit);
    robot.interact(() -> view.actions().addNoteTo(Integer.MAX_VALUE));
    final List<Note> notes = view.diagram().getNotes();
    assertAll(
        () -> assertEquals(List.of(a.getId()), notes.getFirst().links().stream().map(Note.Link::elementId).toList()),
        () -> assertEquals(uses.getId(), notes.get(1).links().getFirst().elementId()),
        () -> assertTrue(notes.getFirst().bounds().x() > LEFT + WIDTH),
        () -> assertEquals(Set.of(Selected.note(2)), Set.copyOf(view.selection())),
        () -> assertTrue(recorded.contains("action.add.note")));
  }

  /**
   * The zoom fits the selection in the viewport; without selection, it does not change.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Zoom: the selection fits in the viewport, at most 100 %")
  void testZoomToSelection(final FxRobot robot) {
    final Project project = twoClasses();
    final Classifier a = project.getModel().getClassifiers().getFirst();
    final Classifier b = project.getModel().getClassifiers().getLast();
    final Dependency uses = link(project, new Dependency(project.getModel().nextId(), a, b));
    final DiagramView view = show(robot, project);
    robot.interact(() -> {
      view.zoomProperty().set(2);
      view.selection().clear();
      view.actions().zoomToSelection();
    });
    final double unchanged = view.zoomProperty().get();
    robot.interact(() -> {
      view.selection().setAll(Selected.element(a.getId()), Selected.element(uses.getId()));
      view.actions().zoomToSelection();
    });
    assertAll(
        () -> assertEquals(2, unchanged),
        () -> assertEquals(1, view.zoomProperty().get()));
  }

  // *******************************************************************************************************************
  // Members and overrides
  // *******************************************************************************************************************

  /**
   * The context menu of a member changes its flags and moves it; a flag refused by the model is explained; a
   * constructor has no flag, an operation of an interface no abstract flag.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Members: static, abstract, up and down from the context menu of a member")
  void testMembers(final FxRobot robot) {
    final Project project = twoClasses();
    final UmlModel model = project.getModel();
    final UmlClass a = (UmlClass) model.getClassifiers().getFirst();
    final Property size = new Property("size", new Type("int"));
    a.addAttribute(size);
    a.addAttribute(new Property("name", new Type("String")));
    final Operation grow = new Operation("grow", Type.VOID, Visibility.PUBLIC);
    a.addOperation(grow);
    a.addOperation(Operation.constructor("A", Visibility.PUBLIC));
    final Interface i = place(project, new Interface(model.nextId(), "I"), LEFT, LOWER);
    i.addOperation(new Operation("run", Type.VOID, Visibility.PUBLIC));
    final Enumeration e = place(project, new Enumeration(model.nextId(), "E"), RIGHT, TOP);
    final EnumerationLiteral red = new EnumerationLiteral("RED");
    e.addLiteral(red);
    e.addLiteral(new EnumerationLiteral("GREEN"));
    final DiagramView view = show(robot, project);
    final List<String> attribute = context(robot, view, line(view, a, 0), null, "menu.member.static");
    context(robot, view, line(view, a, 0), null, "menu.member.down");
    context(robot, view, line(view, a, 2), null, "menu.member.abstract");
    final int refused = refusals.size();
    context(robot, view, line(view, a, ClassifierFigure.NAME), null, "menu.abstract");
    context(robot, view, line(view, a, 2), null, "menu.member.abstract");
    context(robot, view, line(view, a, 2), null, "menu.member.static");
    final List<String> constructor = context(robot, view, line(view, a, MEMBER_ITEMS), null, null);
    final List<String> operation = context(robot, view, line(view, i, 0), null, null);
    context(robot, view, line(view, e, 0), null, "menu.member.down");
    assertAll(
        () -> assertEquals(List.of("Static", "Move up", "Move down"), attribute.subList(0, MEMBER_ITEMS)),
        () -> assertTrue(size.isStatic()),
        () -> assertEquals(1, a.getAttributes().indexOf(size)),
        () -> assertEquals(1, refused),
        () -> assertTrue(a.isAbstract()),
        () -> assertTrue(grow.isAbstract()),
        () -> assertTrue(grow.isStatic()),
        () -> assertEquals("Move up", constructor.getFirst()),
        () -> assertEquals(List.of("Static", "Move up"), operation.subList(0, 2)),
        () -> assertEquals(1, e.getLiterals().indexOf(red)),
        () -> assertTrue(recorded.containsAll(List.of("action.edit.attribute", "action.move.member",
                                                      "action.edit.properties", "action.edit.method"))));
  }

  /**
   * The context menu of a member clears the flags set, and moves an attribute and an operation up; the context menu
   * of a class clears its abstract flag.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Members: the flags set are cleared and the members moved up, from the context menu")
  void testMembersBack(final FxRobot robot) {
    final Project project = twoClasses();
    final UmlClass a = (UmlClass) project.getModel().getClassifiers().getFirst();
    a.setAbstract(true);
    final Property size = new Property("size", new Type("int"));
    size.setStatic(true);
    a.addAttribute(size);
    final Property name = new Property("name", new Type("String"));
    a.addAttribute(name);
    final Operation grow = new Operation("grow", Type.VOID, Visibility.PUBLIC);
    grow.setStatic(true);
    a.addOperation(grow);
    final Operation shrink = new Operation("shrink", Type.VOID, Visibility.PUBLIC);
    shrink.setAbstract(true);
    a.addOperation(shrink);
    final DiagramView view = show(robot, project);
    context(robot, view, line(view, a, 0), null, "menu.member.static");
    context(robot, view, line(view, a, 2), null, "menu.member.static");
    context(robot, view, line(view, a, MEMBER_ITEMS), null, "menu.member.abstract");
    context(robot, view, line(view, a, MEMBER_ITEMS), null, "menu.member.up");
    context(robot, view, line(view, a, 1), null, "menu.member.up");
    context(robot, view, line(view, a, ClassifierFigure.NAME), null, "menu.abstract");
    assertAll(
        () -> assertFalse(size.isStatic()),
        () -> assertFalse(grow.isStatic()),
        () -> assertFalse(shrink.isAbstract()),
        () -> assertFalse(a.isAbstract()),
        () -> assertEquals(List.of(name, size), a.getAttributes()),
        () -> assertEquals(List.of(shrink, grow), a.getOperations()));
  }

  /**
   * A reception is moved up from the context menu, among the receptions, and has no flag.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Reception: a reception is moved up from the context menu, without flag")
  void testMoveReception(final FxRobot robot) {
    final Project project = twoClasses();
    final UmlClass a = (UmlClass) project.getModel().getClassifiers().getFirst();
    final Reception ring = new Reception("Ring");
    final Reception fire = new Reception("Fire");
    a.addReception(ring);
    a.addReception(fire);
    final DiagramView view = show(robot, project);
    final List<String> items = context(robot, view, line(view, a, 1), null, "menu.member.up");
    assertAll(
        () -> assertEquals(List.of(fire, ring), a.getReceptions()),
        () -> assertFalse(items.contains("Static")),
        () -> assertTrue(recorded.contains("action.move.member")));
  }

  /**
   * The context menu of an n-ary association does not offer its reversal.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Reverse: the context menu of an n-ary association does not offer the reversal")
  void testMultiMenu(final FxRobot robot) {
    final Project project = twoClasses();
    final UmlModel model = project.getModel();
    final Classifier a = model.getClassifiers().getFirst();
    final Classifier b = model.getClassifiers().getLast();
    final UmlClass c = place(project, new UmlClass(model.nextId(), "C"), LEFT, LOWER);
    final Multi multi = model.add(new Multi(model.nextId(), List.of(a, b, c)));
    project.getDiagrams().getFirst().putMulti(multi.getId(), new MultiLayout(Rectangle.EMPTY, Rgb.BLACK, Map.of()));
    final DiagramView view = show(robot, project);
    final List<String> texts = context(robot, view, view.figures().diamonds().get(multi.getId()).center(), null,
                                       null);
    assertAll(
        () -> assertFalse(texts.isEmpty()),
        () -> assertFalse(texts.contains(plain("menu.reverse"))));
  }

  /**
   * The overrides of a generalization are chosen by the chooser and applied to the child, from the context menu or
   * from the selection; a cancelled choice, or a choice that changes nothing, records nothing.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Overrides: the operations chosen are added to the child, from the context menu or the selection")
  void testOverrides(final FxRobot robot) {
    final Project project = twoClasses();
    final UmlModel model = project.getModel();
    final UmlClass a = (UmlClass) model.getClassifiers().getFirst();
    final UmlClass b = (UmlClass) model.getClassifiers().getLast();
    a.addOperation(new Operation("draw", Type.VOID, Visibility.PUBLIC));
    final Generalization generalization = link(project, new Generalization(model.nextId(), b, a));
    final DiagramView view = show(robot, project);
    robot.interact(() -> view.actions().overrides(generalization));
    final List<List<Overrides.Candidate>> offered = new ArrayList<>();
    robot.interact(() -> view.actions().setOverridesChooser(candidates -> {
      offered.add(candidates);
      return Optional.of(candidates.stream().map(Overrides.Candidate::operation).toList());
    }));
    context(robot, view, middle(view, generalization), null, "menu.overrides");
    robot.interact(() -> {
      view.selection().setAll(Selected.element(a.getId()), Selected.element(generalization.getId()));
      view.actions().overridesOfSelection();
      view.selection().setAll(Selected.element(a.getId()));
      view.actions().overridesOfSelection();
    });
    final SelectionActions actions = view.actions();
    assertAll(
        () -> assertEquals(List.of("draw"), b.getOperations().stream().map(Operation::getName).toList()),
        () -> assertEquals(2, offered.size()),
        () -> assertTrue(offered.getLast().getFirst().present()),
        () -> assertEquals(List.of("action.overrides"), recorded),
        () -> assertThrows(NullPointerException.class, () -> actions.setOverridesChooser(null)));
  }

  /**
   * The selection copied is shown by another diagram of the project, the same elements and the same note, selected;
   * pasted where they are shown already, they are only selected; copying nothing keeps the previous copy.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Copy and paste: another diagram shows the same elements and note, nothing is added to the model")
  void testCopyPaste(final FxRobot robot) {
    final Project project = twoClasses();
    final List<Classifier> classes = List.copyOf(project.getModel().getClassifiers());
    link(project, new Dependency(project.getModel().nextId(), classes.getFirst(), classes.getLast()));
    final int elements = project.getModel().getElements().size();
    final Diagram diagram = project.getDiagrams().getFirst();
    diagram.addNote(new Note(project.nextId(), "Why", new Rectangle(0, 0, 1, 1), Rgb.WHITE, List.of()));
    final Diagram other = new Diagram("Other");
    final DiagramClipboard clipboard = new DiagramClipboard();
    final DiagramView view = show(robot, project);
    final List<Integer> selected = new ArrayList<>();
    robot.interact(() -> {
      view.actions().setClipboard(clipboard);
      view.actions().paste();
      view.selectAll();
      view.actions().copySelection();
      view.selection().clear();
      view.actions().copySelection();
      view.actions().paste();
      selected.add(view.selection().size());
    });
    final List<String> before = List.copyOf(recorded);
    robot.interact(() -> {
      project.addDiagram(other);
      project.moveDiagram(other, 0);
    });
    final DiagramView second = show(robot, project);
    robot.interact(() -> {
      second.actions().setClipboard(clipboard);
      second.actions().paste();
      selected.add(second.selection().size());
      second.selection().clear();
      second.selection().add(Selected.note(0));
      second.actions().copySelection();
      clipboard.clear();
      second.actions().paste();
    });
    assertAll(
        () -> assertEquals(List.of(2 * 2, 2 * 2), selected, "two classes, the dependency and the note"),
        () -> assertEquals(List.of(), before),
        () -> assertEquals(List.of("action.paste"), recorded),
        () -> assertEquals(elements, project.getModel().getElements().size()),
        () -> assertEquals(diagram.getNodes(), other.getNodes()),
        () -> assertEquals(diagram.getEdges().keySet(), other.getEdges().keySet()),
        () -> assertEquals(1, project.getNotes().size()));
  }

  /**
   * A hidden relation is shown again by adding it to the diagram; without its classifiers, the view explains why it
   * stays hidden.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Add to diagram: a hidden relation is shown again, refused with an explanation without its ends")
  void testHiddenRelation(final FxRobot robot) {
    final Project project = twoClasses();
    final List<Classifier> classes = List.copyOf(project.getModel().getClassifiers());
    final Dependency uses = link(project, new Dependency(project.getModel().nextId(), classes.getFirst(),
                                                         classes.getLast()));
    final Diagram diagram = project.getDiagrams().getFirst();
    final DiagramView view = show(robot, project);
    final List<Boolean> shown = new ArrayList<>();
    robot.interact(() -> {
      diagram.hide(uses.getId());
      view.addExisting(uses);
      shown.add(diagram.shows(uses.getId()));
      diagram.hide(classes.getFirst().getId());
      diagram.hide(uses.getId());
      view.addExisting(uses);
      shown.add(diagram.shows(uses.getId()));
    });
    assertAll(
        () -> assertEquals(List.of(true, false), shown),
        () -> assertEquals(List.of(ValidationError.RELATION_ENDS_HIDDEN),
                           refusals.stream().map(ModelException::getError).toList()));
  }

}
