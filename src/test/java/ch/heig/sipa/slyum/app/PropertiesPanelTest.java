package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml.AggregationKind;
import ch.heig.sipa.slyum.model.uml.AssociationClass;
import ch.heig.sipa.slyum.model.uml.Property;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.Dependency;
import ch.heig.sipa.slyum.model.uml.Classifier;
import ch.heig.sipa.slyum.model.uml.ClassifierDisplay;
import ch.heig.sipa.slyum.model.uml.Enumeration;
import ch.heig.sipa.slyum.model.uml.EnumerationLiteral;
import ch.heig.sipa.slyum.model.uml.Generalization;
import ch.heig.sipa.slyum.model.uml.Interface;
import ch.heig.sipa.slyum.model.uml.Operation;
import ch.heig.sipa.slyum.model.uml.ModelListener;
import ch.heig.sipa.slyum.model.uml.Multi;
import ch.heig.sipa.slyum.model.uml.Multiplicity;
import ch.heig.sipa.slyum.model.uml.Navigation;
import ch.heig.sipa.slyum.model.uml.Parameter;
import ch.heig.sipa.slyum.model.uml.ParametersView;
import ch.heig.sipa.slyum.model.uml.Type;
import ch.heig.sipa.slyum.model.uml.Element;
import ch.heig.sipa.slyum.model.uml.ViewEntity;
import ch.heig.sipa.slyum.model.uml.Visibility;
import javafx.event.ActionEvent;
import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TablePosition;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link PropertiesPanel}: the form of the project, of a classifier, of an association and of a dependency;
 * a text is applied by Enter or by the loss of the focus, a text rejected by the model is shown as an error. The tables
 * of the members of a classifier ({@link MemberTables}) are tested through the panel, with and without its rebuild
 * after each record.
 */
@ExtendWith(ApplicationExtension.class)
final class PropertiesPanelTest {

  /** The width of the window, in pixels. */
  private static final double WIDTH = 640;
  /** The height of the window, in pixels. */
  private static final double HEIGHT = 760;
  /** The index of the column of the visibilities. */
  private static final int VISIBILITY = 2;
  /** The index of the column of the constant attributes, or of the abstract operations. */
  private static final int THIRD_FLAG = 3;
  /** The index of the column of the static members. */
  private static final int STATIC = 4;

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
   * Shows the properties of a selection.
   *
   * @param robot the TestFX robot.
   * @param project the project.
   * @param selection the selection.
   *
   * @return the controls of the form, in their order.
   */
  private List<Node> show(final FxRobot robot, final Project project, final List<Element> selection) {
    robot.interact(() -> panel.show(project, project.getDiagrams().stream().findFirst().orElse(null), selection));
    return ((GridPane) panel.getContent()).getChildren();
  }

  /**
   * Returns the controls of a type of a form.
   *
   * @param form the controls of the form.
   * @param type the type.
   * @param <T> the type.
   *
   * @return the controls, in their order.
   */
  private static <T extends Node> List<T> all(final List<Node> form, final Class<T> type) {
    return form.stream().filter(type::isInstance).map(type::cast).toList();
  }

  /**
   * Types a text in a field and applies it with Enter.
   *
   * @param robot the TestFX robot.
   * @param field the field.
   * @param text the text.
   */
  private static void enter(final FxRobot robot, final TextField field, final String text) {
    robot.interact(() -> {
      field.setText(text);
      field.fireEvent(new ActionEvent());
    });
  }

