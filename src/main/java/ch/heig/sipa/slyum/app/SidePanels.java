package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.persistence.Settings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.SplitPane;
import javafx.scene.input.KeyCombination;

/**
 * The side panels of the main window around the diagrams: the tree of the project on the left, the properties on the
 * right (DESIGN.md §6), each of them shown or hidden, with its width kept.
 *
 * <p><b>Layout</b>: two split panes, the outer one holding the tree and the inner one, the inner one the diagrams and
 * the properties. The panels are not resized with the window ({@link SplitPane#setResizableWithParent}): when the
 * window grows, only the diagrams grow. The width of a panel is the distance, in pixels, between its divider and the
 * side of the window: the position of the divider, a ratio, is computed from it as soon as the split pane has its
 * width, so that the panels open again exactly as they were left. A width of 0 (first start) is the width of
 * DESIGN.md §5: {@value #TREE_WIDTH} px for the tree, {@value #PROPERTIES_RATIO} of the window for the properties.</p>
 *
 * <p><b>Commands</b>: each panel is shown or hidden, or both of them at once (diagram only), by an item of the View
 * menu ({@link #item}) with its shortcut ({@link #shortcut}: those of the sidebar and of the inspector on macOS), and
 * by a toggle button at its end of the tool bar, bound to its visibility.</p>
 *
 * <p>A panel hidden leaves its split pane and keeps its width, given back when it is shown again. The split panes place
 * their dividers on whole pixels: a width given back may differ from the one kept by less than a pixel.</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
final class SidePanels {

  // *******************************************************************************************************************
  // Constants
  // *******************************************************************************************************************

  /** The width of the tree at the first start, in pixels (DESIGN.md §5). */
  public static final double TREE_WIDTH = 240;
  /** The width of the properties panel at the first start, as a part of the window (DESIGN.md §5). */
  public static final double PROPERTIES_RATIO = 0.28;
  /** The key of the command showing or hiding the tree of the project. */
  public static final String TREE = "menu.view.tree";
  /** The key of the command showing or hiding the properties panel. */
  public static final String PROPERTIES = "menu.view.properties";
  /** The key of the command showing the diagrams alone, or the panels again. */
  public static final String DIAGRAM_ONLY = "menu.view.diagramOnly";

  // *******************************************************************************************************************
  // Attributes
  // *******************************************************************************************************************

  /** The outer split pane: tree and inner split pane. */
  private final SplitPane outer = new SplitPane();
  /** The inner split pane: diagrams and properties. */
  private final SplitPane inner = new SplitPane();
  /** The tree of the project. */
  private final Node treePanel;
  /** The properties panel. */
  private final Node propertiesPanel;
  /** {@code true} while the tree is shown. */
  private final BooleanProperty treeVisibility = new SimpleBooleanProperty(this, "treeShown");
  /** {@code true} while the properties panel is shown. */
  private final BooleanProperty propertiesVisibility = new SimpleBooleanProperty(this, "propertiesShown");
  /** The width of the tree, in pixels, 0 for its default; kept while it is hidden. */
  private double treeWidth;
  /** The width of the properties panel, in pixels, 0 for its default; kept while it is hidden. */
  private double propertiesWidth;

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Creates the panels, as they were left.
   *
   * @param tree the tree of the project.
   * @param diagrams the diagrams, always shown.
   * @param properties the properties panel.
   * @param panels the widths and the visibility of the panels.
   */
  SidePanels(final Node tree, final Node diagrams, final Node properties, final Settings.Panels panels) {
    this.treePanel = tree;
    this.propertiesPanel = properties;
    this.treeWidth = panels.treeWidth();
    this.propertiesWidth = panels.propertiesWidth();
    outer.setOrientation(Orientation.HORIZONTAL);
    inner.setOrientation(Orientation.HORIZONTAL);
    SplitPane.setResizableWithParent(tree, false);
    SplitPane.setResizableWithParent(properties, false);
    inner.getItems().add(diagrams);
    outer.getItems().add(inner);
    treeVisibility.set(panels.treeShown());
    propertiesVisibility.set(panels.propertiesShown());
    showTree(panels.treeShown());
    showProperties(panels.propertiesShown());
    treeVisibility.addListener((observable, before, after) -> showTree(after));
    propertiesVisibility.addListener((observable, before, after) -> showProperties(after));
  }

  // *******************************************************************************************************************
  // Getters & Setters
  // *******************************************************************************************************************

  /**
   * Returns the node of the panels, to place in the window.
   *
   * @return the outer split pane.
   */
  Node node() {
    return outer;
  }

  /**
   * Returns the visibility of the tree of the project.
   *
   * @return {@code true} while it is shown; set it to show or hide it.
   */
  BooleanProperty treeShownProperty() {
    return treeVisibility;
  }

  /**
   * Returns the visibility of the properties panel.
   *
   * @return {@code true} while it is shown; set it to show or hide it.
   */
  BooleanProperty propertiesShownProperty() {
    return propertiesVisibility;
  }

  /**
   * Returns the panels as they are now, to save them.
   *
   * @return their widths, in pixels, and their visibility.
   */
  Settings.Panels panels() {
    rememberWidths();
    return new Settings.Panels(treeWidth, propertiesWidth, treeVisibility.get(), propertiesVisibility.get());
  }

  // *******************************************************************************************************************
  // Commands
  // *******************************************************************************************************************

  /**
   * Shows the diagrams alone, or the panels again: hides both panels when one of them is shown, shows both of them
   * otherwise.
   */
  void toggleDiagramOnly() {
    final boolean show = !treeVisibility.get() && !propertiesVisibility.get();
    treeVisibility.set(show);
    propertiesVisibility.set(show);
  }

  /**
   * Returns the shortcut of a command of the panels (DESIGN.md §10).
   *
   * @param key the key of the command: {@link #TREE}, {@link #PROPERTIES} or {@link #DIAGRAM_ONLY}.
   * @param mac {@code true} on macOS, whose shortcuts are those of the sidebar and of the inspector of the system.
   *
   * @return the shortcut, as read by {@link KeyCombination#valueOf}.
   *
   * @throws IllegalArgumentException if the key is not a command of the panels.
   */
  static String shortcut(final String key, final boolean mac) {
    return switch (key) {
      case TREE -> mac ? "Ctrl+Shortcut+S" : "Alt+1";
      case PROPERTIES -> mac ? "Alt+Shortcut+I" : "Alt+2";
      case DIAGRAM_ONLY -> mac ? "Alt+Shortcut+0" : "Alt+0";
      default -> throw new IllegalArgumentException(key);
    };
  }

  /**
   * Builds the item of the View menu of a command of the panels, with its shortcut, kept in sync with the visibility of
   * the panels: the item of a panel is checked while it is shown, the item of the diagram only while both panels are
   * hidden.
   *
   * @param key the key of the command, also the identifier of the item: {@link #TREE}, {@link #PROPERTIES} or
   *     {@link #DIAGRAM_ONLY}.
   * @param messages the texts.
   * @param mac {@code true} on macOS.
   *
   * @return the item.
   *
   * @throws IllegalArgumentException if the key is not a command of the panels.
   */
  CheckMenuItem item(final String key, final Messages messages, final boolean mac) {
    final CheckMenuItem item = new CheckMenuItem(messages.get(key));
    item.setId(key);
    item.setAccelerator(KeyCombination.valueOf(shortcut(key, mac)));
    switch (key) {
      case TREE -> item.selectedProperty().bindBidirectional(treeVisibility);
      case PROPERTIES -> item.selectedProperty().bindBidirectional(propertiesVisibility);
      default -> bindDiagramOnly(item);
    }
    return item;
  }

  /**
   * Makes an item show the diagrams alone, or the panels again ({@link #toggleDiagramOnly}), checked while both panels
   * are hidden.
   *
   * @param item the item.
   */
  private void bindDiagramOnly(final CheckMenuItem item) {
    final BooleanBinding alone = treeVisibility.not().and(propertiesVisibility.not());
    item.setSelected(alone.get());
    alone.addListener((observable, before, after) -> item.setSelected(after));
    item.setOnAction(event -> {
      toggleDiagramOnly();
      item.setSelected(alone.get());
    });
  }

  // *******************************************************************************************************************
  // Layout
  // *******************************************************************************************************************

  /**
   * Shows or hides the tree: hidden, its width is kept; shown, it is placed at the left of the window with its width.
   * It is called with the visibility at the creation, when the tree is not placed yet, then at each change of it.
   *
   * @param shown {@code true} to show it.
   */
  private void showTree(final boolean shown) {
    if (!shown) {
      rememberWidths();
      outer.getItems().remove(treePanel);
      return;
    }
    outer.getItems().addFirst(treePanel);
    whenSized(outer, this::placeTree);
  }

  /**
   * Shows or hides the properties panel: hidden, its width is kept; shown, it is placed at the right of the diagrams
   * with its width. It is called with the visibility at the creation, when the panel is not placed yet, then at each
   * change of it.
   *
   * @param shown {@code true} to show it.
   */
  private void showProperties(final boolean shown) {
    if (!shown) {
      rememberWidths();
      inner.getItems().remove(propertiesPanel);
      return;
    }
    inner.getItems().add(propertiesPanel);
    whenSized(inner, this::placeProperties);
  }

  /**
   * Runs an action now when a split pane has its width, the panels being laid out before, so that the width of the
   * inner split pane follows the panels shown, and after, so that the split pane keeps the width of a panel placed
   * (it resizes a panel not resized with the window from its size at the last layout); or as soon as the split pane
   * gets its first width, during the first layout of the window.
   *
   * @param split the split pane.
   * @param action the action, run once.
   */
  private void whenSized(final SplitPane split, final Runnable action) {
    if (split.getWidth() > 0) {
      layoutNow();
      action.run();
      layoutNow();
      return;
    }
    split.widthProperty().addListener(new ChangeListener<>() {

      /**
       * Runs the action at the first width, the first change of a width of 0, then stops listening.
       *
       * @param observable the width.
       * @param before the width before.
       * @param after the width now.
       */
      @Override
      public void changed(final ObservableValue<? extends Number> observable, final Number before,
                          final Number after) {
        observable.removeListener(this);
        action.run();
      }

    });
  }

  /**
   * Lays out the panels now, their style sheets applied first (the thickness of a divider just added).
   */
  private void layoutNow() {
    outer.applyCss();
    outer.layout();
  }

  /**
   * Places the divider of the tree at its width from the left side, when the tree is shown.
   */
  private void placeTree() {
    if (!outer.getItems().contains(treePanel)) {
      return;
    }
    final double width = treeWidth > 0 ? treeWidth : TREE_WIDTH;
    outer.setDividerPosition(0, Math.clamp(width / outer.getWidth(), 0, 1));
  }

  /**
   * Places the divider of the properties at their width from the right side, when they are shown.
   */
  private void placeProperties() {
    if (!inner.getItems().contains(propertiesPanel)) {
      return;
    }
    final double width = (propertiesWidth > 0) ? propertiesWidth : (PROPERTIES_RATIO * outer.getWidth());
    inner.setDividerPosition(0, Math.clamp(1 - (width / inner.getWidth()), 0, 1));
  }

  /**
   * Keeps the widths of the panels shown, read from the positions of their dividers, once their split pane is laid
   * out.
   */
  private void rememberWidths() {
    if (outer.getItems().contains(treePanel) && outer.getWidth() > 0) {
      treeWidth = outer.getDividerPositions()[0] * outer.getWidth();
    }
    if (inner.getItems().contains(propertiesPanel) && inner.getWidth() > 0) {
      propertiesWidth = (1 - inner.getDividerPositions()[0]) * inner.getWidth();
    }
  }

}
