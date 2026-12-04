package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.DiagramType;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml14.Relation;
import ch.heig.sipa.slyum.model.uml14.UmlElement;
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
 * order of the language (Slyum 5.0 sorted them alphabetically too).
 *
 * <p>The diagrams form a flat list, in the order of the project, whatever their notation (decided by the maintainer,
 * 2026-12-01): each one shows its type as a tag after its name, in the secondary text style (e.g. "Domain
 * [UML 1.4 · classes]"), and its accessible text names the type in full.</p>
 *
 * <p>Opening a diagram (double-click or Enter) opens or shows its tab; F2 or its context menu renames it; selecting an
 * element shows it in the current diagram if it is there. As Slyum 5.x, a classifier or a relation is added to the
 * current diagram by its context menu, or dragged into a diagram
 * ({@link ch.heig.sipa.slyum.app.diagram.DiagramView#ELEMENT}), through its cells ({@link ProjectTreeCell}).</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
final class ProjectTree extends TreeView<Object> {

  /** The number of clicks of a double-click, which opens a diagram. */
  private static final int DOUBLE_CLICK = 2;

  /** The texts of the user interface. */
  private final Messages messages;
  /** Opens a diagram. */
  private final Consumer<Diagram> openDiagram;
  /** Renames a diagram. */
  private final Consumer<Diagram> renameDiagram;

  /**
   * Creates the tree.
   *
   * @param messages the texts of the user interface.
   * @param openDiagram opens a diagram.
   * @param renameDiagram asks for the new name of a diagram and renames it.
   * @param reveal shows an element of the model in the current diagram.
   * @param addToDiagram adds an element of the model to the current diagram.
   */
  @SuppressWarnings("java:S3366")
  ProjectTree(final Messages messages, final Consumer<Diagram> openDiagram, final Consumer<Diagram> renameDiagram,
              final Consumer<UmlElement> reveal, final Consumer<UmlElement> addToDiagram) {
    this.messages = messages;
    this.openDiagram = openDiagram;
    this.renameDiagram = renameDiagram;
    setShowRoot(true);
    setAccessibleText(messages.get("tree.accessible"));
    setCellFactory(view -> new ProjectTreeCell(this, messages, renameDiagram, addToDiagram));
    setOnMouseClicked(event -> {
      if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == DOUBLE_CLICK) {
        activate();
      }
    });
    setOnKeyPressed(event -> keyPressed(event.getCode()));
    getSelectionModel().selectedItemProperty().addListener((observable, before, after) -> {
      if (after != null && after.getValue() instanceof UmlElement element) {
        reveal.accept(element);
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
      selectedDiagram().ifPresent(renameDiagram);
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
   * Shows a project, its groups expanded.
   *
   * @param project the project.
   */
  void show(final Project project) {
    final Collator collator = Collator.getInstance(messages.locale());
    final Comparator<UmlElement> byName = Comparator.comparing(UmlElement::getName, collator);
    final TreeItem<Object> root = new TreeItem<>(project);
    final TreeItem<Object> diagrams = new TreeItem<>(messages.get("tree.diagrams"));
    project.getDiagrams().forEach(diagram -> diagrams.getChildren().add(new TreeItem<>(diagram)));
    final TreeItem<Object> entities = new TreeItem<>(messages.get("tree.entities"));
    project.getModel().getEntities().stream().sorted(byName)
           .forEach(entity -> entities.getChildren().add(new TreeItem<>(entity)));
    final TreeItem<Object> relations = new TreeItem<>(messages.get("tree.relations"));
    project.getModel().getRelations().stream().map(Relation.class::cast).sorted(byName)
           .forEach(relation -> relations.getChildren().add(new TreeItem<>(relation)));
    root.getChildren().setAll(java.util.List.of(diagrams, entities, relations));
    root.setExpanded(true);
    diagrams.setExpanded(true);
    entities.setExpanded(true);
    setRoot(root);
  }

}
