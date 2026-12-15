package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.app.diagram.EditFields;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml.AggregationKind;
import ch.heig.sipa.slyum.model.uml.AssociationClass;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.ClassDisplay;
import ch.heig.sipa.slyum.model.uml.Dependency;
import ch.heig.sipa.slyum.model.uml.Classifier;
import ch.heig.sipa.slyum.model.uml.Interface;
import ch.heig.sipa.slyum.model.uml.ModelException;
import ch.heig.sipa.slyum.model.uml.Multi;
import ch.heig.sipa.slyum.model.uml.Multiplicity;
import ch.heig.sipa.slyum.model.uml.Names;
import ch.heig.sipa.slyum.model.uml.Navigation;
import ch.heig.sipa.slyum.model.uml.ParametersView;
import ch.heig.sipa.slyum.model.uml.Property;
import ch.heig.sipa.slyum.model.uml.SimpleClassifier;
import ch.heig.sipa.slyum.model.uml.Element;
import ch.heig.sipa.slyum.model.uml.ViewEntity;
import ch.heig.sipa.slyum.model.uml.Visibility;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.GridPane;
import javafx.util.StringConverter;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * The properties panel (DESIGN.md §7): a form for the element selected, or for the project and the version of the
 * diagram shown when nothing is selected.
 *
 * <p>A change is applied when the field is validated (Enter or loss of the focus for a text, at once for a choice)
 * and recorded in the history; a value rejected by the model gives the field an error style and a tooltip with the
 * reason (never a colour alone, {@link EditFields}); a cardinality is chosen among the usual ones or typed. The form
 * of a classifier ends with the tables of its members ({@link MemberTables}),
 * which keep their selection, focus and edition when the panel is shown again for the same classifier.</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
final class PropertiesPanel extends ScrollPane {

  /** The key of the name of the action that renames an element. */
  private static final String RENAME = "action.rename";
  /** The key of the label of the name of an element. */
  private static final String NAME = "properties.name";
  /** The number of columns of the form: the labels, then the controls. */
  private static final int COLUMNS = 2;

  /** The texts of the user interface. */
  private final Messages messages;
  /** Records the end of an action, by the key of its name. */
  private final Consumer<String> recordAction;
  /** The tables of the members of a classifier. */
  private final MemberTables members;
  /** The form. */
  private GridPane form;
  /** The next row of the form. */
  private int row;

  /**
   * Creates the panel.
   *
   * @param messages the texts of the user interface.
   * @param recordAction records the end of an action, by the key of its name.
   */
  PropertiesPanel(final Messages messages, final Consumer<String> recordAction) {
    this.messages = messages;
    this.recordAction = recordAction;
    this.members = new MemberTables(messages, recordAction);
    setFitToWidth(true);
    setAccessibleText(messages.get("properties.accessible"));
  }

  /**
   * Shows the properties of a selection.
   *
   * @param project the project.
   * @param diagram the diagram shown, whose version is shown with the project, or {@code null} for none.
   * @param selection the elements selected.
   */
  void show(final Project project, final Diagram diagram, final List<Element> selection) {
    form = new GridPane();
    form.getStyleClass().add("properties");
    row = 0;
    members.clear();
    if (selection.size() != 1) {
      projectForm(project, diagram, selection.size());
    } else {
      switch (selection.getFirst()) {
        case AssociationClass associationClass -> {
          entityForm(associationClass, diagram);
          associationForm(associationClass.getAssociation());
        }
        case Classifier classifier -> entityForm(classifier, diagram);
        case Binary binary -> binaryForm(binary);
        case Multi multi -> multiForm(multi);
        case Dependency dependency -> text("properties.label", dependency.getLabel(),
                                           text -> relabel(project, dependency.getId(), text),
                                           RENAME);
        default -> title(selection.getFirst().getName());
      }
    }
    setContent(form);
    members.restore();
  }

