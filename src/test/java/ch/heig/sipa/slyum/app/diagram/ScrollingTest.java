package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Point;
import javafx.scene.Scene;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.util.WaitForAsyncUtils;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Tests of {@link Scrolling}: a point of the content of a scroll pane brought to the centre of its viewport, at once
 * or by a smooth scroll (DESIGN.md §9).
 */
@ExtendWith(ApplicationExtension.class)
final class ScrollingTest {

  /** The size of the viewport. */
  private static final double VIEWPORT = 200;
  /** The size of the content. */
  private static final double CONTENT = 1200;
  /** The scroll value of the middle of the content. */
  private static final double MIDDLE = 0.5;
  /** The precision of the scroll values. */
  private static final double EPSILON = 1e-3;
  /** The longest wait for a smooth scroll, in seconds. */
  private static final long WAIT = 5;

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
   * Shows a scroll pane on a large content.
   *
   * @param robot the TestFX robot.
   *
   * @return the pane.
   */
  private ScrollPane show(final FxRobot robot) {
    final ScrollPane[] pane = new ScrollPane[1];
    robot.interact(() -> {
      final Region content = new Region();
      content.setPrefSize(CONTENT, CONTENT);
      pane[0] = new ScrollPane(content);
      pane[0].setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
      pane[0].setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
      stage.setScene(new Scene(pane[0], VIEWPORT, VIEWPORT));
      stage.show();
    });
    WaitForAsyncUtils.waitForFxEvents();
    return pane[0];
  }

  /**
   * The scroll value puts the coordinate at the middle of the viewport, clamped; a content not larger than the
   * viewport does not scroll.
   */
  @Test
  @DisplayName("Scrolling: the value centres the coordinate, between 0 and 1")
  void testValue() {
    assertAll(() -> assertEquals(MIDDLE, Scrolling.value(CONTENT / 2, CONTENT, VIEWPORT), EPSILON),
              () -> assertEquals(0, Scrolling.value(0, CONTENT, VIEWPORT)),
              () -> assertEquals(1, Scrolling.value(CONTENT, CONTENT, VIEWPORT)),
              () -> assertEquals(0, Scrolling.value(VIEWPORT, VIEWPORT, VIEWPORT)),
              () -> assertEquals(CONTENT - VIEWPORT, Scrolling.offset(1, CONTENT, VIEWPORT)),
              () -> assertEquals(0, Scrolling.offset(1, VIEWPORT, VIEWPORT)));
  }

  /**
   * Without smooth scroll the pane is scrolled at once; with it, the pane reaches the same values after the animation.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the smooth scroll does not end in time.
   */
  @Test
  @DisplayName("DESIGN.md §9: the diagram is centred at once, or by a smooth scroll on a search")
  void testCenter(final FxRobot robot) throws Exception {
    final ScrollPane pane = show(robot);
    final Point middle = new Point(CONTENT / 2, CONTENT / 2);
    robot.interact(() -> Scrolling.center(pane, CONTENT, CONTENT, middle, false));
    final double atOnce = pane.getHvalue();
    final double[] started = new double[1];
    robot.interact(() -> {
      pane.setHvalue(0);
      pane.setVvalue(0);
      Scrolling.center(pane, CONTENT, CONTENT, middle, true);
      started[0] = pane.getHvalue();
    });
    WaitForAsyncUtils.waitFor(WAIT, TimeUnit.SECONDS, () -> Math.abs(pane.getVvalue() - MIDDLE) < EPSILON);
    assertAll(() -> assertEquals(MIDDLE, atOnce, EPSILON),
              () -> assertEquals(0, started[0], EPSILON),
              () -> assertEquals(MIDDLE, pane.getHvalue(), EPSILON));
  }

  /**
   * A smooth scroll is replaced by an immediate one when the preferences of the scene reduce the motion, or when the
   * pane is not shown.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("DESIGN.md §9: a smooth scroll is immediate when the motion is reduced or the pane is not shown")
  void testReducedMotion(final FxRobot robot) {
    final ScrollPane pane = show(robot);
    final ScrollPane hidden = new ScrollPane(new Region());
    final Point middle = new Point(CONTENT / 2, CONTENT / 2);
    final double[] values = new double[2];
    robot.interact(() -> {
      pane.getScene().getPreferences().setReducedMotion(true);
      Scrolling.center(pane, CONTENT, CONTENT, middle, true);
      values[0] = pane.getVvalue();
      Scrolling.center(hidden, CONTENT, CONTENT, middle, true);
      values[1] = hidden.getVvalue();
    });
    assertAll(() -> assertEquals(MIDDLE, values[0], EPSILON),
              () -> assertEquals(MIDDLE, values[1], EPSILON));
  }

}
