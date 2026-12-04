package ch.heig.sipa.slyum.persistence;

import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The settings of the user interface and its state: appearance, update check, window, panels, recent projects,
 * recent colours, and the preferences of the diagrams ({@link Drawing}).
 *
 * <p>Immutable, safe for concurrent use: the window replaces its settings when they change.</p>
 *
 * @param theme the appearance.
 * @param checkUpdates {@code true} to look for a new release at start-up.
 * @param window the bounds of the main window, or {@code null} at the first start.
 * @param maximized {@code true} if the main window is maximized.
 * @param panels the widths of the tree of the project and of the properties panel, and whether they are shown.
 * @param recent the recent projects, the most recent first, at most {@value #MAX_RECENT}.
 * @param lastFolder the folder of the last project opened or saved, or {@code null}.
 * @param grid {@code true} to draw the dots of the grid of the diagrams, as Slyum 5.x.
 * @param colors the colours chosen last, the most recent first, at most {@link Drawing#recentColors()}, as Slyum 5.x.
 * @param drawing the preferences of the diagrams.
 */
public record Settings(Theme theme, boolean checkUpdates, Rectangle window, boolean maximized, Panels panels,
                       List<Path> recent, Path lastFolder, boolean grid, List<Rgb> colors, Drawing drawing) {

  /** The largest number of recent projects (DESIGN.md §2.1). */
  public static final int MAX_RECENT = 10;
  /** The largest number of recent colours that can be chosen in the settings. */
  public static final int MAX_COLORS = 10;
  /** The settings at the first start. */
  public static final Settings DEFAULT = new Settings(Theme.SYSTEM, true, null, false, Panels.DEFAULT, List.of(),
                                                      null, true, List.of(), Drawing.DEFAULT);

  /**
   * The side panels of the window, on both sides of the diagram: the tree of the project on the left, the properties
   * on the right. Their widths are in pixels, so that they keep their size when the window is resized or opened
   * again; a width of 0 is not chosen yet, the window then gives the panel its width of DESIGN.md §5.
   *
   * <p>Immutable, safe for concurrent use.</p>
   *
   * @param treeWidth the width of the tree, in pixels, 0 if not chosen yet.
   * @param propertiesWidth the width of the properties panel, in pixels, 0 if not chosen yet.
   * @param treeShown {@code true} if the tree is shown.
   * @param propertiesShown {@code true} if the properties panel is shown.
   */
  public record Panels(double treeWidth, double propertiesWidth, boolean treeShown, boolean propertiesShown) {

    /** The panels at the first start: both shown, at the widths of the window. */
    public static final Panels DEFAULT = new Panels(0, 0, true, true);

    /**
     * Checks the widths.
     *
     * @param treeWidth the width of the tree.
     * @param propertiesWidth the width of the properties panel.
     * @param treeShown {@code true} if the tree is shown.
     * @param propertiesShown {@code true} if the properties panel is shown.
     *
     * @throws IllegalArgumentException if a width is negative or not finite.
     */
    public Panels {
      if (!(treeWidth >= 0 && propertiesWidth >= 0) || Double.isInfinite(treeWidth)
          || Double.isInfinite(propertiesWidth)) {
        throw new IllegalArgumentException("width");
      }
    }

  }

  /**
   * The appearance of the user interface.
   */
  public enum Theme {

    /** The appearance of the system. */
    SYSTEM,

    /** Light. */
    LIGHT,

    /** Dark. */
    DARK

  }

  /**
   * Checks the settings and copies the recent projects and colours, keeping the number of recent colours of the
   * preferences.
   *
   * @param theme the appearance.
   * @param checkUpdates {@code true} to look for a new release.
   * @param window the bounds of the window, or {@code null}.
   * @param maximized {@code true} if maximized.
   * @param panels the side panels.
   * @param recent the recent projects.
   * @param lastFolder the last folder, or {@code null}.
   * @param grid {@code true} to draw the grid.
   * @param colors the recent colours.
   * @param drawing the preferences of the diagrams.
   *
   * @throws NullPointerException if the theme, the panels, the preferences, a list, a recent project or a recent
   *     colour is {@code null}.
   */
  public Settings {
    Objects.requireNonNull(theme, "theme");
    Objects.requireNonNull(panels, "panels");
    Objects.requireNonNull(drawing, "drawing");
    recent = List.copyOf(recent.subList(0, Math.min(MAX_RECENT, recent.size())));
    colors = List.copyOf(colors.subList(0, Math.min(drawing.recentColors(), colors.size())));
  }

  /**
   * Returns these settings with another appearance.
   *
   * @param newTheme the appearance.
   *
   * @return the settings.
   */
  public Settings withTheme(final Theme newTheme) {
    return new Settings(newTheme, checkUpdates, window, maximized, panels, recent, lastFolder, grid, colors, drawing);
  }

  /**
   * Returns these settings with the update check on or off.
   *
   * @param newCheckUpdates {@code true} to look for a new release at start-up.
   *
   * @return the settings.
   */
  public Settings withCheckUpdates(final boolean newCheckUpdates) {
    return new Settings(theme, newCheckUpdates, window, maximized, panels, recent, lastFolder, grid, colors, drawing);
  }

  /**
   * Returns these settings with another state of the window.
   *
   * @param newWindow the bounds of the window.
   * @param newMaximized {@code true} if maximized.
   * @param newPanels the side panels.
   *
   * @return the settings.
   */
  public Settings withWindow(final Rectangle newWindow, final boolean newMaximized, final Panels newPanels) {
    return new Settings(theme, checkUpdates, newWindow, newMaximized, newPanels, recent, lastFolder, grid, colors,
                        drawing);
  }

  /**
   * Returns these settings with a project opened or saved: first of the recent projects, its folder the last one.
   *
   * @param file the file of the project.
   *
   * @return the settings.
   */
  public Settings withRecent(final Path file) {
    final Path absolute = file.toAbsolutePath().normalize();
    final List<Path> list = new ArrayList<>(recent);
    list.remove(absolute);
    list.addFirst(absolute);
    return new Settings(theme, checkUpdates, window, maximized, panels, list, absolute.getParent(), grid, colors,
                        drawing);
  }

  /**
   * Returns these settings without recent project.
   *
   * @return the settings.
   */
  public Settings withoutRecent() {
    return new Settings(theme, checkUpdates, window, maximized, panels, List.of(), lastFolder, grid, colors, drawing);
  }

  /**
   * Returns these settings with the dots of the grid shown or hidden.
   *
   * @param newGrid {@code true} to draw them.
   *
   * @return the settings.
   */
  public Settings withGrid(final boolean newGrid) {
    return new Settings(theme, checkUpdates, window, maximized, panels, recent, lastFolder, newGrid, colors, drawing);
  }

  /**
   * Returns these settings with a colour chosen: first of the recent colours, the oldest dropped beyond the number of
   * recent colours of the preferences.
   *
   * @param color the colour.
   *
   * @return the settings.
   */
  public Settings withColor(final Rgb color) {
    final List<Rgb> list = new ArrayList<>(colors);
    list.remove(color);
    list.addFirst(color);
    return new Settings(theme, checkUpdates, window, maximized, panels, recent, lastFolder, grid, list, drawing);
  }

  /**
   * Returns these settings with other preferences of the diagrams; the recent colours beyond their new number are
   * dropped.
   *
   * @param newDrawing the preferences.
   *
   * @return the settings.
   */
  public Settings withDrawing(final Drawing newDrawing) {
    return new Settings(theme, checkUpdates, window, maximized, panels, recent, lastFolder, grid, colors, newDrawing);
  }

}
