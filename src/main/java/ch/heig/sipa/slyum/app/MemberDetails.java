package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.app.diagram.EditFields;
import ch.heig.sipa.slyum.model.uml.FeatureNotation;
import ch.heig.sipa.slyum.model.uml.Multiplicity;
import ch.heig.sipa.slyum.model.uml.Operation;
import ch.heig.sipa.slyum.model.uml.Parameter;
import ch.heig.sipa.slyum.model.uml.ParameterDirectionKind;
import ch.heig.sipa.slyum.model.uml.ParameterProperty;
import ch.heig.sipa.slyum.model.uml.Property;
import ch.heig.sipa.slyum.model.uml.Reception;
import ch.heig.sipa.slyum.model.uml.Type;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.util.StringConverter;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * The form of the details of the member selected in the tables of the properties panel (D22 of the plan of the class
 * diagram): every part of an attribute (§9.5.4), of an operation (§9.6.4), of a parameter (§9.4.4) or of a reception
 * (§10.3.4) that its table does not edit, the tables keeping the main parts (name, type, visibility and flags).
 *
 * <p>Each field is applied as the other fields of the panel: a text or a cardinality on Enter or when the focus leaves
 * it, rejected by the model with an error style and a tooltip giving the reason ({@link EditFields}); a check box or a
 * choice at once. A list (subsetted and redefined properties, constraints, raised exceptions, parameters of a
 * reception) is typed as in the diagram, separated by commas ({@link FeatureNotation#split(String)}). After a change,
 * the form tells its owner the identifier of the control to focus again, so that the panel, rebuilt by the record of
 * the change, gives the focus back to it, or to the control of the form that took it.</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
final class MemberDetails {

  /** The prefix of the identifiers of the controls of the form. */
  public static final String PREFIX = "details-";
  /** The style class of the form. */
  private static final String STYLE = "member-details";
  /** The number of columns of the form: the labels, then the controls. */
  private static final int COLUMNS = 2;
  /** The separator of the items of a list, as written in the diagram. */
  private static final String LIST_SEPARATOR = ", ";
  /** The key of the label of a default value. */
  private static final String DEFAULT = "properties.details.default";
  /** The key of the label of the order of the values. */
  private static final String ORDERED = "properties.details.ordered";
  /** The key of the label of the uniqueness of the values. */
  private static final String UNIQUE = "properties.details.unique";
  /** The key of the label of the redefined members. */
  private static final String REDEFINES = "properties.details.redefines";
  /** The key of the label of the constraints. */
  private static final String CONSTRAINTS = "properties.details.constraints";
  /** The key of the label of the direction of a parameter. */
  private static final String DIRECTION = "properties.details.direction";

  /** The texts of the user interface. */
  private final Messages messages;
  /** The controls of the form built last, by identifier. */
  private final Map<String, Node> controls = new HashMap<>();
  /** The form being filled. */
  private GridPane form;
  /** The next row of the form. */
  private int row;
  /** Told the identifier of the control to focus after a change, or {@code null}. */
  private Consumer<String> changed;

  /**
   * Creates the form.
   *
   * @param messages the texts of the user interface.
   */
  MemberDetails(final Messages messages) {
    this.messages = messages;
  }

  /**
   * Returns a control of the form built last.
   *
   * @param id the identifier of the control.
   *
   * @return the control, or {@code null} if the form has none of this identifier.
   */
  Node control(final String id) {
    return controls.get(id);
  }

  /**
   * Builds the form of an attribute: derived, cardinality, default value, derived union, identifier, order,
   * uniqueness, subsetted and redefined properties, constraints.
   *
   * @param attribute the attribute.
   * @param onChange told the identifier of the control to focus after a change.
   *
   * @return the form.
   */
  GridPane attribute(final Property attribute, final Consumer<String> onChange) {
    start("properties.details.attribute", attribute.getName(), onChange);
    check("properties.details.derived", attribute.isDerived(), attribute::setDerived);
    cardinality("properties.multiplicity", attribute.getMultiplicity(), attribute::setMultiplicity);
    text(DEFAULT, attribute.getDefaultValue(), attribute::setDefaultValue);
    check("properties.details.union", attribute.isDerivedUnion(), attribute::setDerivedUnion);
    check("properties.details.id", attribute.isId(), attribute::setId);
    check(ORDERED, attribute.isOrdered(), attribute::setOrdered);
    check(UNIQUE, attribute.isUnique(), attribute::setUnique);
    list("properties.details.subsets", attribute.getSubsetted(), attribute::setSubsetted);
    list(REDEFINES, attribute.getRedefined(), attribute::setRedefined);
    list(CONSTRAINTS, attribute.getConstraints(), attribute::setConstraints);
    return form;
  }

  /**
   * Builds the form of an operation: query, the cardinality, order and uniqueness of its result (not for a
   * constructor, whose result is its class), redefined operations, raised exceptions, constraints.
   *
   * @param operation the operation.
   * @param onChange told the identifier of the control to focus after a change.
   *
   * @return the form.
   */
  GridPane operation(final Operation operation, final Consumer<String> onChange) {
    start("properties.details.method", operation.getName(), onChange);
    check("properties.details.query", operation.isQuery(), operation::setQuery);
    if (!operation.isConstructor()) {
      cardinality("properties.details.result", operation.getResultMultiplicity(),
                  operation::setResultMultiplicity);
      check("properties.details.resultOrdered", operation.isResultOrdered(), operation::setResultOrdered);
      check("properties.details.resultUnique", operation.isResultUnique(), operation::setResultUnique);
    }
    list(REDEFINES, operation.getRedefined(), operation::setRedefined);
    list("properties.details.exceptions", operation.getRaisedExceptions().stream().map(Type::text).toList(),
         names -> operation.setRaisedExceptions(names.stream().map(Type::new).toList()));
    list(CONSTRAINTS, operation.getConstraints(), operation::setConstraints);
    return form;
  }

  /**
   * Builds the form of a parameter: direction, cardinality, default value, order, uniqueness, exception and stream.
   * A parameter cannot be changed: each field replaces it by a copy with the part changed.
   *
   * @param parameter the parameter.
   * @param replace replaces the parameter in its operation; may throw a
   *     {@link ch.heig.sipa.slyum.model.uml.ModelException}.
   * @param onChange told the identifier of the control to focus after a change.
   *
   * @return the form.
   */
  GridPane parameter(final Parameter parameter, final Consumer<Parameter> replace, final Consumer<String> onChange) {
    start("properties.details.parameter", parameter.name(), onChange);
    direction(parameter.direction(), direction -> replace.accept(
        new Parameter(parameter.name(), parameter.type(), direction, parameter.multiplicity(),
                      parameter.defaultValue(), parameter.properties())));
    cardinality("properties.multiplicity", parameter.multiplicity(), multiplicity -> replace.accept(
        new Parameter(parameter.name(), parameter.type(), parameter.direction(), multiplicity,
                      parameter.defaultValue(), parameter.properties())));
    text(DEFAULT, parameter.defaultValue(), value -> replace.accept(
        new Parameter(parameter.name(), parameter.type(), parameter.direction(), parameter.multiplicity(),
                      value, parameter.properties())));
    property(parameter, ORDERED, ParameterProperty.ORDERED, false, replace);
    property(parameter, UNIQUE, ParameterProperty.NONUNIQUE, true, replace);
    property(parameter, "properties.details.exception", ParameterProperty.EXCEPTION, false, replace);
    property(parameter, "properties.details.stream", ParameterProperty.STREAM, false, replace);
    return form;
  }

  /**
   * Builds the form of a reception: its parameters, typed as in the diagram.
   *
   * @param reception the reception.
   * @param onChange told the identifier of the control to focus after a change.
   *
   * @return the form.
   */
  GridPane reception(final Reception reception, final Consumer<String> onChange) {
    start("properties.details.reception", reception.getName(), onChange);
    list("properties.details.parameters", reception.getParameters().stream().map(Parameter::toString).toList(),
         texts -> reception.setParameters(texts.stream().map(Parameter::parse).toList()));
    return form;
  }

  /**
   * Starts a new form, with its header naming the member.
   *
   * @param headerKey the key of the header.
   * @param name the name of the member.
   * @param onChange told the identifier of the control to focus after a change.
   */
  private void start(final String headerKey, final String name, final Consumer<String> onChange) {
    controls.clear();
    form = new GridPane();
    form.getStyleClass().add(STYLE);
    GridPane.setHgrow(form, Priority.ALWAYS);
    row = 0;
    changed = onChange;
    final Label header = new Label(messages.get(headerKey, name));
    header.getStyleClass().add("group-header");
    TruncatedTexts.install(header);
    form.add(header, 0, row, COLUMNS, 1);
    row++;
  }

  /**
   * Adds the check box of a property of a parameter.
   *
   * @param parameter the parameter.
   * @param key the key of the text of the box.
   * @param property the property.
   * @param inverted whether the box is checked when the parameter does not have the property (unique for
   *     {@link ParameterProperty#NONUNIQUE}).
   * @param replace replaces the parameter in its operation.
   */
  private void property(final Parameter parameter, final String key, final ParameterProperty property,
                        final boolean inverted, final Consumer<Parameter> replace) {
    check(key, parameter.has(property) != inverted, checked -> {
      final Set<ParameterProperty> properties = EnumSet.noneOf(ParameterProperty.class);
      properties.addAll(parameter.properties());
      if (Boolean.TRUE.equals(checked) != inverted) {
        properties.add(property);
      } else {
        properties.remove(property);
      }
      replace.accept(new Parameter(parameter.name(), parameter.type(), parameter.direction(),
                                   parameter.multiplicity(), parameter.defaultValue(), properties));
    });
  }

  /**
   * Adds a check box, applied at once.
   *
   * @param key the key of its text, also the source of its identifier.
   * @param value its state.
   * @param apply applies the state.
   */
  private void check(final String key, final boolean value, final Consumer<Boolean> apply) {
    final CheckBox box = new CheckBox(messages.get(key));
    TruncatedTexts.install(box);
    box.setSelected(value);
    register(key, box);
    box.selectedProperty().addListener((observable, before, after) -> {
      apply.accept(after);
      applied(box);
    });
    form.add(box, 1, row);
    row++;
  }

  /**
   * Adds a field of text, applied on Enter or when the focus leaves it.
   *
   * @param key the key of its label, also the source of its identifier.
   * @param value its text.
   * @param apply applies a text; may throw a {@link ch.heig.sipa.slyum.model.uml.ModelException}.
   */
  private void text(final String key, final String value, final Consumer<String> apply) {
    final TextField field = new TextField(value);
    register(key, field);
    EditFields.applyOnCommit(field, text -> apply.accept(text.strip()), messages::error, () -> applied(field));
    add(key, field);
  }

  /**
   * Adds a field of a list, its items separated by commas.
   *
   * @param key the key of its label, also the source of its identifier.
   * @param items the items.
   * @param apply applies the items typed, stripped, the blank ones left out; may throw a
   *     {@link ch.heig.sipa.slyum.model.uml.ModelException}.
   */
  private void list(final String key, final List<String> items, final Consumer<List<String>> apply) {
    text(key, String.join(LIST_SEPARATOR, items), text -> apply.accept(FeatureNotation.split(text)));
  }

  /**
   * Adds the field of a cardinality: one of the usual ones, or typed.
   *
   * @param key the key of its label, also the source of its identifier.
   * @param value the cardinality.
   * @param apply applies a cardinality; may throw a {@link ch.heig.sipa.slyum.model.uml.ModelException}.
   */
  private void cardinality(final String key, final Multiplicity value, final Consumer<Multiplicity> apply) {
    final ComboBox<String> box = EditFields.cardinality(value.toString());
    register(key, box);
    EditFields.applyOnCommit(box, text -> apply.accept(Multiplicity.parse(text)), messages::error,
                             () -> applied(box));
    add(key, box);
  }

  /**
   * Adds the choice of the direction of a parameter, its keywords not translated (AGENTS.md §12), applied at once.
   *
   * @param value the direction.
   * @param apply applies a direction.
   */
  private void direction(final ParameterDirectionKind value, final Consumer<ParameterDirectionKind> apply) {
    final ComboBox<ParameterDirectionKind> box = new ComboBox<>();
    box.getItems().setAll(ParameterDirectionKind.values());
    box.setValue(value);
    box.setConverter(keywords());
    register(DIRECTION, box);
    box.valueProperty().addListener((observable, before, after) -> {
      if (after != null) {
        apply.accept(after);
        applied(box);
      }
    });
    add(DIRECTION, box);
  }

  /**
   * Returns the converter of the directions of a parameter to their keywords.
   *
   * @return the converter; the keywords are not converted back (the list is not editable).
   */
  static StringConverter<ParameterDirectionKind> keywords() {
    return new StringConverter<>() {

      /**
       * Returns the keyword of a direction.
       *
       * @param item the direction, or {@code null}.
       *
       * @return its keyword, or an empty text.
       */
      @Override
      public String toString(final ParameterDirectionKind item) {
        return item == null ? "" : item.keyword();
      }

      /**
       * Not used: the list is not editable.
       *
       * @param text a text.
       *
       * @return nothing.
       */
      @Override
      public ParameterDirectionKind fromString(final String text) {
        return null;
      }

    };
  }

  /**
   * Gives a control its identifier, derived from the key of its label, and remembers it.
   *
   * @param key the key of its label.
   * @param control the control.
   */
  private void register(final String key, final Control control) {
    control.setId(PREFIX + key.substring(key.lastIndexOf('.') + 1));
    controls.put(control.getId(), control);
  }

  /**
   * Tells the owner of the form that a change was applied from a control: the control of the form that has the focus
   * now (Tab after a text) gets it back after the panel is rebuilt, else the control of the change.
   *
   * @param control the control of the change.
   */
  private void applied(final Control control) {
    final Node owner = control.getScene().getFocusOwner();
    final boolean moved = owner != control && controls.containsValue(owner);
    changed.accept(moved ? owner.getId() : control.getId());
  }

  /**
   * Adds a labelled control to the form.
   *
   * @param key the key of the label.
   * @param control the control.
   */
  private void add(final String key, final Control control) {
    final Label label = new Label(messages.get(key));
    label.setLabelFor(control);
    TruncatedTexts.install(label);
    form.add(label, 0, row);
    form.add(control, 1, row);
    GridPane.setHgrow(control, Priority.ALWAYS);
    row++;
  }

}
