package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.app.icons.Icons;
import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.ZOrder;
import ch.heig.sipa.slyum.model.uml.Property;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.Enumeration;
import ch.heig.sipa.slyum.model.uml.Classifier;
import ch.heig.sipa.slyum.model.uml.Interface;
import ch.heig.sipa.slyum.model.uml.Member;
import ch.heig.sipa.slyum.model.uml.Operation;
import ch.heig.sipa.slyum.model.uml.Multi;
import ch.heig.sipa.slyum.model.uml.Relationship;
import ch.heig.sipa.slyum.model.uml.SimpleClassifier;
import ch.heig.sipa.slyum.model.uml.Specialization;
import ch.heig.sipa.slyum.model.uml.Element;
import ch.heig.sipa.slyum.model.uml.ViewEntity;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.ToggleGroup;

import java.util.List;
import java.util.function.UnaryOperator;

/**
 * The context menu of a {@link DiagramView}, filled group by group for its first selection: the member under the
 * pointer (static, abstract, up, down), the members of a classifier and its compartments shown, its abstract flag, a
 * note attached, the arrangement (alignment and order), the reversal and the overrides of a relation, the route of a
 * link or line, the colour, then hiding and deleting, as Slyum 5.x. Each item runs an action of the view
 * ({@link SelectionActions}), which records it.
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
final class DiagramMenu {

  // *******************************************************************************************************************
  // Attributes
  // *******************************************************************************************************************

  /** The view whose actions the items run. */
  private final DiagramView view;
  /** Gives the texts of the user interface by key. */
  private final UnaryOperator<String> texts;
  /** The menu being filled. */
  private final ContextMenu menu = new ContextMenu();

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Creates an empty menu.
   *
   * @param view the view whose actions the items run.
   * @param texts gives the texts of the user interface by key.
   */
  DiagramMenu(final DiagramView view, final UnaryOperator<String> texts) {
    this.view = view;
    this.texts = texts;
  }

  // *******************************************************************************************************************
  // Getters & Setters
  // *******************************************************************************************************************

  /**
   * Returns the menu filled so far.
   *
   * @return the menu.
   */
  ContextMenu menu() {
    return menu;
  }

  // *******************************************************************************************************************
  // Groups of items
  // *******************************************************************************************************************

  /**
   * Adds the items of the member under the pointer, as Slyum 5.x: static (an attribute or an operation but a
   * constructor), abstract (an operation of a class but a constructor), and its move up or down among the members of
   * its kind.
   *
   * @param classifier the classifier of the member.
   * @param member the member.
   */
  void member(final Classifier classifier, final Member member) {
    final SelectionActions actions = view.actions();
    switch (member) {
      case Property property -> menu.getItems().add(check("menu.member.static", property.isStatic(),
          () -> actions.changeFlag(() -> property.setStatic(!property.isStatic()), "action.edit.attribute")));
      case Operation operation when !operation.isConstructor() -> methodFlags(actions, classifier, operation);
      default -> {
        // A constructor, a reception or a literal has no flag.
      }
    }
    menu.getItems().addAll(item("menu.member.up", () -> actions.moveMember(classifier, member, -1)),
                           item("menu.member.down", () -> actions.moveMember(classifier, member, 1)),
                           new SeparatorMenuItem());
  }

  /**
   * Adds the flags of an operation: static, and abstract unless the operation belongs to an interface, whose
   * operations are always abstract.
   *
   * @param actions the actions of the view.
   * @param classifier the classifier of the operation.
   * @param operation the operation, not a constructor.
   */
  private void methodFlags(final SelectionActions actions, final Classifier classifier, final Operation operation) {
    menu.getItems().add(check("menu.member.static", operation.isStatic(),
        () -> actions.changeFlag(() -> operation.setStatic(!operation.isStatic()), "action.edit.method")));
    if (!(classifier instanceof Interface)) {
      menu.getItems().add(check("menu.member.abstract", operation.isAbstract(),
          () -> actions.changeFlag(() -> operation.setAbstract(!operation.isAbstract()), "action.edit.method")));
    }
  }

  /**
   * Adds the items of an element: the addition of the members of a classifier (attributes and operations of a class
   * or an interface, literals of an enumeration), the compartments shown by a class or an interface, the abstract flag
   * of a class, the adjustment of its width, its copy, its duplication and its arrangement; the reversal of a
   * relation between two classifiers and the overrides of a generalization; a note attached to the element.
   *
   * @param id the identifier of the element of the first selection.
   * @param element the element of the first selection, or {@code null} for a note or a line.
   */
  void element(final int id, final Element element) {
    switch (element) {
      case SimpleClassifier _ -> menu.getItems().addAll(
          item("menu.add.attribute", () -> view.addMember(id, "attribute")),
          item("menu.add.method", () -> view.addMember(id, "method")), compartments(id), new SeparatorMenuItem());
      case Enumeration _ -> menu.getItems().addAll(item("menu.add.value", () -> view.addMember(id, "value")),
                                                  new SeparatorMenuItem());
      case null, default -> {
        // The other elements have no member.
      }
    }
    final SelectionActions actions = view.actions();
    if (element instanceof UmlClass entity) {
      menu.getItems().add(check("menu.abstract", entity.isAbstract(), () -> actions.changeFlag(
          () -> entity.setAbstract(!entity.isAbstract()), "action.edit.properties")));
    }
    if (element instanceof Classifier) {
      menu.getItems().addAll(item("menu.adjust.width", actions::adjustWidth),
                             item("menu.copy", actions::copySelection),
                             item("menu.duplicate", actions::duplicateSelection), arrange());
    }
    if (element instanceof Relationship relationship && !(relationship instanceof Multi)) {
      menu.getItems().add(item("menu.reverse", actions::reverseSelection));
    }
    if (element instanceof Specialization specialization) {
      menu.getItems().add(item("menu.overrides", () -> actions.overrides(specialization)));
    }
    if (element != null) {
      menu.getItems().addAll(item("menu.note.attached", () -> actions.addNoteTo(id)), new SeparatorMenuItem());
    }
  }

  /**
   * Creates the menu of the compartments shown by a class or an interface, as the menu "View" of Slyum 5.x (issue 126
   * of GitLab): those of the project, or one of the choices of {@link ViewEntity}; the current one is checked.
   *
   * @param id the identifier of the classifier of the first selection.
   *
   * @return the menu, whose choices apply to the classes and interfaces selected.
   */
  private Menu compartments(final int id) {
    final Menu compartments = new Menu(text("menu.compartments"));
    final ViewEntity current = view.diagram().node(id).flatMap(node -> node.display().compartments()).orElse(null);
    final ToggleGroup group = new ToggleGroup();
    compartments.getItems().add(radio(group, "display.entities.DEFAULT", current == null,
                                      () -> view.actions().showCompartments(null)));
    for (final ViewEntity choice : ViewEntity.values()) {
      compartments.getItems().add(radio(group, "display.entities." + choice.name(), choice == current,
                                        () -> view.actions().showCompartments(choice)));
    }
    return compartments;
  }

  /**
   * Creates the menu of the arrangement of the selection: the alignments and the orders of drawing.
   *
   * @return the menu.
   */
  private Menu arrange() {
    final Menu arrange = new Menu(text("menu.arrange"));
    final SelectionActions actions = view.actions();
    for (final Align align : Align.values()) {
      arrange.getItems().add(item("menu.align." + align.name(), () -> actions.align(align)));
    }
    arrange.getItems().add(new SeparatorMenuItem());
    for (final ZOrder order : ZOrder.values()) {
      arrange.getItems().add(item("menu.order." + order.name(), () -> actions.order(order)));
    }
    return arrange;
  }

  /**
   * Adds the items of the route of a link or line: a bend added or removed near the point of the menu, and the
   * automatic route of a generalization.
   *
   * @param line the link or line.
   * @param point the point of the diagram where the menu was opened, or the middle of the line from the keyboard.
   * @param bent {@code true} if the route has a bend to remove.
   * @param inheritance {@code true} for a generalization, which can be routed automatically.
   */
  void bends(final Selected line, final Point point, final boolean bent, final boolean inheritance) {
    final MenuItem remove = item("menu.bend.remove", () -> view.removeBend(line, point));
    remove.setDisable(!bent);
    menu.getItems().addAll(item("menu.bend.add", () -> view.addBend(line, point)), remove);
    if (inheritance) {
      menu.getItems().add(item("menu.autopath", view::autopath));
    }
    menu.getItems().add(new SeparatorMenuItem());
  }

  /**
   * Adds the items of the colour: the colour chooser, the colours chosen last (if any) and the default colour.
   *
   * @param recent the colours chosen last, the most recent first.
   */
  void colors(final List<Rgb> recent) {
    menu.getItems().add(item("menu.color", view.actions()::chooseColor));
    if (!recent.isEmpty()) {
      final Menu colors = new Menu(texts.apply("menu.color.recent"));
      for (final Rgb color : recent) {
        final MenuItem colorItem = new MenuItem(color.toHex(), Icons.swatch(color));
        colorItem.setOnAction(action -> view.actions().applyColor(color));
        colors.getItems().add(colorItem);
      }
      menu.getItems().add(colors);
    }
    menu.getItems().add(item("menu.color.reset", view.actions()::resetColor));
  }

  /**
   * Adds the items hiding and deleting the selection: none for the line of an association class (which goes with its
   * class), the deletion alone for the line of a note.
   *
   * @param first the first selection.
   */
  void removal(final Selected first) {
    if (first.is(Selected.Kind.LINE)) {
      return;
    }
    menu.getItems().add(new SeparatorMenuItem());
    if (!first.is(Selected.Kind.NOTE_LINE)) {
      menu.getItems().add(item("menu.hide", view.actions()::hideSelection));
    }
    menu.getItems().add(item("menu.delete", view.actions()::deleteSelection));
  }

  /**
   * Returns the text of an item without the mnemonic of the menu bar, which a context menu does not show.
   *
   * @param key the key of the text.
   *
   * @return the text, without underscore.
   */
  private String text(final String key) {
    return texts.apply(key).replace("_", "");
  }

  /**
   * Creates an item that shows a flag checked or not, and changes it.
   *
   * @param key the key of its text.
   * @param selected the current value of the flag.
   * @param action the change of the flag.
   *
   * @return the item.
   */
  private MenuItem check(final String key, final boolean selected, final Runnable action) {
    final CheckMenuItem item = new CheckMenuItem(text(key));
    item.setSelected(selected);
    item.setOnAction(event -> action.run());
    return item;
  }

  /**
   * Creates an item of a choice among several, checked when it is the current one.
   *
   * @param group the group of the choices, one of them checked.
   * @param key the key of its text.
   * @param selected {@code true} for the current choice.
   * @param action makes the choice.
   *
   * @return the item.
   */
  private MenuItem radio(final ToggleGroup group, final String key, final boolean selected, final Runnable action) {
    final RadioMenuItem item = new RadioMenuItem(text(key));
    item.setToggleGroup(group);
    item.setSelected(selected);
    item.setOnAction(event -> action.run());
    return item;
  }

  /**
   * Creates an item, with the icon of its key if there is one.
   *
   * @param key the key of its text.
   * @param action its action.
   *
   * @return the item.
   */
  private MenuItem item(final String key, final Runnable action) {
    final MenuItem item = new MenuItem(text(key));
    Icons.of(key, Icons.appearanceOf(view.getScene())).ifPresent(item::setGraphic);
    item.setOnAction(event -> action.run());
    return item;
  }

}