  /**
   * The form of the project edits its name, description and authors, its title block and the display of the classes;
   * a selection of several elements is counted.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The form of the project edits its name, description, authors, title block and display of the classes")
  void testProject(final FxRobot robot) {
    final Project project = new Project("Library");
    final List<Node> form = show(robot, project, List.of());
    final List<TextField> fields = all(form, TextField.class);
    enter(robot, fields.getFirst(), "Shop");
    robot.interact(() -> {
      fields.get(1).requestFocus();
      fields.get(1).setText("A shop");
      other.requestFocus();
    });
    enter(robot, fields.get(2), "A. Fictitious, B. Fictitious");
    enter(robot, fields.getFirst(), "Shop");
    @SuppressWarnings("unchecked")
    final List<ComboBox<Object>> boxes = all(form, ComboBox.class).stream().map(box -> (ComboBox<Object>) box)
                                                                  .toList();
    final List<CheckBox> checks = all(form, CheckBox.class);
    robot.interact(() -> {
      boxes.getFirst().setValue(ViewEntity.NOTHING);
      boxes.getLast().setValue(ParametersView.NAME);
      boxes.getLast().setValue(null);
      checks.forEach(check -> check.setSelected(!check.isSelected()));
    });
    final UmlModel model = project.getModel();
    final UmlClass a = new UmlClass(model.nextId(), "A");
    model.add(a);
    final String several = ((Label) show(robot, project, List.of(a, a)).getFirst()).getText();
    assertAll(
        () -> assertEquals("Project", ((Label) form.getFirst()).getText()),
        () -> assertEquals("Shop", project.getName()),
        () -> assertEquals("A shop", project.getDescription()),
        () -> assertEquals("A. Fictitious, B. Fictitious", project.getAuthors()),
        () -> assertEquals(List.of("properties.name", "properties.description", "properties.authors").size(),
                           fields.size(), "no version without diagram"),
        () -> assertFalse(project.hasTitleBlock()),
        () -> assertEquals(ViewEntity.NOTHING, project.getDisplay().entities()),
        () -> assertEquals(ParametersView.NAME, project.getDisplay().parameters()),
        () -> assertEquals("2 elements selected", several),
        () -> assertEquals("Name only", boxes.getFirst().getConverter().toString(ViewEntity.NOTHING)),
        () -> assertEquals("", boxes.getFirst().getConverter().toString(null)),
        () -> assertNull(boxes.getFirst().getConverter().fromString("Name only")),
        () -> assertEquals(List.of("action.rename", "action.edit.description", "action.edit.authors",
                                   "action.edit.properties", "action.edit.properties", "action.edit.properties",
                                   "action.edit.properties", "action.edit.properties"),
                           recorded));
  }

  /**
   * With a diagram shown, the form of the project ends with the version of the diagram.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The form of the project edits the version of the diagram shown")
  void testVersion(final FxRobot robot) {
    final Project project = new Project("Library");
    final Diagram diagram = project.addDiagram(new Diagram("Domain"));
    final List<Node> form = show(robot, project, List.of());
    final List<TextField> fields = all(form, TextField.class);
    enter(robot, fields.getLast(), "1.2");
    assertAll(
        () -> assertEquals("1.2", diagram.getVersion()),
        () -> assertTrue(all(form, Label.class).stream().anyMatch(label -> "Diagram “Domain”".equals(label.getText()))),
        () -> assertEquals("action.edit.version", recorded.getLast()));
  }

  /**
   * The form of a class edits its name, visibility and abstraction; an interface cannot be abstract by choice, an
   * enumeration has only its name.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The form of a classifier edits its name, its visibility and its abstraction")
  void testEntity(final FxRobot robot) {
    final Project project = new Project("P");
    final UmlModel model = project.getModel();
    final UmlClass a = new UmlClass(model.nextId(), "A");
    final Interface i = new Interface(model.nextId(), "I");
    final Enumeration e = new Enumeration(model.nextId(), "E");
    model.add(a);
    model.add(i);
    model.add(e);
    final List<Node> form = show(robot, project, List.of(a));
    enter(robot, all(form, TextField.class).getFirst(), "my class");
    @SuppressWarnings("unchecked")
    final ComboBox<Visibility> visibility = all(form, ComboBox.class).getFirst();
    robot.interact(() -> {
      visibility.setValue(Visibility.PACKAGE);
      all(form, CheckBox.class).getFirst().setSelected(true);
    });
    final List<Node> interfaceForm = show(robot, project, List.of(i));
    final List<Node> enumForm = show(robot, project, List.of(e));
    assertAll(
        () -> assertEquals("my_class", a.getName()),
        () -> assertEquals(Visibility.PACKAGE, a.getVisibility()),
        () -> assertTrue(a.isAbstract()),
        () -> assertEquals(List.of(), all(interfaceForm, CheckBox.class)),
        () -> assertEquals(1, all(interfaceForm, ComboBox.class).size()),
        () -> assertEquals(List.of(), all(enumForm, ComboBox.class)),
        () -> assertEquals("E", ((Label) enumForm.getFirst()).getText()));
  }

  /**
   * The form of a class or an interface shown in a diagram chooses the compartments it shows there, as its context
   * menu (issue 126 of GitLab): those of the project, or one of the four choices; an enumeration has no such choice.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The form of a class shown in a diagram chooses its compartments: the project's or one of four")
  void testCompartments(final FxRobot robot) {
    final Project project = new Project("P");
    final UmlModel model = project.getModel();
    final Diagram diagram = project.addDiagram(new Diagram("Domain"));
    final UmlClass a = new UmlClass(model.nextId(), "A");
    final Enumeration e = new Enumeration(model.nextId(), "E");
    model.add(a);
    model.add(e);
    diagram.putNode(a.getId(), new NodeLayout(new Rectangle(0, 0, 0, 0), Rgb.WHITE, ClassifierDisplay.DEFAULT));
    diagram.putNode(e.getId(), new NodeLayout(new Rectangle(0, 0, 0, 0), Rgb.WHITE, ClassifierDisplay.DEFAULT));
    final List<Node> form = show(robot, project, List.of(a));
    @SuppressWarnings("unchecked")
    final ComboBox<Optional<ViewEntity>> compartments = all(form, ComboBox.class).getLast();
    final List<String> texts = compartments.getItems().stream().map(compartments.getConverter()::toString).toList();
    final Optional<ViewEntity> initial = compartments.getValue();
    robot.interact(() -> compartments.setValue(Optional.of(ViewEntity.ONLY_METHODS)));
    final Optional<ViewEntity> chosen = diagram.node(a.getId()).orElseThrow().display().compartments();
    robot.interact(() -> compartments.setValue(Optional.empty()));
    assertAll(
        () -> assertEquals(Optional.empty(), initial),
        () -> assertEquals(List.of("As the project", "Attributes and operations", "Attributes only",
                                   "Operations only", "Name only"), texts),
        () -> assertEquals("As the project", compartments.getConverter().toString(null)),
        () -> assertEquals(Optional.of(ViewEntity.ONLY_METHODS), chosen),
        () -> assertTrue(diagram.node(a.getId()).orElseThrow().display().useDefault()),
        () -> assertEquals(Optional.empty(), compartments.getConverter().fromString("Name only")),
        () -> assertEquals(List.of(), all(show(robot, project, List.of(e)), ComboBox.class)),
        () -> assertEquals(List.of("action.compartments", "action.compartments"), recorded));
  }

  /**
   * A choice cleared applies nothing and records nothing: the classifier keeps its visibility.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A choice cleared in the form changes nothing and records nothing")
  void testChoiceCleared(final FxRobot robot) {
    final Project project = new Project("P");
    final UmlModel model = project.getModel();
    final UmlClass a = new UmlClass(model.nextId(), "A");
    model.add(a);
    final Visibility before = a.getVisibility();
    final List<Node> form = show(robot, project, List.of(a));
    @SuppressWarnings("unchecked")
    final ComboBox<Visibility> visibility = all(form, ComboBox.class).getFirst();
    robot.interact(() -> visibility.setValue(null));
    assertAll(
        () -> assertEquals(before, a.getVisibility()),
        () -> assertEquals(List.of(), recorded));
  }

  /**
   * Issue #84 of GitHub: renaming a classifier through the form notifies its model once and records one action, the
   * loss of the focus after Enter applying nothing again.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("#84: a rename notifies the model once and records one action")
  void testRenameNotifiedOnce(final FxRobot robot) {
    final Project project = new Project("P");
    final UmlModel model = project.getModel();
    final UmlClass a = model.add(new UmlClass(model.nextId(), "A"));
    final List<Element> changes = new ArrayList<>();
    model.addListener(new ModelListener() {
      @Override
      public void elementChanged(final Element element) {
        changes.add(element);
      }
    });
    final TextField name = all(show(robot, project, List.of(a)), TextField.class).getFirst();
    robot.interact(name::requestFocus);
    enter(robot, name, "B");
    robot.interact(other::requestFocus);
    assertAll(
        () -> assertEquals("B", a.getName()),
        () -> assertEquals(List.of(a), changes),
        () -> assertEquals(1, recorded.size()));
  }

  /**
   * The form of an association edits its name, kind, navigability, roles and cardinalities; a cardinality is chosen
   * among the usual ones (1, 0..1, 0..*, 1..*) or typed (issue 126 of GitLab), and one rejected by the model is shown
   * as an error until it is corrected; the loss of the focus applies what is typed, a list cleared changes nothing.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Multiplicity: a cardinality is chosen or typed; a value rejected is shown as an error until corrected")
  void testBinary(final FxRobot robot) {
    final Project project = new Project("P");
    final UmlModel model = project.getModel();
    final UmlClass a = new UmlClass(model.nextId(), "A");
    final UmlClass b = new UmlClass(model.nextId(), "B");
    model.add(a);
    model.add(b);
    final Binary binary = new Binary(model.nextId(), AggregationKind.NONE, a, b);
    model.add(binary);
    final List<Node> form = show(robot, project, List.of(binary));
    final List<TextField> fields = all(form, TextField.class);
    enter(robot, fields.get(1), "owner");
    @SuppressWarnings("unchecked")
    final List<ComboBox<Object>> boxes = all(form, ComboBox.class).stream().map(box -> (ComboBox<Object>) box)
                                                                  .toList();
    final ComboBox<Object> first = boxes.get(2);
    final ComboBox<Object> second = boxes.get(3);
    final List<Object> offered = List.copyOf(first.getItems());
    robot.interact(() -> first.setValue(null));
    robot.interact(() -> first.setValue("5..1"));
    robot.interact(() -> first.setValue("4..1"));
    final boolean error = first.getStyleClass().stream().filter("error"::equals).count() == 1
                          && first.getTooltip() != null;
    robot.interact(() -> first.setValue("0..1"));
    robot.interact(() -> {
      second.requestFocus();
      second.getEditor().setText("2..5");
      boxes.getFirst().requestFocus();
    });
    robot.interact(() -> {
      boxes.getFirst().setValue(AggregationKind.COMPOSITION);
      boxes.get(1).setValue(Navigation.FIRST_TO_SECOND);
    });
    binary.setName("owns");
    final String title = ((Label) show(robot, project, List.of(binary)).getFirst()).getText();
    assertAll(
        () -> assertEquals("Unnamed relation", ((Label) form.getFirst()).getText()),
        () -> assertEquals("owns", title),
        () -> assertEquals("owner", binary.getMemberEnds().getFirst().getName()),
        () -> assertEquals(List.of("1", "0..1", "0..*", "1..*"), offered),
        () -> assertTrue(first.isEditable()),
        () -> assertTrue(error),
        () -> assertFalse(first.getStyleClass().contains("error")),
        () -> assertEquals("0..1", binary.getMemberEnds().getFirst().getMultiplicity().toString()),
        () -> assertEquals("2..5", binary.getMemberEnds().getLast().getMultiplicity().toString()),
        () -> assertEquals(AggregationKind.COMPOSITION, binary.getKind()),
        () -> assertEquals(Navigation.FIRST_TO_SECOND, binary.getNavigation()),
        () -> assertEquals(List.of("action.edit.role", "action.edit.multiplicity", "action.edit.multiplicity",
                                   "action.edit.properties", "action.edit.properties"), recorded));
  }

  /**
   * The form of an association class is the one of a class followed by the fields of its association, but its name,
   * the association class having one name: its kind, its navigability, its roles and their cardinalities.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Association class: its form edits the class and its association, with one name")
  void testAssociationClass(final FxRobot robot) {
    final Project project = new Project("P");
    final UmlModel model = project.getModel();
    final UmlClass a = model.add(new UmlClass(model.nextId(), "A"));
    final UmlClass b = model.add(new UmlClass(model.nextId(), "B"));
    final AssociationClass job = model.add(new AssociationClass(model.nextId(), "Job", a, b));
    final List<Node> form = show(robot, project, List.of(job));
    @SuppressWarnings("unchecked")
    final ComboBox<Object> kind = all(form, ComboBox.class).stream().map(box -> (ComboBox<Object>) box)
        .filter(box -> box.getValue() == AggregationKind.NONE).findFirst().orElseThrow();
    robot.interact(() -> kind.setValue(AggregationKind.AGGREGATION));
    assertAll(
        () -> assertEquals("Job", ((Label) form.getFirst()).getText()),
        () -> assertEquals(AggregationKind.AGGREGATION, job.getAssociation().getKind()),
        () -> assertEquals(List.of("action.edit.properties"), recorded));
  }

  /**
   * A kind rejected by the model, a composition whose whole has a cardinality above 1 (UML 2.5.1,
   * {@code multiplicity_of_composite}), brings the list back to the previous kind, shown as an error with its reason
   * until a kind is accepted; nothing is recorded for the refusal.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Composition: a kind rejected by the model is shown as an error and the previous kind kept")
  void testKindRejected(final FxRobot robot) {
    final Project project = new Project("P");
    final UmlModel model = project.getModel();
    final UmlClass a = model.add(new UmlClass(model.nextId(), "A"));
    final UmlClass b = model.add(new UmlClass(model.nextId(), "B"));
    final Binary binary = model.add(new Binary(model.nextId(), AggregationKind.NONE, a, b));
    binary.getFirst().setMultiplicity(Multiplicity.ZERO_OR_MORE);
    final List<Node> form = show(robot, project, List.of(binary));
    @SuppressWarnings("unchecked")
    final ComboBox<Object> kind = (ComboBox<Object>) all(form, ComboBox.class).getFirst();
    robot.interact(() -> kind.setValue(AggregationKind.COMPOSITION));
    final Object shown = kind.getValue();
    final boolean error = kind.getStyleClass().contains("error") && kind.getTooltip() != null;
    final List<String> refused = List.copyOf(recorded);
    robot.interact(() -> kind.setValue(AggregationKind.COMPOSITION));
    final boolean once = kind.getStyleClass().stream().filter("error"::equals).count() == 1;
    robot.interact(() -> kind.setValue(AggregationKind.AGGREGATION));
    assertAll(
        () -> assertEquals(AggregationKind.NONE, shown),
        () -> assertTrue(error),
        () -> assertTrue(once),
        () -> assertEquals(List.of(), refused),
        () -> assertEquals(AggregationKind.AGGREGATION, binary.getKind()),
        () -> assertFalse(kind.getStyleClass().contains("error")),
        () -> assertNull(kind.getTooltip()),
        () -> assertEquals(List.of("action.edit.properties"), recorded));
  }

  /**
   * The form of an n-ary association edits its name and, as Slyum 5.x, the name and the cardinality of the role of
   * each of its classes (issue 126 of GitLab).
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("N-ary association: its form edits its name, and the role and the cardinality of each class")
  void testMulti(final FxRobot robot) {
    final Project project = new Project("P");
    final UmlModel model = project.getModel();
    final List<UmlClass> classes = new ArrayList<>();
    for (final String name : List.of("A", "B", "C")) {
      classes.add(model.add(new UmlClass(model.nextId(), name)));
    }
    final Multi multi = model.add(new Multi(model.nextId(), classes.stream().map(Classifier.class::cast).toList()));
    final List<Node> form = show(robot, project, List.of(multi));
    final List<TextField> fields = all(form, TextField.class);
    enter(robot, fields.getFirst(), "sale");
    enter(robot, fields.get(2), "buyer");
    @SuppressWarnings("unchecked")
    final ComboBox<Object> third = (ComboBox<Object>) all(form, ComboBox.class).get(2);
    robot.interact(() -> third.setValue("0..*"));
    final String title = ((Label) show(robot, project, List.of(multi)).getFirst()).getText();
    assertAll(
        () -> assertEquals("Unnamed relation", ((Label) form.getFirst()).getText()),
        () -> assertEquals("sale", title),
        () -> assertEquals(1 + classes.size(), fields.size()),
        () -> assertEquals(classes.size(), all(form, ComboBox.class).size()),
        () -> assertEquals("sale", multi.getName()),
        () -> assertEquals("buyer", multi.getMemberEnds().get(1).getName()),
        () -> assertEquals("0..*", multi.getMemberEnds().get(2).getMultiplicity().toString()),
        () -> assertEquals(List.of("action.rename", "action.edit.role", "action.edit.multiplicity"), recorded));
  }

  /**
   * The form of a dependency edits its label; another relation shows only its name.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The form of a dependency edits its label; a generalization shows its name")
  void testOtherRelations(final FxRobot robot) {
    final Project project = new Project("P");
    final UmlModel model = project.getModel();
    final UmlClass a = new UmlClass(model.nextId(), "A");
    final UmlClass b = new UmlClass(model.nextId(), "B");
    model.add(a);
    model.add(b);
    final Dependency dependency = new Dependency(model.nextId(), a, b);
    final Generalization generalization = new Generalization(model.nextId(), a, b);
    model.add(dependency);
    model.add(generalization);
    enter(robot, all(show(robot, project, List.of(dependency)), TextField.class).getFirst(), "create");
    final List<Node> form = show(robot, project, List.of(generalization));
    assertAll(
        () -> assertEquals("«Create»",
                           model.find(dependency.getId(), Dependency.class).orElseThrow().getLabel()),
        () -> assertEquals(1, form.size()),
        () -> assertEquals(List.of("action.rename"), recorded));
  }

  /**
   * Returns a table of the members shown by the panel.
   *
   * @param id the identifier of the table.
   * @param <T> the type of its rows.
   *
   * @return the table.
   */
  @SuppressWarnings("unchecked")
  private <T> TableView<T> table(final String id) {
    return (TableView<T>) panel.getContent().lookup("#" + id);
  }

