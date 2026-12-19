package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.app.diagram.DiagramView;
import ch.heig.sipa.slyum.app.diagram.Tool;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.ClassifierDisplay;
import ch.heig.sipa.slyum.model.uml.Element;
import ch.heig.sipa.slyum.persistence.ProjectFormat;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.stage.Stage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Scenarios of the files of the main window ({@link MainWindow}), with the windows of the system replaced
 * ({@link FakeNatives}): the projects whose diagrams are all closed, the conversion of the files of Slyum 5.x, the
 * question before closing a modified project, a save or a check of the file that ends once the window shows another
 * project, and the changes of the file of the project by another program.
 */
@ExtendWith(ApplicationExtension.class)
final class MainWindowFilesTest {

  /** A point of the diagram where the classes are created. */
  private static final double X = 100;
  /** A file of Slyum 5.x whose class needs no correction. */
  private static final String LEGACY = """
      <?xml version="1.0" encoding="UTF-8"?>
      <classDiagram name="Old">
        <diagramElements><entity id="1" name="Book" entityType="CLASS"/></diagramElements>
        <umlView name="View" grid="10">
          <componentView componentID="1" color="-1"><geometry><x>10</x><y>10</y><w>150</w><h>60</h></geometry>
          </componentView>
        </umlView>
      </classDiagram>
      """;
  /** A delay, in milliseconds, after the last change of a file. */
  private static final long LATER = 10_000;

  /** The temporary folder of the test: data folder and files. */
  @TempDir
  private Path folder;
  /** The replaced windows of the system. */
  private final FakeNatives natives = new FakeNatives();
  /** The stage provided by TestFX. */
  private Stage stage;

  /**
   * Keeps the stage; each test builds its window.
   *
   * @param primaryStage the stage provided by TestFX.
   */
  @Start
  void start(final Stage primaryStage) {
    stage = primaryStage;
  }

  // *******************************************************************************************************************
  // Helpers
  // *******************************************************************************************************************

  /**
   * Shows the main window of Linux.
   *
   * @param robot the TestFX robot.
   * @param file the file to open, or {@code null} for an empty project.
   *
   * @return the window.
   */
  private MainWindow window(final FxRobot robot, final Path file) {
    return UiSupport.window(robot, stage, UiSupport.context(folder, natives, AppContext.OsKind.LINUX,
                                                            FakeUpdater.NONE), file);
  }

  /**
   * Returns the tabs of the diagrams.
   *
   * @param robot the TestFX robot.
   *
   * @return the tab pane.
   */
  private static TabPane tabs(final FxRobot robot) {
    return robot.lookup("#diagrams").queryAs(TabPane.class);
  }

  /**
   * Returns the view of the selected diagram.
   *
   * @param robot the TestFX robot.
   *
   * @return the view.
   */
  private static DiagramView view(final FxRobot robot) {
    return (DiagramView) tabs(robot).getSelectionModel().getSelectedItem().getContent();
  }

  /**
   * Creates a class at {@link #X} in the selected diagram and applies its name.
   *
   * @param robot the TestFX robot.
   */
  private static void createClass(final FxRobot robot) {
    final DiagramView view = view(robot);
    robot.interact(() -> view.toolProperty().set(Tool.CLASS));
    MainWindowTest.click(robot, view, X, X);
    robot.interact(view::commitEdit);
  }

  /**
   * Returns the names of the classifiers of the tree of the project.
   *
   * @param robot the TestFX robot.
   *
   * @return the names shown.
   */
  @SuppressWarnings("unchecked")
  private static List<String> classifiers(final FxRobot robot) {
    final TreeView<Object> tree = robot.lookup("#tree").queryAs(TreeView.class);
    return tree.getRoot().getChildren().get(1).getChildren().stream()
               .map(item -> ((Element) item.getValue()).getName()).toList();
  }

  /**
   * Returns a project of diagrams, each showing one class of the project.
   *
   * @param names the names of the diagrams.
   *
   * @return the project.
   */
  private static Project project(final String... names) {
    final Project project = new Project("Shapes");
    final UmlClass entity = new UmlClass(project.getModel().nextId(), "A");
    project.getModel().add(entity);
    for (final String name : names) {
      project.addDiagram(new Diagram(name)).putNode(entity.getId(), new NodeLayout(new Rectangle(X, X, X, X),
                                                                                   Rgb.WHITE,
                                                                                   ClassifierDisplay.DEFAULT));
    }
    return project;
  }

