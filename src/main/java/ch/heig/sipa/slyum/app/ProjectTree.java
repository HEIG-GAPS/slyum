package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.DiagramType;
import ch.heig.sipa.slyum.model.project.Note;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml.Relation;
import ch.heig.sipa.slyum.model.uml.UmlElement;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;

import java.text.Collator;
import java.util.Comparator;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * The tree of the project (DESIGN.md §6): its diagrams, then its classifiers and its relations, sorted by name in the
 * order of the language (Slyum 5.0 sorted them alphabetically too), each one with the icon of its kind, then its notes
 * (issue #116 of GitHub), in the order of their creation.
 *
 * <p>The diagrams form a flat list, in the order of the project, whatever their notation (decided by the maintainer,
 * 2026-12-01): each one shows its type as a tag after its name, in the secondary text style (e.g. "Domain
 * [UML 1.4 · classes]"), and its accessible text names the type in full.</p>
 *
 * <p>A click on a diagram (or Enter) opens or shows its tab; a double-click, F2 or its context menu renames it, its
 * context menu deletes it, and the context menu of the group of the diagrams adds one (issue 126 of GitLab,
 * {@link DiagramActions}); selecting an element or a note shows it in the current diagram if it is there. As Slyum
 * 5.x, a classifier, or a note, is added to the current diagram by its context menu, or dragged into a diagram
 * ({@link ch.heig.sipa.slyum.app.diagram.DiagramView#ELEMENT}), through its cells ({@link ProjectTreeCell}); a relation
 * appears by itself with its classifiers.</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
final class ProjectTree extends TreeView<Object> {

  /** The number of clicks of a double-click, which renames a diagram. */
  private static final int DOUBLE_CLICK = 2;

  /** The texts of the user interface. */
  private final Messages messages;
  /** Opens a diagram. */
  private final Consumer<Diagram> openDiagram;
  /** The commands on the diagrams: new, rename, delete. */
  private final DiagramActions diagramCommands;
  /** The item of the group of the diagrams, whose context menu adds a diagram. */
  private TreeItem<Object> diagramsGroup;

  /**
   * Creates the tree.
   *
   * @param messages the texts of the user interface.
   * @param openDiagram opens a diagram.
   * @param diagramCommands the commands on the diagrams: new, rename, delete.
   * @param reveal shows an element of the model or a note of the project in the current diagram.
   * @param addToDiagram adds a classifier of the model or a note of the project to the current diagram.
   */
  @SuppressWarnings("java:S3366")
  ProjectTree(final Messages messages, final Consumer<Diagram> openDiagram, final DiagramActions diagramCommands,
              final Consumer<Object> reveal, final Consumer<Object> addToDiagram) {
    this.messages = messages;
    this.openDiagram = openDiagram;
    this.diagramCommands = diagramCommands;
    setShowRoot(true);
    setAccessibleText(messages.get("tree.accessible"));
    setCellFactory(view -> new ProjectTreeCell(this, messages, diagramCommands, addToDiagram));
    setOnMouseClicked(event -> {
      if (event.getButton() != MouseButton.PRIMARY) {
        return;
      }
      if (event.getClickCount() == DOUBLE_CLICK) {
        selectedDiagram().ifPresent(diagramCommands::rename);
      } else {
        activate();
      }
    });
    setOnKeyPressed(event -> keyPressed(event.getCode()));
    getSelectionModel().selectedItemProperty().addListener((observable, before, after) -> {
      if (after != null && (after.getValue() instanceof UmlElement || after.getValue() instanceof Note)) {
        reveal.accept(after.getValue());
      }
    });
  }

  /**
   * Returns the tag of a type of diagram, shown after the name of a diagram.
   *
   * @param type the type.
   *
   * @return the notation and the kind of diagram, e.g. {@code [UML 1.4 · classes]}.
   */
  String tag(final DiagramType type) {
    return messages.get("tree.diagram.tag", messages.get("notation." + type.notation().id()),
                        messages.get("diagram.type." + type.id()));
  }

  /**
   * Returns the accessible text of a diagram: its name and its type in full.
   *
   * @param diagram the diagram.
   *
   * @return the text read by the screen readers, e.g. {@code Domain, class diagram, UML 1.4}.
   */
  String accessibleText(final Diagram diagram) {
    final DiagramType type = diagram.getType();
    final String kind = messages.get("diagram.type." + type.id() + ".long");
    return messages.get("tree.diagram.accessible", diagram.getName(), kind,
                        messages.get("notation." + type.notation().id()));
  }

  /**
   * Answers a key pressed in the tree: Enter opens the diagram selected, F2 renames it.
   *
   * @param code the key pressed.
   */
  private void keyPressed(final KeyCode code) {
    if (code == KeyCode.ENTER) {
      activate();
      return;
    }
    if (code == KeyCode.F2) {
      selectedDiagram().ifPresent(diagramCommands::rename);
    }
  }

  /**
   * Opens the diagram selected.
   */
  private void activate() {
    selectedDiagram().ifPresent(openDiagram);
  }

  /**
   * Returns the diagram selected in the tree.
   *
   * @return the diagram, or nothing if the selection is not a diagram.
   */
  private Optional<Diagram> selectedDiagram() {
    return Optional.ofNullable(getSelectionModel().getSelectedItem()).map(TreeItem::getValue)
                   .filter(Diagram.class::isInstance).map(Diagram.class::cast);
  }

  /**
   * Tells whether an item of the tree is the group of the diagrams.
   *
   * @param item the item, possibly {@code null}.
   *
   * @return {@code true} for the group of the diagrams of the project shown.
   */
  boolean isDiagramsGroup(final TreeItem<Object> item) {
    return item != null && item == diagramsGroup;
  }

  /**
   * Shows a project, its groups expanded.
   *
   * @param project the project.
   */
  void show(final Project project) {
    final Collator collator = Collator.getInstance(messages.locale());
    final Comparator<UmlElement> byName = Comparator.comparing(UmlElement::getName, collator);
    final TreeItem<Object> root = new TreeItem<>(project);
    final TreeItem<Object> diagrams = new TreeItem<>(messages.get("tree.diagrams"));
    diagramsGroup = diagrams;
    project.getDiagrams().forEach(diagram -> diagrams.getChildren().add(new TreeItem<>(diagram)));
    final TreeItem<Object> entities = new TreeItem<>(messages.get("tree.entities"));
    project.getModel().getEntities().stream().sorted(byName)
           .forEach(entity -> entities.getChildren().add(new TreeItem<>(entity)));
    final TreeItem<Object> relations = new TreeItem<>(messages.get("tree.relations"));
    project.getModel().getRelations().stream().map(Relation.class::cast).sorted(byName)
           .forEach(relation -> relations.getChildren().add(new TreeItem<>(relation)));
    final TreeItem<Object> notes = new TreeItem<>(messages.get("tree.notes"));
    project.getNotes().forEach(note -> notes.getChildren().add(new TreeItem<>(note)));
    root.getChildren().setAll(java.util.List.of(diagrams, entities, relations, notes));
    root.setExpanded(true);
    diagrams.setExpanded(true);
    entities.setExpanded(true);
    setRoot(root);
  }

}
