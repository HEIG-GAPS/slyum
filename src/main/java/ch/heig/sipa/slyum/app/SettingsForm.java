package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.app.diagram.FxPainter;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.uml14.ClassDisplay;
import ch.heig.sipa.slyum.model.uml14.ParametersView;
import ch.heig.sipa.slyum.model.uml14.ViewEntity;
import ch.heig.sipa.slyum.persistence.Drawing;
import ch.heig.sipa.slyum.persistence.Settings;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.ComboBox;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TabPane;
import javafx.util.StringConverter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.function.Function;

/**
 * The form of the settings ({@code settings.fxml}), as the settings of Slyum 5.x: the appearance and the update
 * check; the colour of the new classifiers, the background of the diagrams, the colour and the opacity of the dots of
 * the grid, the size of the font, the jumps of the lines, the number of recent colours, the automatic route of the new
 * generalizations and the messages of a creation refused; the display of the members of a new project.
 *
 * <p>The form shows the settings given to {@link #load}; {@link #apply} returns them changed by the values of the
 * controls, so that nothing changes when the user closes the window without applying. The colour of the grid is
 * chosen only when its automatic colour is unchecked.</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
final class SettingsForm {

  /** The name of the view. */
  private static final String VIEW = "settings.fxml";
  /** The displays of the parameters offered, in the order of the properties panel. */
  private static final ParametersView[] PARAMETER_VIEWS = {ParametersView.TYPE_AND_NAME, ParametersView.TYPE,
                                                           ParametersView.NAME, ParametersView.NOTHING};
  /** The step of the opacity of the grid, in percent. */
  private static final int OPACITY_STEP = 10;

  /** The texts of the interface. */
  private final Messages messages;

  /** The tabs of the form. */
  @FXML
  private TabPane root;
  /** The appearance of the system. */
  @FXML
  private RadioButton system;
  /** The light appearance. */
  @FXML
  private RadioButton light;
  /** The dark appearance. */
  @FXML
  private RadioButton dark;
  /** The update check at start-up. */
  @FXML
  private CheckBox updates;
  /** The messages of a creation refused. */
  @FXML
  private CheckBox creationErrors;
  /** The colour of a new classifier. */
  @FXML
  private ColorPicker classColor;
  /** The colour of the background of the diagrams. */
  @FXML
  private ColorPicker background;
  /** The automatic colour of the dots of the grid. */
  @FXML
  private CheckBox gridAutomatic;
  /** The colour of the dots of the grid. */
  @FXML
  private ColorPicker gridColor;
  /** The opacity of the dots of the grid, in percent. */
  @FXML
  private Spinner<Integer> gridOpacity;
  /** The size of the font of the diagrams. */
  @FXML
  private Spinner<Integer> fontSize;
  /** The size of the jumps of the lines. */
  @FXML
  private ComboBox<Drawing.Jumps> jumps;
  /** The number of recent colours. */
  @FXML
  private Spinner<Integer> recentColors;
  /** The automatic route of the new generalizations. */
  @FXML
  private CheckBox autoRoute;
  /** The compartments shown by a new project. */
  @FXML
  private ComboBox<ViewEntity> entities;
  /** The parameters shown by a new project. */
  @FXML
  private ComboBox<ParametersView> parameters;
  /** The literals of the enumerations shown by a new project. */
  @FXML
  private CheckBox enumValues;
  /** The types shown by a new project. */
  @FXML
  private CheckBox types;

  /**
   * Creates the controller; the view is loaded by {@link #load}.
   *
   * @param messages the texts of the interface.
   */
  private SettingsForm(final Messages messages) {
    this.messages = messages;
  }

  /**
   * Loads the form and shows settings in it.
   *
   * @param messages the texts of the interface.
   * @param settings the settings shown.
   *
   * @return the form.
   *
   * @throws UncheckedIOException if the view cannot be read (a damaged installation).
   */
  static SettingsForm load(final Messages messages, final Settings settings) {
    final SettingsForm form = new SettingsForm(messages);
    final FXMLLoader loader = new FXMLLoader(SettingsForm.class.getResource(VIEW), messages.bundle());
    loader.setController(form);
    try {
      loader.load();
    } catch (final IOException e) {
      throw new UncheckedIOException(e);
    }
    form.show(settings);
    return form;
  }

  /**
   * Returns the view of the form.
   *
   * @return the tabs of the form.
   */
  Node root() {
    return root;
  }

  /**
   * Fills the controls with settings.
   *
   * @param settings the settings.
   */
  private void show(final Settings settings) {
    final Map<Settings.Theme, RadioButton> buttons = Map.of(Settings.Theme.SYSTEM, system, Settings.Theme.LIGHT,
                                                            light, Settings.Theme.DARK, dark);
    buttons.forEach((mode, button) -> button.setUserData(mode));
    system.getToggleGroup().selectToggle(buttons.get(settings.theme()));
    updates.setSelected(settings.checkUpdates());
    final Drawing drawing = settings.drawing();
    creationErrors.setSelected(drawing.creationErrors());
    classColor.setValue(FxPainter.fx(drawing.classColor()));
    background.setValue(FxPainter.fx(drawing.background()));
    gridAutomatic.setSelected(drawing.gridColor() == null);
    gridColor.setValue(FxPainter.fx(drawing.gridColor() == null ? Rgb.BLACK : drawing.gridColor()));
    gridColor.disableProperty().bind(gridAutomatic.selectedProperty());
    gridOpacity.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(
        Drawing.MIN_OPACITY, Drawing.MAX_OPACITY, drawing.gridOpacity(), OPACITY_STEP));
    fontSize.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(
        (int) Drawing.MIN_FONT_SIZE, (int) Drawing.MAX_FONT_SIZE, (int) drawing.fontSize()));
    choices(jumps, Drawing.Jumps.values(), drawing.jumps(), "settings.jumps.");
    recentColors.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(
        1, Settings.MAX_COLORS, drawing.recentColors()));
    autoRoute.setSelected(drawing.autoRoute());
    final ClassDisplay display = drawing.display();
    choices(entities, ViewEntity.values(), display.entities(), "display.entities.");
    choices(parameters, PARAMETER_VIEWS, display.parameters(), "display.parameters.");
    enumValues.setSelected(display.enumValues());
    types.setSelected(display.types());
  }

  /**
   * Fills a list of choices with the constants of an enumeration, each shown by its text.
   *
   * @param box the list.
   * @param values the constants offered.
   * @param selected the constant selected.
   * @param prefix the prefix of the keys of their texts, followed by their names.
   * @param <E> the type of the constants.
   */
  private <E extends Enum<E>> void choices(final ComboBox<E> box, final E[] values, final E selected,
                                           final String prefix) {
    box.getItems().setAll(values);
    final Function<E, String> text = value -> value == null ? "" : messages.get(prefix + value.name());
    box.setConverter(new StringConverter<>() {

      /**
       * Returns the text of a constant.
       *
       * @param value the constant, or {@code null}.
       *
       * @return its text, empty for {@code null}.
       */
      @Override
      public String toString(final E value) {
        return text.apply(value);
      }

      /**
       * Returns the constant of a text: the list is not editable, so no text is converted back.
       *
       * @param string the text.
       *
       * @return the constant selected.
       */
      @Override
      public E fromString(final String string) {
        return box.getValue();
      }

    });
    box.setValue(selected);
  }

  /**
   * Returns settings changed by the values of the controls.
   *
   * @param settings the settings changed, whose other values (window, recent projects…) are kept.
   *
   * @return the settings.
   */
  Settings apply(final Settings settings) {
    final ClassDisplay display = new ClassDisplay(entities.getValue(), parameters.getValue(),
                                                  enumValues.isSelected(), types.isSelected());
    final Drawing drawing = new Drawing(
        FxPainter.rgb(classColor.getValue()), FxPainter.rgb(background.getValue()),
        gridAutomatic.isSelected() ? null : FxPainter.rgb(gridColor.getValue()), gridOpacity.getValue(),
        fontSize.getValue(), jumps.getValue(), recentColors.getValue(), autoRoute.isSelected(),
        creationErrors.isSelected(), display);
    return settings.withTheme((Settings.Theme) system.getToggleGroup().getSelectedToggle().getUserData())
                   .withCheckUpdates(updates.isSelected()).withDrawing(drawing);
  }

}
