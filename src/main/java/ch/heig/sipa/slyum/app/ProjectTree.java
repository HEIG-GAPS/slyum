package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.app.diagram.AddToDiagram;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.DiagramType;
import ch.heig.sipa.slyum.model.project.Note;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml.Relationship;
import ch.heig.sipa.slyum.model.uml.Element;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;

import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * The tree of the project (DESIGN.md §6): its diagrams, then its classifiers and its relations, sorted by name in the
 * order of the language (Slyum 5.0 sorted them alphabetically too), each one with the icon of its kind, then its notes
 * (issue #116 of GitHub), in the order of their creation.
 *
 * <p>The diagrams form a flat list, in the order of the project, whatever their notation (decided by the maintainer,
 * 2026-12-01): each one shows its type as a tag after its name, in the secondary text style (e.g. "Domain
 * [UML · classes]"), and its accessible text names the type in full.</p>
 *
 * <p>A click on a diagram (or Enter) opens or shows its tab; a double-click, F2 or its context menu renames it, its
 * context menu duplicates or deletes it, and the context menu of the group of the diagrams adds one (issue 126 of
 * GitLab, {@link DiagramActions}); selecting an element or a note shows it in the current diagram if it is there. As
 * Slyum 5.x, an element, or a note, is added to the current diagram by its context menu, or dragged into a diagram
 * ({@link ch.heig.sipa.slyum.app.diagram.DiagramView#ELEMENT}), through its cells ({@link ProjectTreeCell}); a relation
 * appears by itself with its classifiers, and is added again this way once hidden (issue 127 of GitLab).</p>
 *
 * <p>The elements and the notes that the current diagram does not show are marked ({@link #mark}): secondary text,
 * faded icon, tooltip and accessible text; those that no diagram shows are red, and their context menu deletes them
 * (issue 127 of GitLab).</p>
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
  /** The commands on the diagrams: new, rename, duplicate, delete. */
  private final DiagramActions diagramCommands;
  /** The elements and the notes that the current diagram does not show. */
  private Set<Object> absent = Set.of();
  /** The elements and the notes that no diagram of the project shows. */
  private Set<Object> orphans = Set.of();
  /** The item of the group of the diagrams, whose context menu adds a diagram. */
  private TreeItem<Object> diagramsGroup;

  /**
   * Creates the tree.
   *
   * @param messages the texts of the user interface.
   * @param openDiagram opens a diagram.
   * @param diagramCommands the commands on the diagrams: new, rename, duplicate, delete.
   * @param reveal shows an element of the model or a note of the project in the current diagram.
   * @param addToDiagram adds an element of the model or a note of the project to the current diagram.
   * @param deleteElement deletes an element of the model or a note that no diagram shows from the project.
   */
  @SuppressWarnings("java:S3366")
  ProjectTree(final Messages messages, final Consumer<Diagram> openDiagram, final DiagramActions diagramCommands,
              final Consumer<Object> reveal, final Consumer<Object> addToDiagram,
              final Consumer<Object> deleteElement) {
    this.messages = messages;
    this.openDiagram = openDiagram;
    this.diagramCommands = diagramCommands;
    setShowRoot(true);
    setAccessibleText(messages.get("tree.accessible"));
    setCellFactory(view -> new ProjectTreeCell(this, messages, diagramCommands, addToDiagram, deleteElement));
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
      if (after != null && (after.getValue() instanceof Element || after.getValue() instanceof Note)) {
        reveal.accept(after.getValue());
      }
    });
  }

  /**
   * Returns the tag of a type of diagram, shown after the name of a diagram.
   *
   * @param type the type.
   *
   * @return the notation and the kind of diagram, e.g. {@code [UML · classes]}.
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
   * @return the text read by the screen readers, e.g. {@code Domain, class diagram, UML}.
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
   * Forgets the project shown, before another one is opened: its groups get their default state again, the diagrams and
   * the classifiers expanded.
   */
  void reset() {
    setRoot(null);
  }

  /**
   * Shows a project, or its new state after a change, an undo or a redo: the groups stay expanded or collapsed as the
   * user left them, and the tree stays scrolled where it was (issue 127 of GitLab), until {@link #reset}. The
   * selection is cleared, so that a click on an element reveals it again.
   *
   * @param project the project.
   */
  void show(final Project project) {
    getSelectionModel().clearSelection();
    if (getRoot() == null) {
      setRoot(groups());
    }
    final Collator collator = Collator.getInstance(messages.locale());
    final Comparator<Element> byName = Comparator.comparing(Element::getName, collator);
    final List<List<?>> contents = List.of(
        project.getDiagrams(), project.getModel().getClassifiers().stream().sorted(byName).toList(),
        project.getModel().getRelationships().stream().map(Relationship.class::cast).sorted(byName).toList(),
        project.getNotes());
    getRoot().setValue(project);
    for (int i = 0; i < contents.size(); i++) {
      fill(getRoot().getChildren().get(i), contents.get(i));
    }
    refresh();
  }

  /**
   * Creates the root of the tree and its groups, empty, in the order of the tree; the diagrams and the classifiers are
   * expanded.
   *
   * @return the root, without project yet.
   */
  private TreeItem<Object> groups() {
    final TreeItem<Object> root = new TreeItem<>();
    diagramsGroup = new TreeItem<>(messages.get("tree.diagrams"));
    final TreeItem<Object> entities = new TreeItem<>(messages.get("tree.entities"));
    root.getChildren().setAll(List.of(diagramsGroup, entities, new TreeItem<>(messages.get("tree.relations")),
                                      new TreeItem<>(messages.get("tree.notes"))));
    root.setExpanded(true);
    diagramsGroup.setExpanded(true);
    entities.setExpanded(true);
    return root;
  }

  /**
   * Fills a group; its items are kept when its values are the same, in the same order.
   *
   * @param group the group.
   * @param values the values to show.
   */
  private static void fill(final TreeItem<Object> group, final List<?> values) {
    if (!group.getChildren().stream().map(TreeItem::getValue).toList().equals(values)) {
      group.getChildren().setAll(values.stream().map(value -> new TreeItem<Object>(value)).toList());
    }
  }

  /**
   * Marks the elements and the notes that the current diagram does not show, and those that no diagram of the project
   * shows (issue 127 of GitLab); the cells are drawn again only when they changed.
   *
   * @param current the current diagram, or {@code null}: only the elements that no diagram shows are then marked.
   */
  void mark(final Diagram current) {
    final List<Diagram> diagrams = values().stream().filter(Diagram.class::isInstance).map(Diagram.class::cast)
                                           .toList();
    final Set<Object> nowhere = absentFrom(diagrams);
    final Set<Object> marked = current == null ? Set.of() : absentFrom(List.of(current));
    if (!marked.equals(absent) || !nowhere.equals(orphans)) {
      absent = marked;
      orphans = nowhere;
      refresh();
    }
  }

  /**
   * Returns the values of the groups of the tree.
   *
   * @return the diagrams, the elements and the notes, in order; nothing without project.
   */
  private List<Object> values() {
    return getRoot() == null ? List.of()
                             : getRoot().getChildren().stream().flatMap(group -> group.getChildren().stream())
                                        .map(TreeItem::getValue).toList();
  }

  /**
   * Returns the values of the tree that none of some diagrams shows.
   *
   * @param diagrams the diagrams.
   *
   * @return the elements and the notes.
   */
  private Set<Object> absentFrom(final List<Diagram> diagrams) {
    return values().stream().filter(value -> diagrams.stream().allMatch(diagram -> isAbsent(diagram, value)))
                   .collect(Collectors.toSet());
  }

  /**
   * Tells whether a value of the tree is missing from a diagram.
   *
   * @param diagram the diagram.
   * @param value the value.
   *
   * @return {@code true} for an element or a note that the diagram does not show.
   */
  private static boolean isAbsent(final Diagram diagram, final Object value) {
    return switch (value) {
      case Element element -> !AddToDiagram.isShown(diagram, element);
      case Note note -> diagram.indexOfNote(note.id()).isEmpty();
      default -> false;
    };
  }

  /**
   * Tells whether the current diagram does not show a value of the tree.
   *
   * @param value the value, or {@code null}.
   *
   * @return {@code true} if it is an element or a note marked ({@link #mark}).
   */
  boolean isAbsent(final Object value) {
    return value != null && absent.contains(value);
  }

  /**
   * Tells whether no diagram of the project shows a value of the tree.
   *
   * @param value the value, or {@code null}.
   *
   * @return {@code true} if it is an element or a note marked so ({@link #mark}).
   */
  boolean isOrphan(final Object value) {
    return value != null && orphans.contains(value);
  }

}
