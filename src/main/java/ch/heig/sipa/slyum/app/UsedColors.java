package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.app.diagram.DiagramView;
import ch.heig.sipa.slyum.app.icons.Icons;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.EdgeLayout;
import ch.heig.sipa.slyum.model.project.MultiLayout;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.model.project.Note;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.persistence.Settings;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * The colours offered again by the Edit menu, by the tool bar and by the context menus of the diagrams: those used the
 * most by the project (issue 127 of GitLab), then the colours chosen last, as Slyum 5.x.
 *
 * <p><b>Algorithm</b> ({@link #of}): the colours of every element and note of every diagram are counted, but the
 * default ones, which "Default colour" gives already; the most used come first, the first met first among equals, then
 * the colours chosen last that are not among them, up to the number of the settings. The palette of a project is thus
 * built again from its content whenever it is opened, without being stored.</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
final class UsedColors {

  // *******************************************************************************************************************
  // Attributes
  // *******************************************************************************************************************

  /** The texts of the user interface. */
  private final Messages messages;
  /** Colours the selection of the current diagram. */
  private final Consumer<Rgb> apply;
  /** The menu of the colours, in the Edit menu. */
  private final Menu menu;
  /** The buttons of the colours, in the tool bar. */
  private final HBox bar = new HBox();
  /** The colours shown. */
  private List<Rgb> colors = List.of();

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Creates the menu and the buttons, without colour yet.
   *
   * @param messages the texts of the user interface.
   * @param menu the menu of the colours, empty.
   * @param apply colours the selection of the current diagram.
   */
  UsedColors(final Messages messages, final Menu menu, final Consumer<Rgb> apply) {
    this.messages = messages;
    this.menu = menu;
    this.apply = apply;
    bar.setId("recentColors");
    menu.setDisable(true);
  }

  // *******************************************************************************************************************
  // Getters & Setters
  // *******************************************************************************************************************

  /**
   * Returns the menu of the colours.
   *
   * @return the menu, disabled without colour.
   */
  Menu menu() {
    return menu;
  }

  /**
   * Returns the buttons of the colours.
   *
   * @return the bar, for the tool bar.
   */
  HBox bar() {
    return bar;
  }

  /**
   * Returns the colours shown.
   *
   * @return the colours, unmodifiable.
   */
  List<Rgb> colors() {
    return List.copyOf(colors);
  }

  // *******************************************************************************************************************
  // Methods
  // *******************************************************************************************************************

  /**
   * Shows the colours of a project; a colour chosen colours the selection. A button takes the height of the tool bar
   * and the spacing of the other buttons (style sheet), so that it has their size.
   *
   * @param project the project.
   * @param settings the settings: the colours chosen last, the number of colours, the default colour of a class.
   */
  void show(final Project project, final Settings settings) {
    final List<Rgb> shown = of(project, settings);
    if (shown.equals(colors)) {
      return;
    }
    colors = shown;
    menu.getItems().clear();
    bar.getChildren().clear();
    for (final Rgb color : colors) {
      final MenuItem item = new MenuItem(color.toHex(), Icons.swatch(color));
      item.setOnAction(event -> apply.accept(color));
      menu.getItems().add(item);
      final Button button = new Button(color.toHex(), Icons.swatch(color));
      button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
      button.setTooltip(new Tooltip(messages.get("color.recent", color.toHex())));
      button.setAccessibleText(button.getTooltip().getText());
      button.setOnAction(event -> apply.accept(color));
      button.setMaxHeight(Double.MAX_VALUE);
      bar.getChildren().add(button);
    }
    menu.setDisable(colors.isEmpty());
  }

  /**
   * Returns the colours offered for a project: those it uses the most, then the colours chosen last.
   *
   * @param project the project.
   * @param settings the settings: the colours chosen last, the number of colours, the default colour of a class.
   *
   * @return the colours, each once, at most the number of the settings.
   */
  static List<Rgb> of(final Project project, final Settings settings) {
    final Set<Rgb> defaults = Stream.of(settings.drawing().classColor(), DiagramView.NEW_COLOR,
                                        DiagramView.NEW_LINK_COLOR, DiagramView.NEW_NOTE_COLOR)
                                    .collect(java.util.stream.Collectors.toSet());
    final Map<Rgb, Integer> uses = new LinkedHashMap<>();
    project.getDiagrams().stream().flatMap(UsedColors::colorsOf).filter(color -> !defaults.contains(color))
           .forEach(color -> uses.merge(color, 1, Integer::sum));
    final Stream<Rgb> mostUsed = uses.entrySet().stream()
                                     .sorted(Map.Entry.comparingByValue(Comparator.reverseOrder()))
                                     .map(Map.Entry::getKey);
    return Stream.concat(mostUsed, settings.colors().stream()).filter(Objects::nonNull).distinct()
                 .limit(settings.drawing().recentColors()).toList();
  }

  /**
   * Returns the colours of what a diagram shows: its classifiers, its links, its n-ary associations, its notes.
   *
   * @param diagram the diagram.
   *
   * @return a colour per classifier, link, n-ary association and note.
   */
  private static Stream<Rgb> colorsOf(final Diagram diagram) {
    return Stream.of(diagram.getNodes().values().stream().map(NodeLayout::color),
                     diagram.getEdges().values().stream().map(EdgeLayout::color),
                     diagram.getMultis().values().stream().map(MultiLayout::color),
                     diagram.getNotes().stream().map(Note::color)).flatMap(colors -> colors);
  }

}
