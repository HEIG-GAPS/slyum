package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.persistence.Settings;
import javafx.scene.Scene;
import javafx.scene.control.SplitPane;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.util.WaitForAsyncUtils;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link SidePanels}: the widths of the tree and of the properties panel at the first start, given back as
 * they were left, kept when the window is resized and while a panel is hidden; the diagrams shown alone.
 */
@ExtendWith(ApplicationExtension.class)
final class SidePanelsTest {

  /** The width of the window. */
  private static final double WIDTH = 1000;
  /** A larger width of the window. */
  private static final double WIDER = 1400;
  /** The height of the window. */
  private static final double HEIGHT = 600;
  /** The width of the tree left by the user. */
  private static final double TREE = 300;
  /** The width of the properties left by the user. */
  private static final double PROPERTIES = 350;
  /** A width of the tree changed by the user. */
  private static final double MOVED = 200;
  /** The precision of the widths, in pixels: the dividers are placed on whole pixels. */
  private static final double EPSILON = 1;

  /** The stage of the tests. */
  private Stage stage;

  /**
   * Keeps the stage.
   *
   * @param window the stage provided by TestFX.
   */
  @Start
  void start(final Stage window) {
    this.stage = window;
  }

  /**
   * Shows side panels in the window, of the width of the tests.
   *
   * @param robot the TestFX robot.
   * @param saved the panels as they were left.
   *
   * @return the panels shown.
   */
  private SidePanels show(final FxRobot robot, final Settings.Panels saved) {
    final SidePanels[] panels = new SidePanels[1];
    robot.interact(() -> {
      panels[0] = new SidePanels(new Pane(), new Pane(), new Pane(), saved);
      stage.setScene(new Scene((SplitPane) panels[0].node(), WIDTH, HEIGHT));
      stage.show();
    });
    WaitForAsyncUtils.waitForFxEvents();
    return panels[0];
  }

  /**
   * Resizes the window.
   *
   * @param robot the TestFX robot.
   * @param width the new width.
   */
  private void resize(final FxRobot robot, final double width) {
    robot.interact(() -> stage.setWidth(width));
    WaitForAsyncUtils.waitForFxEvents();
  }

