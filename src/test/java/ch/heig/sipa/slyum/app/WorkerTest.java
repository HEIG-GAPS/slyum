package ch.heig.sipa.slyum.app;

import javafx.application.Platform;
import javafx.stage.Stage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Worker}: the operations run in the background, in order, their results and errors reach the
 * JavaFX Application Thread, and the pending operations are completed when the queue finishes.
 */
@ExtendWith(ApplicationExtension.class)
final class WorkerTest {

  /** The longest wait of the tests, in seconds. */
  private static final long WAIT = 10;

  /**
   * Starts the JavaFX toolkit.
   *
   * @param stage the stage provided by TestFX, unused.
   */
  @Start
  void start(final Stage stage) {
    stage.hide();
  }

  /**
   * The result of an operation, run off the JavaFX Application Thread, is handed to it.
   */
  @Test
  @DisplayName("A result reaches the JavaFX Application Thread")
  void testResult() {
    final CompletableFuture<Boolean> background = new CompletableFuture<>();
    final CompletableFuture<String> result = new CompletableFuture<>();
    final Worker worker = new Worker(result::completeExceptionally);
    worker.submit(() -> {
      background.complete(!Platform.isFxApplicationThread());
      return "done";
    }, value -> result.complete(Platform.isFxApplicationThread() + value));
    assertAll(
        () -> assertTrue(background.get(WAIT, TimeUnit.SECONDS)),
        () -> assertEquals("truedone", result.get(WAIT, TimeUnit.SECONDS)),
        () -> assertTrue(worker.finish(WAIT)));
  }

  /**
   * The error of an operation reaches the error receiver on the JavaFX Application Thread.
   *
   * @throws Exception never.
   */
  @Test
  @DisplayName("An error reaches the error receiver")
  void testError() throws Exception {
    final CompletableFuture<Exception> received = new CompletableFuture<>();
    final Worker worker = new Worker(received::complete);
    worker.submit(() -> {
      throw new IOException("disk full");
    }, value -> received.complete(null));
    assertInstanceOf(IOException.class, received.get(WAIT, TimeUnit.SECONDS));
    worker.finish(WAIT);
  }

  /**
   * The last action of an operation runs on the JavaFX Application Thread after its result, and after its error.
   *
   * @throws Exception never.
   */
  @Test
  @DisplayName("The last action of an operation runs after its result or its error")
  void testAfter() throws Exception {
    final List<String> steps = new CopyOnWriteArrayList<>();
    final CompletableFuture<Boolean> afterResult = new CompletableFuture<>();
    final CompletableFuture<Boolean> afterError = new CompletableFuture<>();
    final Worker worker = new Worker(error -> steps.add("error"));
    worker.submit(() -> "done", steps::add, () -> afterResult.complete(Platform.isFxApplicationThread()));
    worker.submit(() -> {
      throw new IOException("disk full");
    }, value -> steps.add("never"), () -> afterError.complete(Platform.isFxApplicationThread()));
    assertAll(
        () -> assertTrue(afterResult.get(WAIT, TimeUnit.SECONDS)),
        () -> assertTrue(afterError.get(WAIT, TimeUnit.SECONDS)),
        () -> assertEquals(List.of("done", "error"), steps));
    worker.finish(WAIT);
  }

  /**
   * The queue waits for the pending operations, and reports a time-out.
   *
   * @throws Exception never.
   */
  @Test
  @DisplayName("The queue waits for the pending operations and reports a time-out")
  void testFinish() throws Exception {
    final CountDownLatch release = new CountDownLatch(1);
    final Worker worker = new Worker(error -> { });
    worker.submit(() -> awaitRelease(release), value -> { });
    final boolean early = worker.finish(0);
    release.countDown();
    assertAll(
        () -> assertFalse(early),
        () -> assertTrue(worker.finish(WAIT)));
  }

  /**
   * The number of pending operations counts an operation from its submission until its result is handed over.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The pending operations are counted until their result is handed over")
  void testPending(final FxRobot robot) {
    final CountDownLatch release = new CountDownLatch(1);
    final CompletableFuture<Integer> after = new CompletableFuture<>();
    final Worker worker = new Worker(error -> { });
    final List<Integer> counts = new ArrayList<>();
    robot.interact(() -> {
      counts.add(worker.pending().get());
      worker.submit(() -> awaitRelease(release), value -> after.complete(worker.pending().get()));
    });
    robot.interact(() -> counts.add(worker.pending().get()));
    release.countDown();
    assertAll(
        () -> assertEquals(0, after.get(WAIT, TimeUnit.SECONDS)),
        () -> assertEquals(List.of(0, 1), counts),
        () -> assertTrue(worker.finish(WAIT)));
  }

  /**
   * Waits, on the background thread, until a latch is released, the interruption being restored and reported as a
   * failure of the operation.
   *
   * @param release the latch.
   *
   * @return {@code true} if the latch was released in time.
   *
   * @throws IOException if the wait is interrupted.
   */
  private static boolean awaitRelease(final CountDownLatch release) throws IOException {
    try {
      return release.await(WAIT, TimeUnit.SECONDS);
    } catch (final InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IOException(e);
    }
  }

}