  /**
   * Changes the label of a dependency, found again by its identifier: a change of its kind replaces it in the model
   * ({@link ch.heig.sipa.slyum.model.uml.UmlModel#relabel}), so that the form never edits a dependency replaced.
   *
   * @param project the project.
   * @param id the identifier of the dependency.
   * @param label the label typed.
   */
  private static void relabel(final Project project, final int id, final String label) {
    project.getModel().find(id, Dependency.class).ifPresent(current -> project.getModel().relabel(current, label));
  }

  /**
   * Fills the form of the project: name, description, authors, title block, display by default, then the version of
   * the diagram shown.
   *
   * @param project the project.
   * @param diagram the diagram shown, or {@code null} for none.
   * @param selected the number of elements selected (more than one, or none).
   */
  private void projectForm(final Project project, final Diagram diagram, final int selected) {
    title(selected > 1 ? messages.get("properties.selection", selected) : messages.get("properties.project"));
    text(NAME, project.getName(), project::setName, RENAME);
    text("properties.description", project.getDescription(), project::setDescription, "action.edit.description");
    text("properties.authors", project.getAuthors(), project::setAuthors, "action.edit.authors");
    check("properties.titleBlock", project.hasTitleBlock(), project::setTitleBlock);
    final ClassDisplay display = project.getDisplay();
    choice("properties.display.entities", ViewEntity.values(), display.entities(),
           value -> project.setDisplay(withEntities(project.getDisplay(), value)), "display.entities.");
    choice("properties.display.parameters", new ParametersView[] {ParametersView.TYPE_AND_NAME, ParametersView.TYPE,
                                                                  ParametersView.NAME, ParametersView.NOTHING},
           display.parameters(), value -> project.setDisplay(withParameters(project.getDisplay(), value)),
           "display.parameters.");
    check("properties.display.enumValues", display.enumValues(), value -> {
      final ClassDisplay current = project.getDisplay();
      project.setDisplay(new ClassDisplay(current.entities(), current.parameters(), value, current.types()));
    });
    check("properties.display.types", display.types(), value -> {
      final ClassDisplay current = project.getDisplay();
      project.setDisplay(new ClassDisplay(current.entities(), current.parameters(), current.enumValues(), value));
    });
    if (diagram != null) {
      header(messages.get("properties.diagram", diagram.getName()));
      text("properties.version", diagram.getVersion(), diagram::setVersion, "action.edit.version");
    }
  }

  /**
   * Returns a display of the classes with other compartments shown; the display current when the user chooses is
   * read then, so that a choice never undoes another one made since the form was shown.
   *
   * @param display the current display.
   * @param entities the compartments shown.
   *
   * @return the new display.
   */
  private static ClassDisplay withEntities(final ClassDisplay display, final ViewEntity entities) {
    return new ClassDisplay(entities, display.parameters(), display.enumValues(), display.types());
  }

  /**
   * Returns a display of the classes with other parameters shown.
   *
   * @param display the current display.
   * @param parameters the parameters shown.
   *
   * @return the new display.
   */
  private static ClassDisplay withParameters(final ClassDisplay display, final ParametersView parameters) {
    return new ClassDisplay(display.entities(), parameters, display.enumValues(), display.types());
  }

  /**
   * Fills the form of a classifier: name, visibility, abstract, the compartments shown by a class or an interface in
   * the diagram shown, then the tables of its members.
   *
   * @param classifier the classifier.
   * @param diagram the diagram shown, or {@code null} for none.
   */
  private void entityForm(final Classifier classifier, final Diagram diagram) {
    title(classifier.getName());
    text(NAME, classifier.getName(), value -> classifier.setName(Names.sanitize(value)), RENAME);
    if (classifier instanceof SimpleClassifier simple) {
      choice("properties.visibility", Visibility.values(), simple.getVisibility(), simple::setVisibility,
             "visibility.");
      if (!(classifier instanceof Interface)) {
        check("properties.abstract", simple.isAbstract(), simple::setAbstract);
      }
      if (diagram != null) {
        diagram.node(classifier.getId()).ifPresent(node -> compartments(diagram, classifier.getId(), node));
      }
    }
    row = members.fill(form, row, classifier);
  }