  /**
   * Returns a button of a table of the members shown by the panel.
   *
   * @param id the identifier of the button.
   *
   * @return the button, or {@code null} if there is none.
   */
  private Button button(final String id) {
    return (Button) panel.getContent().lookup("#" + id);
  }

  /**
   * Clicks a button.
   *
   * @param robot the TestFX robot.
   * @param id the identifier of the button.
   */
  private void click(final FxRobot robot, final String id) {
    final Button button = button(id);
    robot.interact(button::fire);
  }

  /**
   * Selects a row of a table.
   *
   * @param robot the TestFX robot.
   * @param table the table.
   * @param index the index of the row.
   */
  private static void select(final FxRobot robot, final TableView<?> table, final int index) {
    robot.interact(() -> table.getSelectionModel().select(index));
  }

  /**
   * Returns the cell of a table, once the table is laid out.
   *
   * @param robot the TestFX robot.
   * @param table the table.
   * @param index the index of the row.
   * @param column the index of the column.
   *
   * @return the cell.
   */
  private static TableCell<?, ?> cell(final FxRobot robot, final TableView<?> table, final int index,
                                      final int column) {
    layout(robot, table);
    return cells(table).filter(cell -> cell.getIndex() == index
                                       && cell.getTableColumn() == table.getColumns().get(column))
                       .findFirst().orElseThrow();
  }

