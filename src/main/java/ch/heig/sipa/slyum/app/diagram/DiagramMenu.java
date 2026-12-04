package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.app.icons.Icons;
import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.uml14.EnumEntity;
import ch.heig.sipa.slyum.model.uml14.Entity;
import ch.heig.sipa.slyum.model.uml14.SimpleEntity;
import ch.heig.sipa.slyum.model.uml14.UmlElement;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;

import java.util.List;
import java.util.function.UnaryOperator;

/**
 * The context menu of a {@link DiagramView}, filled group by group for its first selection: the members of a
 * classifier, the route of a link or line, the colour, then hiding and deleting. Each item runs an action of the view,
 * which records it.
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
   * Adds the items of a classifier: the addition of its members (attributes and operations of a class or an
   * interface, literals of an enumeration), the adjustment of its width and the duplication.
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
    if (element instanceof Entity) {
      menu.getItems().addAll(item("menu.adjust.width", view::adjustWidth),
                             item("menu.duplicate", view::duplicateSelection));
    }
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
    menu.getItems().add(item("menu.color", view::chooseColor));
    if (!recent.isEmpty()) {
      final Menu colors = new Menu(texts.apply("menu.color.recent"));
      for (final Rgb color : recent) {
        final MenuItem colorItem = new MenuItem(color.toHex(), Icons.swatch(color));
        colorItem.setOnAction(action -> view.applyColor(color));
        colors.getItems().add(colorItem);
      }
      menu.getItems().add(colors);
    }
    menu.getItems().add(item("menu.color.reset", view::resetColor));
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
      menu.getItems().add(item("menu.hide", view::hideSelection));
    }
    menu.getItems().add(item("menu.delete", view::deleteSelection));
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
    final MenuItem item = new MenuItem(texts.apply(key));
    Icons.of(key).ifPresent(item::setGraphic);
    item.setOnAction(event -> action.run());
    return item;
  }

}
