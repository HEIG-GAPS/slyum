package ch.heig.sipa.slyum.app;

import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link Dialogs}: the file and folder choosers and the message boxes, in French, with the windows of the
 * system replaced.
 */
@ExtendWith(ApplicationExtension.class)
final class DialogsTest {

  /** The index of the destructive confirmation among the questions. */
  private static final int DESTRUCTIVE = 3;
  /** The number of repetitions of a text longer than several screens. */
  private static final int LONG = 500;
  /** The largest width of the box of an offer, in pixels. */
  private static final double MAX_WIDTH = 640;
  /** The number of converted files of the information. */
  private static final int CONVERTED = 4;
  /** The style of the root of the window, the accent of the system. */
  private static final String ACCENT = "-c-accent: #0000ff;";

  /** The temporary folder of the test. */
  @TempDir
  private Path folder;
  /** The owner window. */
  private Stage stage;

  /**
   * Keeps the stage provided by TestFX as owner window, with a scene styled by an accent.
   *
   * @param primaryStage the stage.
   */
  @Start
  void start(final Stage primaryStage) {
    stage = primaryStage;
    final StackPane root = new StackPane();
    root.setStyle(ACCENT);
    stage.setScene(new Scene(root));
  }

  /**
   * Returns the dialogs of the stage, in French.
   *
   * @param natives the windows of the system.
   *
   * @return the dialogs.
   */
  private Dialogs dialogs(final Dialogs.Natives natives) {
    return new Dialogs(() -> stage, new Messages(Languages.FRENCH), natives);
  }

