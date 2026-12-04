package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.app.diagram.DiagramView;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml14.Entity;
import ch.heig.sipa.slyum.model.uml14.UmlElement;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TreeCell;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;

import java.util.Map;
import java.util.function.Consumer;

/**
 * A cell of the {@link ProjectTree}: the name of its value and, for a diagram, the tag of its type after the name.
 *
 * <p>A diagram has a context menu that renames it; a classifier or a relation has a context menu that adds it to the
 * current diagram, and is dragged into a diagram ({@link DiagramView#ELEMENT}).</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
final class ProjectTreeCell extends TreeCell<Object> {

  // *******************************************************************************************************************
  // Attributes
  // *******************************************************************************************************************

  /** The tree of the cell, which gives the tag and the accessible text of a diagram. */
  private final ProjectTree tree;
  /** The texts of the user interface. */
  private final Messages messages;
  /** The tag of the type of a diagram, shown after its name. */
  private final Label typeTag = new Label();
  /** The context menu of a diagram. */
  private final ContextMenu diagramMenu = new ContextMenu();
  /** The context menu of a classifier or of a relation. */
  private final ContextMenu elementMenu = new ContextMenu();

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Creates a cell, its tag after its text, the context menu of a diagram (rename it) and of an element (add it to
   * the current diagram), and the drag of an element into a diagram.
   *
   * @param tree the tree of the cell.
   * @param messages the texts of the user interface.
   * @param renameDiagram asks for the new name of a diagram and renames it.
   * @param addToDiagram adds an element of the model to the current diagram.
   */
  ProjectTreeCell(final ProjectTree tree, final Messages messages, final Consumer<Diagram> renameDiagram,
                  final Consumer<UmlElement> addToDiagram) {
    this.tree = tree;
    this.messages = messages;
    typeTag.getStyleClass().add("diagram-type");
    setContentDisplay(ContentDisplay.RIGHT);
    final MenuItem rename = new MenuItem(messages.get("menu.diagram.rename"));
    rename.setId("tree.rename");
    rename.setOnAction(event -> {
      if (getItem() instanceof Diagram diagram) {
        renameDiagram.accept(diagram);
      }
    });
    diagramMenu.getItems().add(rename);
    final MenuItem add = new MenuItem(messages.get("tree.addToDiagram"));
    add.setId("tree.addToDiagram");
    add.setOnAction(event -> {
      if (getItem() instanceof UmlElement element) {
        addToDiagram.accept(element);
      }
    });
    elementMenu.getItems().add(add);
    setOnDragDetected(event -> {
      if (getItem() instanceof UmlElement element) {
        final Dragboard dragboard = startDragAndDrop(TransferMode.COPY);
        dragboard.setContent(Map.of(DiagramView.ELEMENT, element.getId()));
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
      setGraphic(typeTag);
      setAccessibleText(tree.accessibleText(diagram));
      setContextMenu(diagramMenu);
    } else {
      setGraphic(null);
      setAccessibleText(null);
      setContextMenu(item instanceof UmlElement ? elementMenu : null);
    }
  }

  /**
   * Returns the text shown for a value of the tree.
   *
   * @param item the value.
   *
   * @return its name.
   */
  private String label(final Object item) {
    return switch (item) {
      case Project project -> project.getName().isEmpty() ? messages.get("project.unnamed") : project.getName();
      case Diagram diagram -> diagram.getName();
      case UmlElement element -> element.getName().isEmpty() ? messages.get("tree.unnamed." + kind(element))
                                                              : element.getName();
      default -> item.toString();
    };
  }

  /**
   * Returns the kind of an element, for its texts.
   *
   * @param element the element.
   *
   * @return {@code entity} or {@code relation}.
   */
  private static String kind(final UmlElement element) {
    return element instanceof Entity ? "entity" : "relation";
  }

}
