package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml.Enumeration;
import ch.heig.sipa.slyum.model.uml.EnumerationLiteral;
import ch.heig.sipa.slyum.model.uml.Element;
import ch.heig.sipa.slyum.model.uml.Interface;
import ch.heig.sipa.slyum.model.uml.Multiplicity;
import ch.heig.sipa.slyum.model.uml.Operation;
import ch.heig.sipa.slyum.model.uml.Parameter;
import ch.heig.sipa.slyum.model.uml.ParameterDirectionKind;
import ch.heig.sipa.slyum.model.uml.ParameterProperty;
import ch.heig.sipa.slyum.model.uml.Property;
import ch.heig.sipa.slyum.model.uml.Reception;
import ch.heig.sipa.slyum.model.uml.Type;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.Visibility;
import javafx.event.ActionEvent;
import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TablePosition;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link MemberDetails} and of the table of the receptions of {@link MemberTables}, through the properties
 * panel: the details of the member selected last edit every part that its table does not edit, each change recorded,
 * a value rejected by the model shown as an error; the focus survives the rebuild of the panel.
 */
@ExtendWith(ApplicationExtension.class)
final class MemberDetailsTest {

  /** The width of the window, in pixels. */
  private static final double WIDTH = 640;
  /** The height of the window, in pixels. */
  private static final double HEIGHT = 760;
  /** The index of the column of the visibilities. */
  private static final int VISIBILITY = 1;
  /** The key of the action that edits an attribute. */
  private static final String EDIT_ATTRIBUTE = "action.edit.attribute";
  /** The key of the action that edits an operation. */
  private static final String EDIT_METHOD = "action.edit.method";
  /** The key of the action that edits a reception. */
  private static final String EDIT_RECEPTION = "action.edit.reception";
  /** The identifier of the field of a cardinality. */
  private static final String MULTIPLICITY = "multiplicity";
  /** The identifier of the field of a default value. */
  private static final String DEFAULT = "default";
  /** The identifier of the box of the order. */
  private static final String ORDERED = "ordered";
  /** The identifier of the box of the uniqueness. */
  private static final String UNIQUE = "unique";
  /** The identifier of the field of the redefined members. */
  private static final String REDEFINES = "redefines";
  /** The identifier of the field of the constraints. */
  private static final String CONSTRAINTS = "constraints";
  /** The name of the type of the tests. */
  private static final String INT = "int";

  /** The keys of the actions recorded. */
  private final List<String> recorded = new ArrayList<>();
  /** Rebuilds the panel after a record, as the main window does, or {@code null}. */
  private Runnable rebuild;
  /** The panel. */
  private PropertiesPanel panel;
  /** A field outside the panel, to take the focus. */
  private TextField other;

  /**
   * Shows an empty panel in a window, next to another field.
   *
   * @param stage the stage provided by TestFX.
   */
  @Start
  void start(final Stage stage) {
    panel = new PropertiesPanel(new Messages(Languages.ENGLISH), key -> {
      recorded.add(key);
      if (rebuild != null) {
        rebuild.run();
      }
    });
    other = new TextField();
    stage.setScene(new Scene(new StackPane(other, panel), WIDTH, HEIGHT));
    stage.show();
  }

  /**
   * Shows the properties of an element, and rebuilds the panel with them after each record.
   *
   * @param robot the TestFX robot.
   * @param project the project.
   * @param element the element.
   */
  private void show(final FxRobot robot, final Project project, final Element element) {
    rebuild = () -> panel.show(project, null, List.of(element));
    robot.interact(rebuild);
  }

  /**
   * Returns a node of the panel.
   *
   * @param id its identifier.
   * @param <T> its type.
   *
   * @return the node, or {@code null} if there is none.
   */
  @SuppressWarnings("unchecked")
  private <T extends Node> T node(final String id) {
    return (T) panel.getContent().lookup("#" + id);
  }

  /**
   * Returns a control of the details.
   *
   * @param id the identifier of the control, without its prefix.
   * @param <T> its type.
   *
   * @return the control, or {@code null} if there is none.
   */
  private <T extends Node> T detail(final String id) {
    return node(MemberDetails.PREFIX + id);
  }

  /**
   * Returns the header of the details shown.
   *
   * @return its text, or {@code null} when no details are shown.
   */
  private String header() {
    return panel.getContent().lookupAll(".member-details").stream()
                .map(form -> ((Label) ((GridPane) form).getChildren().getFirst()).getText()).findFirst()
                .orElse(null);
  }

  /**
   * Selects a row of a table.
   *
   * @param robot the TestFX robot.
   * @param id the identifier of the table.
   * @param index the index of the row, or -1 to clear the selection.
   */
  private void select(final FxRobot robot, final String id, final int index) {
    final TableView<?> table = node(id);
    robot.interact(() -> {
      if (index < 0) {
        table.getSelectionModel().clearSelection();
      } else {
        table.getSelectionModel().select(index);
      }
    });
  }

