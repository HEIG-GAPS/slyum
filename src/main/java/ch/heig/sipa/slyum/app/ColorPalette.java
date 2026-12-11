package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.app.diagram.FxPainter;
import ch.heig.sipa.slyum.app.icons.Icons;
import ch.heig.sipa.slyum.geometry.Rgb;
import javafx.scene.Node;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * The content of the colour chooser: the palette shown at once, the default colour first, then the swatches of the
 * palette, and below them a picker of any other colour.
 *
 * <p><b>Palette</b>: {@value #COLUMNS} columns, a column of greys then one per hue ({@link #HUES}), and
 * {@value #ROWS} rows from the lightest to the darkest tint ({@link #SATURATIONS}, {@link #BRIGHTNESSES}), the
 * light tints first, as they suit the classifiers. The default colour is a special case: it gives each element of the
 * selection back its own default colour (classifier, link or note), so that the user can always return to it.</p>
 *
 * <p><b>Selection</b>: exactly one choice is selected, the default colour, a swatch or the other colour of the picker.
 * The toggles share a group; clicking the selected toggle keeps it selected, and choosing a colour in the picker
 * deselects the toggles. At the opening, the swatch of the initial colour is selected, or the picker shows it when the
 * palette does not hold it.</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
final class ColorPalette {

  // *******************************************************************************************************************
  // Constants
  // *******************************************************************************************************************

  /** The number of columns of the palette: the greys and one column per hue. */
  private static final int COLUMNS = 10;
  /** The number of rows of the palette, from the lightest to the darkest tint. */
  private static final int ROWS = 5;
  /** The hue of each column after the greys, in degrees. */
  private static final double[] HUES = {0, 30, 55, 120, 165, 190, 220, 270, 320};
  /** The saturation of each row of the hues. */
  private static final double[] SATURATIONS = {0.12, 0.3, 0.55, 0.8, 0.9};
  /** The brightness of each row of the hues. */
  private static final double[] BRIGHTNESSES = {1, 1, 0.95, 0.8, 0.5};
  /** The brightness of each row of the greys. */
  private static final double[] GREYS = {1, 0.85, 0.65, 0.4, 0};

  // *******************************************************************************************************************
  // Attributes
  // *******************************************************************************************************************

  /** The toggles of the default colour and of the swatches, mutually exclusive. */
  private final ToggleGroup group = new ToggleGroup();
  /** The toggle of the default colour, its user data empty. */
  private final ToggleButton defaultColor;
  /** The swatches of the palette, row by row, each holding its colour as user data. */
  private final List<ToggleButton> swatches = new ArrayList<>();
  /** The picker of any other colour. */
  private final ColorPicker other;
  /** The content of the chooser. */
  private final VBox root;
  /** Whether the picker is deselecting the toggles, so that the group accepts no selection. */
  private boolean picking;

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Creates the content of the colour chooser.
   *
   * @param messages the texts of the user interface.
   * @param initial the colour selected first.
   */
  ColorPalette(final Messages messages, final Rgb initial) {
    defaultColor = new ToggleButton(messages.get("color.default"));
    defaultColor.setToggleGroup(group);
    defaultColor.setMaxWidth(Double.MAX_VALUE);
    defaultColor.getStyleClass().add("color-default");
    final GridPane grid = new GridPane();
    grid.getStyleClass().add("color-swatches");
    for (int row = 0; row < ROWS; row++) {
      for (int column = 0; column < COLUMNS; column++) {
        final ToggleButton swatch = swatch(messages, colorAt(row, column));
        swatches.add(swatch);
        grid.add(swatch, column, row);
      }
    }
    other = new ColorPicker(FxPainter.fx(initial));
    other.valueProperty().addListener((observable, before, after) -> pick());
    final Label label = new Label(messages.get("color.other"));
    label.setLabelFor(other);
    final HBox otherRow = new HBox(label, other);
    otherRow.getStyleClass().add("color-other");
    root = new VBox(defaultColor, grid, otherRow);
    root.getStyleClass().add("color-palette");
    group.selectedToggleProperty().addListener((observable, before, after) -> keepSelected(before, after));
    swatches.stream().filter(swatch -> initial.equals(swatch.getUserData())).findFirst().ifPresent(group::selectToggle);
  }

  /**
   * Creates the swatch of a colour: a toggle showing its colour only, named and explained by its hexadecimal value.
   *
   * @param messages the texts of the user interface.
   * @param color the colour of the swatch.
   *
   * @return the swatch, its user data the colour.
   */
  private ToggleButton swatch(final Messages messages, final Rgb color) {
    final ToggleButton swatch = new ToggleButton(color.toHex(), Icons.swatch(color));
    swatch.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
    swatch.setUserData(color);
    swatch.setToggleGroup(group);
    swatch.setTooltip(new Tooltip(messages.get("color.recent", color.toHex())));
    swatch.setAccessibleText(swatch.getTooltip().getText());
    swatch.getStyleClass().add("color-swatch");
    return swatch;
  }

  /**
   * Computes the colour of a cell of the palette: a grey in the first column, a tint of a hue in the others.
   *
   * @param row the row, from 0 (lightest) to {@value #ROWS} − 1 (darkest).
   * @param column the column, 0 for the greys.
   *
   * @return the colour of the cell.
   */
  static Rgb colorAt(final int row, final int column) {
    if (column == 0) {
      return FxPainter.rgb(Color.gray(GREYS[row]));
    }
    return FxPainter.rgb(Color.hsb(HUES[column - 1], SATURATIONS[row], BRIGHTNESSES[row]));
  }

  // *******************************************************************************************************************
  // Getters & Setters
  // *******************************************************************************************************************

  /**
   * Returns the content of the chooser, to show in a dialog.
   *
   * @return the content.
   */
  Node root() {
    return root;
  }

  /**
   * Returns the toggle of the default colour.
   *
   * @return the toggle.
   */
  ToggleButton defaultColor() {
    return defaultColor;
  }

  /**
   * Returns the swatches of the palette, row by row.
   *
   * @return the swatches, unmodifiable.
   */
  List<ToggleButton> swatches() {
    return Collections.unmodifiableList(swatches);
  }

  /**
   * Returns the picker of any other colour.
   *
   * @return the picker.
   */
  ColorPicker other() {
    return other;
  }

  /**
   * Returns the choice of the user.
   *
   * @return the colour of the selected swatch or of the picker, nothing for the default colour.
   */
  Optional<Rgb> chosen() {
    final Toggle selected = group.getSelectedToggle();
    if (selected == null) {
      return Optional.of(FxPainter.rgb(other.getValue()));
    }
    return Optional.ofNullable((Rgb) selected.getUserData());
  }

  // *******************************************************************************************************************
  // Selection
  // *******************************************************************************************************************

  /**
   * Chooses the colour of the picker: deselects the toggles.
   */
  private void pick() {
    picking = true;
    group.selectToggle(null);
    picking = false;
  }

  /**
   * Keeps a toggle selected when the user clicks the selected toggle, which would deselect it; only the picker
   * deselects the toggles.
   *
   * @param before the toggle selected before.
   * @param after the toggle selected now, {@code null} if none.
   */
  private void keepSelected(final Toggle before, final Toggle after) {
    if (after == null && !picking) {
      group.selectToggle(before);
    }
  }

}