  /**
   * Applies the styles and lays out the window of a table, so that a table just built has its cells.
   *
   * @param robot the TestFX robot.
   * @param table the table.
   */
  private static void layout(final FxRobot robot, final TableView<?> table) {
    robot.interact(() -> {
      table.getScene().getRoot().applyCss();
      table.getScene().getRoot().layout();
    });
  }

  /**
   * Returns the cells of the rows shown by a table.
   *
   * @param table the table.
   *
   * @return the cells.
   */
  private static Stream<TableCell<?, ?>> cells(final TableView<?> table) {
    return table.lookupAll(".table-cell").stream().<TableCell<?, ?>>map(node -> (TableCell<?, ?>) node)
                .filter(cell -> cell.getParent().getParent().isVisible());
  }

  /**
   * Returns the field of the cell edited in a table, once the table is laid out.
   *
   * @param robot the TestFX robot.
   * @param table the table.
   *
   * @return the field.
   */
  private static TextField editing(final FxRobot robot, final TableView<?> table) {
    layout(robot, table);
    return cells(table).filter(TableCell::isEditing).map(cell -> (TextField) cell.getGraphic()).findFirst()
                       .orElseThrow();
  }

  /**
   * Edits a cell of a table.
   *
   * @param robot the TestFX robot.
   * @param table the table.
   * @param index the index of the row.
   * @param column the index of the column.
   *
   * @return the field of the edition.
   */
  private static TextField edit(final FxRobot robot, final TableView<?> table, final int index, final int column) {
    robot.interact(() -> startEdit(table, index, column));
    return editing(robot, table);
  }