  /**
   * Clicks a button.
   *
   * @param robot the TestFX robot.
   * @param id the identifier of the button.
   */
  private void click(final FxRobot robot, final String id) {
    final Button button = node(id);
    robot.interact(button::fire);
  }

  /**
   * Types a text in a field of the details and applies it with Enter.
   *
   * @param robot the TestFX robot.
   * @param id the identifier of the field, without its prefix.
   * @param text the text.
   */
  private void enter(final FxRobot robot, final String id, final String text) {
    final TextField field = detail(id);
    robot.interact(() -> {
      field.requestFocus();
      field.setText(text);
      field.fireEvent(new ActionEvent());
    });
  }

  /**
   * Chooses a cardinality in the field of the details.
   *
   * @param robot the TestFX robot.
   * @param id the identifier of the field, without its prefix.
   * @param text the cardinality.
   */
  private void cardinality(final FxRobot robot, final String id, final String text) {
    final ComboBox<String> box = detail(id);
    robot.interact(() -> box.setValue(text));
  }

  /**
   * Checks or unchecks a box of the details.
   *
   * @param robot the TestFX robot.
   * @param id the identifier of the box, without its prefix.
   * @param value its state.
   */
  private void check(final FxRobot robot, final String id, final boolean value) {
    final CheckBox box = detail(id);
    robot.interact(() -> box.setSelected(value));
  }

  /**
   * Tells whether a control of the details shows an error, with its reason in its tooltip.
   *
   * @param id the identifier of the control, without its prefix.
   *
   * @return {@code true} if it shows an error.
   */
  private boolean inError(final String id) {
    final Control control = detail(id);
    return control.getStyleClass().contains("error") && control.getTooltip() != null;
  }

  /**
   * Returns a project holding a class.
   *
   * @param name the name of the class.
   *
   * @return the project.
   */
  private static Project project(final String name) {
    final Project project = new Project("P");
    final UmlModel model = project.getModel();
    model.add(new UmlClass(model.nextId(), name));
    return project;
  }

  /**
   * Returns the class of a project made by {@link #project(String)}.
   *
   * @param project the project.
   *
   * @return the class.
   */
  private static UmlClass first(final Project project) {
    return (UmlClass) project.getModel().getElements().stream().filter(UmlClass.class::isInstance).findFirst()
                             .orElseThrow();
  }

