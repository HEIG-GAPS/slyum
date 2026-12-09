package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.model.uml.ModelException;
import ch.heig.sipa.slyum.model.uml.ValidationError;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link ActionErrors}: an action of the user that fails is explained by a message box, an input and output
 * failure by its cause; the other failures are not caught.
 */
@ExtendWith(ApplicationExtension.class)
final class ActionErrorsTest {

  /** The replaced windows of the system. */
  private final FakeNatives natives = new FakeNatives();
  /** The stage provided by TestFX, owner of the message boxes. */
  private Stage stage;

  /**
   * Keeps the stage and shows it, empty.
   *
   * @param primaryStage the stage provided by TestFX.
   */
  @Start
  void start(final Stage primaryStage) {
    stage = primaryStage;
    stage.setScene(new Scene(new Pane()));
    stage.show();
  }

  /**
   * An action that succeeds shows nothing; a refusal of the model and an input and output failure are explained, the
   * latter by its cause; another failure is not caught.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("An action that fails is explained: a refusal of the model, an input and output failure by its cause")
  void testRun(final FxRobot robot) {
    final ActionErrors errors = new ActionErrors(new Dialogs(() -> stage, new Messages(Languages.ENGLISH),
                                                             natives.natives()));
    final AtomicBoolean ran = new AtomicBoolean();
    robot.interact(() -> {
      errors.run(() -> ran.set(true));
      errors.run(() -> {
        throw new ModelException(ValidationError.INHERITANCE_CYCLE);
      });
      errors.run(() -> {
        throw new UncheckedIOException(new IOException("damaged"));
      });
    });
    final Messages messages = new Messages(Languages.ENGLISH);
    assertAll(
        () -> assertTrue(ran.get()),
        () -> assertEquals(List.of(messages.get("error.validation.INHERITANCE_CYCLE"), messages.get("error.io")),
                           natives.notices().stream().map(Alert::getContentText).toList()),
        () -> assertThrows(IllegalStateException.class, () -> errors.run(() -> {
          throw new IllegalStateException("bug");
        })));
  }

}
