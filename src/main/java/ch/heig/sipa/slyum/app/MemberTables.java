package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.model.uml.Property;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.Classifier;
import ch.heig.sipa.slyum.model.uml.Enumeration;
import ch.heig.sipa.slyum.model.uml.EnumerationLiteral;
import ch.heig.sipa.slyum.model.uml.Interface;
import ch.heig.sipa.slyum.model.uml.Operation;
import ch.heig.sipa.slyum.model.uml.ModelException;
import ch.heig.sipa.slyum.model.uml.Parameter;
import ch.heig.sipa.slyum.model.uml.Reception;
import ch.heig.sipa.slyum.model.uml.SimpleClassifier;
import ch.heig.sipa.slyum.model.uml.Type;
import ch.heig.sipa.slyum.model.uml.Visibility;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.Tooltip;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.scene.control.cell.ComboBoxTableCell;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.ObjIntConsumer;
import java.util.function.Predicate;

/**
 * The tables of the members of a classifier in the properties panel: the attributes, the operations and the
 * parameters of the selected operation of a class or an interface, the receptions of a class, the literals of an
 * enumeration; under them, the form of the details of the member selected last ({@link MemberDetails}).
 *
 * <p>Each table edits the main parts of its members in place (a name or a type in a field, the visibility in a list, a
 * flag in a check box), the form of the details the other ones (D22 of the plan of the class diagram), and has its
 * buttons: add, move up, move down, remove. Every change goes through the model, then is recorded in the history (the
 * record may rebuild the whole panel). A name or a type rejected by the model reverts its cell, and the table shows
 * the reason under it and in its tooltip until the next accepted change.</p>
 *
 * <p><b>Algorithm</b>: the panel is rebuilt whenever the project changes, so the tables keep a memory of their state
 * by the identifier of the classifier shown: the selected row of each table, the table whose member has its details
 * shown, the control to focus again (a button or a field of the details) and the cell to edit next after a change.
 * {@link #fill} builds the tables of a classifier (and forgets that memory when another classifier is shown);
 * {@link #restore} applies the memory to the tables built last. After a change, when the record did not rebuild the
 * panel, the tables reload their rows from the model and restore their state themselves. Tab in a field validates it
 * and edits the next name or type (Shift+Tab: the previous one), Enter validates it, Escape cancels it, the loss of
 * the focus validates it.</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
final class MemberTables {

  // *******************************************************************************************************************
  // Constants
  // *******************************************************************************************************************

  /** The height of a row of the tables, in pixels (DESIGN.md §5). */
  private static final double ROW_HEIGHT = 24;
  /** The number of rows shown by the table of the attributes, of the operations or of the literals, header included. */
  private static final int ROWS = 6;
  /** The number of rows shown by the table of the parameters, header included. */
  private static final int PARAMETER_ROWS = 4;
  /** The index of the column of the names. */
  private static final int NAME_COLUMN = 0;
  /** The index of the column of the types. */
  private static final int TYPE_COLUMN = 1;
  /** The type of a new attribute or parameter. */
  private static final String DEFAULT_TYPE = "int";
  /** The suffix of the identifier of the button that adds a row. */
  private static final String ADD = "add";
  /** The suffix of the identifier of the button that adds a constructor. */
  private static final String CONSTRUCTOR = "constructor";
  /** The suffix of the identifier of the button that moves a row up. */
  private static final String UP = "up";
  /** The suffix of the identifier of the button that moves a row down. */
  private static final String DOWN = "down";
  /** The suffix of the identifier of the button that removes a row. */
  private static final String REMOVE = "remove";
  /** The suffix of the identifier of the button that duplicates a row. */
  private static final String DUPLICATE = "duplicate";
  /** The key, in the properties of a table, of the label that shows its error. */
  private static final String ERROR = "members.error";
  /** The style class of a table in error. */
  private static final String ERROR_STYLE = "error";
  /** The number of columns of the form: the labels, then the controls. */
  private static final int COLUMNS = 2;
  /** The key of the name of the action that edits an attribute. */
  private static final String EDIT_ATTRIBUTE = "action.edit.attribute";
  /** The key of the name of the action that edits an operation or its parameters. */
  private static final String EDIT_METHOD = "action.edit.method";
  /** The key of the header of the columns of the types. */
  private static final String TYPE_HEADER = "properties.column.type";
  /** The key of the name of the action that edits a reception. */
  private static final String EDIT_RECEPTION = "action.edit.reception";
  /** The key of the text of the buttons that add a row. */
  private static final String ADD_TEXT = "properties.button.add";

  // *******************************************************************************************************************
  // Attributes
  // *******************************************************************************************************************

  /** The texts of the user interface. */
  private final Messages messages;
  /** Records the end of an action, by the key of its name; may rebuild the panel. */
  private final Consumer<String> recordAction;
  /** The tables built last, by section. */
  private final Map<Section, TableView<?>> tables = new EnumMap<>(Section.class);
  /** The buttons built last, by identifier. */
  private final Map<String, Button> buttons = new HashMap<>();
  /** The form of the details of the member selected last. */
  private final MemberDetails details;
  /** The selected row of each table, remembered for the classifier {@link #entityId}. */
  private final Map<Section, Integer> selected = new EnumMap<>(Section.class);
  /** The identifier of the classifier whose state is remembered, or -1. */
  private int entityId = -1;
  /** The table whose selected member has its details shown, remembered for the classifier {@link #entityId}. */
  private Section detailSection;
  /** The control to focus and the cell to edit after a change, or {@code null}. */
  private Focus focus;
  /** Whether the tables are being reloaded or restored: their changes of selection are then not remembered. */
  private boolean restoring;
  /** Incremented whenever the tables are built or cleared, to detect a rebuild of the panel during a record. */
  private int generation;
  /** The form being filled. */
  private GridPane form;
  /** The next row of the form. */
  private int row;
  /** The classifier shown, or {@code null}. */
  private Classifier classifier;
  /** The table of the attributes built last, or {@code null}. */
  private TableView<Property> attributes;
  /** The table of the operations built last, or {@code null}. */
  private TableView<Operation> methods;
  /** The table of the parameters built last, or {@code null}. */
  private TableView<Parameter> parameters;
  /** The table of the receptions built last, or {@code null}. */
  private TableView<Reception> receptions;
  /** The table of the literals built last, or {@code null}. */
  private TableView<EnumerationLiteral> values;
  /** The place of the form of the details built last, or {@code null}. */
  private VBox detailsBox;

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Creates the tables.
   *
   * @param messages the texts of the user interface.
   * @param recordAction records the end of an action, by the key of its name.
   */
  MemberTables(final Messages messages, final Consumer<String> recordAction) {
    this.messages = messages;
    this.recordAction = recordAction;
    this.details = new MemberDetails(messages);
  }

  // *******************************************************************************************************************
  // Building
  // *******************************************************************************************************************

  /**
   * Forgets the tables built last, before the panel is filled again.
   */
  void clear() {
    generation++;
    classifier = null;
    detailsBox = null;
    tables.clear();
    buttons.clear();
  }

  /**
   * Adds the tables of the members of a classifier to a form.
   *
   * @param target the form, a grid of two columns.
   * @param firstRow the first free row of the form.
   * @param shown the classifier.
   *
   * @return the next free row of the form.
   */
  int fill(final GridPane target, final int firstRow, final Classifier shown) {
    clear();
    form = target;
    row = firstRow;
    if (shown.getId() != entityId) {
      entityId = shown.getId();
      selected.clear();
      detailSection = null;
    }
    classifier = shown;
    switch (shown) {
      case SimpleClassifier simple -> simpleTables(simple);
      case Enumeration enumeration -> valuesTable(enumeration);
    }
    detailsBox = new VBox();
    detailsBox.setManaged(false);
    addWide(detailsBox);
    return row;
  }

  /**
   * Adds the tables of the members of a class, an interface or another simple classifier: its attributes, its
   * operations, the parameters of the selected operation and, for a class, its receptions.
   *
   * @param simple the classifier.
   */
  private void simpleTables(final SimpleClassifier simple) {
    attributesTable(simple);
    methodsTable(simple);
    parametersTable();
    if (simple instanceof UmlClass umlClass) {
      receptionsTable(umlClass);
    }
  }

  /**
   * Builds the table of the attributes of a class or an interface: name, type, visibility, constant and static (fixed
   * for an interface).
   *
   * @param simple the classifier.
   */
  private void attributesTable(final SimpleClassifier simple) {
    final Section section = Section.ATTRIBUTES;
    final TableView<Property> table = table(section, "properties.attributes", simple.getAttributes(), ROWS);
    final TableColumn<Property, Boolean> statics = checkColumn(table, section, "properties.column.static",
                                                                Property::isStatic, Property::setStatic,
                                                                EDIT_ATTRIBUTE);
    statics.setEditable(!(simple instanceof Interface));
    table.getColumns().setAll(List.of(
        textColumn(section, "properties.column.attribute", NAME_COLUMN, Property::getName,
                   (text, index) -> simple.getAttributes().get(index).setName(text), EDIT_ATTRIBUTE),
        textColumn(section, TYPE_HEADER, TYPE_COLUMN, attribute -> attribute.getType().text(),
                   (text, index) -> simple.getAttributes().get(index).setType(new Type(text)), EDIT_ATTRIBUTE),
        visibilityColumn(table, section, Property::getVisibility, Property::setVisibility, EDIT_ATTRIBUTE),
        checkColumn(table, section, "properties.column.constant", Property::isReadOnly, Property::setReadOnly,
                    EDIT_ATTRIBUTE),
        statics));
    attributes = table;
    buttons(table, section,
            (index, offset) -> simple.moveAttribute(simple.getAttributes().get(index), offset),
            index -> simple.removeAttribute(simple.getAttributes().get(index)),
            index -> simple.addAttribute(simple.getAttributes().get(index).copy(), index + 1),
            button(section, ADD, ADD_TEXT, "menu.add.attribute", () -> {
              simple.addAttribute(new Property(messages.get("default.attribute"), new Type(DEFAULT_TYPE)));
              added(table, section, simple.getAttributes().size() - 1, "action.add.attribute");
            }));
  }

  /**
   * Builds the table of the operations of a class or an interface: name, return type (fixed for a constructor),
   * visibility, abstract (fixed for an interface) and static; a class can add constructors.
   *
   * @param simple the classifier.
   */
  private void methodsTable(final SimpleClassifier simple) {
    final Section section = Section.METHODS;
    final TableView<Operation> table = table(section, "properties.methods", simple.getOperations(), ROWS);
    final TableColumn<Operation, Boolean> abstracts = checkColumn(table, section, "properties.abstract",
                                                                  Operation::isAbstract, Operation::setAbstract,
                                                                  EDIT_METHOD);
    abstracts.setEditable(!(simple instanceof Interface));
    table.getColumns().setAll(List.of(
        textColumn(section, "properties.column.method", NAME_COLUMN, Operation::getName,
                   (text, index) -> simple.getOperations().get(index).setName(text), EDIT_METHOD),
        textColumn(section, TYPE_HEADER, TYPE_COLUMN, method -> method.getReturnType().text(),
                   (text, index) -> simple.getOperations().get(index).setReturnType(new Type(text)), EDIT_METHOD),
        visibilityColumn(table, section, Operation::getVisibility, Operation::setVisibility, EDIT_METHOD),
        abstracts,
        checkColumn(table, section, "properties.column.static", Operation::isStatic, Operation::setStatic,
                    EDIT_METHOD)));
    methods = table;
    final List<Button> adds = new ArrayList<>();
    adds.add(button(section, ADD, ADD_TEXT, "menu.add.method", () -> {
      simple.addOperation(new Operation(messages.get("default.method"), Type.VOID, Visibility.PUBLIC));
      added(table, section, simple.getOperations().size() - 1, "action.add.method");
    }));
    if (simple instanceof UmlClass) {
      adds.add(button(section, CONSTRUCTOR, "properties.button.constructor", "properties.tooltip.constructor", () -> {
        simple.addOperation(Operation.constructor(simple.getName(), Visibility.PUBLIC));
        added(table, section, simple.getOperations().size() - 1, "action.add.constructor");
      }));
    }
    buttons(table, section,
            (index, offset) -> simple.moveOperation(simple.getOperations().get(index), offset),
            index -> simple.removeOperation(simple.getOperations().get(index)),
            index -> simple.addOperation(simple.getOperations().get(index).copy(), index + 1),
            adds.toArray(Button[]::new));
    table.getSelectionModel().selectedIndexProperty().addListener((observable, before, after) -> {
      if (!restoring) {
        selected.put(Section.PARAMETERS, -1);
      }
      showParameters();
    });
  }

  /**
   * Builds the table of the parameters of the selected operation: name and type.
   */
  private void parametersTable() {
    final Section section = Section.PARAMETERS;
    final TableView<Operation> owners = methods;
    final TableView<Parameter> table = table(section, "properties.parameters", List.of(), PARAMETER_ROWS);
    table.getColumns().setAll(List.of(
        textColumn(section, "properties.column.parameter", NAME_COLUMN, Parameter::name,
                   (text, index) -> changeParameters(owners, list -> list.set(index, new Parameter(text,
                                                                                         list.get(index).type()))),
                   EDIT_METHOD),
        textColumn(section, TYPE_HEADER, TYPE_COLUMN, parameter -> parameter.type().text(),
                   (text, index) -> changeParameters(owners, list -> list.set(index, new Parameter(
                       list.get(index).name(), new Type(text)))),
                   EDIT_METHOD)));
    parameters = table;
    buttons(table, section,
            (index, offset) -> changeParameters(owners, list -> Collections.swap(list, index, index + offset)),
            index -> changeParameters(owners, list -> list.remove(index)), null,
            button(section, ADD, ADD_TEXT, "properties.tooltip.parameter", () -> {
              final int index = owners.getSelectionModel().getSelectedItem().getParameters().size();
              changeParameters(owners, list -> list.add(new Parameter(messages.get("default.parameter"),
                                                                      new Type(DEFAULT_TYPE))));
              added(table, section, index, "action.add.parameter");
            }));
    showParameters();
  }

  /**
   * Builds the table of the receptions of a class: the name of the signal received and the visibility.
   *
   * @param umlClass the class.
   */
  private void receptionsTable(final UmlClass umlClass) {
    final Section section = Section.RECEPTIONS;
    final TableView<Reception> table = table(section, "properties.receptions", umlClass.getReceptions(), ROWS);
    table.getColumns().setAll(List.of(
        textColumn(section, "properties.column.reception", NAME_COLUMN, Reception::getName,
                   (text, index) -> umlClass.getReceptions().get(index).setName(text), EDIT_RECEPTION),
        visibilityColumn(table, section, Reception::getVisibility, Reception::setVisibility, EDIT_RECEPTION)));
    receptions = table;
    buttons(table, section,
            (index, offset) -> umlClass.moveReception(umlClass.getReceptions().get(index), offset),
            index -> umlClass.removeReception(umlClass.getReceptions().get(index)),
            index -> umlClass.addReception(umlClass.getReceptions().get(index).copy(), index + 1),
            button(section, ADD, ADD_TEXT, "properties.tooltip.reception", () -> {
              umlClass.addReception(new Reception(messages.get("default.reception")));
              added(table, section, umlClass.getReceptions().size() - 1, "action.add.reception");
            }));
  }

  /**
   * Builds the table of the literals of an enumeration.
   *
   * @param enumeration the enumeration.
   */
  private void valuesTable(final Enumeration enumeration) {
    final Section section = Section.VALUES;
    final TableView<EnumerationLiteral> table = table(section, "properties.values", enumeration.getLiterals(), ROWS);
    table.getColumns().setAll(List.of(
        textColumn(section, "properties.column.value", NAME_COLUMN, EnumerationLiteral::getName,
                   (text, index) -> enumeration.getLiterals().get(index).setName(text), "action.edit.value")));
    values = table;
    buttons(table, section,
            (index, offset) -> enumeration.moveLiteral(enumeration.getLiterals().get(index), offset),
            index -> enumeration.removeLiteral(enumeration.getLiterals().get(index)),
            index -> enumeration.addLiteral(new EnumerationLiteral(enumeration.getLiterals().get(index).getName()),
                                            index + 1),
            button(section, ADD, ADD_TEXT, "menu.add.value", () -> {
              enumeration.addLiteral(new EnumerationLiteral(messages.get("default.value")));
              added(table, section, enumeration.getLiterals().size() - 1, "action.add.value");
            }));
  }

  /**
   * Adds the header and a table to the form, the table editable, of the height of a number of rows, with a label for
   * its errors (kept in its properties).
   *
   * @param section the section of the table.
   * @param headerKey the key of its header, also its accessible text.
   * @param items its rows.
   * @param rows the number of rows shown without scrolling, header included.
   * @param <S> the type of the rows.
   *
   * @return the table, without columns.
   */
  private <S> TableView<S> table(final Section section, final String headerKey, final List<S> items, final int rows) {
    final TableView<S> table = new TableView<>();
    table.setId(section.id());
    table.setEditable(true);
    table.setFixedCellSize(ROW_HEIGHT);
    table.setPrefHeight(ROW_HEIGHT * rows);
    table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
    table.setPlaceholder(new Label(messages.get("properties.empty")));
    table.getItems().setAll(items);
    final Label header = new Label(messages.get(headerKey));
    header.getStyleClass().add("group-header");
    header.setLabelFor(table);
    table.setAccessibleText(header.getText());
    final Label error = new Label();
    error.getStyleClass().add("field-error");
    error.setWrapText(true);
    error.setVisible(false);
    error.setManaged(false);
    table.getProperties().put(ERROR, error);
    GridPane.setHgrow(table, Priority.ALWAYS);
    addWide(header);
    addWide(table);
    addWide(error);
    tables.put(section, table);
    return table;
  }

  /**
   * Adds a node across the columns of the form, on a new row.
   *
   * @param node the node.
   */
  private void addWide(final Node node) {
    form.add(node, 0, row, COLUMNS, 1);
    row++;
  }

  /**
   * Adds the buttons of a table to the form: its buttons that add rows, then duplicate (as Slyum 5.x), up, down and
   * remove, enabled by the selection; remembers the selection of the table.
   *
   * @param table the table.
   * @param section its section.
   * @param mover moves a row in the model.
   * @param remover removes a row from the model.
   * @param duplicator inserts a copy of a row after it in the model, or {@code null} for no button that duplicates.
   * @param adds the buttons that add rows.
   * @param <S> the type of the rows.
   */
  private <S> void buttons(final TableView<S> table, final Section section, final Mover mover,
                           final IntConsumer remover, final IntConsumer duplicator, final Button... adds) {
    final Button up = button(section, UP, "properties.button.up", "properties.tooltip.up",
                             () -> move(table, section, mover, -1));
    final Button down = button(section, DOWN, "properties.button.down", "properties.tooltip.down",
                               () -> move(table, section, mover, 1));
    final Button remove = button(section, REMOVE, "properties.button.remove", "properties.tooltip.remove",
                                 () -> remove(table, section, remover));
    final FlowPane bar = new FlowPane(adds);
    final Button duplicate = button(section, DUPLICATE, "properties.button.duplicate", "properties.tooltip.duplicate",
                                    () -> duplicate(table, section, duplicator));
    if (duplicator != null) {
      bar.getChildren().add(duplicate);
    }
    bar.getChildren().addAll(up, down, remove);
    bar.getStyleClass().add("table-buttons");
    addWide(bar);
    final Runnable update = () -> {
      final int index = table.getSelectionModel().getSelectedIndex();
      duplicate.setDisable(index < 0);
      up.setDisable(index <= 0);
      down.setDisable(index < 0 || index >= table.getItems().size() - 1);
      remove.setDisable(index < 0);
    };
    update.run();
    table.getSelectionModel().selectedIndexProperty().addListener((observable, before, after) -> {
      update.run();
      if (!restoring) {
        selected.put(section, after.intValue());
        if (after.intValue() >= 0) {
          detail(section);
        }
        showDetails();
      }
    });
  }

  /**
   * Creates a button of a table, with its tooltip, also its accessible text.
   *
   * @param section the section of the table.
   * @param suffix the suffix of its identifier.
   * @param textKey the key of its text.
   * @param tipKey the key of its tooltip.
   * @param action its action.
   *
   * @return the button.
   */
  private Button button(final Section section, final String suffix, final String textKey, final String tipKey,
                        final Runnable action) {
    final Button button = new Button(messages.get(textKey));
    button.setId(section.id(suffix));
    button.setMnemonicParsing(false);
    final String tip = messages.get(tipKey);
    button.setTooltip(new Tooltip(tip));
    button.setAccessibleText(tip);
    button.setOnAction(event -> action.run());
    buttons.put(button.getId(), button);
    return button;
  }

  /**
   * Creates a column of names or types, edited in a field.
   *
   * @param section the section of the table.
   * @param key the key of its header.
   * @param column its index in the table.
   * @param value gives the text of a row.
   * @param apply applies a text (stripped) to the row of an index; may throw a {@link ModelException}.
   * @param actionKey the key of the name of the action.
   * @param <S> the type of the rows.
   *
   * @return the column.
   */
  private <S> TableColumn<S, String> textColumn(final Section section, final String key, final int column,
                                                final Function<S, String> value, final ObjIntConsumer<String> apply,
                                                final String actionKey) {
    final TableColumn<S, String> result = new TableColumn<>(messages.get(key));
    result.setCellValueFactory(data -> new ReadOnlyStringWrapper(value.apply(data.getValue())));
    final TextColumn spec = new TextColumn(section, column, apply, actionKey);
    result.setCellFactory(owner -> new MemberTextCell<S>(item -> editable(item, column),
                                                         (table, index, previous, text, step) ->
                                                             commitText(table, spec, index, previous, text, step)));
    return result;
  }

  /**
   * Creates the column of the visibilities, chosen in a list.
   *
   * @param table the table.
   * @param section its section.
   * @param value gives the visibility of a row.
   * @param apply applies a visibility to a row.
   * @param actionKey the key of the name of the action.
   * @param <S> the type of the rows.
   *
   * @return the column.
   */
  private <S> TableColumn<S, Visibility> visibilityColumn(final TableView<S> table, final Section section,
                                                          final Function<S, Visibility> value,
                                                          final BiConsumer<S, Visibility> apply,
                                                          final String actionKey) {
    final TableColumn<S, Visibility> result = new TableColumn<>(messages.get("properties.visibility"));
    result.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(value.apply(data.getValue())));
    result.setCellFactory(ComboBoxTableCell.forTableColumn(PropertiesPanel.converter(messages, "visibility."),
                                                           Visibility.values()));
    result.setOnEditCommit(event -> {
      apply.accept(event.getRowValue(), event.getNewValue());
      changed(table, section, event.getTablePosition().getRow(), null, null, actionKey);
    });
    return result;
  }

  /**
   * Creates a column of flags, edited by a check box (disabled for a constructor).
   *
   * @param table the table.
   * @param section its section.
   * @param key the key of its header.
   * @param value gives the flag of a row.
   * @param apply applies a flag to a row; may throw a {@link ModelException}.
   * @param actionKey the key of the name of the action.
   * @param <S> the type of the rows.
   *
   * @return the column.
   */
  private <S> TableColumn<S, Boolean> checkColumn(final TableView<S> table, final Section section, final String key,
                                                  final Predicate<S> value, final BiConsumer<S, Boolean> apply,
                                                  final String actionKey) {
    final TableColumn<S, Boolean> result = new TableColumn<>(messages.get(key));
    result.setCellValueFactory(data -> {
      final S item = data.getValue();
      final BooleanProperty flag = new SimpleBooleanProperty(value.test(item));
      flag.addListener((observable, before, after) -> {
        final int index = table.getItems().indexOf(item);
        if (attempt(table, () -> apply.accept(item, after))) {
          changed(table, section, index, null, null, actionKey);
        }
      });
      return flag;
    });
    result.setCellFactory(owner -> new CheckCell<>());
    return result;
  }

  // *******************************************************************************************************************
  // Changes
  // *******************************************************************************************************************

  /**
   * Changes the parameters of the operation selected in a table.
   *
   * @param owners the table of the operations.
   * @param change changes a copy of the parameters, which then replaces them.
   */
  private static void changeParameters(final TableView<Operation> owners,
                                       final Consumer<List<Parameter>> change) {
    final Operation operation = owners.getSelectionModel().getSelectedItem();
    final List<Parameter> list = new ArrayList<>(operation.getParameters());
    change.accept(list);
    operation.setParameters(list);
  }

  /**
   * Ends the addition of a row: selects it and edits its name.
   *
   * @param table the table.
   * @param section its section.
   * @param index the index of the new row.
   * @param actionKey the key of the name of the action.
   */
  private void added(final TableView<?> table, final Section section, final int index, final String actionKey) {
    changed(table, section, index, null, new Edit(section, index, NAME_COLUMN), actionKey);
  }

  /**
   * Moves the selected row of a table, which stays selected, the button keeping the focus.
   *
   * @param table the table.
   * @param section its section.
   * @param mover moves a row in the model.
   * @param offset -1 to move it up, 1 to move it down.
   */
  private void move(final TableView<?> table, final Section section, final Mover mover, final int offset) {
    final int index = table.getSelectionModel().getSelectedIndex();
    mover.move(index, offset);
    changed(table, section, index + offset, section.id(offset < 0 ? UP : DOWN), null, "action.move");
  }

  /**
   * Inserts a copy of the selected row of a table after it, as Slyum 5.x; the copy is selected, the button keeping the
   * focus.
   *
   * @param table the table.
   * @param section its section.
   * @param duplicator inserts a copy of a row after it in the model.
   */
  private void duplicate(final TableView<?> table, final Section section, final IntConsumer duplicator) {
    final int index = table.getSelectionModel().getSelectedIndex();
    duplicator.accept(index);
    changed(table, section, index + 1, section.id(DUPLICATE), null, "action.duplicate.member");
  }

  /**
   * Removes the selected row of a table; the row that takes its place is selected.
   *
   * @param table the table.
   * @param section its section.
   * @param remover removes a row from the model.
   */
  private void remove(final TableView<?> table, final Section section, final IntConsumer remover) {
    final int index = table.getSelectionModel().getSelectedIndex();
    remover.accept(index);
    // The rows of the table are not reloaded yet: the row taking the place of the last one is the one before it.
    final int remaining = table.getItems().size() - 1;
    changed(table, section, Math.min(index, remaining - 1), section.id(REMOVE), null, "action.delete");
  }

  /**
   * Applies a change of the model asked by a table; a change rejected by the model is shown under the table and its
   * rows are shown again as they are.
   *
   * @param table the table.
   * @param change the change; may throw a {@link ModelException}.
   *
   * @return {@code true} if the model accepted the change.
   */
  private boolean attempt(final TableView<?> table, final Runnable change) {
    try {
      change.run();
      return true;
    } catch (final ModelException e) {
      final Label error = (Label) table.getProperties().get(ERROR);
      final String message = messages.error(e);
      error.setText(message);
      error.setVisible(true);
      error.setManaged(true);
      if (!table.getStyleClass().contains(ERROR_STYLE)) {
        table.getStyleClass().add(ERROR_STYLE);
      }
      table.setTooltip(new Tooltip(message));
      table.refresh();
      return false;
    }
  }

  /**
   * Ends a change of the model made from a table: clears its error, remembers its state (if it is still the table
   * shown), the member changed having its details shown, records the action, then shows the rows again and restores
   * the state if the record did not rebuild the panel.
   *
   * @param table the table.
   * @param section its section.
   * @param index the row to select, or -1.
   * @param focusId the identifier of the button to focus, or {@code null} for the table.
   * @param next the cell to edit, or {@code null}.
   * @param actionKey the key of the name of the action.
   */
  private void changed(final TableView<?> table, final Section section, final int index, final String focusId,
                       final Edit next, final String actionKey) {
    final Label error = (Label) table.getProperties().get(ERROR);
    error.setVisible(false);
    error.setManaged(false);
    table.getStyleClass().remove(ERROR_STYLE);
    table.setTooltip(null);
    if (tables.get(section) == table) {
      detail(section);
      selected.put(section, index);
      focus = new Focus(section, focusId, next);
    }
    final int before = generation;
    recordAction.accept(actionKey);
    if (generation == before) {
      reload();
      restore();
    }
  }

  /**
   * Applies the text of a cell validated in a field if it changed, then edits the next cell if asked; a text rejected
   * by the model reverts the cell.
   *
   * @param table the table of the cell.
   * @param spec the column of the cell.
   * @param index the index of the row of the cell.
   * @param previous the text of the cell before the edition.
   * @param text the text of the field, stripped.
   * @param step 1 to edit the next cell, -1 the previous one, 0 none.
   * @param <S> the type of the rows.
   */
  private <S> void commitText(final TableView<S> table, final TextColumn spec, final int index, final String previous,
                              final String text, final int step) {
    final Edit next = step == 0 ? null : next(table, spec.section(), index, spec.column(), step);
    if (text.equals(previous)) {
      if (next != null) {
        editCell(table, next.row(), next.column());
      }
      return;
    }
    if (attempt(table, () -> spec.apply().accept(text, index))) {
      changed(table, spec.section(), index, null, next, spec.actionKey());
    }
  }

  /**
   * Shows again the rows of the tables built last, from the model; their selection is cleared, to be restored.
   */
  private void reload() {
    restoring = true;
    if (classifier instanceof SimpleClassifier simple) {
      attributes.getSelectionModel().clearSelection();
      attributes.getItems().setAll(simple.getAttributes());
      methods.getSelectionModel().clearSelection();
      methods.getItems().setAll(simple.getOperations());
    }
    if (classifier instanceof UmlClass umlClass) {
      receptions.getSelectionModel().clearSelection();
      receptions.getItems().setAll(umlClass.getReceptions());
    }
    if (classifier instanceof Enumeration enumeration) {
      values.getSelectionModel().clearSelection();
      values.getItems().setAll(enumeration.getLiterals());
    }
    restoring = false;
    tables.values().forEach(TableView::refresh);
  }

  /**
   * Shows the parameters of the selected operation; a parameter can be added only to a selected operation.
   */
  private void showParameters() {
    final Operation operation = methods.getSelectionModel().getSelectedItem();
    parameters.getSelectionModel().clearSelection();
    parameters.getItems().setAll(operation == null ? List.of() : operation.getParameters());
    buttons.get(Section.PARAMETERS.id(ADD)).setDisable(operation == null);
  }

  // *******************************************************************************************************************
  // State
  // *******************************************************************************************************************

  /**
   * Applies the remembered state to the tables built last: selects their rows (the operation before its parameters),
   * focuses the control of the last change (its table if the button is disabled now) and edits the cell asked.
   */
  void restore() {
    final Focus pending = focus;
    focus = null;
    if (classifier != null) {
      restoring = true;
      tables.forEach((section, table) -> select(table, selected.getOrDefault(section, -1)));
      restoring = false;
      showDetails();
      restoreFocus(pending);
    }
  }

  /**
   * Focuses the control of the last change, its table if the control is disabled now, and edits the cell asked.
   *
   * @param pending the state of the last change, or {@code null} for none.
   */
  private void restoreFocus(final Focus pending) {
    if (pending == null) {
      return;
    }
    final Node control = pending.id() == null ? null : control(pending.id());
    if (control == null || control.isDisabled()) {
      tables.get(pending.section()).requestFocus();
    } else {
      control.requestFocus();
    }
    if (pending.edit() != null) {
      final Edit next = pending.edit();
      editCell(tables.get(next.section()), next.row(), next.column());
    }
  }

  /**
   * Makes the selected member of a table the one whose details are shown, unless it is a literal of an enumeration,
   * which has no details, its name being its only part.
   *
   * @param section the section of the table.
   */
  private void detail(final Section section) {
    if (section != Section.VALUES) {
      detailSection = section;
    }
  }

  /**
   * Returns a control that can get the focus back after a change: a button of a table or a field of the details.
   *
   * @param id the identifier of the control.
   *
   * @return the control, or {@code null} if there is none of this identifier.
   */
  private Node control(final String id) {
    final Button button = buttons.get(id);
    return button == null ? details.control(id) : button;
  }

  /**
   * Shows the form of the details of the member selected in the table {@link #detailSection}, or nothing when it has
   * no selected row.
   */
  private void showDetails() {
    final TableView<?> table = detailSection == null ? null : tables.get(detailSection);
    final Object member = table == null ? null : table.getSelectionModel().getSelectedItem();
    final Node shownForm = member == null ? null : detailsOf(member, table.getSelectionModel().getSelectedIndex());
    detailsBox.getChildren().setAll(shownForm == null ? List.of() : List.of(shownForm));
    detailsBox.setManaged(shownForm != null);
  }

  /**
   * Builds the form of the details of a member.
   *
   * @param member the member: an attribute, an operation, a parameter of the selected operation or a reception.
   * @param index the index of its row in its table.
   *
   * @return the form.
   */
  private Node detailsOf(final Object member, final int index) {
    return switch (member) {
      case Property attribute -> details.attribute(
          attribute, id -> changed(attributes, Section.ATTRIBUTES, index, id, null, EDIT_ATTRIBUTE));
      case Operation operation -> details.operation(
          operation, id -> changed(methods, Section.METHODS, index, id, null, EDIT_METHOD));
      case Parameter parameter -> details.parameter(
          parameter, replaced -> changeParameters(methods, list -> list.set(index, replaced)),
          id -> changed(parameters, Section.PARAMETERS, index, id, null, EDIT_METHOD));
      default -> details.reception(
          (Reception) member, id -> changed(receptions, Section.RECEPTIONS, index, id, null, EDIT_RECEPTION));
    };
  }

  /**
   * Selects a row of a table, or clears its selection when the row does not exist (any more).
   *
   * @param table the table.
   * @param index the index of the row.
   */
  private static void select(final TableView<?> table, final int index) {
    if (index >= 0 && index < table.getItems().size()) {
      table.getSelectionModel().select(index);
      table.scrollTo(index);
    } else {
      table.getSelectionModel().clearSelection();
    }
  }

  /**
   * Selects a row of a table and edits one of its cells.
   *
   * @param table the table.
   * @param index the index of the row.
   * @param column the index of the column.
   * @param <S> the type of the rows.
   */
  private static <S> void editCell(final TableView<S> table, final int index, final int column) {
    table.getSelectionModel().select(index);
    table.scrollTo(index);
    table.requestFocus();
    table.edit(index, table.getColumns().get(column));
  }

  /**
   * Returns the next name or type that can be edited in a table.
   *
   * @param table the table.
   * @param section its section.
   * @param index the row of the cell edited.
   * @param column the column of the cell edited.
   * @param step 1 for the next cell, -1 for the previous one.
   *
   * @return the cell, or {@code null} if there is none.
   */
  private static Edit next(final TableView<?> table, final Section section, final int index, final int column,
                           final int step) {
    final int columns = section.textColumns();
    final int size = table.getItems().size() * columns;
    for (int position = index * columns + column + step; position >= 0 && position < size; position += step) {
      if (editable(table.getItems().get(position / columns), position % columns)) {
        return new Edit(section, position / columns, position % columns);
      }
    }
    return null;
  }

  /**
   * Tells whether a name or a type of a row can be edited: the return type of a constructor cannot.
   *
   * @param item the row.
   * @param column the index of the column.
   *
   * @return {@code true} if it can be edited.
   */
  private static boolean editable(final Object item, final int column) {
    return column != TYPE_COLUMN || !isConstructor(item);
  }

  /**
   * Tells whether a row is a constructor.
   *
   * @param item the row.
   *
   * @return {@code true} if it is an operation that is a constructor.
   */
  private static boolean isConstructor(final Object item) {
    return item instanceof Operation operation && operation.isConstructor();
  }

  // *******************************************************************************************************************
  // Types
  // *******************************************************************************************************************

  /**
   * Moves a row of a table in the model.
   */
  @FunctionalInterface
  private interface Mover {

    /**
     * Moves a row.
     *
     * @param index the index of the row.
     * @param offset -1 to move it up, 1 to move it down; the row exists at the index reached.
     */
    void move(int index, int offset);

  }

  /**
   * The tables of the members, in the order in which their state is restored.
   */
  private enum Section {

    /** The attributes of a class or an interface. */
    ATTRIBUTES("attributes", 2),
    /** The operations of a class or an interface. */
    METHODS("methods", 2),
    /** The parameters of the selected operation. */
    PARAMETERS("parameters", 2),
    /** The receptions of a class. */
    RECEPTIONS("receptions", 1),
    /** The literals of an enumeration. */
    VALUES("values", 1);

    /** The identifier of the table, the prefix of the identifiers of its buttons. */
    private final String id;
    /** The number of columns edited in a field, the first ones of the table. */
    private final int textColumns;

    /**
     * Creates a section.
     *
     * @param id the identifier of the table.
     * @param textColumns the number of columns edited in a field.
     */
    Section(final String id, final int textColumns) {
      this.id = id;
      this.textColumns = textColumns;
    }

    /**
     * Returns the identifier of the table.
     *
     * @return the identifier.
     */
    String id() {
      return id;
    }

    /**
     * Returns the identifier of a button of the table.
     *
     * @param suffix the suffix of the button.
     *
     * @return the identifier.
     */
    String id(final String suffix) {
      return id + "-" + suffix;
    }

    /**
     * Returns the number of columns edited in a field.
     *
     * @return the number of columns, the first ones of the table.
     */
    int textColumns() {
      return textColumns;
    }

  }

  /**
   * A cell to edit.
   *
   * @param section the section of the table.
   * @param row the index of the row.
   * @param column the index of the column.
   */
  private record Edit(Section section, int row, int column) {
  }

  /**
   * The control to focus and the cell to edit after a change.
   *
   * @param section the section of the table changed, focused when the button is missing or disabled.
   * @param id the identifier of the button to focus, or {@code null} for the table.
   * @param edit the cell to edit, or {@code null}.
   */
  private record Focus(Section section, String id, Edit edit) {
  }

  /**
   * A column of names or types, edited in a field.
   *
   * @param section the section of the table.
   * @param column the index of the column.
   * @param apply applies a text (stripped) to the row of an index; may throw a {@link ModelException}.
   * @param actionKey the key of the name of the action.
   */
  private record TextColumn(Section section, int column, ObjIntConsumer<String> apply, String actionKey) {
  }

  /**
   * A cell of a flag, edited by a check box disabled for a constructor (whose flags are fixed) and when its column is
   * not editable.
   *
   * @param <S> the type of the rows.
   */
  private static final class CheckCell<S> extends CheckBoxTableCell<S, Boolean> {

    /**
     * Creates a cell.
     */
    CheckCell() {
      // The cell has no state of its own.
    }

    /**
     * Shows a flag; the cell is editable if it is not empty and its row is not a constructor.
     *
     * @param item the flag.
     * @param empty whether the cell is empty.
     */
    @Override
    public void updateItem(final Boolean item, final boolean empty) {
      super.updateItem(item, empty);
      setEditable(!empty && !isConstructor(getTableView().getItems().get(getIndex())));
    }

  }

}