  /**
   * The details of an attribute edit its derivation, cardinality, default value, union, identifier, order, uniqueness,
   * subsetted and redefined properties and constraints; a rejected cardinality is shown as an error.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Details: every part of an attribute that its table does not edit, each change recorded")
  void testAttribute(final FxRobot robot) {
    final Project project = project("Book");
    final UmlClass book = first(project);
    final Property pages = new Property("pages", new Type(INT));
    book.addAttribute(pages);
    show(robot, project, book);
    final String none = header();
    select(robot, "attributes", 0);
    final String shown = header();
    check(robot, "derived", true);
    cardinality(robot, MULTIPLICITY, "x");
    final boolean error = inError(MULTIPLICITY);
    cardinality(robot, MULTIPLICITY, "0..*");
    enter(robot, DEFAULT, " 100 ");
    final boolean focused = ((TextField) detail(DEFAULT)).isFocused();
    check(robot, "union", true);
    check(robot, "id", true);
    check(robot, ORDERED, true);
    check(robot, UNIQUE, false);
    enter(robot, "subsets", "items, ");
    enter(robot, REDEFINES, "count");
    enter(robot, CONSTRAINTS, "max(a, b) > 0, pages > 1");
    assertAll(
        () -> assertNull(none),
        () -> assertEquals("Attribute “pages”", shown),
        () -> assertTrue(error),
        () -> assertTrue(focused),
        () -> assertEquals("- /pages : int [0..*] = 100 {union, subsets items, redefines count, seq, id, "
                           + "max(a, b) > 0, pages > 1}", pages.toText()),
        () -> assertEquals(List.of(EDIT_ATTRIBUTE, EDIT_ATTRIBUTE, EDIT_ATTRIBUTE, EDIT_ATTRIBUTE, EDIT_ATTRIBUTE,
                                   EDIT_ATTRIBUTE, EDIT_ATTRIBUTE, EDIT_ATTRIBUTE, EDIT_ATTRIBUTE, EDIT_ATTRIBUTE),
                           recorded));
  }

  /**
   * The details of an operation edit its query, the cardinality, order and uniqueness of its result, its redefined
   * operations, raised exceptions and constraints; a constructor has no result to edit.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Details: every part of an operation that its table does not edit; a constructor has no result")
  void testOperation(final FxRobot robot) {
    final Project project = project("Shelf");
    final UmlClass shelf = first(project);
    final Operation find = new Operation("find", new Type("Book"), Visibility.PUBLIC);
    shelf.addOperation(find);
    shelf.addOperation(Operation.constructor("Shelf", Visibility.PUBLIC));
    show(robot, project, shelf);
    select(robot, "methods", 0);
    check(robot, "query", true);
    cardinality(robot, "result", "*");
    check(robot, "resultOrdered", true);
    check(robot, "resultUnique", false);
    enter(robot, REDEFINES, "search");
    enter(robot, "exceptions", "IOException, Error");
    enter(robot, CONSTRAINTS, "size > 0");
    final String operation = header();
    select(robot, "methods", 1);
    final String constructor = header();
    assertAll(
        () -> assertEquals("Operation “find”", operation),
        () -> assertEquals("Operation “Shelf”", constructor),
        () -> assertNull(detail("result")),
        () -> assertNotNull(detail("query")),
        () -> assertEquals("+ find () : Book [0..*] {query, redefines search, seq, size > 0}", find.toEditText()),
        () -> assertEquals(List.of(new Type("IOException"), new Type("Error")), find.getRaisedExceptions()),
        () -> assertEquals(List.of(EDIT_METHOD, EDIT_METHOD, EDIT_METHOD, EDIT_METHOD, EDIT_METHOD, EDIT_METHOD,
                                   EDIT_METHOD), recorded));
  }

  /**
   * The details of a parameter edit its direction, cardinality, default value, order, uniqueness, exception and
   * stream, each change replacing it in its operation; selecting its operation again shows the operation.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Details: every part of a parameter that its table does not edit, replaced in its operation")
  void testParameter(final FxRobot robot) {
    final Project project = project("Shelf");
    final UmlClass shelf = first(project);
    final Operation put = new Operation("put", Type.VOID, Visibility.PUBLIC);
    put.setParameters(List.of(new Parameter("books", new Type("Book"))));
    shelf.addOperation(put);
    show(robot, project, shelf);
    select(robot, "methods", 0);
    select(robot, "parameters", 0);
    final String shown = header();
    final ComboBox<ParameterDirectionKind> direction = detail("direction");
    robot.interact(() -> direction.setValue(ParameterDirectionKind.INOUT));
    final ComboBox<ParameterDirectionKind> cleared = detail("direction");
    robot.interact(() -> cleared.setValue(null));
    cardinality(robot, MULTIPLICITY, "1..*");
    enter(robot, DEFAULT, "none");
    check(robot, ORDERED, true);
    check(robot, UNIQUE, false);
    check(robot, "exception", true);
    check(robot, "stream", true);
    check(robot, "exception", false);
    check(robot, UNIQUE, true);
    final String parameter = header();
    select(robot, "methods", -1);
    select(robot, "methods", 0);
    assertAll(
        () -> assertEquals("Parameter “books”", shown),
        () -> assertEquals("Parameter “books”", parameter),
        () -> assertEquals("Operation “put”", header()),
        () -> assertEquals(new Parameter("books", new Type("Book"), ParameterDirectionKind.INOUT,
                                         Multiplicity.parse("1..*"), "none",
                                         Set.of(ParameterProperty.ORDERED, ParameterProperty.STREAM)),
                           put.getParameters().getFirst()),
        () -> assertEquals(List.of(EDIT_METHOD, EDIT_METHOD, EDIT_METHOD, EDIT_METHOD, EDIT_METHOD, EDIT_METHOD,
                                   EDIT_METHOD, EDIT_METHOD, EDIT_METHOD), recorded));
  }

  /**
   * The table of the receptions of a class adds, renames, changes the visibility of, duplicates, moves and removes
   * its receptions; their details edit their parameters, a rejected list shown as an error. An interface has no
   * receptions.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Receptions: added, edited, duplicated, moved and removed in their table, their parameters in details")
  void testReceptions(final FxRobot robot) {
    final Project project = project("Alarm");
    final UmlClass alarm = first(project);
    final UmlModel model = project.getModel();
    final Interface sensor = new Interface(model.nextId(), "Sensor");
    model.add(sensor);
    show(robot, project, sensor);
    final boolean noTable = node("receptions") == null;
    show(robot, project, alarm);
    click(robot, "receptions-add");
    final TableView<Reception> table = node("receptions");
    robot.interact(() -> {
      table.getScene().getRoot().applyCss();
      table.getScene().getRoot().layout();
    });
    final TextField name = table.lookupAll(".table-cell").stream().map(cell -> (TableCell<?, ?>) cell)
                                .filter(TableCell::isEditing).map(cell -> (TextField) cell.getGraphic())
                                .findFirst().orElseThrow();
    robot.interact(() -> {
      name.setText("Fire");
      name.fireEvent(new ActionEvent());
    });
    choose(robot, 0, Visibility.PROTECTED);
    select(robot, "receptions", 0);
    enter(robot, "parameters", "level : int, out x");
    final boolean error = inError("parameters");
    enter(robot, "parameters", "level : int, out zones : Zone [*]");
    final String shown = header();
    click(robot, "receptions-duplicate");
    click(robot, "receptions-up");
    click(robot, "receptions-down");
    click(robot, "receptions-remove");
    assertAll(
        () -> assertTrue(noTable),
        () -> assertTrue(error),
        () -> assertEquals("Reception “Fire”", shown),
        () -> assertEquals(1, alarm.getReceptions().size()),
        () -> assertEquals("# Fire (level : int, out zones : Zone [0..*])",
                           alarm.getReceptions().getFirst().toEditText()),
        () -> assertEquals(List.of("action.add.reception", EDIT_RECEPTION, EDIT_RECEPTION, EDIT_RECEPTION,
                                   "action.duplicate.member", "action.move", "action.move", "action.delete"),
                           recorded));
  }

  /**
   * Chooses the visibility of a reception, as its list does.
   *
   * @param robot the TestFX robot.
   * @param index the index of the row.
   * @param visibility the visibility.
   */
  @SuppressWarnings("unchecked")
  private void choose(final FxRobot robot, final int index, final Visibility visibility) {
    final TableView<Reception> table = node("receptions");
    final TableColumn<Reception, Visibility> column =
        (TableColumn<Reception, Visibility>) table.getColumns().get(VISIBILITY);
    robot.interact(() -> Event.fireEvent(column, new TableColumn.CellEditEvent<>(
        table, new TablePosition<>(table, index, column), TableColumn.editCommitEvent(), visibility)));
  }