  /**
   * Changes the time of the last change of a file, as a program that touches it.
   *
   * @param file the file.
   *
   * @throws Exception if the time cannot be changed.
   */
  private static void touch(final Path file) throws Exception {
    Files.setLastModifiedTime(file, FileTime.fromMillis(Files.getLastModifiedTime(file).toMillis() + LATER));
  }

  /**
   * Checks whether the file of the project of a window changed, and waits for the check.
   *
   * @param robot the TestFX robot.
   * @param window the window.
   *
   * @throws Exception if the check does not end in time.
   */
  private static void checkFile(final FxRobot robot, final MainWindow window) throws Exception {
    robot.interact(window::checkExternalChange);
    UiSupport.await(() -> window.pendingFiles().get() == 0);
  }

  // *******************************************************************************************************************
  // Scenarios
  // *******************************************************************************************************************

  /**
   * A project whose diagrams are all closed opens its first diagram; a project without diagram opens none, and the
   * exports, the printing and the commands of the selection then do nothing.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the projects are not opened in time.
   */
  @Test
  @DisplayName("A project whose diagrams are all closed opens the first one; without diagram, the commands do nothing")
  void testClosedDiagrams(final FxRobot robot) throws Exception {
    final Project closed = project("First", "Second");
    closed.getDiagrams().forEach(diagram -> diagram.setOpen(false));
    final Path file = folder.resolve("Closed.slyum");
    ProjectFormat.save(closed, file);
    window(robot, file);
    UiSupport.await(() -> "Closed.slyum – Slyum 6".equals(stage.getTitle()));
    final List<String> opened = tabs(robot).getTabs().stream().map(Tab::getText).toList();
    final Path empty = folder.resolve("Empty.slyum");
    ProjectFormat.save(new Project("Empty"), empty);
    natives.choose(empty.toFile());
    UiSupport.menu(robot, "menu.file.open");
    UiSupport.await(() -> "Empty.slyum – Slyum 6".equals(stage.getTitle()));
    final int tabsOfEmpty = tabs(robot).getTabs().size();
    natives.choose(folder.resolve("none.svg").toFile()).choose(folder.resolve("none.png").toFile());
    UiSupport.menu(robot, "menu.file.export.svg");
    UiSupport.menu(robot, "menu.file.export.png");
    UiSupport.menu(robot, "menu.file.print");
    UiSupport.menu(robot, "menu.edit.delete");
    assertAll(
        () -> assertEquals(List.of("First"), opened),
        () -> assertEquals(0, tabsOfEmpty),
        () -> assertFalse(Files.exists(folder.resolve("none.svg"))),
        () -> assertFalse(Files.exists(folder.resolve("none.png"))),
        () -> assertTrue(natives.printer().events().isEmpty()));
  }

  /**
   * A diagram already open is brought to the front when it is opened again from the tree, without a second tab.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the project is not opened in time.
   */
  @Test
  @DisplayName("A diagram already open is brought to the front from the tree, without a second tab")
  @SuppressWarnings("unchecked")
  void testOpenAgain(final FxRobot robot) throws Exception {
    final Path file = folder.resolve("Two.slyum");
    ProjectFormat.save(project("First", "Second"), file);
    window(robot, file);
    UiSupport.await(() -> tabs(robot).getTabs().size() == 2);
    robot.interact(() -> tabs(robot).getSelectionModel().selectLast());
    final TreeView<Object> tree = robot.lookup("#tree").queryAs(TreeView.class);
    final TreeItem<Object> first = tree.getRoot().getChildren().getFirst().getChildren().getFirst();
    robot.interact(() -> {
      tree.getSelectionModel().select(first);
      tree.fireEvent(new javafx.scene.input.KeyEvent(javafx.scene.input.KeyEvent.KEY_PRESSED, "", "",
                                                     javafx.scene.input.KeyCode.ENTER, false, false, false, false));
    });
    assertAll(
        () -> assertEquals(2, tabs(robot).getTabs().size()),
        () -> assertEquals(0, tabs(robot).getSelectionModel().getSelectedIndex()));
  }

  /**
   * A file of Slyum 5.x without correction is converted without a message; closing the converted project asks first,
   * saying that it is not saved in the new format; a question closed without an answer keeps the project.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the file is not converted in time.
   */
  @Test
  @DisplayName("AGENTS.md §1: a converted project asks before it is closed; a question closed keeps it")
  void testConvertedClose(final FxRobot robot) throws Exception {
    window(robot, null);
    final Path legacy = Files.writeString(folder.resolve("Old.sly"), LEGACY, StandardCharsets.UTF_8);
    natives.choose(legacy.toFile()).answer(true);
    UiSupport.menu(robot, "menu.file.open");
    UiSupport.await(() -> !classifiers(robot).isEmpty());
    UiSupport.menu(robot, "menu.file.new");
    final Alert question = natives.questions().getLast();
    assertAll(
        () -> assertEquals(List.of(), natives.notices()),
        () -> assertEquals(List.of("Book"), classifiers(robot)),
        () -> assertEquals("Do you want to save the changes made to “Old”?", question.getHeaderText()),
        () -> assertTrue(question.getContentText().contains("Slyum 5"), question.getContentText()));
  }

