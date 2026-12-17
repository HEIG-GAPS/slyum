package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.app.diagram.DiagramCopy;
import ch.heig.sipa.slyum.app.diagram.DiagramView;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.DiagramType;
import ch.heig.sipa.slyum.model.project.Project;
import javafx.scene.Node;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The commands on the diagrams of the project of a window, run from the Diagram menu, the tree of the project and the
 * tabs (issue 126 of GitLab): adding a diagram, renaming, duplicating or deleting one.
 *
 * <p>A new diagram is named after its type, "Diagramme de classes" for instance, followed by a number when that name
 * is taken ({@link #freeName}). The items of the Diagram menu name the diagram they act on, the one shown, so that the
 * user knows which diagram is renamed or deleted when another one is selected in the tree ({@link #label}). A
 * double-click on the header of the tab of a diagram renames it ({@link #watch}). A diagram is deleted after a
 * confirmation, the last one never ({@link #canDelete()}).</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
final class DiagramCommands implements DiagramActions {

  /** The number of clicks of a double-click, which renames a diagram. */
  private static final int DOUBLE_CLICK = 2;
  /** The first number added to a name taken: "Diagramme de classes 2" follows "Diagramme de classes". */
  private static final int FIRST_NUMBER = 2;

  /** The texts of the user interface. */
  private final Messages messages;
  /** The windows that wait for the user. */
  private final Dialogs dialogs;
  /** Gives the project of the window. */
  private final Supplier<Project> project;
  /** Gives the view of the diagram shown, if any. */
  private final Supplier<Optional<DiagramView>> view;
  /** Records the end of an action, by the key of its name. */
  private final Consumer<String> recordAction;
  /** Opens a diagram in its tab. */
  private final Consumer<Diagram> openDiagram;
  /** Shows the project again, after a diagram was deleted. */
  private final Runnable showProject;

  /**
   * Creates the commands of a window.
   *
   * @param messages the texts of the user interface.
   * @param dialogs the windows that wait for the user.
   * @param project gives the project of the window.
   * @param view gives the view of the diagram shown, if any.
   * @param recordAction records the end of an action, by the key of its name.
   * @param openDiagram opens a diagram in its tab.
   * @param showProject shows the project again, after a diagram was deleted.
   */
  DiagramCommands(final Messages messages, final Dialogs dialogs, final Supplier<Project> project,
                  final Supplier<Optional<DiagramView>> view, final Consumer<String> recordAction,
                  final Consumer<Diagram> openDiagram, final Runnable showProject) {
    this.messages = messages;
    this.dialogs = dialogs;
    this.project = project;
    this.view = view;
    this.recordAction = recordAction;
    this.openDiagram = openDiagram;
    this.showProject = showProject;
  }

  // *******************************************************************************************************************
  // Names
  // *******************************************************************************************************************

  /**
   * Returns the name of a new diagram of a type: the long name of the type, its first letter in capital
   * ("Diagramme de classes").
   *
   * @param type the type.
   *
   * @return the name, before it is made free ({@link #freeName}).
   */
  String defaultName(final DiagramType type) {
    final String kind = messages.get("diagram.type." + type.id() + ".long");
    final int first = kind.offsetByCodePoints(0, 1);
    return kind.substring(0, first).toUpperCase(messages.locale()) + kind.substring(first);
  }

  /**
   * Returns a name that no diagram of a list has: the name itself, or the name followed by the first number from
   * {@value #FIRST_NUMBER} that makes it free.
   *
   * @param name the name wanted, not empty.
   * @param diagrams the diagrams whose names are taken.
   *
   * @return the free name.
   */
  static String freeName(final String name, final List<Diagram> diagrams) {
    String candidate = name;
    for (int number = FIRST_NUMBER; taken(candidate, diagrams); number++) {
      candidate = name + " " + number;
    }
    return candidate;
  }

  /**
   * Tells whether a diagram of a list has a name.
   *
   * @param name the name.
   * @param diagrams the diagrams.
   *
   * @return {@code true} if one of them has the name.
   */
  private static boolean taken(final String name, final List<Diagram> diagrams) {
    return diagrams.stream().anyMatch(diagram -> diagram.getName().equals(name));
  }

  // *******************************************************************************************************************
  // Commands
  // *******************************************************************************************************************

  /**
   * Adds a diagram of the only type available, {@link DiagramType#DEFAULT}, to the project and opens it: a chooser of
   * the type, offering {@link DiagramType#values()}, will come with a second type.
   */
  @Override
  public void newDiagram() {
    newDiagram(DiagramType.DEFAULT);
  }

  /**
   * Adds a diagram of a type to the project, named after its type, and opens it.
   *
   * @param type the type of the diagram.
   */
  void newDiagram(final DiagramType type) {
    final Project current = project.get();
    final Diagram diagram = current.addDiagram(new Diagram(freeName(defaultName(type), current.getDiagrams()),
                                                           type));
    recordAction.accept("action.add.diagram");
    openDiagram.accept(diagram);
  }

  /**
   * Renames the diagram shown, if any.
   */
  void renameShown() {
    view.get().map(DiagramView::diagram).ifPresent(this::rename);
  }

  /**
   * Asks for the new name of a diagram and renames it; a blank name is refused.
   *
   * @param diagram the diagram, of the project of the window.
   */
  @Override
  public void rename(final Diagram diagram) {
    final TextField field = new TextField(diagram.getName());
    field.setId("diagramName");
    field.setAccessibleText(messages.get("diagram.rename"));
    dialogs.input("diagram.rename", field, "diagram.rename.action").ifPresent(name -> {
      diagram.setName(name);
      recordAction.accept("action.rename");
    });
  }

  /**
   * Duplicates the diagram shown, if any.
   */
  void duplicateShown() {
    view.get().map(DiagramView::diagram).ifPresent(this::duplicate);
  }

  /**
   * Duplicates a diagram (issue 127 of GitLab): the copy, named after it ({@link #freeName}) and placed after it,
   * shows the same elements at the same places ({@link DiagramCopy}), so that its layout evolves without changing the
   * one of the original; it is opened.
   *
   * @param diagram the diagram, of the project of the window.
   */
  @Override
  public void duplicate(final Diagram diagram) {
    final Project current = project.get();
    final List<Diagram> diagrams = current.getDiagrams();
    final Diagram copy = new Diagram(freeName(diagram.getName(), diagrams), diagram.getType(), diagram.getModelId());
    copy.setVersion(diagram.getVersion());
    copy.setGridSize(diagram.getGridSize());
    current.addDiagram(copy);
    current.moveDiagram(copy, diagrams.indexOf(diagram) + 1);
    DiagramCopy.all(diagram, copy);
    recordAction.accept("action.duplicate.diagram");
    openDiagram.accept(copy);
  }

  /**
   * Deletes the diagram shown, if any, after a confirmation.
   */
  void deleteShown() {
    view.get().map(DiagramView::diagram).ifPresent(this::delete);
  }

  /**
   * Deletes a diagram after a confirmation, unless it is the last one; its elements stay in the project.
   *
   * @param diagram the diagram, of the project of the window.
   */
  @Override
  public void delete(final Diagram diagram) {
    if (canDelete() && dialogs.confirmDestructive("diagram.delete", diagram.getName())) {
      project.get().removeDiagram(diagram);
      recordAction.accept("action.delete.diagram");
      showProject.run();
    }
  }

  /**
   * Tells whether a diagram can be deleted: the project keeps one diagram at least.
   *
   * @return {@code true} if the project has several diagrams.
   */
  @Override
  public boolean canDelete() {
    return project.get().getDiagrams().size() > 1;
  }

  // *******************************************************************************************************************
  // Menus and tabs
  // *******************************************************************************************************************

  /**
   * Names the diagram shown in the items of the Diagram menu that rename and delete it ("Renommer « Domaine »…"), or
   * gives them their general text when no diagram is shown; the deletion is disabled for the last diagram.
   *
   * @param rename the item that renames the diagram shown.
   * @param delete the item that deletes the diagram shown.
   */
  void label(final MenuItem rename, final MenuItem delete) {
    final Optional<String> name = view.get().map(shown -> shown.diagram().getName().replace("_", "__"));
    rename.setText(name.map(shown -> messages.get("menu.diagram.renameNamed", shown))
                       .orElseGet(() -> messages.get("menu.diagram.rename")));
    delete.setText(name.map(shown -> messages.get("menu.diagram.deleteNamed", shown))
                       .orElseGet(() -> messages.get("menu.diagram.delete")));
    delete.setDisable(name.isEmpty() || !canDelete());
  }

  /**
   * Renames the diagram of a tab on a double-click on its header; the target of a click in the tabs is always one of
   * their nodes.
   *
   * @param tabs the tabs of the diagrams, whose contents are {@link DiagramView}s.
   */
  void watch(final TabPane tabs) {
    tabs.addEventHandler(MouseEvent.MOUSE_CLICKED, event -> {
      if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == DOUBLE_CLICK) {
        tabOf((Node) event.getTarget()).ifPresent(tab -> rename(((DiagramView) tab.getContent()).diagram()));
      }
    });
  }

  /**
   * Returns the tab whose header holds a node: the skin of a tab pane records the tab of each header in the
   * properties of the header, under the key {@code Tab.class}.
   *
   * @param node the node.
   *
   * @return the tab of the header that is the node or one of its ancestors, or nothing outside the headers.
   */
  private static Optional<Tab> tabOf(final Node node) {
    for (Node current = node; current != null; current = current.getParent()) {
      if (current.getProperties().get(Tab.class) instanceof Tab tab) {
        return Optional.of(tab);
      }
    }
    return Optional.empty();
  }

}