  /**
   * The details follow the table selected last: an attribute, then an operation; a literal of an enumeration has
   * none, and another classifier starts without details.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Details: they show the member selected last, never a literal, and are forgotten for another element")
  void testFollowSelection(final FxRobot robot) {
    final Project project = project("Book");
    final UmlClass book = first(project);
    book.addAttribute(new Property("title", new Type("String")));
    book.addOperation(new Operation("read", Type.VOID, Visibility.PUBLIC));
    final UmlModel model = project.getModel();
    final Enumeration genre = new Enumeration(model.nextId(), "Genre");
    genre.addLiteral(new EnumerationLiteral("NOVEL"));
    model.add(genre);
    show(robot, project, book);
    select(robot, "attributes", 0);
    final String attribute = header();
    select(robot, "methods", 0);
    final String operation = header();
    select(robot, "methods", -1);
    final String cleared = header();
    select(robot, "methods", 0);
    show(robot, project, genre);
    select(robot, "values", 0);
    final String literal = header();
    show(robot, project, book);
    assertAll(
        () -> assertEquals("Attribute “title”", attribute),
        () -> assertEquals("Operation “read”", operation),
        () -> assertNull(cleared),
        () -> assertNull(literal),
        () -> assertNull(header()));
  }

  /**
   * After a change, the panel rebuilt, the focus goes back to the field changed, or to the field of the details that
   * took it (Tab); a field outside the details leaves it to the field changed.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Details: the focus survives the rebuild of the panel, on the field that took it after a change")
  void testFocus(final FxRobot robot) {
    final Project project = project("Book");
    final UmlClass book = first(project);
    final Property title = new Property("title", new Type("String"));
    book.addAttribute(title);
    show(robot, project, book);
    select(robot, "attributes", 0);
    final TextField field = detail(DEFAULT);
    robot.interact(() -> {
      field.requestFocus();
      field.setText("\"?\"");
      ((TextField) detail(REDEFINES)).requestFocus();
    });
    final boolean next = ((TextField) detail(REDEFINES)).isFocused();
    final TextField again = detail(DEFAULT);
    robot.interact(() -> {
      again.requestFocus();
      again.setText("\"!\"");
      other.requestFocus();
    });
    assertAll(
        () -> assertTrue(next),
        () -> assertTrue(((TextField) detail(DEFAULT)).isFocused()),
        () -> assertFalse(other.isFocused()),
        () -> assertEquals("\"!\"", title.getDefaultValue()));
  }

  /**
   * The directions of a parameter are shown by their keywords, not translated, and never read back.
   */
  @Test
  @DisplayName("Details: the directions of a parameter are shown by their keywords of UML, not translated")
  void testKeywords() {
    final StringConverter<ParameterDirectionKind> converter = MemberDetails.keywords();
    assertAll(
        () -> assertEquals("inout", converter.toString(ParameterDirectionKind.INOUT)),
        () -> assertEquals("", converter.toString(null)),
        () -> assertNull(converter.fromString("in")));
  }

}