  /**
   * The file choosers are titled, filtered (one extension per pattern), owned by the window, and give the chosen
   * file or nothing.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The file choosers give the chosen file or nothing")
  void testFiles(final FxRobot robot) {
    final AtomicReference<FileChooser> shown = new AtomicReference<>();
    final File chosen = new File("chosen.slyum");
    final Dialogs.Natives natives = new Dialogs.Natives((chooser, owner) -> {
      shown.set(chooser);
      return owner == stage ? chosen : null;
    }, (chooser, owner) -> {
      shown.set(chooser);
      return null;
    }, (chooser, owner) -> null, alert -> Optional.empty(), alert -> { }, (services, uri) -> { }, new FakePrinter());
    final Dialogs dialogs = dialogs(natives);
    final List<Optional<Path>> results = new ArrayList<>();
    final List<FileChooser> choosers = new ArrayList<>();
    robot.interact(() -> {
      results.add(dialogs.openFile("open.title", "open.filter", "*.slyum;*.sly"));
      choosers.add(shown.get());
      results.add(dialogs.saveFile("save.title", "Banque.slyum", "save.filter", "*.slyum"));
      choosers.add(shown.get());
      dialogs.saveFile("export.title", folder, "Banque.svg", "export.filter.SVG", "*.svg");
      choosers.add(shown.get());
      dialogs.saveFile("export.title", folder.resolve("moved"), "Banque.svg", "export.filter.SVG", "*.svg");
      choosers.add(shown.get());
    });
    final FileChooser open = choosers.getFirst();
    assertAll(
        () -> assertEquals(Optional.of(chosen.toPath()), results.getFirst()),
        () -> assertEquals("Ouvrir un projet", open.getTitle()),
        () -> assertEquals("Projets Slyum", open.getExtensionFilters().getFirst().getDescription()),
        () -> assertEquals(List.of("*.slyum", "*.sly"), open.getExtensionFilters().getFirst().getExtensions()),
        () -> assertEquals(Optional.empty(), results.getLast()),
        () -> assertEquals("Enregistrer le projet", choosers.get(1).getTitle()),
        () -> assertEquals("Banque.slyum", choosers.get(1).getInitialFileName()),
        () -> assertEquals(folder.toFile(), choosers.get(2).getInitialDirectory()),
        () -> assertNull(choosers.getLast().getInitialDirectory()));
  }

  /**
   * The folder chooser is titled without mnemonic, starts in the initial folder when it exists, and gives the chosen
   * folder or nothing.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The folder chooser starts in an existing folder and gives the chosen folder or nothing")
  void testFolder(final FxRobot robot) {
    final List<DirectoryChooser> shown = new ArrayList<>();
    final File chosen = folder.toFile();
    final Dialogs.Natives natives = new Dialogs.Natives((chooser, owner) -> null, (chooser, owner) -> null,
                                                        (chooser, owner) -> {
                                                          shown.add(chooser);
                                                          return shown.size() == 1 ? chosen : null;
                                                        }, alert -> Optional.empty(), alert -> { },
                                                        (services, uri) -> { }, new FakePrinter());
    final Dialogs dialogs = dialogs(natives);
    final List<Optional<Path>> results = new ArrayList<>();
    robot.interact(() -> {
      results.add(dialogs.openFolder("convertFolder.title", folder));
      results.add(dialogs.openFolder("convertFolder.title", null));
      results.add(dialogs.openFolder("convertFolder.title", folder.resolve("missing")));
    });
    assertAll(
        () -> assertEquals(Optional.of(folder), results.getFirst()),
        () -> assertEquals(Optional.empty(), results.get(1)),
        () -> assertEquals("Choisir le dossier des anciens projets", shown.getFirst().getTitle()),
        () -> assertEquals(chosen, shown.getFirst().getInitialDirectory()),
        () -> assertNull(shown.get(1).getInitialDirectory()),
        () -> assertNull(shown.getLast().getInitialDirectory()));
  }

  /**
   * A confirmation shows its question, its consequence and its action, given by the action only, a destructive one
   * not being the default button; the errors are shown without waiting; a panel waits until it is closed; all are
   * titled with the name of the application, owned by the window and styled as it.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A confirmation names its action; errors are shown without waiting; a panel waits")
  void testMessages(final FxRobot robot) {
    final FakeNatives natives = new FakeNatives().answer(true).answer(false).answer(alert -> { }, true)
                                                 .answer(false).answer(ButtonBar.ButtonData.NO);
    final Dialogs dialogs = dialogs(natives.natives());
    final List<Boolean> confirmed = new ArrayList<>();
    final Label content = new Label("Contenu");
    robot.interact(() -> {
      confirmed.add(dialogs.confirm("convert", "Banque.sly"));
      confirmed.add(dialogs.confirm("convert", "Banque.sly"));
      confirmed.add(dialogs.confirmDestructive("diagram.delete", "Comptes"));
      confirmed.add(dialogs.confirmDestructive("diagram.delete", "Comptes"));
      confirmed.add(dialogs.confirm("convert", "Banque.sly"));
      dialogs.error(new IOException("disk"));
      dialogs.panel("about.title", content);
    });
    final List<Alert> questions = natives.questions();
    final Alert first = questions.getFirst();
    final Button action = (Button) first.getDialogPane().lookupButton(first.getButtonTypes().getFirst());
    final Alert destructive = questions.get(DESTRUCTIVE);
    final Button danger = (Button) destructive.getDialogPane().lookupButton(destructive.getButtonTypes().getFirst());
    final Alert notice = natives.notices().getFirst();
    assertAll(
        () -> assertEquals(List.of(true, false, true, false, false), confirmed),
        () -> assertEquals("Convertir « Banque.sly » au nouveau format ?", first.getHeaderText()),
        () -> assertTrue(first.getContentText().startsWith("Ce projet a été créé avec Slyum 5")),
        () -> assertEquals("Convertir", first.getButtonTypes().getFirst().getText()),
        () -> assertEquals(ButtonBar.ButtonData.OK_DONE, first.getButtonTypes().getFirst().getButtonData()),
        () -> assertEquals("Annuler", first.getButtonTypes().getLast().getText()),
        () -> assertEquals(ButtonBar.ButtonData.CANCEL_CLOSE, first.getButtonTypes().getLast().getButtonData()),
        () -> assertTrue(action.isDefaultButton()),
        () -> assertFalse(action.getStyleClass().contains("danger")),
        () -> assertEquals("Supprimer le diagramme « Comptes » ?", destructive.getHeaderText()),
        () -> assertFalse(danger.isDefaultButton()),
        () -> assertTrue(danger.getStyleClass().contains("danger")),
        () -> assertEquals(Alert.AlertType.CONFIRMATION, first.getAlertType()),
        () -> assertEquals("Slyum 6", first.getTitle()),
        () -> assertNull(first.getGraphic()),
        () -> assertSame(stage, first.getOwner()),
        () -> assertEquals(stage.getScene().getStylesheets(), first.getDialogPane().getStylesheets()),
        () -> assertEquals(ACCENT, first.getDialogPane().getStyle()),
        () -> assertEquals(Alert.AlertType.ERROR, notice.getAlertType()),
        () -> assertEquals("Une erreur est survenue", notice.getHeaderText()),
        () -> assertTrue(notice.getContentText().startsWith("Le fichier ne peut pas")),
        () -> assertSame(content, questions.getLast().getDialogPane().getContent()),
        () -> assertEquals("À propos de Slyum 6", questions.getLast().getHeaderText()),
        () -> assertEquals(List.of("Fermer"),
                           questions.getLast().getButtonTypes().stream().map(ButtonType::getText).toList()));
  }

  /**
   * A panel with an action shows the action as default button and Cancel, in the order of the system; it tells
   * whether the action was chosen.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A panel with an action tells whether the action was chosen; the action is the default button")
  void testPanel(final FxRobot robot) {
    final FakeNatives natives = new FakeNatives().answer(true).answer(false);
    final Dialogs dialogs = dialogs(natives.natives());
    final List<Boolean> chosen = new ArrayList<>();
    final Label content = new Label("Couleur");
    robot.interact(() -> {
      chosen.add(dialogs.panel("color.title", content, "color.action"));
      chosen.add(dialogs.panel("color.title", content, "color.action"));
      chosen.add(dialogs.panel("color.title", content, "color.action"));
    });
    final Alert panel = natives.questions().getFirst();
    final ButtonType action = panel.getButtonTypes().getFirst();
    final ButtonType cancel = panel.getButtonTypes().getLast();
    assertAll(
        () -> assertEquals(List.of(true, false, false), chosen),
        () -> assertEquals("Choisir une couleur", panel.getHeaderText()),
        () -> assertSame(content, panel.getDialogPane().getContent()),
        () -> assertEquals("Appliquer", action.getText()),
        () -> assertEquals(ButtonBar.ButtonData.OK_DONE, action.getButtonData()),
        () -> assertTrue(((Button) panel.getDialogPane().lookupButton(action)).isDefaultButton()),
        () -> assertEquals("Annuler", cancel.getText()),
        () -> assertEquals(ButtonBar.ButtonData.CANCEL_CLOSE, cancel.getButtonData()));
  }

  /**
   * An input asks for a text: the action is the default button (Enter applies the text) and is disabled while the field
   * is blank; the text is given without its surrounding spaces, nothing if blank or cancelled; once shown, the field
   * has the focus and its text is selected.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("An input gives the text typed; Enter applies it; a blank text or a cancellation gives nothing")
  void testInput(final FxRobot robot) {
    final FakeNatives natives = new FakeNatives().answer(alert -> field(alert).setText("  New  "), true)
                                                 .answer(alert -> field(alert).setText(" "), true).answer(false);
    final Dialogs dialogs = dialogs(natives.natives());
    final List<Optional<String>> typed = new ArrayList<>();
    final TextField field = new TextField("Old");
    robot.interact(() -> {
      typed.add(dialogs.input("diagram.rename", field, "diagram.rename.action"));
      typed.add(dialogs.input("diagram.rename", field, "diagram.rename.action"));
      typed.add(dialogs.input("diagram.rename", field, "diagram.rename.action"));
    });
    final Alert input = natives.questions().getFirst();
    final Button action = (Button) input.getDialogPane().lookupButton(input.getButtonTypes().getFirst());
    robot.interact(() -> {
      field.setText("Shown");
      input.getOnShown().handle(null);
    });
    assertAll(
        () -> assertEquals(List.of(Optional.of("New"), Optional.<String>empty(), Optional.<String>empty()), typed),
        () -> assertEquals("Nouveau nom du diagramme", input.getHeaderText()),
        () -> assertEquals("Renommer", action.getText()),
        () -> assertTrue(action.isDefaultButton()),
        () -> assertFalse(action.isDisabled()),
        () -> assertEquals("Shown", field.getSelectedText()),
        () -> assertEquals(ButtonBar.ButtonData.CANCEL_CLOSE, input.getButtonTypes().getLast().getButtonData()));
  }

  /**
   * Returns the field of an input.
   *
   * @param alert the box of the input.
   *
   * @return its field.
   */
  private static TextField field(final Alert alert) {
    return (TextField) alert.getDialogPane().getContent();
  }