  /**
   * Adds the choice of the compartments shown by a class or an interface in a diagram, as its context menu (issue 126
   * of GitLab): those of the project, or one of the choices of {@link ViewEntity}, applied at once (the list is not
 * editable and never cleared: it always has a value).
   *
   * @param diagram the diagram.
   * @param id the identifier of the classifier.
   * @param node its node in the diagram.
   */
  private void compartments(final Diagram diagram, final int id, final NodeLayout node) {
    final ComboBox<Optional<ViewEntity>> box = new ComboBox<>();
    box.getItems().add(Optional.empty());
    for (final ViewEntity choice : ViewEntity.values()) {
      box.getItems().add(Optional.of(choice));
    }
    box.setValue(node.display().compartments());
    box.setConverter(new StringConverter<>() {

      /**
       * Returns the text of a choice.
       *
       * @param item the choice: nothing for the display of the project, {@code null} for no choice.
       *
       * @return its localized text.
       */
      @Override
      public String toString(final Optional<ViewEntity> item) {
        return messages.get("display.entities." + Optional.ofNullable(item).flatMap(choice -> choice)
                                                          .map(ViewEntity::name).orElse("DEFAULT"));
      }

      /**
       * Not used: the list is not editable.
       *
       * @param text a text.
       *
       * @return nothing.
       */
      @Override
      public Optional<ViewEntity> fromString(final String text) {
        return Optional.empty();
      }

    });
    box.valueProperty().addListener((observable, before, after) -> {
      diagram.node(id).ifPresent(current -> diagram.putNode(
          id, current.withDisplay(current.display().withCompartments(after.orElse(null)))));
      recordAction.accept("action.compartments");
    });
    add("properties.compartments", box);
  }

  /**
   * Fills the form of a binary association: name, kind, navigability and its two roles.
   *
   * @param binary the association.
   */
  private void binaryForm(final Binary binary) {
    title(binary.getName().isEmpty() ? messages.get("tree.unnamed.relation") : binary.getName());
    text(NAME, binary.getName(), binary::setName, RENAME);
    associationForm(binary);
  }

  /**
   * Fills the fields of a binary association, of its own or of an association class, but its name: kind,
   * navigability and its two roles.
   *
   * @param binary the association.
   */
  private void associationForm(final Binary binary) {
    choice("properties.kind", AggregationKind.values(), binary.getKind(), binary::setKind, "kind.");
    choice("properties.navigation", Navigation.values(), binary.getNavigation(), binary::setNavigation,
           "navigation.");
    roleForms(binary.getMemberEnds());
  }

  /**
   * Fills the form of an n-ary association, as Slyum 5.x (issue 126 of GitLab): its name, then the name and the
   * cardinality of the role of each of its classes.
   *
   * @param multi the association.
   */
  private void multiForm(final Multi multi) {
    title(multi.getName().isEmpty() ? messages.get("tree.unnamed.relation") : multi.getName());
    text(NAME, multi.getName(), multi::setName, RENAME);
    roleForms(multi.getMemberEnds());
  }

  /**
   * Fills the forms of the roles of an association: for each one, a header naming its classifier, the name of the
   * role and its cardinality.
   *
   * @param roles the roles, in order.
   */
  private void roleForms(final List<Property> roles) {
    for (int index = 0; index < roles.size(); index++) {
      final Property role = roles.get(index);
      header(messages.get("properties.role", index + 1, role.getEndType().getName()));
      text("properties.role.name", role.getName(), value -> role.setName(Names.sanitize(value)), "action.edit.role");
      final ComboBox<String> cardinality = EditFields.cardinality(role.getMultiplicity().toString());
      EditFields.applyOnCommit(cardinality, value -> role.setMultiplicity(Multiplicity.parse(value)),
                               messages::error, () -> recordAction.accept("action.edit.multiplicity"));
      add("properties.multiplicity", cardinality);
    }
  }

  /**
   * Adds the title of the form.
   *
   * @param text the title.
   */
  private void title(final String text) {
    final Label label = new Label(text);
    label.getStyleClass().add("panel-title");
    TruncatedTexts.install(label);
    addWide(label);
  }

