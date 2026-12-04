package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.EdgeLayout;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.model.project.Note;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.project.ZOrder;
import ch.heig.sipa.slyum.model.uml14.AggregationKind;
import ch.heig.sipa.slyum.model.uml14.Attribute;
import ch.heig.sipa.slyum.model.uml14.Binary;
import ch.heig.sipa.slyum.model.uml14.ClassEntity;
import ch.heig.sipa.slyum.model.uml14.ClassModel;
import ch.heig.sipa.slyum.model.uml14.Dependency;
import ch.heig.sipa.slyum.model.uml14.Entity;
import ch.heig.sipa.slyum.model.uml14.EntityDisplay;
import ch.heig.sipa.slyum.model.uml14.EnumEntity;
import ch.heig.sipa.slyum.model.uml14.EnumValue;
import ch.heig.sipa.slyum.model.uml14.Inheritance;
import ch.heig.sipa.slyum.model.uml14.InnerClass;
import ch.heig.sipa.slyum.model.uml14.InterfaceEntity;
import ch.heig.sipa.slyum.model.uml14.Method;
import ch.heig.sipa.slyum.model.uml14.ModelException;
import ch.heig.sipa.slyum.model.uml14.Multi;
import ch.heig.sipa.slyum.model.uml14.Relation;
import ch.heig.sipa.slyum.model.uml14.Type;
import ch.heig.sipa.slyum.model.uml14.UmlElement;
import ch.heig.sipa.slyum.model.uml14.ValidationError;
import ch.heig.sipa.slyum.model.uml14.Visibility;
import ch.heig.sipa.slyum.render.uml14.DiagramStyle;
import ch.heig.sipa.slyum.render.uml14.EntityFigure;
import ch.heig.sipa.slyum.render.uml14.LinkFigure;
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
import java.util.Objects;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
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
  private static <E extends Entity> E place(final Project project, final E entity, final double x, final double y) {
    project.getModel().add(entity);
    project.getDiagrams().getFirst().putNode(entity.getId(), new NodeLayout(new Rectangle(x, y, WIDTH, 0), Rgb.WHITE,
                                                                            EntityDisplay.DEFAULT));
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
  private static <R extends Relation> R link(final Project project, final R relation) {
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
    final ClassModel model = project.getModel();
    place(project, new ClassEntity(model.nextId(), "A"), LEFT, TOP);
    place(project, new ClassEntity(model.nextId(), "B"), RIGHT, LOWER);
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
                               TEXTS::getString, recorded::add, (initial, chosen) -> chosen.accept(Rgb.BLACK)));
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
  private static Point center(final DiagramView view, final UmlElement entity) {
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
  private static Point line(final DiagramView view, final UmlElement entity, final int index) {
    return view.figures().entities().get(entity.getId()).lines().stream().filter(item -> item.index() == index)
               .findFirst().orElseThrow().bounds().center();
  }

  /**
   * Returns the middle of a link.
   *
   * @param view the view.
   * @param relation the relation.
   *
   * @return the middle of its route.
   */
  private static Point middle(final DiagramView view, final Relation relation) {
    return LinkFigure.middle(view.figures().links().get(relation.getId()).points());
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
    final Entity a = project.getModel().getEntities().getFirst();
    final Entity b = project.getModel().getEntities().getLast();
    link(project, new Binary(project.getModel().nextId(), AggregationKind.NONE, a, b));
    project.getDiagrams().getFirst().addNote(new Note("N", new Rectangle(RIGHT, TOP, WIDTH, WIDTH),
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
   * The selected classifiers are brought to the front, from the menu of the arrangement; an order that changes
   * nothing records nothing.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Order: the selected classifiers are brought to the front, a change of nothing is not recorded")
  void testOrder(final FxRobot robot) {
    final Project project = twoClasses();
    final Entity a = project.getModel().getEntities().getFirst();
    final Entity b = project.getModel().getEntities().getLast();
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
    final ClassModel model = project.getModel();
    final ClassEntity a = (ClassEntity) model.getEntities().getFirst();
    final ClassEntity b = (ClassEntity) model.getEntities().getLast();
    final InterfaceEntity i = place(project, new InterfaceEntity(model.nextId(), "I"), LEFT, LOWER);
    final ClassEntity c = place(project, new ClassEntity(model.nextId(), "C"), RIGHT, TOP);
    final Inheritance inheritance = link(project, new Inheritance(model.nextId(), b, a));
    final Binary binary = link(project, new Binary(model.nextId(), AggregationKind.COMPOSITION, a, c));
    final Dependency dependency = link(project, new Dependency(model.nextId(), b, c));
    final InnerClass inner = link(project, new InnerClass(model.nextId(), i, c));
    final Inheritance realization = link(project, new Inheritance(model.nextId(), c, i));
    final Multi multi = model.add(new Multi(model.nextId(), List.of(a, b, c)));
    final DiagramView view = show(robot, project);
    robot.interact(() -> view.selection().setAll(Selected.element(inheritance.getId())));
    context(robot, view, null, null, "menu.reverse");
    for (final Relation relation : List.of(binary, dependency, inner, realization, multi)) {
      robot.interact(() -> {
        view.selection().setAll(Selected.element(relation.getId()));
        view.actions().reverseSelection();
      });
    }
    robot.interact(() -> {
      view.selection().clear();
      view.actions().reverseSelection();
    });
    assertAll(
        () -> assertSame(a, inheritance.getChild()),
        () -> assertSame(c, binary.getFirst().getEntity()),
        () -> assertSame(c, dependency.getSource()),
        () -> assertSame(c, inner.getChild()),
        () -> assertSame(c, realization.getChild()),
        () -> assertEquals(ValidationError.INTERFACE_INHERITS_CLASS, refusals.getFirst().getError()),
        () -> assertEquals(List.of(a, b, c), multi.getEntities()),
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
    final Entity a = project.getModel().getEntities().getFirst();
    final Entity b = project.getModel().getEntities().getLast();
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
    final Entity a = project.getModel().getEntities().getFirst();
    final Entity b = project.getModel().getEntities().getLast();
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
    final ClassModel model = project.getModel();
    final ClassEntity a = (ClassEntity) model.getEntities().getFirst();
    final Attribute size = new Attribute("size", new Type("int"));
    a.addAttribute(size);
    a.addAttribute(new Attribute("name", new Type("String")));
    final Method grow = new Method("grow", Type.VOID, Visibility.PUBLIC);
    a.addMethod(grow);
    a.addMethod(Method.constructor("A", Visibility.PUBLIC));
    final InterfaceEntity i = place(project, new InterfaceEntity(model.nextId(), "I"), LEFT, LOWER);
    i.addMethod(new Method("run", Type.VOID, Visibility.PUBLIC));
    final EnumEntity e = place(project, new EnumEntity(model.nextId(), "E"), RIGHT, TOP);
    final EnumValue red = new EnumValue("RED");
    e.addValue(red);
    e.addValue(new EnumValue("GREEN"));
    final DiagramView view = show(robot, project);
    final List<String> attribute = context(robot, view, line(view, a, 0), null, "menu.member.static");
    context(robot, view, line(view, a, 0), null, "menu.member.down");
    context(robot, view, line(view, a, 2), null, "menu.member.abstract");
    final int refused = refusals.size();
    context(robot, view, line(view, a, EntityFigure.NAME), null, "menu.abstract");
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
        () -> assertEquals(1, e.getValues().indexOf(red)),
        () -> assertTrue(recorded.containsAll(List.of("action.edit.attribute", "action.move.member",
                                                      "action.edit.properties", "action.edit.method"))));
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
    final ClassModel model = project.getModel();
    final ClassEntity a = (ClassEntity) model.getEntities().getFirst();
    final ClassEntity b = (ClassEntity) model.getEntities().getLast();
    a.addMethod(new Method("draw", Type.VOID, Visibility.PUBLIC));
    final Inheritance inheritance = link(project, new Inheritance(model.nextId(), b, a));
    final DiagramView view = show(robot, project);
    robot.interact(() -> view.actions().overrides(inheritance));
    final List<List<Overrides.Candidate>> offered = new ArrayList<>();
    robot.interact(() -> view.actions().setOverridesChooser(candidates -> {
      offered.add(candidates);
      return Optional.of(candidates.stream().map(Overrides.Candidate::method).toList());
    }));
    context(robot, view, middle(view, inheritance), null, "menu.overrides");
    robot.interact(() -> {
      view.selection().setAll(Selected.element(a.getId()), Selected.element(inheritance.getId()));
      view.actions().overridesOfSelection();
      view.selection().setAll(Selected.element(a.getId()));
      view.actions().overridesOfSelection();
    });
    final SelectionActions actions = view.actions();
    assertAll(
        () -> assertEquals(List.of("draw"), b.getMethods().stream().map(Method::getName).toList()),
        () -> assertEquals(2, offered.size()),
        () -> assertTrue(offered.getLast().getFirst().present()),
        () -> assertEquals(List.of("action.overrides"), recorded),
        () -> assertThrows(NullPointerException.class, () -> actions.setOverridesChooser(null)));
  }

}