  /**
   * A file of a folder that cannot be converted is counted as failed.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the folder is not converted in time.
   */
  @Test
  @DisplayName("AGENTS.md §1: a file of a folder that cannot be converted is counted as failed")
  void testConvertFolderFailure(final FxRobot robot) throws Exception {
    window(robot, null);
    final Path old = Files.createDirectory(folder.resolve("old"));
    Files.writeString(old.resolve("A.sly"), LEGACY, StandardCharsets.UTF_8);
    Files.writeString(old.resolve("B.sly"), "<classDiagram", StandardCharsets.UTF_8);
    natives.choose(old.toFile()).answer(true);
    UiSupport.menu(robot, "menu.file.convertFolder");
    UiSupport.await(() -> !natives.notices().isEmpty());
    assertEquals("1 converted, 0 already converted, 1 failed.", natives.notices().getFirst().getContentText());
  }

  /**
   * A save that ends once the window shows another project marks the project saved, without taking its file for the
   * file of the new project.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the project is not saved in time.
   */
  @Test
  @DisplayName("A save that ends after the project is replaced does not change the file of the new project")
  void testSaveReplaced(final FxRobot robot) throws Exception {
    final Path file = folder.resolve("Saved.slyum");
    ProjectFormat.save(project("Main"), file);
    final MainWindow window = window(robot, file);
    UiSupport.await(() -> "Saved.slyum – Slyum 6".equals(stage.getTitle()));
    createClass(robot);
    natives.answer(ButtonBar.ButtonData.NO);
    robot.interact(() -> {
      UiSupport.menuItem(robot, "menu.file.save").fire();
      UiSupport.menuItem(robot, "menu.file.new").fire();
    });
    UiSupport.await(() -> window.pendingFiles().get() == 0);
    assertAll(
        () -> assertEquals(List.of(), classifiers(robot)),
        () -> assertEquals(List.of("A", "Class"), ProjectFormat.open(file).getModel().getClassifiers().stream()
                                                               .map(Element::getName).sorted().toList()),
        () -> assertEquals("Untitled project – Slyum 6", stage.getTitle()));
  }

  /**
   * A file changed by another program asks nothing once the window shows another project, nor when the window loses
   * the focus; a modified project is opened again from the file when the user accepts to lose the changes; an
   * unmodified one is kept when the user declines.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the file is not checked in time.
   */
  @Test
  @DisplayName("A file changed by another program: lost changes on request, declined, or ignored for another project")
  void testExternalChange(final FxRobot robot) throws Exception {
    final Path file = folder.resolve("Changed.slyum");
    ProjectFormat.save(project("Main"), file);
    final MainWindow window = window(robot, file);
    UiSupport.await(() -> "Changed.slyum – Slyum 6".equals(stage.getTitle()));
    ProjectFormat.save(project("Main", "Other"), file);
    touch(file);
    natives.answer(false);
    checkFile(robot, window);
    final List<String> declined = classifiers(robot);
    final int tabsDeclined = tabs(robot).getTabs().size();
    createClass(robot);
    ProjectFormat.save(project("Main", "Third"), file);
    touch(file);
    natives.answer(true);
    checkFile(robot, window);
    UiSupport.await(() -> !stage.getTitle().startsWith("*"));
    final List<String> reloaded = classifiers(robot);
    ProjectFormat.save(project("Main", "Fourth"), file);
    touch(file);
    robot.interact(() -> window.focusChanged(false));
    UiSupport.await(() -> window.pendingFiles().get() == 0);
    final int unfocused = natives.questions().size();
    robot.interact(() -> {
      window.focusChanged(true);
      UiSupport.menuItem(robot, "menu.file.new").fire();
    });
    UiSupport.await(() -> window.pendingFiles().get() == 0);
    assertAll(
        () -> assertEquals(List.of("A"), declined),
        () -> assertEquals(1, tabsDeclined),
        () -> assertEquals(List.of("A"), reloaded),
        () -> assertEquals(2, unfocused),
        () -> assertEquals(2, natives.questions().size()),
        () -> assertEquals("Open “Changed.slyum” again and lose your changes?",
                           natives.questions().getLast().getHeaderText()),
        () -> assertEquals(List.of(), classifiers(robot)));
  }