  /**
   * An offer shows its question, its consequence, its details under their heading in a scrolling frame, the action
   * and the postponement; it tells whether the action was chosen.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("An offer shows its details and tells whether the action was chosen")
  void testOffer(final FxRobot robot) {
    final FakeNatives natives = new FakeNatives().answer(true).answer(false);
    final Dialogs dialogs = dialogs(natives.natives());
    final List<Boolean> accepted = new ArrayList<>();
    final Label details = new Label("Nouveautés de la version");
    robot.interact(() -> {
      accepted.add(dialogs.offer("update.offer", details, "6.1.0", "6.0.0"));
      accepted.add(dialogs.offer("update.offer", details, "6.1.0", "6.0.0"));
    });
    final Alert offer = natives.questions().getFirst();
    final VBox content = (VBox) offer.getDialogPane().getContent();
    final Label text = (Label) content.getChildren().getFirst();
    final Label heading = (Label) content.getChildren().get(1);
    final ScrollPane frame = assertInstanceOf(ScrollPane.class, content.getChildren().getLast());
    assertAll(
        () -> assertEquals(List.of(true, false), accepted),
        () -> assertEquals("Slyum 6.1.0 est disponible", offer.getHeaderText()),
        () -> assertEquals("Voulez-vous la télécharger et l’installer maintenant ?", text.getText()),
        () -> assertEquals("Nouveautés", heading.getText()),
        () -> assertSame(frame, heading.getLabelFor()),
        () -> assertEquals("details", frame.getId()),
        () -> assertSame(details, frame.getContent()),
        () -> assertEquals(List.of("Télécharger et installer", "Plus tard"),
                           offer.getButtonTypes().stream().map(ButtonType::getText).toList()));
  }

  /**
   * The box of an offer keeps a reasonable width whatever the length of the notes of the release, which wrap, instead
   * of the width of all the screens.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("An offer with long notes keeps a reasonable width, its notes wrap")
  void testOfferWidth(final FxRobot robot) {
    final FakeNatives natives = new FakeNatives().answer(false);
    final AtomicReference<Double> width = new AtomicReference<>();
    robot.interact(() -> {
      dialogs(natives.natives()).offer("update.offer", Markdown.render("- **Note**: " + "long text ".repeat(LONG)),
                                       "6.1.0", "6.0.0");
      final DialogPane pane = natives.questions().getFirst().getDialogPane();
      pane.applyCss();
      width.set(pane.prefWidth(-1));
    });
    assertTrue(width.get() < MAX_WIDTH, "width: " + width.get());
  }

  /**
   * The progress of an operation and an information are shown without waiting; the progress has a Cancel button.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The progress and the information are shown without waiting")
  void testNotices(final FxRobot robot) {
    final FakeNatives natives = new FakeNatives();
    final Dialogs dialogs = dialogs(natives.natives());
    final Label content = new Label("Progression");
    final AtomicReference<Alert> box = new AtomicReference<>();
    robot.interact(() -> {
      box.set(dialogs.progress("update.download.title", content, "6.1.0"));
      dialogs.information("convertFolder.done", CONVERTED, 1, 0);
    });
    final Alert information = natives.notices().getLast();
    assertAll(
        () -> assertSame(box.get(), natives.notices().getFirst()),
        () -> assertEquals(Alert.AlertType.NONE, box.get().getAlertType()),
        () -> assertEquals("Téléchargement de Slyum 6.1.0", box.get().getHeaderText()),
        () -> assertSame(content, box.get().getDialogPane().getContent()),
        () -> assertEquals(List.of(ButtonBar.ButtonData.CANCEL_CLOSE),
                           box.get().getButtonTypes().stream().map(ButtonType::getButtonData).toList()),
        () -> assertEquals(Alert.AlertType.INFORMATION, information.getAlertType()),
        () -> assertEquals("Conversion terminée", information.getHeaderText()),
        () -> assertEquals("4 converti(s), 1 déjà converti(s), 0 en échec.", information.getContentText()),
        () -> assertTrue(natives.questions().isEmpty()));
  }

  /**
   * The windows of the system are the methods of JavaFX.
   */
  @Test
  @DisplayName("The windows of the system are those of JavaFX")
  void testSystem() {
    final Dialogs.Natives system = Dialogs.Natives.SYSTEM;
    assertAll(
        () -> assertNotNull(system.open()),
        () -> assertNotNull(system.save()),
        () -> assertNotNull(system.folder()),
        () -> assertNotNull(system.question()),
        () -> assertNotNull(system.notice()),
        () -> assertNotNull(system.opener()));
  }

}
