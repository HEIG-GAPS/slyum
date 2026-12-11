package ch.heig.sipa.slyum.app;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;

import java.io.File;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Windows of the system replaced for the tests of the user interface: the file and folder choosers give the files
 * queued by the test (nothing when the queue is empty, as a cancelled dialog); the questions get the answers queued by
 * the test (nothing when the queue is empty, as a closed box) and are recorded; the message boxes shown without
 * waiting and the documents opened are recorded, never shown; the printer is a {@link FakePrinter}.
 *
 * <p>An answer chooses a button by its data ({@link #answer(ButtonBar.ButtonData)}), or the first button of an action
 * ({@code true}) or of the cancellation ({@code false}); it can first fill the content of the box
 * ({@link #answer(Consumer, boolean)}), as the user would.</p>
 *
 * <p>Confined to the test and the JavaFX Application Thread; the records may be read from the test thread.</p>
 */
final class FakeNatives {

  /** The files given by the next file or folder choosers. */
  private final Deque<File> files = new ArrayDeque<>();
  /** The answers of the next questions. */
  private final Deque<Function<Alert, Optional<ButtonType>>> answers = new ArrayDeque<>();
  /** The message boxes shown without waiting. */
  private final List<Alert> notices = new CopyOnWriteArrayList<>();
  /** The addresses of the documents opened with the applications of the system. */
  private final List<String> opened = new CopyOnWriteArrayList<>();
  /** The message boxes that waited for an answer. */
  private final List<Alert> questions = new CopyOnWriteArrayList<>();
  /** The names proposed by the choosers of a file to save. */
  private final List<String> proposed = new CopyOnWriteArrayList<>();
  /** The folders where the choosers of a file to save started, {@code null} for none. */
  private final List<File> folders = new CopyOnWriteArrayList<>();
  /** The printer of the system. */
  private final FakePrinter printer = new FakePrinter();

  /**
   * Queues the file given by the next file or folder chooser.
   *
   * @param file the file.
   *
   * @return these windows.
   */
  FakeNatives choose(final File file) {
    files.add(file);
    return this;
  }

  /**
   * Queues the answer of the next question: its first button of an action, or of the cancellation.
   *
   * @param ok {@code true} for the action, {@code false} for the cancellation.
   *
   * @return these windows.
   */
  FakeNatives answer(final boolean ok) {
    return answer(alert -> { }, ok);
  }

  /**
   * Queues the answer of the next question, after filling its content.
   *
   * @param fill fills the content of the box, e.g. types a name.
   * @param ok {@code true} for the action, {@code false} for the cancellation.
   *
   * @return these windows.
   */
  FakeNatives answer(final Consumer<Alert> fill, final boolean ok) {
    answers.add(alert -> {
      fill.accept(alert);
      return alert.getButtonTypes().stream()
                  .filter(button -> ok != (button.getButtonData() == ButtonBar.ButtonData.CANCEL_CLOSE))
                  .findFirst();
    });
    return this;
  }

  /**
   * Queues the answer of the next question: its button of a data.
   *
   * @param data the data of the button, e.g. {@link ButtonBar.ButtonData#NO}.
   *
   * @return these windows.
   */
  FakeNatives answer(final ButtonBar.ButtonData data) {
    answers.add(alert -> alert.getButtonTypes().stream().filter(button -> button.getButtonData() == data)
                              .findFirst());
    return this;
  }

  /**
   * Returns the message boxes shown without waiting.
   *
   * @return the boxes, in the order they were shown.
   */
  List<Alert> notices() {
    return notices;
  }

  /**
   * Returns the message boxes that waited for an answer.
   *
   * @return the boxes, in the order they were shown.
   */
  List<Alert> questions() {
    return questions;
  }

  /**
   * Returns the documents opened with the applications of the system.
   *
   * @return their addresses, in the order they were opened.
   */
  List<String> opened() {
    return opened;
  }

  /**
   * Returns the names proposed by the choosers of a file to save.
   *
   * @return the names, in the order the choosers were shown.
   */
  List<String> proposed() {
    return proposed;
  }

  /**
   * Returns the folders where the choosers of a file to save started.
   *
   * @return the folders, {@code null} for a chooser without initial folder, in the order the choosers were shown.
   */
  List<File> folders() {
    return folders;
  }

  /**
   * Returns the printer of the system, to set its answers and read its records.
   *
   * @return the printer.
   */
  FakePrinter printer() {
    return printer;
  }

  /**
   * Returns the headers of the message boxes shown without waiting.
   *
   * @return the headers, in the order they were shown.
   */
  List<String> headers() {
    return notices.stream().map(Alert::getHeaderText).toList();
  }

  /**
   * Returns the windows of the system for the application.
   *
   * @return the replaced windows.
   */
  Dialogs.Natives natives() {
    return new Dialogs.Natives((chooser, owner) -> files.poll(), (chooser, owner) -> {
      proposed.add(chooser.getInitialFileName());
      folders.add(chooser.getInitialDirectory());
      return files.poll();
    },
                               (chooser, owner) -> files.poll(), alert -> {
                                 questions.add(alert);
                                 final Function<Alert, Optional<ButtonType>> answer = answers.poll();
                                 return answer == null ? Optional.empty() : answer.apply(alert);
                               }, notices::add, (services, uri) -> opened.add(uri), printer);
  }

}