  /**
   * The chooser of an export starts in the folder of the project, as an export is often saved next to it.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the project is not opened or the exports not written in time.
   */
  @Test
  @DisplayName("The chooser of an export starts in the folder of the project")
  void testExportFolder(final FxRobot robot) throws Exception {
    final Path projects = Files.createDirectories(folder.resolve("projects"));
    final Path file = projects.resolve("Library.slyum");
    ProjectFormat.save(project("Main"), file);
    window(robot, file);
    UiSupport.await(() -> "Library.slyum – Slyum 6".equals(stage.getTitle()));
    natives.choose(folder.resolve("Library.svg").toFile()).choose(folder.resolve("Library.png").toFile());
    UiSupport.menu(robot, "menu.file.export.svg");
    UiSupport.menu(robot, "menu.file.export.png");
    UiSupport.await(() -> Files.exists(folder.resolve("Library.png")));
    assertEquals(List.of(projects.toFile(), projects.toFile()), natives.folders());
  }

  /**
   * A project opens on the diagram selected when it was closed; closing it writes silently the diagram in front into
   * its file, without the changes abandoned (decided by the maintainer on 2026-12-11); a file that cannot be written,
   * or that cannot be read again, is left as it is, without a message.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if a project is not opened or written in time.
   */
  @Test
  @DisplayName("A project opens on its diagram selected, written silently into its file on closing")
  void testSelectedDiagram(final FxRobot robot) throws Exception {
    final Project saved = project("First", "Second", "Third");
    saved.setSelectedDiagram(saved.getDiagrams().get(1));
    final Path file = folder.resolve("Three.slyum");
    ProjectFormat.save(saved, file);
    final Path empty = folder.resolve("Empty.slyum");
    ProjectFormat.save(new Project("Empty"), empty);
    final MainWindow window = window(robot, file);
    UiSupport.await(() -> tabs(robot).getTabs().size() == saved.getDiagrams().size());
    final String opened = tabs(robot).getSelectionModel().getSelectedItem().getText();
    robot.interact(() -> tabs(robot).getSelectionModel().selectLast());
    natives.choose(empty.toFile());
    UiSupport.menu(robot, "menu.file.open");
    UiSupport.await(() -> window.pendingFiles().get() == 0 && "Empty.slyum – Slyum 6".equals(stage.getTitle()));
    final String closedOnThird = ProjectFormat.open(file).getSelectedDiagram().orElseThrow().getName();
    natives.choose(file.toFile());
    UiSupport.menu(robot, "menu.file.open");
    UiSupport.await(() -> "Three.slyum – Slyum 6".equals(stage.getTitle()));
    robot.interact(() -> tabs(robot).getSelectionModel().selectFirst());
    createClass(robot);
    natives.choose(empty.toFile()).answer(ButtonBar.ButtonData.NO);
    UiSupport.menu(robot, "menu.file.open");
    UiSupport.await(() -> window.pendingFiles().get() == 0 && "Empty.slyum – Slyum 6".equals(stage.getTitle()));
    final Project discarded = ProjectFormat.open(file);
    natives.choose(file.toFile());
    UiSupport.menu(robot, "menu.file.open");
    UiSupport.await(() -> "Three.slyum – Slyum 6".equals(stage.getTitle()));
    robot.interact(() -> tabs(robot).getSelectionModel().selectLast());
    Files.writeString(file, "not a project any more");
    natives.choose(empty.toFile());
    UiSupport.menu(robot, "menu.file.open");
    UiSupport.await(() -> window.pendingFiles().get() == 0 && "Empty.slyum – Slyum 6".equals(stage.getTitle()));
    final String broken = Files.readString(file);
    UiSupport.menu(robot, "menu.file.new");
    assertAll(
        () -> assertEquals("Second", opened),
        () -> assertEquals("Third", closedOnThird),
        () -> assertEquals("First", discarded.getSelectedDiagram().orElseThrow().getName()),
        () -> assertEquals(1, discarded.getModel().getClassifiers().size()),
        () -> assertEquals("not a project any more", broken),
        () -> assertTrue(natives.notices().isEmpty()));
  }