  /**
   * Adds the header of a group of fields.
   *
   * @param text the header.
   */
  private void header(final String text) {
    final Label label = new Label(text);
    label.getStyleClass().add("group-header");
    TruncatedTexts.install(label);
    addWide(label);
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
   * Adds a field of text, applied on Enter or when the focus leaves it.
   *
   * @param key the key of its label.
   * @param value its value.
   * @param apply applies the text.
   * @param actionKey the key of the name of the action.
   */
  private void text(final String key, final String value, final Consumer<String> apply, final String actionKey) {
    final TextField field = new TextField(value);
    EditFields.applyOnCommit(field, apply, messages::error, () -> recordAction.accept(actionKey));
    add(key, field);
  }

  /**
   * Adds a choice among the constants of an enumeration, applied at once; the property of the box notifies only a
   * real change, and a choice cleared (no value) applies nothing. A choice rejected by the model (e.g. a composition
   * whose whole has a cardinality above 1) brings the box back to the previous choice, with the style class
   * {@value EditFields#ERROR} and a tooltip giving the reason (never a colour alone, DESIGN.md §7), which stay until a
   * choice is accepted.
   *
   * @param key the key of its label.
   * @param values the choices.
   * @param value the current choice.
   * @param apply applies the choice.
   * @param textPrefix the prefix of the keys of the texts of the choices.
   * @param <E> the type of the choices.
   */
  private <E extends Enum<E>> void choice(final String key, final E[] values, final E value, final Consumer<E> apply,
                                          final String textPrefix) {
    final ComboBox<E> box = new ComboBox<>();
    box.getItems().setAll(values);
    box.setValue(value);
    box.setConverter(converter(messages, textPrefix));
    final AtomicBoolean restoring = new AtomicBoolean();
    box.valueProperty().addListener((observable, before, after) -> {
      if (after == null || restoring.get()) {
        return;
      }
      try {
        apply.accept(after);
      } catch (final ModelException e) {
        if (!box.getStyleClass().contains(EditFields.ERROR)) {
          box.getStyleClass().add(EditFields.ERROR);
        }
        box.setTooltip(new Tooltip(messages.error(e)));
        restoring.set(true);
        box.setValue(before);
        restoring.set(false);
        return;
      }
      box.getStyleClass().remove(EditFields.ERROR);
      box.setTooltip(null);
      recordAction.accept("action.edit.properties");
    });
    add(key, box);
  }

  /**
   * Returns the converter of the constants of an enumeration to their localized texts.
   *
   * @param messages the texts of the user interface.
   * @param textPrefix the prefix of the keys of the texts of the constants.
   * @param <E> the type of the constants.
   *
   * @return the converter; the texts are not converted back (the lists are not editable).
   */
  static <E extends Enum<E>> StringConverter<E> converter(final Messages messages, final String textPrefix) {
    return new StringConverter<>() {

      /**
       * Returns the text of a choice.
       *
       * @param item the choice.
       *
       * @return its localized text.
       */
      @Override
      public String toString(final E item) {
        return item == null ? "" : messages.get(textPrefix + item.name());
      }

      /**
       * Not used: the lists are not editable.
       *
       * @param text a text.
       *
       * @return nothing.
       */
      @Override
      public E fromString(final String text) {
        return null;
      }

    };
  }

  /**
   * Adds a check box, applied at once.
   *
   * @param key the key of its text.
   * @param value its state.
   * @param apply applies the state.
   */
  private void check(final String key, final boolean value, final Consumer<Boolean> apply) {
    final CheckBox box = new CheckBox(messages.get(key));
    TruncatedTexts.install(box);
    box.setSelected(value);
    box.selectedProperty().addListener((observable, before, after) -> {
      apply.accept(after);
      recordAction.accept("action.edit.properties");
    });
    form.add(box, 1, row);
    row++;
  }

  /**
   * Adds a labelled control to the form.
   *
   * @param key the key of the label.
   * @param control the control.
   */
  private void add(final String key, final Node control) {
    final Label label = new Label(messages.get(key));
    label.setLabelFor(control);
    TruncatedTexts.install(label);
    form.add(label, 0, row);
    form.add(control, 1, row);
    row++;
  }

}
