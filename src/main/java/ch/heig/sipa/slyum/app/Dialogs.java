package ch.heig.sipa.slyum.app;

import javafx.application.HostServices;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * The dialogs of the system and the message boxes of the application: choice of a file to open or to save,
 * confirmation, offer with details (an update and its notes), progress of a long operation, error, the panel of
 * the settings, and the panels with an action (the choice of a colour).
 *
 * <p><b>Message boxes</b> (DESIGN.md §7): a confirmation shows the question as header ({@code <key>.title}), its
 * consequence as text ({@code <key>.text}), and two buttons in the order of the system ({@link ButtonBar}): the action
 * named by what it does ({@code <key>.action}) and Cancel. The action of a destructive confirmation is not the default
 * button and is shown in red. The boxes take the style sheets and the accent of the window. The information that needs
 * no decision is shown in the status bar instead (a notice of the main window).</p>
 *
 * <p>The windows that wait for the user ({@link FileChooser}, {@link Alert#showAndWait()}) are reached through
 * {@link Natives}, so that the tests replace them: the native file choosers are not available in the headless tests.
 * The production values ({@link Natives#SYSTEM}) are the methods of JavaFX themselves.</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
final class Dialogs {

  // *******************************************************************************************************************
  // Constants
  // *******************************************************************************************************************

  /**
   * The width of the frame showing the details of an offer, in pixels, at which its texts wrap: without it, the box
   * would be as wide as their longest paragraph, up to the width of all the screens.
   */
  private static final double DETAIL_WIDTH = 480;
  /** The height of the frame showing the details of an offer, in pixels. */
  private static final double DETAIL_HEIGHT = 240;
  /** The suffix of the key of the title of a message box, its header. */
  private static final String TITLE = ".title";
  /** The suffix of the key of the text of a message box. */
  private static final String TEXT = ".text";
  /** The suffix of the key of the name of the action of a message box. */
  private static final String ACTION = ".action";
  /** The key of the name of the button that cancels a message box. */
  private static final String CANCEL = "button.cancel";

  // *******************************************************************************************************************
  // Inner types
  // *******************************************************************************************************************

  /**
   * The windows of the system: the file choosers, the message boxes, the applications opening the documents and the
   * printer.
   *
   * @param open shows the chooser of a file to open, in front of its owner window, and gives the chosen file, or
   *             {@code null} if the user cancelled.
   * @param save shows the chooser of a file to save, in front of its owner window, and gives the chosen file, or
   *             {@code null} if the user cancelled.
   * @param folder shows the chooser of a folder, in front of its owner window, and gives the chosen folder, or
   *               {@code null} if the user cancelled.
   * @param question shows a message box, waits for the answer and gives the button chosen, or nothing if the box
   *                 was closed.
   * @param notice shows a message box without waiting.
   * @param opener opens a document, given by its address, with the application of the system, through the services
   *               of the host of the application.
   * @param printer the printer of the system: creates a job on its default printer, or gives nothing if the system has
   *                no printer.
   */
  record Natives(BiFunction<FileChooser, Window, File> open, BiFunction<FileChooser, Window, File> save,
                 BiFunction<DirectoryChooser, Window, File> folder, Function<Alert, Optional<ButtonType>> question,
                 Consumer<Alert> notice, BiConsumer<HostServices, String> opener,
                 Supplier<Optional<Printing.Job>> printer) {

    /** The windows of the system: the methods of JavaFX. */
    static final Natives SYSTEM = new Natives(FileChooser::showOpenDialog, FileChooser::showSaveDialog,
                                              DirectoryChooser::showDialog, Alert::showAndWait, Alert::show,
                                              HostServices::showDocument, new SystemPrinter());

  }

  // *******************************************************************************************************************
  // Attributes
  // *******************************************************************************************************************

  /** The owner window of the dialogs. */
  private final Supplier<Window> owner;
  /** The texts of the user interface. */
  private final Messages messages;
  /** The windows of the system. */
  private final Natives natives;

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Creates the dialogs of a window.
   *
   * @param owner gives the owner window of the dialogs.
   * @param messages the texts of the user interface.
   * @param natives the windows of the system.
   */
  Dialogs(final Supplier<Window> owner, final Messages messages, final Natives natives) {
    this.owner = owner;
    this.messages = messages;
    this.natives = natives;
  }

  // *******************************************************************************************************************
  // Files
  // *******************************************************************************************************************

  /**
   * Asks the user for a folder.
   *
   * @param titleKey the key of the title of the dialog.
   * @param initial the folder shown first, or {@code null}.
   *
   * @return the chosen folder, or nothing if the user cancelled.
   */
  Optional<Path> openFolder(final String titleKey, final Path initial) {
    final DirectoryChooser chooser = new DirectoryChooser();
    chooser.setTitle(messages.plain(titleKey));
    if (initial != null && java.nio.file.Files.isDirectory(initial)) {
      chooser.setInitialDirectory(initial.toFile());
    }
    return Optional.ofNullable(natives.folder().apply(chooser, front())).map(File::toPath);
  }

  /**
   * Asks the user for a file to open.
   *
   * @param titleKey the key of the title of the dialog.
   * @param filterKey the key of the description of the files.
   * @param pattern the patterns of the names of the files, separated by semicolons, e.g. {@code *.png;*.jpg}.
   *
   * @return the chosen file, or nothing if the user cancelled.
   */
  Optional<Path> openFile(final String titleKey, final String filterKey, final String pattern) {
    return Optional.ofNullable(natives.open().apply(chooser(titleKey, filterKey, pattern), front()))
                   .map(File::toPath);
  }

  /**
   * Asks the user for a file to write.
   *
   * @param titleKey the key of the title of the dialog.
   * @param initialName the proposed name of the file.
   * @param filterKey the key of the description of the files.
   * @param pattern the pattern of the names of the files, e.g. {@code *.zip}.
   *
   * @return the chosen file, or nothing if the user cancelled.
   */
  Optional<Path> saveFile(final String titleKey, final String initialName, final String filterKey,
                          final String pattern) {
    return saveFile(titleKey, null, initialName, filterKey, pattern);
  }

  /**
   * Asks the user for a file to write, starting in a folder, e.g. the folder of the project for an export.
   *
   * @param titleKey the key of the title of the dialog.
   * @param folder the folder shown first, or {@code null}; ignored when it is not a folder (moved, deleted).
   * @param initialName the proposed name of the file.
   * @param filterKey the key of the description of the files.
   * @param pattern the pattern of the names of the files, e.g. {@code *.zip}.
   *
   * @return the chosen file, or nothing if the user cancelled.
   */
  Optional<Path> saveFile(final String titleKey, final Path folder, final String initialName, final String filterKey,
                          final String pattern) {
    final FileChooser chooser = chooser(titleKey, filterKey, pattern);
    chooser.setInitialFileName(initialName);
    if (folder != null && java.nio.file.Files.isDirectory(folder)) {
      chooser.setInitialDirectory(folder.toFile());
    }
    return Optional.ofNullable(natives.save().apply(chooser, front())).map(File::toPath);
  }

  /**
   * Returns the owner of a dialog: the window having the focus, e.g. the panel of the settings when a dialog is opened
   * from it, so that this window comes back to the front when the dialog closes; the window of the application when
   * no window has the focus.
   *
   * @return the owner window.
   */
  private Window front() {
    return Window.getWindows().stream().filter(Window::isFocused).findFirst().orElse(owner.get());
  }

  /**
   * Creates a file chooser.
   *
   * @param titleKey the key of the title of the dialog.
   * @param filterKey the key of the description of the files.
   * @param pattern the patterns of the names of the files, separated by semicolons: each one is an extension of the
   *                filter, as the file choosers expect.
   *
   * @return the file chooser.
   */
  private FileChooser chooser(final String titleKey, final String filterKey, final String pattern) {
    final FileChooser chooser = new FileChooser();
    chooser.setTitle(messages.get(titleKey));
    chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(messages.get(filterKey),
                                                                             pattern.split(";")));
    return chooser;
  }

  // *******************************************************************************************************************
  // Message boxes
  // *******************************************************************************************************************

  /**
   * Asks the user to confirm an operation that can be undone or that destroys nothing.
   *
   * @param key the prefix of the keys of the question ({@code .title}), of its consequence ({@code .text}) and of the
   *            action ({@code .action}).
   * @param arguments the values inserted in the texts.
   *
   * @return {@code true} if the user chose the action.
   */
  boolean confirm(final String key, final Object... arguments) {
    return ask(key, false, arguments);
  }

  /**
   * Asks the user to confirm a destructive operation: the action is not the default button and is shown in red.
   *
   * @param key the prefix of the keys of the question ({@code .title}), of its consequence ({@code .text}) and of the
   *            action ({@code .action}).
   * @param arguments the values inserted in the texts.
   *
   * @return {@code true} if the user chose the action.
   */
  boolean confirmDestructive(final String key, final Object... arguments) {
    return ask(key, true, arguments);
  }

  /**
   * Shows a confirmation and waits for the answer.
   *
   * @param key the prefix of the keys of the texts.
   * @param destructive {@code true} if the operation destroys something.
   * @param arguments the values inserted in the texts.
   *
   * @return {@code true} if the user chose the action.
   */
  private boolean ask(final String key, final boolean destructive, final Object... arguments) {
    final Alert alert = alert(Alert.AlertType.CONFIRMATION, messages.get(key + TEXT, arguments));
    alert.setHeaderText(messages.get(key + TITLE, arguments));
    final ButtonType action = new ButtonType(messages.get(key + ACTION, arguments),
                                             ButtonBar.ButtonData.OK_DONE);
    alert.getButtonTypes().setAll(action, new ButtonType(messages.get(CANCEL),
                                                         ButtonBar.ButtonData.CANCEL_CLOSE));
    if (destructive) {
      final Button button = (Button) alert.getDialogPane().lookupButton(action);
      button.setDefaultButton(false);
      button.getStyleClass().add("danger");
    }
    return natives.question().apply(alert).map(ButtonType::getButtonData)
                  .filter(ButtonBar.ButtonData.OK_DONE::equals).isPresent();
  }

  /**
   * Proposes an operation that the user may postpone, with details to read before choosing (e.g. an update and its
   * notes): the question as header ({@code <key>.title}), its consequence as text ({@code <key>.text}), the details
   * under their heading ({@code <key>.details}) in a scrolling frame, and two buttons in the order of the system: the
   * action ({@code <key>.action}), default button, and the postponement ({@code <key>.decline}).
   *
   * @param key the prefix of the keys of the texts.
   * @param details the details, e.g. the notes of a release shown by {@link Markdown}.
   * @param arguments the values inserted in the texts.
   *
   * @return {@code true} if the user chose the action.
   */
  boolean offer(final String key, final Node details, final Object... arguments) {
    final Alert alert = alert(Alert.AlertType.CONFIRMATION, null);
    alert.setHeaderText(messages.get(key + TITLE, arguments));
    final Label text = new Label(messages.get(key + TEXT, arguments));
    text.setWrapText(true);
    text.getStyleClass().add("consequence");
    final ScrollPane frame = new ScrollPane(details);
    frame.setId("details");
    frame.getStyleClass().add("details");
    frame.setFitToWidth(true);
    frame.setFocusTraversable(true);
    frame.setPrefViewportWidth(DETAIL_WIDTH);
    frame.setPrefViewportHeight(DETAIL_HEIGHT);
    final Label heading = new Label(messages.get(key + ".details"));
    heading.getStyleClass().add("section-head");
    heading.setLabelFor(frame);
    final VBox content = new VBox(text, heading, frame);
    content.getStyleClass().addAll("panel-body", "offer");
    alert.getDialogPane().setContent(content);
    final ButtonType action = new ButtonType(messages.get(key + ACTION, arguments), ButtonBar.ButtonData.OK_DONE);
    alert.getButtonTypes().setAll(action, new ButtonType(messages.get(key + ".decline"),
                                                         ButtonBar.ButtonData.CANCEL_CLOSE));
    return natives.question().apply(alert).map(ButtonType::getButtonData)
                  .filter(ButtonBar.ButtonData.OK_DONE::equals).isPresent();
  }

  /**
   * Shows the progress of a long operation without waiting, e.g. a download, with a Cancel button: the operation
   * closes the box when it is done; the result of the box is set when the user cancels or closes it.
   *
   * @param titleKey the key of the title of the operation.
   * @param content the progress of the operation.
   * @param arguments the values inserted in the title.
   *
   * @return the box, shown.
   */
  Alert progress(final String titleKey, final Node content, final Object... arguments) {
    final Alert alert = alert(Alert.AlertType.NONE, null);
    alert.setHeaderText(messages.get(titleKey, arguments));
    alert.getDialogPane().setContent(content);
    alert.getButtonTypes().setAll(new ButtonType(messages.get(CANCEL), ButtonBar.ButtonData.CANCEL_CLOSE));
    natives.notice().accept(alert);
    return alert;
  }

  /**
   * Shows an information to the user, without waiting: its header ({@code <key>.title}) and its text
   * ({@code <key>.text}).
   *
   * @param key the prefix of the keys of the texts.
   * @param arguments the values inserted in the texts.
   */
  void information(final String key, final Object... arguments) {
    final Alert alert = alert(Alert.AlertType.INFORMATION, messages.get(key + TEXT, arguments));
    alert.setHeaderText(messages.get(key + TITLE, arguments));
    natives.notice().accept(alert);
  }

  /**
   * Shows an error to the user, without waiting: what happened and how to correct it.
   *
   * @param error the error, explained by {@link Messages#error(Throwable)}.
   */
  void error(final Throwable error) {
    final Alert alert = alert(Alert.AlertType.ERROR, messages.error(error));
    alert.setHeaderText(messages.get("error.title"));
    natives.notice().accept(alert);
  }

  /**
   * Shows a panel, e.g. the settings, and waits until the user closes it; its controls act at once.
   *
   * @param titleKey the key of the title of the panel.
   * @param content the content of the panel.
   */
  void panel(final String titleKey, final Node content) {
    final Alert alert = alert(Alert.AlertType.NONE, null);
    alert.setHeaderText(messages.get(titleKey));
    alert.getDialogPane().setContent(content);
    alert.getButtonTypes().setAll(closeButton());
    natives.question().apply(alert);
  }

  /**
   * Shows the window about the application and waits until the user closes it: the title of the window names it, with
   * no header; under the content, a separator, then a footer at the left of the button bar and Close at its right
   * (Enter and Escape close the window).
   *
   * @param content the content of the window, above the separator.
   * @param footer the node at the left of the button bar, e.g. the logo of the school.
   */
  void about(final Node content, final Node footer) {
    final Alert alert = alert(Alert.AlertType.NONE, null);
    alert.setTitle(messages.get("about.title"));
    alert.getDialogPane().setContent(new VBox(content, new Separator()));
    final ButtonType close = closeButton();
    alert.getButtonTypes().setAll(close);
    ((Button) alert.getDialogPane().lookupButton(close)).setDefaultButton(true);
    ButtonBar.setButtonData(footer, ButtonBar.ButtonData.LEFT);
    ((ButtonBar) alert.getDialogPane().lookup(".button-bar")).getButtons().addFirst(footer);
    natives.question().apply(alert);
  }

  /**
   * Shows a panel with an action, e.g. the choice of a colour, and waits until the user closes it: the action
   * ({@code actionKey}, default button in the accent colour, Enter) and Cancel (Escape), in the order of the system
   * (DESIGN.md §2.3): Cancel at the left of the action on macOS and Linux.
   *
   * @param titleKey the key of the title of the panel.
   * @param content the content of the panel.
   * @param actionKey the key of the name of the action.
   *
   * @return {@code true} if the user chose the action.
   */
  boolean panel(final String titleKey, final Node content, final String actionKey) {
    final Alert alert = alert(Alert.AlertType.NONE, null);
    alert.setHeaderText(messages.get(titleKey));
    alert.getDialogPane().setContent(content);
    final ButtonType action = new ButtonType(messages.get(actionKey), ButtonBar.ButtonData.OK_DONE);
    alert.getButtonTypes().setAll(action, new ButtonType(messages.get(CANCEL), ButtonBar.ButtonData.CANCEL_CLOSE));
    return natives.question().apply(alert).filter(action::equals).isPresent();
  }

  /**
   * Asks the user for a text, e.g. the new name of a diagram: the field under the question, the action (default
   * button, so that Enter applies the text; disabled while the field is blank) and the cancellation, in the order of
   * the system. The field has the focus, its text selected.
   *
   * @param titleKey the key of the question.
   * @param field the field, holding the current text.
   * @param actionKey the key of the name of the action.
   *
   * @return the text typed, without its surrounding spaces, or nothing if the user cancelled or left it blank.
   */
  Optional<String> input(final String titleKey, final TextField field, final String actionKey) {
    final Alert alert = alert(Alert.AlertType.NONE, null);
    alert.setHeaderText(messages.get(titleKey));
    alert.getDialogPane().setContent(field);
    final ButtonType action = new ButtonType(messages.get(actionKey), ButtonBar.ButtonData.OK_DONE);
    alert.getButtonTypes().setAll(action, new ButtonType(messages.get(CANCEL),
                                                         ButtonBar.ButtonData.CANCEL_CLOSE));
    alert.getDialogPane().lookupButton(action).disableProperty().bind(field.textProperty().map(String::isBlank));
    alert.setOnShown(event -> {
      field.requestFocus();
      field.selectAll();
    });
    return natives.question().apply(alert).filter(action::equals).map(chosen -> field.getText().strip())
                  .filter(text -> !text.isEmpty());
  }

  /**
   * Creates the button that closes a panel: Close, which cancels (Escape).
   *
   * @return the type of the button.
   */
  private ButtonType closeButton() {
    return new ButtonType(messages.get("button.close"), ButtonBar.ButtonData.CANCEL_CLOSE);
  }

  /**
   * Creates a message box owned by the window in front ({@link #front()}), titled with the name of the application,
   * with the style sheets and the accent of the window of the application, without the coloured icon of the type of
   * the box (DESIGN.md §3: one accent colour).
   *
   * @param type the type of the box.
   * @param text the text of the box, or {@code null}.
   *
   * @return the message box.
   */
  private Alert alert(final Alert.AlertType type, final String text) {
    final Alert alert = new Alert(type, text);
    final Window window = owner.get();
    alert.initOwner(front());
    alert.setTitle(messages.get("application.title"));
    alert.setHeaderText(null);
    alert.setGraphic(null);
    final Scene scene = window.getScene();
    final DialogPane pane = alert.getDialogPane();
    pane.getStylesheets().setAll(scene.getStylesheets());
    pane.setStyle(scene.getRoot().getStyle());
    return alert;
  }

}