  /**
   * At the first start, the tree is 240 px wide and the properties 28 % of the window (DESIGN.md §5).
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("DESIGN.md §5: at the first start, the tree is 240 px wide and the properties 28 % of the window")
  void testDefault(final FxRobot robot) {
    final Settings.Panels panels = show(robot, Settings.Panels.DEFAULT).panels();
    assertAll(() -> assertEquals(SidePanels.TREE_WIDTH, panels.treeWidth(), EPSILON),
              () -> assertEquals(SidePanels.PROPERTIES_RATIO * WIDTH, panels.propertiesWidth(), EPSILON),
              () -> assertTrue(panels.treeShown()),
              () -> assertTrue(panels.propertiesShown()));
  }

  /**
   * The panels open again with the widths they were left with, and keep them when the window grows.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Panels: their widths are given back as they were left, and kept when the window grows")
  void testRestore(final FxRobot robot) {
    final Settings.Panels saved = new Settings.Panels(TREE, PROPERTIES, true, true);
    final SidePanels panels = show(robot, saved);
    final Settings.Panels opened = panels.panels();
    resize(robot, WIDER);
    final Settings.Panels wider = panels.panels();
    assertAll(() -> assertEquals(TREE, opened.treeWidth(), EPSILON),
              () -> assertEquals(PROPERTIES, opened.propertiesWidth(), EPSILON),
              () -> assertEquals(TREE, wider.treeWidth(), EPSILON),
              () -> assertEquals(PROPERTIES, wider.propertiesWidth(), EPSILON));
  }

  /**
   * A panel hidden at the start leaves its split pane, keeps its width, and gets it back when it is shown.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Panels: hidden, a panel keeps its width and gets it back when it is shown")
  void testHidden(final FxRobot robot) {
    final SidePanels panels = show(robot, new Settings.Panels(TREE, PROPERTIES, false, false));
    final SplitPane outer = (SplitPane) panels.node();
    final int hidden = outer.getItems().size();
    final Settings.Panels kept = panels.panels();
    robot.interact(() -> {
      panels.treeShownProperty().set(true);
      panels.propertiesShownProperty().set(true);
    });
    WaitForAsyncUtils.waitForFxEvents();
    final Settings.Panels shown = panels.panels();
    assertAll(() -> assertEquals(1, hidden),
              () -> assertEquals(new Settings.Panels(TREE, PROPERTIES, false, false), kept),
              () -> assertEquals(TREE, shown.treeWidth(), EPSILON),
              () -> assertEquals(PROPERTIES, shown.propertiesWidth(), EPSILON),
              () -> assertEquals(2, outer.getItems().size()));
  }

  /**
   * A width changed by the user is kept while the panel is hidden, then given back.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Panels: a width changed by the user is kept while the panel is hidden")
  void testMoved(final FxRobot robot) {
    final SidePanels panels = show(robot, new Settings.Panels(TREE, PROPERTIES, true, true));
    final SplitPane outer = (SplitPane) panels.node();
    robot.interact(() -> outer.setDividerPosition(0, MOVED / outer.getWidth()));
    WaitForAsyncUtils.waitForFxEvents();
    robot.interact(() -> panels.treeShownProperty().set(false));
    final double hidden = panels.panels().treeWidth();
    robot.interact(() -> panels.treeShownProperty().set(true));
    WaitForAsyncUtils.waitForFxEvents();
    assertAll(() -> assertEquals(MOVED, hidden, EPSILON),
              () -> assertEquals(MOVED, panels.panels().treeWidth(), EPSILON));
  }

  /**
   * A panel hidden before the first layout of the window is not placed when the window gets its width, and gets its
   * width back when it is shown again.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Panels: hidden before the first layout, a panel is not placed and keeps its width")
  void testHiddenBeforeLayout(final FxRobot robot) {
    final SidePanels[] panels = new SidePanels[1];
    robot.interact(() -> {
      panels[0] = new SidePanels(new Pane(), new Pane(), new Pane(), new Settings.Panels(TREE, PROPERTIES, true, true));
      panels[0].treeShownProperty().set(false);
      panels[0].propertiesShownProperty().set(false);
      stage.setScene(new Scene((SplitPane) panels[0].node(), WIDTH, HEIGHT));
      stage.show();
    });
    WaitForAsyncUtils.waitForFxEvents();
    final SplitPane outer = (SplitPane) panels[0].node();
    final int hidden = outer.getItems().size();
    robot.interact(() -> {
      panels[0].treeShownProperty().set(true);
      panels[0].propertiesShownProperty().set(true);
    });
    WaitForAsyncUtils.waitForFxEvents();
    final Settings.Panels shown = panels[0].panels();
    assertAll(() -> assertEquals(1, hidden),
              () -> assertEquals(TREE, shown.treeWidth(), EPSILON),
              () -> assertEquals(PROPERTIES, shown.propertiesWidth(), EPSILON));
  }

  /**
   * The diagrams are shown alone when a panel is shown, the panels again when both are hidden.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Panels: “Diagram only” hides both panels, or shows them again when both are hidden")
  void testDiagramOnly(final FxRobot robot) {
    final SidePanels panels = show(robot, new Settings.Panels(TREE, PROPERTIES, false, true));
    robot.interact(panels::toggleDiagramOnly);
    final Settings.Panels alone = panels.panels();
    robot.interact(panels::toggleDiagramOnly);
    final Settings.Panels both = panels.panels();
    assertAll(() -> assertFalse(alone.treeShown()),
              () -> assertFalse(alone.propertiesShown()),
              () -> assertTrue(both.treeShown()),
              () -> assertTrue(both.propertiesShown()));
  }

  /**
   * The shortcuts of the panels are those of DESIGN.md §10, and only the commands of the panels have one.
   */
  @Test
  @DisplayName("DESIGN.md §10: the shortcuts of the panels are Alt+1, Alt+2 and Alt+0; no other command is a panel")
  void testShortcuts() {
    assertAll(() -> assertEquals("Alt+1", SidePanels.shortcut(SidePanels.TREE, false)),
              () -> assertEquals("Alt+2", SidePanels.shortcut(SidePanels.PROPERTIES, false)),
              () -> assertEquals("Alt+0", SidePanels.shortcut(SidePanels.DIAGRAM_ONLY, false)),
              () -> assertThrows(IllegalArgumentException.class,
                                 () -> SidePanels.shortcut("menu.view.zoomIn", false)));
  }

}
