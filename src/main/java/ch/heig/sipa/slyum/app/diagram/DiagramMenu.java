package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.app.icons.Icons;
import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.ZOrder;
import ch.heig.sipa.slyum.model.uml14.Attribute;
import ch.heig.sipa.slyum.model.uml14.ClassEntity;
import ch.heig.sipa.slyum.model.uml14.EnumEntity;
import ch.heig.sipa.slyum.model.uml14.Entity;
import ch.heig.sipa.slyum.model.uml14.Inheritance;
import ch.heig.sipa.slyum.model.uml14.InterfaceEntity;
import ch.heig.sipa.slyum.model.uml14.Member;
import ch.heig.sipa.slyum.model.uml14.Method;
import ch.heig.sipa.slyum.model.uml14.Multi;
import ch.heig.sipa.slyum.model.uml14.Relation;
import ch.heig.sipa.slyum.model.uml14.SimpleEntity;
import ch.heig.sipa.slyum.model.uml14.UmlElement;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;

import java.util.List;
import java.util.function.UnaryOperator;

/**
 * The context menu of a {@link DiagramView}, filled group by group for its first selection: the member under the
 * pointer (static, abstract, up, down), the members of a classifier, its abstract flag, a note attached, the
 * arrangement (alignment and order), the reversal and the overrides of a relation, the route of a link or line, the
 * colour, then hiding and deleting, as Slyum 5.x. Each item runs an action of the view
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
   * @param entity the classifier of the member.
   * @param member the member.
   */
  void member(final Entity entity, final Member member) {
    final SelectionActions actions = view.actions();
    switch (member) {
      case Attribute attribute -> menu.getItems().add(check("menu.member.static", attribute.isStatic(),
          () -> actions.changeFlag(() -> attribute.setStatic(!attribute.isStatic()), "action.edit.attribute")));
      case Method method when !method.isConstructor() -> methodFlags(actions, entity, method);
      default -> {
        // A constructor or a literal has no flag.
      }
    }
    menu.getItems().addAll(item("menu.member.up", () -> actions.moveMember(entity, member, -1)),
                           item("menu.member.down", () -> actions.moveMember(entity, member, 1)),
                           new SeparatorMenuItem());
  }

  /**
   * Adds the flags of an operation: static, and abstract unless the operation belongs to an interface, whose
   * operations are always abstract.
   *
   * @param actions the actions of the view.
   * @param entity the classifier of the operation.
   * @param method the operation, not a constructor.
   */
  private void methodFlags(final SelectionActions actions, final Entity entity, final Method method) {
    menu.getItems().add(check("menu.member.static", method.isStatic(),
        () -> actions.changeFlag(() -> method.setStatic(!method.isStatic()), "action.edit.method")));
    if (!(entity instanceof InterfaceEntity)) {
      menu.getItems().add(check("menu.member.abstract", method.isAbstract(),
          () -> actions.changeFlag(() -> method.setAbstract(!method.isAbstract()), "action.edit.method")));
    }
  }

  /**
   * Adds the items of an element: the addition of the members of a classifier (attributes and operations of a class
   * or an interface, literals of an enumeration), the abstract flag of a class, the adjustment of its width, the
   * duplication and its arrangement; the reversal of a relation between two classifiers and the overrides of a
   * generalization; a note attached to the element.
   *
   * @param id the identifier of the element of the first selection.
   * @param element the element of the first selection, or {@code null} for a note or a line.
   */
  void element(final int id, final UmlElement element) {
    switch (element) {
      case SimpleEntity _ -> menu.getItems().addAll(item("menu.add.attribute", () -> view.addMember(id, "attribute")),
                                                    item("menu.add.method", () -> view.addMember(id, "method")),
                                                    new SeparatorMenuItem());
      case EnumEntity _ -> menu.getItems().addAll(item("menu.add.value", () -> view.addMember(id, "value")),
                                                  new SeparatorMenuItem());
      case null, default -> {
        // The other elements have no member.
      }
    }
    final SelectionActions actions = view.actions();
    if (element instanceof ClassEntity entity) {
      menu.getItems().add(check("menu.abstract", entity.isAbstract(), () -> actions.changeFlag(
          () -> entity.setAbstract(!entity.isAbstract()), "action.edit.properties")));
    }
    if (element instanceof Entity) {
      menu.getItems().addAll(item("menu.adjust.width", actions::adjustWidth),
                             item("menu.duplicate", actions::duplicateSelection), arrange());
    }
    if (element instanceof Relation relation && !(relation instanceof Multi)) {
      menu.getItems().add(item("menu.reverse", actions::reverseSelection));
    }
    if (element instanceof Inheritance inheritance) {
      menu.getItems().add(item("menu.overrides", () -> actions.overrides(inheritance)));
    }
    if (element != null) {
      menu.getItems().addAll(item("menu.note.attached", () -> actions.addNoteTo(id)), new SeparatorMenuItem());
    }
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
   * Creates an item, with the icon of its key if there is one.
   *
   * @param key the key of its text.
   * @param action its action.
   *
   * @return the item.
   */
  private MenuItem item(final String key, final Runnable action) {
    final MenuItem item = new MenuItem(text(key));
    Icons.of(key).ifPresent(item::setGraphic);
    item.setOnAction(event -> action.run());
    return item;
  }

}
