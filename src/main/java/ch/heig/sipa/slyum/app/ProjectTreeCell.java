package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.app.diagram.DiagramView;
import ch.heig.sipa.slyum.app.icons.Icons;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.Note;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml.AggregationKind;
import ch.heig.sipa.slyum.model.uml.AssociationClass;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.Abstraction;
import ch.heig.sipa.slyum.model.uml.Dependency;
import ch.heig.sipa.slyum.model.uml.Realization;
import ch.heig.sipa.slyum.model.uml.Substitution;
import ch.heig.sipa.slyum.model.uml.Usage;
import ch.heig.sipa.slyum.model.uml.Enumeration;
import ch.heig.sipa.slyum.model.uml.Generalization;
import ch.heig.sipa.slyum.model.uml.Nesting;
import ch.heig.sipa.slyum.model.uml.Interface;
import ch.heig.sipa.slyum.model.uml.InterfaceRealization;
import ch.heig.sipa.slyum.model.uml.Multi;
import ch.heig.sipa.slyum.model.uml.Element;
import javafx.css.PseudoClass;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Tooltip;
import javafx.scene.control.TreeCell;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;

import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * A cell of the {@link ProjectTree}: the name of its value and, for a diagram, the tag of its type after the name.
 *
 * <p>An element of the model or a note shows the icon of its kind ({@link #kindOf}) before its name, a diagram the tag
 * of its type after it. A diagram has a context menu that renames, duplicates or deletes it; an element or a note has a
 * context menu that adds it to the current diagram, and deletes it when no diagram shows it, and is dragged into a
 * diagram ({@link DiagramView#ELEMENT}): a
 * relation appears by itself with its classifiers, but is shown again this way once hidden (issue 127 of GitLab).</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
final class ProjectTreeCell extends TreeCell<Object> {

  // *******************************************************************************************************************
  // Attributes
  // *******************************************************************************************************************

  /** The state of an element that the current diagram does not show (issue 127 of GitLab), for the style sheet. */
  private static final PseudoClass ABSENT = PseudoClass.getPseudoClass("absent");
  /** The state of an element that no diagram shows (issue 127 of GitLab), for the style sheet. */
  private static final PseudoClass ORPHAN = PseudoClass.getPseudoClass("orphan");
  /** The key of the tool of the dependencies, which creates every kind of dependency. */
  private static final String DEPENDENCY_TOOL = "tool.dependency";
  /**
   * The key of the tool that creates each kind of element or a note, by the simple name of its class, a binary
   * association apart.
   */
  private static final Map<String, String> KINDS = Map.ofEntries(
      Map.entry(AssociationClass.class.getSimpleName(), "tool.association_class"),
      Map.entry(UmlClass.class.getSimpleName(), "tool.class"),
      Map.entry(Interface.class.getSimpleName(), "tool.interface"),
      Map.entry(Enumeration.class.getSimpleName(), "tool.enumeration"),
      Map.entry(Multi.class.getSimpleName(), "tool.multi"),
      Map.entry(Generalization.class.getSimpleName(), "tool.inheritance"),
      Map.entry(InterfaceRealization.class.getSimpleName(), "tool.inheritance"),
      Map.entry(Nesting.class.getSimpleName(), "tool.inner_class"),
      Map.entry(Dependency.class.getSimpleName(), DEPENDENCY_TOOL),
      Map.entry(Usage.class.getSimpleName(), DEPENDENCY_TOOL),
      Map.entry(Abstraction.class.getSimpleName(), DEPENDENCY_TOOL),
      Map.entry(Realization.class.getSimpleName(), DEPENDENCY_TOOL),
      Map.entry(Substitution.class.getSimpleName(), DEPENDENCY_TOOL),
      Map.entry(Note.class.getSimpleName(), "tool.note"));
  /** The key of the tool that creates a binary association, by its kind. */
  private static final Map<AggregationKind, String> BINARY_KINDS = Map.of(
      AggregationKind.NONE, "tool.association",
      AggregationKind.AGGREGATION, "tool.aggregation",
      AggregationKind.COMPOSITION, "tool.composition");

  /** The tooltip of an element that the current diagram does not show. */
  private final Tooltip absentTip = new Tooltip();
  /** The tooltip of an element that no diagram shows. */
  private final Tooltip orphanTip = new Tooltip();
  /** The item that deletes an element that no diagram shows, visible for such an element only. */
  private final MenuItem deleteItem = new MenuItem();
  /** The tree of the cell, which gives the tag and the accessible text of a diagram. */
  private final ProjectTree tree;
  /** The texts of the user interface. */
  private final Messages messages;
  /** The tag of the type of a diagram, shown after its name. */
  private final Label typeTag = new Label();
  /** The context menu of a diagram. */
  private final ContextMenu diagramMenu = new ContextMenu();
  /** The context menu of the group of the diagrams. */
  private final ContextMenu groupMenu = new ContextMenu();
  /** The context menu of a classifier or of a relation. */
  private final ContextMenu elementMenu = new ContextMenu();

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Creates a cell, its tag after its text, the context menus of a diagram (rename it, duplicate it, delete it unless
   * it is the last one), of the group of the diagrams (add one) and of an element (add it to the current diagram,
   * delete it when no diagram shows it), and the drag of an element into a diagram.
   *
   * @param tree the tree of the cell.
   * @param messages the texts of the user interface.
   * @param diagramCommands the commands on the diagrams: new, rename, duplicate, delete.
   * @param addToDiagram adds an element of the model or a note of the project to the current diagram.
   * @param deleteElement deletes an element of the model or a note that no diagram shows from the project.
   */
  ProjectTreeCell(final ProjectTree tree, final Messages messages, final DiagramActions diagramCommands,
                  final Consumer<Object> addToDiagram, final Consumer<Object> deleteElement) {
    this.tree = tree;
    this.messages = messages;
    typeTag.getStyleClass().add("diagram-type");
    absentTip.setText(messages.get("tree.absent"));
    orphanTip.setText(messages.get("tree.orphan"));
    final MenuItem rename = new MenuItem(messages.get("menu.diagram.rename"));
    rename.setId("tree.rename");
    rename.setOnAction(event -> {
      if (getItem() instanceof Diagram diagram) {
        diagramCommands.rename(diagram);
      }
    });
    final MenuItem delete = new MenuItem(messages.get("menu.diagram.delete"));
    delete.setId("tree.delete");
    delete.setOnAction(event -> {
      if (getItem() instanceof Diagram diagram) {
        diagramCommands.delete(diagram);
      }
    });
    final MenuItem duplicate = new MenuItem(messages.get("menu.diagram.duplicate"));
    duplicate.setId("tree.duplicate");
    duplicate.setOnAction(event -> {
      if (getItem() instanceof Diagram diagram) {
        diagramCommands.duplicate(diagram);
      }
    });
    diagramMenu.getItems().addAll(rename, duplicate, delete);
    diagramMenu.setOnShowing(event -> delete.setDisable(!diagramCommands.canDelete()));
    final MenuItem newDiagram = new MenuItem(messages.get("menu.diagram.new"));
    newDiagram.setId("tree.newDiagram");
    newDiagram.setOnAction(event -> diagramCommands.newDiagram());
    groupMenu.getItems().add(newDiagram);
    final MenuItem add = new MenuItem(messages.get("tree.addToDiagram"));
    add.setId("tree.addToDiagram");
    add.setOnAction(event -> {
      if (isAddable(getItem())) {
        addToDiagram.accept(getItem());
      }
    });
    deleteItem.setText(messages.get("tree.deleteElement"));
    deleteItem.setId("tree.deleteElement");
    deleteItem.setOnAction(event -> {
      if (tree.isOrphan(getItem())) {
        deleteElement.accept(getItem());
      }
    });
    elementMenu.getItems().addAll(add, deleteItem);
    setOnDragDetected(event -> {
      if (isAddable(getItem())) {
        final Dragboard dragboard = startDragAndDrop(TransferMode.COPY);
        final String content = (getItem() instanceof Note note) ? (DiagramView.NOTE_PREFIX + note.id())
                                                                : String.valueOf(((Element) getItem()).getId());
        dragboard.setContent(Map.of(DiagramView.ELEMENT, content));
        event.consume();
      }
    });
  }

  // *******************************************************************************************************************
  // Cell
  // *******************************************************************************************************************

  /**
   * Shows the name of an element, of a diagram or of a group, and the type of a diagram.
   *
   * @param item the value of the cell.
   * @param empty {@code true} for an empty cell.
   */
  @Override
  protected void updateItem(final Object item, final boolean empty) {
    super.updateItem(item, empty);
    setText(empty || item == null ? null : label(item));
    if (item instanceof Diagram diagram) {
      typeTag.setText(tree.tag(diagram.getType()));
      setContentDisplay(ContentDisplay.RIGHT);
      setGraphic(typeTag);
      setAccessibleText(tree.accessibleText(diagram));
      setContextMenu(diagramMenu);
    } else {
      final Optional<String> kind = Optional.ofNullable(item).flatMap(ProjectTreeCell::kindOf);
      setContentDisplay(ContentDisplay.LEFT);
      setGraphic(kind.flatMap(Icons::of).orElse(null));
      setAccessibleText(kind.map(key -> messages.get("tree.element.accessible", getText(), messages.get(key)))
                            .orElse(null));
      setContextMenu(contextMenuOf(item));
    }
    mark(!empty && tree.isAbsent(item), !empty && tree.isOrphan(item));
  }

  /**
   * Marks the cell of an element or of a note that is not shown: its style, its tooltip, its accessible text, and the
   * item that deletes it when no diagram shows it.
   *
   * @param absent {@code true} if the current diagram does not show it.
   * @param orphan {@code true} if no diagram shows it, which is then said rather than the previous.
   */
  private void mark(final boolean absent, final boolean orphan) {
    pseudoClassStateChanged(ABSENT, absent);
    pseudoClassStateChanged(ORPHAN, orphan);
    deleteItem.setVisible(orphan);
    if (orphan) {
      setTooltip(orphanTip);
      setAccessibleText(messages.get("tree.orphan.accessible", getAccessibleText()));
      return;
    }
    setTooltip(absent ? absentTip : null);
    if (absent) {
      setAccessibleText(messages.get("tree.absent.accessible", getAccessibleText()));
    }
  }

  /**
   * Returns the kind of an element of the model or of a note, shown by its icon (issue 126 of GitLab): the key of the
   * text of the tool that creates it, which names its icon ({@link Icons}).
   *
   * @param item the value of the cell.
   *
   * @return the key of the tool, e.g. {@code tool.interface}, or nothing for a diagram, a group or the project.
   */
  static Optional<String> kindOf(final Object item) {
    if (item instanceof Binary binary) {
      return Optional.of(BINARY_KINDS.get(binary.getKind()));
    }
    return Optional.ofNullable(KINDS.get(item.getClass().getSimpleName()));
  }


  /**
   * Tells whether a value of the tree is added to a diagram by the context menu or by a drag: a classifier, a
   * relation, hidden before (issue 127 of GitLab), or a note.
   *
   * @param item the value, possibly {@code null}.
   *
   * @return {@code true} for an element or a note.
   */
  private static boolean isAddable(final Object item) {
    return item instanceof Element || item instanceof Note;
  }

  /**
   * Returns the context menu of a value of the tree that is not a diagram.
   *
   * @param item the value, possibly {@code null}.
   *
   * @return the menu of an element or of a note, of the group of the diagrams, or nothing.
   */
  private ContextMenu contextMenuOf(final Object item) {
    if (isAddable(item)) {
      return elementMenu;
    }
    return tree.isDiagramsGroup(getTreeItem()) ? groupMenu : null;
  }

  /**
   * Returns the text shown for a value of the tree: an element without name is a relation, the name of a classifier
   * being always valid, hence never empty; a note shows the first line of its text.
   *
   * @param item the value.
   *
   * @return its name.
   */
  private String label(final Object item) {
    return switch (item) {
      case Project project -> project.getName().isEmpty() ? messages.get("project.unnamed") : project.getName();
      case Diagram diagram -> diagram.getName();
      case Note note -> note.text().isBlank() ? messages.get("tree.unnamed.note")
                                              : note.text().strip().lines().findFirst().orElseThrow();
      case Element element -> element.getName().isEmpty() ? messages.get("tree.unnamed.relation")
                                                              : element.getName();
      default -> item.toString();
    };
  }

}
