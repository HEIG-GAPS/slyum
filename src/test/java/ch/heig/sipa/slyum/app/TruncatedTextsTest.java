package ch.heig.sipa.slyum.app;

import javafx.scene.Scene;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.util.WaitForAsyncUtils;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link TruncatedTexts}: a text shortened with an ellipsis shows its whole text in a tooltip, removed once
 * the text fits; a tooltip set by someone else is kept.
 */
@ExtendWith(ApplicationExtension.class)
final class TruncatedTextsTest {

  /** A long text, shortened in a narrow control. */
  private static final String LONG = "Show the literals of the enumerations in the new projects";
  /** A width too narrow for the long text. */
  private static final double NARROW = 80;
  /** A width wide enough for every text of the tests. */
  private static final double WIDE = 900;

  /** The stage of the tests. */
  private Stage stage;

  /**
   * Keeps the stage provided by TestFX.
   *
   * @param primaryStage the stage.
   */
  @Start
  void start(final Stage primaryStage) {
    stage = primaryStage;
  }

  /**
   * Shows controls in a column of a width, and waits for their layout.
   *
   * @param robot the TestFX robot.
   * @param column the column of the controls.
   * @param width the width of the column.
   */
  private void show(final FxRobot robot, final VBox column, final double width) {
    robot.interact(() -> {
      column.setMinWidth(width);
      column.setMaxWidth(width);
      if (stage.getScene() == null || stage.getScene().getRoot() != column) {
        stage.setScene(new Scene(column, width, WIDE));
      }
      stage.setWidth(width);
      stage.show();
    });
    WaitForAsyncUtils.waitForFxEvents();
  }

  /**
   * A label too narrow for its text gets a tooltip of its whole text, without the mark of its mnemonic; the tooltip is
   * removed once the label is wide enough, and follows a change of its text.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Truncated text: a shortened label shows its whole text in a tooltip until it fits")
  void testLabel(final FxRobot robot) {
    final Label label = new Label(LONG);
    final CheckBox box = new CheckBox("_" + LONG);
    box.setMnemonicParsing(true);
    final VBox column = new VBox(label, box);
    final List<Boolean> before = new ArrayList<>();
    robot.interact(() -> {
      TruncatedTexts.install(label);
      TruncatedTexts.install(box);
      before.add(TruncatedTexts.isTruncated(label));
    });
    show(robot, column, NARROW);
    final Tooltip narrow = label.getTooltip();
    final String boxTip = box.getTooltip() == null ? null : box.getTooltip().getText();
    robot.interact(() -> TruncatedTexts.update(label));
    final Tooltip again = label.getTooltip();
    robot.interact(() -> label.setText(LONG + " and more"));
    WaitForAsyncUtils.waitForFxEvents();
    final String changed = label.getTooltip().getText();
    show(robot, column, WIDE);
    assertAll(
        () -> assertEquals(List.of(false), before),
        () -> assertEquals(LONG, narrow.getText()),
        () -> assertTrue(narrow.getProperties().containsKey(TruncatedTexts.MARK)),
        () -> assertSame(narrow, again),
        () -> assertEquals(LONG, boxTip),
        () -> assertEquals(LONG + " and more", changed),
        () -> assertNull(label.getTooltip()),
        () -> assertNull(box.getTooltip()));
  }

  /**
   * A tooltip set by someone else is never replaced nor removed; a control without ellipsis or without text is never
   * shortened.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Truncated text: a tooltip set by someone else is kept")
  void testForeignTooltip(final FxRobot robot) {
    final Label label = new Label(LONG);
    final Tooltip foreign = new Tooltip("Mine");
    label.setTooltip(foreign);
    final Label clipped = new Label(LONG);
    clipped.setEllipsisString("");
    final Label empty = new Label();
    empty.setText(null);
    final VBox column = new VBox(label, clipped, empty);
    robot.interact(() -> {
      TruncatedTexts.install(label);
      TruncatedTexts.install(clipped);
      TruncatedTexts.install(empty);
    });
    show(robot, column, NARROW);
    assertAll(
        () -> assertSame(foreign, label.getTooltip()),
        () -> assertFalse(TruncatedTexts.isTruncated(clipped)),
        () -> assertNull(clipped.getTooltip()),
        () -> assertFalse(TruncatedTexts.isTruncated(empty)));
  }

  /**
   * Every labeled control of a tree is watched, those of the tabs and of the scroll panes included, before their
   * controls have a skin; a tab without content and a node that is not a parent hold nothing.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Truncated text: the controls of the tabs and of the scroll panes are watched")
  void testInstallAll(final FxRobot robot) {
    final Label inTab = new Label(LONG);
    final Label inScroll = new Label(LONG);
    final ScrollPane scroll = new ScrollPane(inScroll);
    scroll.setFitToWidth(true);
    final TabPane tabs = new TabPane(new Tab("A", new VBox(inTab)), new Tab("B"), new Tab("C", scroll));
    final VBox column = new VBox(tabs, new Rectangle(1, 1));
    robot.interact(() -> TruncatedTexts.installAll(column));
    show(robot, column, NARROW);
    robot.interact(() -> tabs.getSelectionModel().select(2));
    WaitForAsyncUtils.waitForFxEvents();
    assertAll(
        () -> assertEquals(LONG, inTab.getTooltip().getText()),
        () -> assertEquals(LONG, inScroll.getTooltip().getText()));
  }

}
