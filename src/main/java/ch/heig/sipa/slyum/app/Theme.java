package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.app.icons.Icons;
import ch.heig.sipa.slyum.persistence.Settings;
import javafx.application.ColorScheme;
import javafx.application.Platform;
import javafx.beans.value.ObservableValue;
import javafx.scene.Scene;
import javafx.scene.paint.Color;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * The appearance of a window (DESIGN.md §2.4, §3): Modena adjusted by the looked-up colours of {@code light.css} or
 * {@code dark.css}, then {@code base.css} and {@code diagram.css}; the light or dark appearance follows the system
 * unless the user chose one, and the accent of the system colours the selection and the focus. The root of the scene
 * has the style class {@value Icons#DARK_STYLE_CLASS} in the dark appearance, so that the icons drawn for it are chosen
 * ({@link Icons#appearanceOf}), and a listener is told of each change ({@link #setOnChange}).
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
final class Theme {

  /** The style sheet of the light appearance. */
  public static final String LIGHT = "light.css";
  /** The style sheet of the dark appearance. */
  public static final String DARK = "dark.css";
  /** The style sheet of the connection to Modena. */
  public static final String BASE = "base.css";
  /** The style sheet of the diagram and of the panels. */
  public static final String DIAGRAM = "diagram.css";
  /** The largest value of a channel of a colour. */
  private static final double CHANNEL = 255;

  /** The scene styled. */
  private final Scene scene;
  /** The colour scheme of the system. */
  private final ObservableValue<ColorScheme> scheme;
  /** The accent colour of the system. */
  private final ObservableValue<Color> accent;
  /** The choice of the user. */
  private Settings.Theme mode = Settings.Theme.SYSTEM;
  /** Runs after each change of the appearance. */
  private Runnable onChange = () -> { };

  /**
   * Styles a scene with the preferences of the system.
   *
   * @param scene the scene.
   */
  Theme(final Scene scene) {
    this(scene, Platform.getPreferences().colorSchemeProperty(), Platform.getPreferences().accentColorProperty());
  }

  /**
   * Styles a scene, e.g. for the tests.
   *
   * @param scene the scene.
   * @param scheme the colour scheme of the system.
   * @param accent the accent colour of the system.
   */
  Theme(final Scene scene, final ObservableValue<ColorScheme> scheme, final ObservableValue<Color> accent) {
    this.scene = Objects.requireNonNull(scene, "scene");
    this.scheme = scheme;
    this.accent = accent;
    scheme.addListener((observable, before, after) -> apply());
    accent.addListener((observable, before, after) -> apply());
    apply();
  }

  /**
   * Changes the choice of the user.
   *
   * @param newMode the appearance chosen.
   */
  void setMode(final Settings.Theme newMode) {
    mode = Objects.requireNonNull(newMode, "mode");
    apply();
  }

  /**
   * Sets what runs after each change of the appearance, e.g. the icons of the tool bar drawn again.
   *
   * @param newOnChange the action.
   */
  void setOnChange(final Runnable newOnChange) {
    onChange = Objects.requireNonNull(newOnChange, "onChange");
  }

  /**
   * Tells whether the dark appearance is applied.
   *
   * @return {@code true} for the dark appearance.
   */
  boolean isDark() {
    return switch (mode) {
      case LIGHT -> false;
      case DARK -> true;
      case SYSTEM -> scheme.getValue() == ColorScheme.DARK;
    };
  }

  /**
   * Returns the appearance applied, for the icons.
   *
   * @return the dark or the light appearance, as {@link #isDark()}.
   */
  Icons.Appearance appearance() {
    return isDark() ? Icons.Appearance.DARK : Icons.Appearance.LIGHT;
  }

  /**
   * Returns the appearance of the system, whatever the choice of the user: the menu bar of macOS follows it.
   *
   * @return the dark appearance if the colour scheme of the system is dark, the light one otherwise.
   */
  Icons.Appearance systemAppearance() {
    return scheme.getValue() == ColorScheme.DARK ? Icons.Appearance.DARK : Icons.Appearance.LIGHT;
  }

  /**
   * Applies the style sheets and the accent.
   */
  private void apply() {
    final boolean dark = isDark();
    scene.getStylesheets().setAll(stylesheets(dark));
    scene.getRoot().getStyleClass().remove(Icons.DARK_STYLE_CLASS);
    if (dark) {
      scene.getRoot().getStyleClass().add(Icons.DARK_STYLE_CLASS);
    }
    final Color color = accent.getValue();
    if (color != null) {
      scene.getRoot().setStyle("-c-accent: " + css(color) + ";");
    }
    onChange.run();
  }

  /**
   * Returns the style sheets of an appearance.
   *
   * @param dark {@code true} for the dark appearance.
   *
   * @return the addresses of the style sheets, in order.
   */
  static List<String> stylesheets(final boolean dark) {
    return List.of(url(dark ? DARK : LIGHT), url(BASE), url(DIAGRAM));
  }

  /**
   * Returns the address of a style sheet of the package.
   *
   * @param name the name of the style sheet.
   *
   * @return its address.
   */
  private static String url(final String name) {
    return Objects.requireNonNull(Theme.class.getResource(name), name).toExternalForm();
  }

  /**
   * Returns a colour in the notation of the CSS.
   *
   * @param color the colour.
   *
   * @return {@code #rrggbb}.
   */
  static String css(final Color color) {
    return String.format(Locale.ROOT, "#%02x%02x%02x", Math.round(color.getRed() * CHANNEL),
                         Math.round(color.getGreen() * CHANNEL), Math.round(color.getBlue() * CHANNEL));
  }

}