  /**
   * Starts the edition of a cell of a table.
   *
   * @param table the table.
   * @param index the index of the row.
   * @param column the index of the column.
   * @param <S> the type of the rows.
   */
  private static <S> void startEdit(final TableView<S> table, final int index, final int column) {
    table.edit(index, table.getColumns().get(column));
  }

  /**
   * Types a text in a field, then presses a key.
   *
   * @param robot the TestFX robot.
   * @param field the field.
   * @param text the text.
   * @param code the key.
   * @param shift whether Shift is down.
   */
  private static void press(final FxRobot robot, final TextField field, final String text, final KeyCode code,
                            final boolean shift) {
    robot.interact(() -> {
      field.setText(text);
      field.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, shift, false, false, false));
    });
  }

  /**
   * Sets the flag of a check box of a table.
   *
   * @param robot the TestFX robot.
   * @param table the table.
   * @param index the index of the row.
   * @param column the index of the column.
   * @param value the flag.
   */
  private static void flag(final FxRobot robot, final TableView<?> table, final int index, final int column,
                           final boolean value) {
    final CheckBox box = (CheckBox) cell(robot, table, index, column).getGraphic();
    robot.interact(() -> box.setSelected(value));
  }

  /**
   * Tells whether the check box of a cell of a table is disabled.
   *
   * @param robot the TestFX robot.
   * @param table the table.
   * @param index the index of the row.
   * @param column the index of the column.
   *
   * @return {@code true} if it is disabled.
   */
  private static boolean flagDisabled(final FxRobot robot, final TableView<?> table, final int index,
                                      final int column) {
    return cell(robot, table, index, column).getGraphic().isDisabled();
  }

  /**
   * Chooses the visibility of a row of a table, as its list does.
   *
   * @param robot the TestFX robot.
   * @param table the table.
   * @param index the index of the row.
   * @param visibility the visibility.
   * @param <S> the type of the rows.
   */
  @SuppressWarnings("unchecked")
  private static <S> void choose(final FxRobot robot, final TableView<S> table, final int index,
                                 final Visibility visibility) {
    final TableColumn<S, Visibility> column = (TableColumn<S, Visibility>) table.getColumns().get(VISIBILITY);
    robot.interact(() -> Event.fireEvent(column, new TableColumn.CellEditEvent<>(
        table, new TablePosition<>(table, index, column), TableColumn.editCommitEvent(), visibility)));
  }

  /**
   * Tells whether a table shows an error, with its reason in its tooltip.
   *
   * @param table the table.
   *
   * @return {@code true} if it shows an error.
   */
  private static boolean inError(final TableView<?> table) {
    return table.getStyleClass().contains("error") && table.getTooltip() != null;
  }

  /**
   * The table of the attributes adds an attribute and edits its name, edits the cells (Enter, Tab, Shift+Tab, Escape,
   * loss of the focus), shows a rejected name or type as an error, and moves and removes the selected attribute.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Attributes: added, edited in their cells, moved and removed through the model, each change recorded")
  void testAttributes(final FxRobot robot) {
    final Project project = new Project("P");
    final UmlModel model = project.getModel();
    final UmlClass a = new UmlClass(model.nextId(), "A");
    model.add(a);
    show(robot, project, List.of(a));
    final TableView<Property> table = table("attributes");
    final boolean empty = button("attributes-up").isDisabled() && button("attributes-down").isDisabled()
                          && button("attributes-remove").isDisabled();
    click(robot, "attributes-add");
    enter(robot, editing(robot, table), "x");
    click(robot, "attributes-add");
    press(robot, editing(robot, table), "y", KeyCode.TAB, false);
    press(robot, editing(robot, table), "long", KeyCode.TAB, false);
    press(robot, edit(robot, table, 1, 1), "long", KeyCode.TAB, true);
    press(robot, editing(robot, table), "z", KeyCode.ESCAPE, false);
    final TextField field = edit(robot, table, 0, 0);
    press(robot, field, "x", KeyCode.A, false);
    final boolean stillEditing = field.getParent() != null;
    robot.interact(other::requestFocus);
    enter(robot, edit(robot, table, 0, 0), "a b");
    enter(robot, edit(robot, table, 0, 1), "a b");
    final boolean error = inError(table);
    enter(robot, edit(robot, table, 0, 1), "double");
    final boolean cleared = !inError(table);
    choose(robot, table, 0, Visibility.PUBLIC);
    flag(robot, table, 0, THIRD_FLAG, true);
    flag(robot, table, 0, STATIC, true);
    select(robot, table, 1);
    final boolean last = !button("attributes-up").isDisabled() && button("attributes-down").isDisabled();
    click(robot, "attributes-up");
    final List<String> up = a.getAttributes().stream().map(Property::getName).toList();
    final int upSelected = table.getSelectionModel().getSelectedIndex();
    click(robot, "attributes-down");
    click(robot, "attributes-remove");
    final Property x = a.getAttributes().getFirst();
    assertAll(
        () -> assertTrue(empty),
        () -> assertTrue(stillEditing),
        () -> assertTrue(error),
        () -> assertTrue(cleared),
        () -> assertTrue(last),
        () -> assertEquals(List.of("y", "x"), up),
        () -> assertEquals(0, upSelected),
        () -> assertEquals(1, a.getAttributes().size()),
        () -> assertEquals(0, table.getSelectionModel().getSelectedIndex()),
        () -> assertEquals("x", x.getName()),
        () -> assertEquals("double", x.getType().text()),
        () -> assertEquals(Visibility.PUBLIC, x.getVisibility()),
        () -> assertTrue(x.isReadOnly()),
        () -> assertTrue(x.isStatic()),
        () -> assertEquals(List.of("action.add.attribute", "action.edit.attribute", "action.add.attribute",
                                   "action.edit.attribute", "action.edit.attribute", "action.edit.attribute",
                                   "action.edit.attribute", "action.edit.attribute", "action.edit.attribute",
                                   "action.move", "action.move", "action.delete"), recorded));
  }

  /**
   * The table of the operations adds operations and constructors (whose type and flags are fixed), skips the type of a
   * constructor on Tab, rejects an abstract operation in a concrete class; the table of the parameters edits the
   * parameters of the selected operation.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Operations and parameters: edited in their tables; an abstract operation needs an abstract class")
  void testMethods(final FxRobot robot) {
    final Project project = new Project("P");
    final UmlModel model = project.getModel();
    final UmlClass a = new UmlClass(model.nextId(), "A");
    model.add(a);
    show(robot, project, List.of(a));
    final TableView<Operation> methods = table("methods");
    final TableView<Parameter> parameters = table("parameters");
    final boolean noOperation = button("parameters-add").isDisabled();
    click(robot, "methods-add");
    enter(robot, editing(robot, methods), "run");
    click(robot, "methods-constructor");
    press(robot, editing(robot, methods), "A", KeyCode.ESCAPE, false);
    select(robot, methods, 1);
    click(robot, "methods-up");
    press(robot, edit(robot, methods, 0, 0), "A", KeyCode.TAB, false);
    final String next = editing(robot, methods).getText();
    press(robot, editing(robot, methods), "run", KeyCode.ESCAPE, false);
    final boolean fixed = !cell(robot, methods, 0, 1).isEditable() && flagDisabled(robot, methods, 0, STATIC)
                          && flagDisabled(robot, methods, 0, THIRD_FLAG);
    flag(robot, methods, 1, THIRD_FLAG, true);
    final boolean error = inError(methods);
    flag(robot, methods, 1, STATIC, true);
    choose(robot, methods, 1, Visibility.PROTECTED);
    enter(robot, edit(robot, methods, 1, 1), "int");
    select(robot, methods, 1);
    click(robot, "parameters-add");
    enter(robot, editing(robot, parameters), "p");
    click(robot, "parameters-add");
    press(robot, editing(robot, parameters), "q", KeyCode.TAB, false);
    enter(robot, editing(robot, parameters), "long");
    enter(robot, edit(robot, parameters, 0, 1), "a b");
    final boolean parameterError = inError(parameters);
    select(robot, parameters, 1);
    click(robot, "parameters-up");
    final String moved = a.getOperations().get(1).getParameters().getFirst().name();
    click(robot, "parameters-down");
    click(robot, "parameters-remove");
    select(robot, methods, 0);
    click(robot, "methods-remove");
    final Operation run = a.getOperations().getFirst();
    assertAll(
        () -> assertTrue(noOperation),
        () -> assertEquals("run", next),
        () -> assertTrue(fixed),
        () -> assertTrue(error),
        () -> assertTrue(parameterError),
        () -> assertEquals("q", moved),
        () -> assertEquals(1, a.getOperations().size()),
        () -> assertEquals("run", run.getName()),
        () -> assertEquals("int", run.getReturnType().text()),
        () -> assertEquals(Visibility.PROTECTED, run.getVisibility()),
        () -> assertTrue(run.isStatic()),
        () -> assertFalse(run.isAbstract()),
        () -> assertEquals(List.of(new Parameter("p", new Type("int"))), run.getParameters()),
        () -> assertEquals(List.of(new Parameter("p", new Type("int"))), parameters.getItems()),
        () -> assertEquals(List.of("action.add.method", "action.edit.method", "action.add.constructor",
                                   "action.move", "action.edit.method", "action.edit.method",
                                   "action.edit.method", "action.add.parameter", "action.edit.method",
                                   "action.add.parameter", "action.edit.method", "action.edit.method",
                                   "action.move", "action.move", "action.delete", "action.delete"), recorded));
  }

  /**
   * An interface has no constructor; its attributes are static and its operations abstract, fixed.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Interface: its attributes are static and its operations abstract, not editable")
  void testInterface(final FxRobot robot) {
    final Project project = new Project("P");
    final UmlModel model = project.getModel();
    final Interface i = new Interface(model.nextId(), "I");
    model.add(i);
    show(robot, project, List.of(i));
    click(robot, "attributes-add");
    click(robot, "methods-add");
    final TableView<Property> attributes = table("attributes");
    final TableView<Operation> methods = table("methods");
    assertAll(
        () -> assertNull(button("methods-constructor")),
        () -> assertTrue(i.getAttributes().getFirst().isStatic()),
        () -> assertTrue(i.getOperations().getFirst().isAbstract()),
        () -> assertTrue(flagDisabled(robot, attributes, 0, STATIC)),
        () -> assertFalse(flagDisabled(robot, attributes, 0, THIRD_FLAG)),
        () -> assertTrue(flagDisabled(robot, methods, 0, THIRD_FLAG)),
        () -> assertFalse(flagDisabled(robot, methods, 0, STATIC)));
  }

  /**
   * The table of the literals of an enumeration adds, edits, moves and removes literals.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Enumeration: its literals are added, edited, moved and removed in their table")
  void testValues(final FxRobot robot) {
    final Project project = new Project("P");
    final UmlModel model = project.getModel();
    final Enumeration e = new Enumeration(model.nextId(), "E");
    model.add(e);
    show(robot, project, List.of(e));
    final TableView<EnumerationLiteral> table = table("values");
    click(robot, "values-add");
    enter(robot, editing(robot, table), "RED");
    click(robot, "values-add");
    press(robot, editing(robot, table), "GREEN", KeyCode.TAB, false);
    press(robot, edit(robot, table, 1, 0), "GREEN", KeyCode.TAB, true);
    enter(robot, editing(robot, table), "A B");
    final boolean error = inError(table);
    select(robot, table, 1);
    click(robot, "values-up");
    click(robot, "values-down");
    click(robot, "values-remove");
    assertAll(
        () -> assertTrue(error),
        () -> assertEquals(List.of("RED"), e.getLiterals().stream().map(EnumerationLiteral::getName).toList()),
        () -> assertEquals(List.of("action.add.value", "action.edit.value", "action.add.value",
                                   "action.edit.value", "action.move", "action.move", "action.delete"),
                           recorded));
  }

  /**
   * Shift+Tab on the first literal validates it and edits no other cell: there is no cell before it.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Enumeration: Shift+Tab on the first literal validates it and edits no other cell")
  void testShiftTabOnFirst(final FxRobot robot) {
    final Project project = new Project("P");
    final UmlModel model = project.getModel();
    final Enumeration e = new Enumeration(model.nextId(), "E");
    e.addLiteral(new EnumerationLiteral("RED"));
    model.add(e);
    show(robot, project, List.of(e));
    final TableView<EnumerationLiteral> table = table("values");
    press(robot, edit(robot, table, 0, 0), "BLUE", KeyCode.TAB, true);
    layout(robot, table);
    assertAll(
        () -> assertEquals("BLUE", e.getLiterals().getFirst().getName()),
        () -> assertTrue(cells(table).noneMatch(TableCell::isEditing)));
  }

  /**
   * The return type of a constructor is not edited, even when the table asks its cell to edit it.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Operations: the return type of a constructor is not edited")
  void testConstructorTypeNotEdited(final FxRobot robot) {
    final Project project = new Project("P");
    final UmlModel model = project.getModel();
    final UmlClass a = new UmlClass(model.nextId(), "A");
    a.addOperation(Operation.constructor("A", Visibility.PUBLIC));
    model.add(a);
    show(robot, project, List.of(a));
    final TableView<Operation> methods = table("methods");
    layout(robot, methods);
    robot.interact(() -> startEdit(methods, 0, 1));
    layout(robot, methods);
    assertTrue(cells(methods).noneMatch(TableCell::isEditing));
  }

  /**
   * The button Duplicate inserts a copy of the selected attribute, operation or literal after it, selects the copy and
   * is recorded; it is disabled without selection, and the parameters have none.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Members: Duplicate inserts a copy of the selected member after it, as Slyum 5.x")
  void testDuplicate(final FxRobot robot) {
    final Project project = new Project("P");
    final UmlModel model = project.getModel();
    final UmlClass a = new UmlClass(model.nextId(), "A");
    a.addAttribute(new Property("x", new Type("int")));
    a.addAttribute(new Property("y", new Type("int")));
    a.addOperation(new Operation("run", Type.VOID, Visibility.PUBLIC));
    final Enumeration e = new Enumeration(model.nextId(), "E");
    e.addLiteral(new EnumerationLiteral("RED"));
    e.addLiteral(new EnumerationLiteral("GREEN"));
    model.add(a);
    model.add(e);
    show(robot, project, List.of(a));
    final boolean disabled = button("attributes-duplicate").isDisabled();
    final boolean noParameter = robot.lookup("#parameters-duplicate").tryQuery().isEmpty();
    select(robot, table("attributes"), 0);
    click(robot, "attributes-duplicate");
    final int selectedCopy = table("attributes").getSelectionModel().getSelectedIndex();
    select(robot, table("methods"), 0);
    click(robot, "methods-duplicate");
    show(robot, project, List.of(e));
    select(robot, table("values"), 0);
    click(robot, "values-duplicate");
    assertAll(
        () -> assertTrue(disabled),
        () -> assertTrue(noParameter),
        () -> assertEquals(List.of("x", "x", "y"), a.getAttributes().stream().map(Property::getName).toList()),
        () -> assertNotSame(a.getAttributes().get(0), a.getAttributes().get(1)),
        () -> assertEquals(1, selectedCopy),
        () -> assertEquals(List.of("run", "run"), a.getOperations().stream().map(Operation::getName).toList()),
        () -> assertEquals(List.of("RED", "RED", "GREEN"),
                           e.getLiterals().stream().map(EnumerationLiteral::getName).toList()),
        () -> assertEquals(List.of("action.duplicate.member", "action.duplicate.member", "action.duplicate.member"),
                           recorded));
  }

  /**
   * When each record rebuilds the panel, as the main window does, the new tables select the row changed, edit the
   * name of the row added and focus the button used (or the table when the button is disabled); another classifier
   * starts with no selection.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Members: the selection, the focus and the edition survive the rebuild of the panel")
  void testRebuild(final FxRobot robot) {
    final Project project = new Project("P");
    final UmlModel model = project.getModel();
    final UmlClass a = new UmlClass(model.nextId(), "A");
    final UmlClass b = new UmlClass(model.nextId(), "B");
    model.add(a);
    model.add(b);
    rebuild = () -> panel.show(project, null, List.of(a));
    show(robot, project, List.of(a));
    click(robot, "attributes-add");
    enter(robot, editing(robot, table("attributes")), "x");
    click(robot, "attributes-add");
    press(robot, editing(robot, table("attributes")), "y", KeyCode.ESCAPE, false);
    click(robot, "attributes-add");
    press(robot, editing(robot, table("attributes")), "z", KeyCode.ESCAPE, false);
    select(robot, table("attributes"), 2);
    click(robot, "attributes-up");
    final boolean upFocused = button("attributes-up").isFocused();
    final int upSelected = table("attributes").getSelectionModel().getSelectedIndex();
    click(robot, "attributes-up");
    final boolean tableFocused = table("attributes").isFocused();
    click(robot, "attributes-remove");
    final int removeSelected = table("attributes").getSelectionModel().getSelectedIndex();
    select(robot, table("attributes"), 1);
    robot.interact(() -> a.removeAttribute(a.getAttributes().getLast()));
    show(robot, project, List.of(a));
    final int vanished = table("attributes").getSelectionModel().getSelectedIndex();
    b.addAttribute(new Property("w", new Type("int")));
    rebuild = null;
    show(robot, project, List.of(b));
    final int otherSelected = table("attributes").getSelectionModel().getSelectedIndex();
    final TextField field = edit(robot, table("attributes"), 0, 0);
    robot.interact(() -> {
      field.setText("v");
      panel.show(project, null, List.of());
      field.fireEvent(new ActionEvent());
    });
    assertAll(
        () -> assertTrue(upFocused),
        () -> assertEquals(1, upSelected),
        () -> assertTrue(tableFocused),
        () -> assertEquals(0, removeSelected),
        () -> assertEquals(-1, vanished),
        () -> assertEquals(-1, otherSelected),
        () -> assertEquals("v", b.getAttributes().getFirst().getName()),
        () -> assertEquals(List.of("x"), a.getAttributes().stream().map(Property::getName).toList()));
  }

}