  /**
   * The diagram selected is not written into a file that cannot be written.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if a project is not opened in time.
   */
  @Test
  @DisplayName("The diagram selected is not written into a file that cannot be written")
  void testSelectedReadOnly(final FxRobot robot) throws Exception {
    final Path file = folder.resolve("ReadOnly.slyum");
    ProjectFormat.save(project("First", "Second"), file);
    final Path empty = folder.resolve("Empty.slyum");
    ProjectFormat.save(new Project("Empty"), empty);
    final MainWindow window = window(robot, file);
    UiSupport.await(() -> tabs(robot).getTabs().size() == 2);
    robot.interact(() -> tabs(robot).getSelectionModel().selectLast());
    assumeTrue(file.toFile().setWritable(false));
    assumeFalse(Files.isWritable(file), "a read-only file (the super-user can write any file)");
    natives.choose(empty.toFile());
    UiSupport.menu(robot, "menu.file.open");
    UiSupport.await(() -> window.pendingFiles().get() == 0 && "Empty.slyum – Slyum 6".equals(stage.getTitle()));
    assertTrue(ProjectFormat.open(file).getSelectedDiagram().isEmpty());
  }

  /**
   * A project of the alphas or of beta.1 opens after a warning, as a file of Slyum 5.x: refused, nothing opens;
   * accepted, it opens with the corrections of its conversion listed; closing it, never saved, leaves its file as it
   * is, never converted without the user (the selected diagram is not written into it).
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the project is not opened in time.
   */
  @Test
  @DisplayName("Conversion: a project of the alphas opens after a warning, its corrections listed, its file untouched")
  void testAlphaProject(final FxRobot robot) throws Exception {
    final Path alpha = folder.resolve("Alpha.slyum");
    try (InputStream in = MainWindowFilesTest.class.getResourceAsStream(
        "/ch/heig/sipa/slyum/persistence/v2/2023-04-12_5.1.2-all-elements_handwritten.slyum")) {
      Files.copy(Objects.requireNonNull(in, "the project of an alpha"), alpha);
    }
    final byte[] original = Files.readAllBytes(alpha);
    final Path empty = folder.resolve("Empty.slyum");
    ProjectFormat.save(new Project("Empty"), empty);
    final MainWindow window = window(robot, null);
    natives.choose(alpha.toFile()).answer(false);
    UiSupport.menu(robot, "menu.file.open");
    UiSupport.await(() -> window.pendingFiles().get() == 0 && natives.questions().size() == 1);
    final boolean refused = classifiers(robot).isEmpty();
    natives.choose(alpha.toFile()).answer(true);
    UiSupport.menu(robot, "menu.file.open");
    UiSupport.await(() -> "Alpha.slyum – Slyum 6".equals(stage.getTitle()));
    robot.interact(() -> tabs(robot).getSelectionModel().selectLast());
    natives.choose(empty.toFile());
    UiSupport.menu(robot, "menu.file.open");
    UiSupport.await(() -> window.pendingFiles().get() == 0 && "Empty.slyum – Slyum 6".equals(stage.getTitle()));
    assertAll(
        () -> assertTrue(refused),
        () -> assertTrue(natives.questions().getFirst().getContentText().contains("UML 2.5.1"),
                         natives.questions().getFirst().getContentText()),
        () -> assertEquals(1, natives.notices().size()),
        () -> assertTrue(natives.notices().getFirst().getContentText().contains("contains"),
                         natives.notices().getFirst().getContentText()),
        () -> assertArrayEquals(original, Files.readAllBytes(alpha)));
  }

  /**
   * The diagram selected, written into the file of a project that stays open because the next file cannot be read, is
   * not taken for a change by another program.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if a file is not read in time.
   */
  @Test
  @DisplayName("The diagram selected, written when the next file does not open, is not a change by another program")
  void testSelectedKnown(final FxRobot robot) throws Exception {
    final Path file = folder.resolve("Two.slyum");
    ProjectFormat.save(project("First", "Second"), file);
    Files.setLastModifiedTime(file, FileTime.fromMillis(Files.getLastModifiedTime(file).toMillis() - LATER));
    final Path broken = folder.resolve("Broken.slyum");
    Files.writeString(broken, "not a project");
    final MainWindow window = window(robot, file);
    UiSupport.await(() -> tabs(robot).getTabs().size() == 2);
    robot.interact(() -> tabs(robot).getSelectionModel().selectLast());
    natives.choose(broken.toFile());
    UiSupport.menu(robot, "menu.file.open");
    UiSupport.await(() -> window.pendingFiles().get() == 0 && !natives.notices().isEmpty());
    checkFile(robot, window);
    assertAll(
        () -> assertEquals("Second", ProjectFormat.open(file).getSelectedDiagram().orElseThrow().getName()),
        () -> assertEquals("Two.slyum – Slyum 6", stage.getTitle()),
        () -> assertTrue(natives.questions().isEmpty()));
  }

}
