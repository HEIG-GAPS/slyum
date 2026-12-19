package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.app.diagram.DiagramView;
import ch.heig.sipa.slyum.app.icons.Icons;
import ch.heig.sipa.slyum.app.diagram.Selected;
import ch.heig.sipa.slyum.app.diagram.Tool;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.EdgeLayout;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml.ClassDisplay;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.Classifier;
import ch.heig.sipa.slyum.model.uml.ClassifierDisplay;
import ch.heig.sipa.slyum.model.uml.Generalization;
import ch.heig.sipa.slyum.model.uml.Interface;
import ch.heig.sipa.slyum.model.uml.InterfaceRealization;
import ch.heig.sipa.slyum.model.uml.Operation;
import ch.heig.sipa.slyum.model.uml.ParametersView;
import ch.heig.sipa.slyum.model.uml.Relationship;
import ch.heig.sipa.slyum.model.uml.Type;
import ch.heig.sipa.slyum.model.uml.Element;
import ch.heig.sipa.slyum.model.uml.ViewEntity;
import ch.heig.sipa.slyum.model.uml.Visibility;
import ch.heig.sipa.slyum.persistence.ProjectFormat;
import ch.heig.sipa.slyum.persistence.Drawing;
import ch.heig.sipa.slyum.persistence.Settings;
import ch.heig.sipa.slyum.persistence.SettingsStore;
import ch.heig.sipa.slyum.update.Version;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.CheckBox;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Spinner;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToolBar;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.Node;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.testfx.api.FxRobot;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.framework.junit5.Start;
import org.testfx.util.WaitForAsyncUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Scenarios of the main window ({@link MainWindow}), in English, with the windows of the system replaced
 * ({@link FakeNatives}) and an update that never reads the network ({@link FakeUpdater}): creation and history,
 * saving and opening, the question before closing a modified project, the conversion of the files of Slyum 5.x, the
 * exports, the diagrams, the settings and the menus of each system.
 */
@ExtendWith(ApplicationExtension.class)
final class MainWindowTest {

  /** A point of the diagram where the classes are created. */
  private static final double X = 100;
  /** A point inside a class created at {@link #X}. */
  private static final double INSIDE = 110;
  /** A file of Slyum 5.x with a class whose name must be corrected. */
  private static final String LEGACY = """
      <?xml version="1.0" encoding="UTF-8"?>
      <classDiagram name="Old">
        <diagramElements><entity id="1" name="my class" entityType="CLASS"/></diagramElements>
        <umlView name="View" grid="10">
          <componentView componentID="1" color="-1"><geometry><x>10</x><y>10</y><w>150</w><h>60</h></geometry>
          </componentView>
        </umlView>
      </classDiagram>
      """;
  /** The first bytes of a PNG image. */
  private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G'};
  /** The first bytes of a JPEG picture: SOI and APP0. */
  private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};
  /** The first bytes of a PDF document. */
  private static final byte[] PDF = {'%', 'P', 'D', 'F'};
  /** The first bytes of an EPS document. */
  private static final byte[] EPS = {'%', '!', 'P', 'S'};
  /** The size of the beginning of the files checked. */
  private static final int MAGIC = 4;

  /** The width of the logo of Slyum in the window about it, as in Slyum 5.x. */
  private static final double LOGO_SIZE = 148;
  /** The delay before a tooltip appears, in milliseconds. */
  private static final double TOOLTIP_DELAY = 500;
  /** A delay, in milliseconds, after the last change of a file. */
  private static final long LATER = 10_000;
  /** A position of the window saved in the settings. */
  private static final Rectangle SAVED_WINDOW = new Rectangle(20, 30, 1000, 700);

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
   * Shows the main window of a system.
   *
   * @param robot the TestFX robot.
   * @param system the system imitated.
   *
   * @return the window.
   */
  private MainWindow window(final FxRobot robot, final AppContext.OsKind system) {
    return UiSupport.window(robot, stage, UiSupport.context(folder, natives, system, FakeUpdater.NONE), null);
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
   * Presses and releases the primary button of the mouse at a point of the canvas of a view.
   *
   * @param robot the TestFX robot.
   * @param view the view.
   * @param x the abscissa, in the canvas.
   * @param y the ordinate, in the canvas.
   */
  static void click(final FxRobot robot, final DiagramView view, final double x, final double y) {
    robot.interact(() -> {
      view.canvas().fireEvent(mouse(MouseEvent.MOUSE_PRESSED, x, y));
      view.canvas().fireEvent(mouse(MouseEvent.MOUSE_RELEASED, x, y));
    });
  }

  /**
   * Creates a mouse event of the primary button.
   *
   * @param type the type of the event.
   * @param x the abscissa.
   * @param y the ordinate.
   *
   * @return the event.
   */
  static MouseEvent mouse(final javafx.event.EventType<MouseEvent> type, final double x, final double y) {
    return new MouseEvent(type, x, y, x, y, MouseButton.PRIMARY, 1, false, false, false, false, true, false, false,
                          false, false, false, null);
  }

  /**
   * Creates a class at {@link #X} in the selected diagram and applies its name.
   *
   * @param robot the TestFX robot.
   *
   * @return the view of the diagram.
   */
  private static DiagramView createClass(final FxRobot robot) {
    final DiagramView view = view(robot);
    robot.interact(() -> view.toolProperty().set(Tool.CLASS));
    click(robot, view, X, X);
    robot.interact(view::commitEdit);
    return view;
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
    final TreeItem<Object> entities = tree.getRoot().getChildren().get(1);
    return entities.getChildren().stream().map(item -> ((Element) item.getValue())
        .getName()).toList();
  }

  /**
   * Reads the first bytes of a file.
   *
   * @param file the file.
   *
   * @return its first {@link #MAGIC} bytes.
   *
   * @throws IOException if the file cannot be read.
   */
  private static byte[] magic(final Path file) throws IOException {
    return java.util.Arrays.copyOf(Files.readAllBytes(file), MAGIC);
  }

  // *******************************************************************************************************************
  // Scenarios
  // *******************************************************************************************************************

  /**
   * A new window shows an untitled project with one diagram; creating a class marks it modified, undo restores it.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A class created is undone and redone; the title shows the modified state")
  void testCreateUndo(final FxRobot robot) {
    window(robot, AppContext.OsKind.LINUX);
    final String initial = stage.getTitle();
    final boolean undoDisabled = UiSupport.menuItem(robot, "menu.edit.undo").isDisable();
    final DiagramView view = createClass(robot);
    final String modified = stage.getTitle();
    final String undoText = UiSupport.menuItem(robot, "menu.edit.undo").getText();
    final int created = view.figures().entities().size();
    UiSupport.menu(robot, "menu.edit.undo");
    final int undone = view(robot).figures().entities().size();
    final String redoText = UiSupport.menuItem(robot, "menu.edit.redo").getText();
    UiSupport.menu(robot, "menu.edit.redo");
    assertAll(
        () -> assertEquals("Untitled project – Slyum 6", initial),
        () -> assertTrue(undoDisabled),
        () -> assertEquals("*Untitled project – Slyum 6", modified),
        () -> assertEquals("_Undo Add class", undoText),
        () -> assertEquals("_Redo Add class", redoText),
        () -> assertEquals(1, created),
        () -> assertEquals(0, undone),
        () -> assertEquals(List.of("Class"), classifiers(robot)),
        () -> assertEquals(1, view(robot).figures().entities().size()),
        () -> assertTrue(stage.getTitle().startsWith("*")));
  }

  /**
   * Alpha 2 feedback: with several diagrams open, undo and redo keep the current diagram in front, with its zoom,
   * instead of bringing the last one; the tab of a diagram closed or opened again follows the history, and undoing
   * the creation of a diagram removes its tab.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Undo and redo keep the current diagram in front, with its zoom; closed diagrams follow the history")
  void testUndoKeepsDiagram(final FxRobot robot) {
    window(robot, AppContext.OsKind.LINUX);
    UiSupport.menu(robot, "menu.diagram.new");
    robot.interact(() -> tabs(robot).getSelectionModel().selectFirst());
    final DiagramView first = createClass(robot);
    robot.interact(() -> {
      first.zoomProperty().set(2);
      final Tab second = tabs(robot).getTabs().getLast();
      tabs(robot).getTabs().remove(second);
      javafx.event.Event.fireEvent(second, new javafx.event.Event(Tab.CLOSED_EVENT));
    });
    UiSupport.menu(robot, "menu.edit.undo");
    final int reopened = tabs(robot).getTabs().size();
    final DiagramView front = view(robot);
    robot.interact(() -> tabs(robot).getSelectionModel().selectLast());
    UiSupport.menu(robot, "menu.edit.redo");
    final int closed = tabs(robot).getTabs().size();
    UiSupport.menu(robot, "menu.edit.undo");
    robot.interact(() -> tabs(robot).getSelectionModel().selectFirst());
    UiSupport.menu(robot, "menu.edit.undo");
    final int entities = view(robot).figures().entities().size();
    final DiagramView undone = view(robot);
    UiSupport.menu(robot, "menu.edit.undo");
    final int single = tabs(robot).getTabs().size();
    UiSupport.menu(robot, "menu.edit.redo");
    assertAll(
        () -> assertEquals(2, reopened),
        () -> assertSame(first, front),
        () -> assertEquals(2, first.zoomProperty().get()),
        () -> assertEquals(1, closed),
        () -> assertEquals(0, entities),
        () -> assertSame(first, undone),
        () -> assertEquals(1, single),
        () -> assertEquals(2, tabs(robot).getTabs().size()),
        () -> assertEquals(0, tabs(robot).getSelectionModel().getSelectedIndex()));
  }

  /**
   * A project is saved in the file chosen, with the extension added, then opened again from the menu and from the
   * recent projects.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the project is not saved or opened in time.
   */
  @Test
  @DisplayName("A project saved gets the extension, opens again, and is listed in the recent projects")
  void testSaveOpen(final FxRobot robot) throws Exception {
    window(robot, AppContext.OsKind.LINUX);
    createClass(robot);
    final Path file = folder.resolve("Library.slyum");
    natives.choose(folder.resolve("Library").toFile());
    UiSupport.menu(robot, "menu.file.save");
    UiSupport.await(() -> "Library.slyum – Slyum 6".equals(stage.getTitle()));
    final String saved = UiSupport.text(robot, "status");
    UiSupport.menu(robot, "menu.file.new");
    final List<String> emptied = classifiers(robot);
    natives.choose(file.toFile());
    UiSupport.menu(robot, "menu.file.open");
    UiSupport.await(() -> !classifiers(robot).isEmpty());
    UiSupport.menu(robot, "menu.file.new");
    final javafx.scene.control.Menu recent = (javafx.scene.control.Menu) UiSupport.menuItem(robot,
                                                                                            "menu.file.recent");
    final String recentName = recent.getItems().getFirst().getText();
    robot.interact(() -> recent.getItems().getFirst().fire());
    UiSupport.await(() -> !classifiers(robot).isEmpty());
    UiSupport.menu(robot, "menu.file.save");
    UiSupport.await(() -> "“Library.slyum” saved.".equals(UiSupport.text(robot, "status")));
    UiSupport.menu(robot, "menu.file.recent.clear");
    assertAll(
        () -> assertTrue(Files.isRegularFile(file)),
        () -> assertEquals("“Library.slyum” saved.", saved),
        () -> assertEquals(List.of(), emptied),
        () -> assertEquals("Library.slyum", recentName),
        () -> assertEquals(List.of("Class"), classifiers(robot)),
        () -> assertEquals(2, recent.getItems().size()));
  }

  /**
   * Before a modified project is replaced, the user saves it, abandons it or cancels; "Save" saves it, then goes on.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the project is not saved in time.
   */
  @Test
  @DisplayName("Closing a modified project asks to save it, abandon it or cancel; saving then goes on")
  void testCloseQuestion(final FxRobot robot) throws Exception {
    window(robot, AppContext.OsKind.LINUX);
    createClass(robot);
    natives.answer(false);
    UiSupport.menu(robot, "menu.file.new");
    final List<String> cancelled = classifiers(robot);
    final Alert question = natives.questions().getLast();
    natives.answer(ButtonBar.ButtonData.NO);
    UiSupport.menu(robot, "menu.file.new");
    final List<String> abandoned = classifiers(robot);
    createClass(robot);
    final Path file = folder.resolve("Saved.slyum");
    natives.answer(ButtonBar.ButtonData.YES).choose(file.toFile());
    UiSupport.menu(robot, "menu.file.new");
    UiSupport.await(() -> classifiers(robot).isEmpty());
    createClass(robot);
    natives.answer(ButtonBar.ButtonData.YES);
    UiSupport.menu(robot, "menu.file.new");
    assertAll(
        () -> assertEquals(List.of("Class"), cancelled),
        () -> assertEquals("Do you want to save the changes made to “Untitled project”?", question.getHeaderText()),
        () -> assertEquals("Your changes are lost if you don’t save them.", question.getContentText()),
        () -> assertEquals(List.of(), abandoned),
        () -> assertTrue(Files.isRegularFile(file)),
        () -> assertEquals(List.of("Class"), classifiers(robot)));
  }

  /**
   * A file of Slyum 5.x is converted after a warning, a copy of the original is made, its corrections are shown, and
   * the project is proposed under the name of the original with the new extension; a refused conversion opens
   * nothing.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the file is not converted in time.
   */
  @Test
  @DisplayName("AGENTS.md §1: a file of Slyum 5.x is converted after a warning, with a copy of the original")
  void testConvert(final FxRobot robot) throws Exception {
    window(robot, AppContext.OsKind.LINUX);
    final Path legacy = Files.writeString(folder.resolve("Old.sly"), LEGACY, StandardCharsets.UTF_8);
    natives.choose(legacy.toFile()).answer(false);
    UiSupport.menu(robot, "menu.file.open");
    final List<String> refused = classifiers(robot);
    natives.choose(legacy.toFile()).answer(true);
    UiSupport.menu(robot, "menu.file.open");
    UiSupport.await(() -> !classifiers(robot).isEmpty());
    final Alert warning = natives.questions().getLast();
    final Path converted = folder.resolve("Old.slyum");
    natives.choose(converted.toFile());
    UiSupport.menu(robot, "menu.file.saveAs");
    UiSupport.await(() -> Files.isRegularFile(converted));
    assertAll(
        () -> assertEquals(List.of(), refused),
        () -> assertEquals("Convert “Old.sly” to the new format?", warning.getHeaderText()),
        () -> assertTrue(Files.isRegularFile(folder.resolve("Old (Slyum 5).sly"))),
        () -> assertEquals(LEGACY, Files.readString(legacy, StandardCharsets.UTF_8)),
        () -> assertEquals(List.of("Some elements were corrected"), natives.headers()),
        () -> assertEquals(List.of("my_class"), classifiers(robot)));
  }

  /**
   * While a project is converted or opened, a veil over the diagrams names the file (DESIGN.md, loading states); it is
   * hidden once the project is shown, and after a file that cannot be opened.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if a file is not opened in time.
   */
  @Test
  @DisplayName("Loading: a veil names the file while it is converted or opened, hidden afterwards")
  void testLoading(final FxRobot robot) throws Exception {
    window(robot, AppContext.OsKind.LINUX);
    final VBox veil = robot.lookup("#" + LoadingOverlay.ID).queryAs(VBox.class);
    final boolean hiddenAtStart = !veil.isVisible();
    final Path legacy = Files.writeString(folder.resolve("Old.sly"), LEGACY, StandardCharsets.UTF_8);
    natives.choose(legacy.toFile()).answer(true);
    UiSupport.menu(robot, "menu.file.open");
    UiSupport.await(() -> !classifiers(robot).isEmpty() && !veil.isVisible());
    final String converting = veil.getAccessibleText();
    final Path converted = folder.resolve("Old.slyum");
    natives.choose(converted.toFile());
    UiSupport.menu(robot, "menu.file.saveAs");
    UiSupport.await(() -> Files.isRegularFile(converted));
    UiSupport.menu(robot, "menu.file.new");
    natives.choose(converted.toFile());
    UiSupport.menu(robot, "menu.file.open");
    UiSupport.await(() -> !classifiers(robot).isEmpty() && !veil.isVisible());
    final String opening = veil.getAccessibleText();
    final Path broken = Files.writeString(folder.resolve("Broken.slyum"), "not a project", StandardCharsets.UTF_8);
    final int notices = natives.notices().size();
    UiSupport.menu(robot, "menu.file.new");
    natives.choose(broken.toFile());
    UiSupport.menu(robot, "menu.file.open");
    UiSupport.await(() -> natives.notices().size() > notices);
    assertAll(
        () -> assertTrue(hiddenAtStart),
        () -> assertEquals("Converting “Old.sly”…", converting),
        () -> assertEquals("Opening “Old.slyum”…", opening),
        () -> assertEquals("Opening “Broken.slyum”…", veil.getAccessibleText()),
        () -> assertFalse(veil.isVisible()));
  }

  /**
   * In the dark appearance, the buttons of the tool bar and the items of a menu, once it opens, show the icons drawn
   * for it; the menu bar of macOS follows the appearance of the system instead (light in the tests).
   *
   * @param robot the TestFX robot.
   *
   * @throws IOException if the settings cannot be written.
   */
  @Test
  @DisplayName("Dark appearance: the tool bar and the menus show the icons drawn for it")
  void testDarkIcons(final FxRobot robot) throws IOException {
    new SettingsStore(folder.resolve("settings")).save(Settings.DEFAULT.withTheme(Settings.Theme.DARK));
    window(robot, AppContext.OsKind.LINUX);
    final ButtonBase undo = robot.lookup(node -> "toolbar.menu.edit.undo".equals(node.getId()))
                                 .queryAs(ButtonBase.class);
    final MenuItem item = UiSupport.menuItem(robot, "menu.edit.undo");
    final Image before = ((ImageView) item.getGraphic()).getImage();
    robot.interact(() -> item.getParentMenu().getOnShowing().handle(null));
    assertAll(
        () -> assertSame(Icons.of("menu.edit.undo", Icons.Appearance.DARK).orElseThrow().getImage(),
                         ((ImageView) undo.getGraphic()).getImage()),
        () -> assertSame(Icons.of("menu.edit.undo", Icons.Appearance.LIGHT).orElseThrow().getImage(), before),
        () -> assertSame(Icons.of("menu.edit.undo", Icons.Appearance.DARK).orElseThrow().getImage(),
                         ((ImageView) item.getGraphic()).getImage()));
  }

  /**
   * The menu bar of macOS follows the appearance of the system, whatever the choice of the user: the items of a menu
   * opening show the icons of the light appearance in the tests.
   *
   * @param robot the TestFX robot.
   *
   * @throws IOException if the settings cannot be written.
   */
  @Test
  @DisplayName("Dark appearance: the menu bar of macOS follows the appearance of the system")
  void testDarkIconsMac(final FxRobot robot) throws IOException {
    new SettingsStore(folder.resolve("settings")).save(Settings.DEFAULT.withTheme(Settings.Theme.DARK));
    window(robot, AppContext.OsKind.MAC);
    final MenuItem item = UiSupport.menuItem(robot, "menu.edit.undo");
    robot.interact(() -> item.getParentMenu().getOnShowing().handle(null));
    assertSame(Icons.of("menu.edit.undo", Icons.Appearance.LIGHT).orElseThrow().getImage(),
               ((ImageView) item.getGraphic()).getImage());
  }

  /**
   * The files of Slyum 5.x of a folder are converted after a confirmation, and the result is reported.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the folder is not converted in time.
   */
  @Test
  @DisplayName("AGENTS.md §1: a folder of files of Slyum 5.x is converted after a confirmation")
  void testConvertFolder(final FxRobot robot) throws Exception {
    window(robot, AppContext.OsKind.LINUX);
    final Path old = Files.createDirectory(folder.resolve("old"));
    Files.writeString(old.resolve("A.sly"), LEGACY, StandardCharsets.UTF_8);
    UiSupport.menu(robot, "menu.file.convertFolder");
    natives.choose(old.toFile()).answer(false);
    UiSupport.menu(robot, "menu.file.convertFolder");
    final int refused = natives.notices().size();
    natives.choose(old.toFile()).answer(true);
    UiSupport.menu(robot, "menu.file.convertFolder");
    UiSupport.await(() -> !natives.notices().isEmpty());
    assertAll(
        () -> assertEquals(0, refused),
        () -> assertEquals(List.of("Conversion finished"), natives.headers()),
        () -> assertEquals("1 converted, 0 already converted, 0 failed.",
                           natives.notices().getFirst().getContentText()),
        () -> assertTrue(Files.isRegularFile(old.resolve("A.slyum"))));
  }

  /**
   * The diagram is exported in each format to the file chosen, the name proposed made of the names of the project and
   * of the diagram and of its version (issue 126 of GitLab); a cancelled export writes nothing.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the exports are not written in time.
   */
  @Test
  @DisplayName("The diagram is exported as PNG, JPEG, SVG, EPS and PDF, without background")
  void testExport(final FxRobot robot) throws Exception {
    window(robot, AppContext.OsKind.LINUX);
    createClass(robot);
    final Path png = folder.resolve("d.png");
    final Path jpg = folder.resolve("d.jpg");
    final Path svg = folder.resolve("d.svg");
    final Path eps = folder.resolve("d.eps");
    final Path pdf = folder.resolve("d.pdf");
    UiSupport.menu(robot, "menu.file.export.png");
    UiSupport.menu(robot, "menu.file.export.svg");
    natives.choose(png.toFile());
    UiSupport.menu(robot, "menu.file.export.png");
    natives.choose(jpg.toFile());
    UiSupport.menu(robot, "menu.file.export.jpg");
    natives.choose(svg.toFile());
    UiSupport.menu(robot, "menu.file.export.svg");
    natives.choose(eps.toFile());
    UiSupport.menu(robot, "menu.file.export.eps");
    natives.choose(pdf.toFile());
    UiSupport.menu(robot, "menu.file.export.pdf");
    UiSupport.await(() -> Files.isRegularFile(pdf) && Files.isRegularFile(png) && Files.isRegularFile(jpg));
    assertAll(
        () -> assertArrayEquals(PNG, magic(png)),
        () -> assertArrayEquals(JPEG, magic(jpg)),
        () -> assertTrue(Files.readString(svg, StandardCharsets.UTF_8).contains("<svg")),
        () -> assertTrue(Files.readString(svg, StandardCharsets.UTF_8).contains("class diagram"), "title block"),
        () -> assertFalse(Files.readString(svg, StandardCharsets.UTF_8).contains(
            ch.heig.sipa.slyum.render.uml.DiagramStyle.DEFAULT.background().toHex()), "no background"),
        () -> assertArrayEquals(EPS, magic(eps)),
        () -> assertArrayEquals(PDF, magic(pdf)),
        () -> assertEquals("Untitled project - Class diagram.png", natives.proposed().getFirst()),
        () -> assertEquals("Untitled project - Class diagram.pdf", natives.proposed().getLast()),
        () -> assertEquals(List.of("d.eps", "d.jpg", "d.pdf", "d.png", "d.svg"),
                           Files.list(folder).map(path -> path.getFileName().toString())
                                .filter(name -> name.startsWith("d.")).sorted().toList()));
  }

  /**
   * On macOS, the items of a menu get new views of their icons when the menu opens, so that the menu bar of the system
   * shows them at the first opening.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("macOS: the icons of a menu are given again to the menu bar of the system when it opens")
  void testMacIcons(final FxRobot robot) {
    window(robot, AppContext.OsKind.MAC);
    final MenuItem open = UiSupport.menuItem(robot, "menu.file.open");
    final javafx.scene.Node before = open.getGraphic();
    robot.interact(() -> {
      final Menu file = open.getParentMenu();
      file.getItems().add(new MenuItem("Without identifier"));
      file.getOnShowing().handle(new javafx.event.Event(Menu.ON_SHOWING));
    });
    assertAll(
        () -> assertNotNull(open.getGraphic()),
        () -> assertNotSame(before, open.getGraphic(), "a new view of the icon"));
  }

  /**
   * The title block holds the name of the project, of the view, the type, the version and the authors, then the
   * description only when there is one.
   */
  @Test
  @DisplayName("Title block: project, view, type, version, authors, and the description when there is one")
  void testTitleBlock() {
    final Messages messages = new Messages(Languages.ENGLISH);
    final ch.heig.sipa.slyum.model.project.Project project = new ch.heig.sipa.slyum.model.project.Project("Library");
    final Diagram diagram = project.addDiagram(new Diagram("Domain"));
    project.setAuthors("A. Fictitious");
    diagram.setVersion("1.2");
    final List<ch.heig.sipa.slyum.render.export.DiagramExport.Field> bare =
        MainWindow.titleBlock(messages, project, diagram).fields();
    project.setDescription("  A fictitious library  ");
    final List<ch.heig.sipa.slyum.render.export.DiagramExport.Field> described =
        MainWindow.titleBlock(messages, project, diagram).fields();
    assertAll(
        () -> assertEquals(List.of("Project", "View", "Type", "Version", "Authors"),
                           bare.stream().map(ch.heig.sipa.slyum.render.export.DiagramExport.Field::label).toList()),
        () -> assertEquals(List.of("Library", "Domain", "UML · class diagram", "1.2", "A. Fictitious"),
                           bare.stream().map(ch.heig.sipa.slyum.render.export.DiagramExport.Field::value).toList()),
        () -> assertEquals(new ch.heig.sipa.slyum.render.export.DiagramExport.Field("Description",
                                                                                     "A fictitious library"),
                           described.getLast()));
  }

  /**
   * The diagram is printed from the File menu (Ctrl+P), the status bar saying so; a refused job or a system without
   * printer is explained in a message box; the page setup is shown by its item.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The diagram is printed, the page set up, and a missing printer or a refused job explained")
  void testPrint(final FxRobot robot) {
    window(robot, AppContext.OsKind.LINUX);
    createClass(robot);
    final FakePrinter printer = natives.printer();
    UiSupport.menu(robot, "menu.file.print");
    final String printed = UiSupport.text(robot, "status");
    final int pages = printer.pages().size();
    printer.accept(true, false);
    UiSupport.menu(robot, "menu.file.print");
    final String cancelled = UiSupport.text(robot, "status");
    UiSupport.menu(robot, "menu.file.pageSetup");
    final String setUp = UiSupport.text(robot, "status");
    printer.accept(false, true).succeed(true, false);
    UiSupport.menu(robot, "menu.file.pageSetup");
    UiSupport.menu(robot, "menu.file.print");
    printer.available(false);
    UiSupport.menu(robot, "menu.file.print");
    UiSupport.menu(robot, "menu.file.pageSetup");
    final MenuItem item = UiSupport.menuItem(robot, "menu.file.print");
    assertAll(
        () -> assertEquals("“Class diagram” sent to the printer.", printed),
        () -> assertEquals(1, pages),
        () -> assertEquals("Class diagram", printer.names().getFirst()),
        () -> assertEquals(printed, cancelled),
        () -> assertEquals(printed, setUp),
        () -> assertEquals(List.of("print", "end", "print", "cancel", "setup", "cancel", "setup", "cancel", "print",
                                   "end"), printer.events()),
        () -> assertEquals(List.of("The diagram was not printed", "No printer is available",
                                   "No printer is available"), natives.headers()),
        () -> assertEquals(KeyCombination.valueOf("Shortcut+P"), item.getAccelerator()),
        () -> assertNotNull(item.getGraphic()));
  }

  /**
   * A diagram is added, named after its type and numbered when the name is taken; it is renamed from the menu, its
   * tab (context menu or double-click) and the tree, and deleted; the items of the menu name the diagram shown; the
   * last diagram cannot be deleted (issue 126 of GitLab).
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A diagram is added, renamed (menu, tab, tree) and deleted; the last one stays")
  void testDiagrams(final FxRobot robot) {
    window(robot, AppContext.OsKind.LINUX);
    UiSupport.menu(robot, "menu.diagram.new");
    final int added = tabs(robot).getTabs().size();
    final String newName = tabs(robot).getSelectionModel().getSelectedItem().getText();
    final String renameItem = UiSupport.menuItem(robot, "menu.diagram.rename").getText().replace("_", "");
    final String deleteItem = UiSupport.menuItem(robot, "menu.diagram.delete").getText().replace("_", "");
    natives.answer(alert -> ((TextField) alert.getDialogPane().getContent()).setText("  Domain  "), true);
    UiSupport.menu(robot, "menu.diagram.rename");
    final String renamed = tabs(robot).getSelectionModel().getSelectedItem().getText();
    natives.answer(alert -> ((TextField) alert.getDialogPane().getContent()).setText(" "), true);
    UiSupport.menu(robot, "menu.diagram.rename");
    final String blank = tabs(robot).getSelectionModel().getSelectedItem().getText();
    final Alert question = natives.questions().getLast();
    final boolean enterRenames = ((javafx.scene.control.Button) question.getDialogPane().lookupButton(
        question.getButtonTypes().getFirst())).isDefaultButton();
    natives.answer(alert -> ((TextField) alert.getDialogPane().getContent()).setText("Tab"), true);
    robot.interact(() -> tabs(robot).getSelectionModel().getSelectedItem().getContextMenu().getItems().getFirst()
                                    .fire());
    final String fromTab = tabs(robot).getSelectionModel().getSelectedItem().getText();
    natives.answer(alert -> ((TextField) alert.getDialogPane().getContent()).setText("Twice"), true);
    robot.interact(() -> {
      final Tab selected = tabs(robot).getSelectionModel().getSelectedItem();
      final javafx.scene.Node header = tabs(robot).lookupAll(".tab").stream()
          .filter(node -> node.getProperties().get(Tab.class) == selected).findFirst().orElseThrow();
      header.fireEvent(new javafx.scene.input.MouseEvent(javafx.scene.input.MouseEvent.MOUSE_CLICKED, 0, 0, 0, 0,
                                                         javafx.scene.input.MouseButton.PRIMARY, 2, false, false,
                                                         false, false, true, false, false, false, false, false, null));
      tabs(robot).fireEvent(new javafx.scene.input.MouseEvent(javafx.scene.input.MouseEvent.MOUSE_CLICKED, 0, 0, 0,
                                                              0, javafx.scene.input.MouseButton.PRIMARY, 2, false,
                                                              false, false, false, true, false, false, false, false,
                                                              false, null));
      header.fireEvent(new javafx.scene.input.MouseEvent(javafx.scene.input.MouseEvent.MOUSE_CLICKED, 0, 0, 0, 0,
                                                         javafx.scene.input.MouseButton.PRIMARY, 1, false, false,
                                                         false, false, true, false, false, false, false, false, null));
      header.fireEvent(new javafx.scene.input.MouseEvent(javafx.scene.input.MouseEvent.MOUSE_CLICKED, 0, 0, 0, 0,
                                                         javafx.scene.input.MouseButton.SECONDARY, 2, false, false,
                                                         false, false, false, false, true, false, false, false, null));
    });
    final String fromDoubleClick = tabs(robot).getSelectionModel().getSelectedItem().getText();
    @SuppressWarnings("unchecked")
    final TreeView<Object> tree = robot.lookup("#tree").queryAs(TreeView.class);
    natives.answer(alert -> ((TextField) alert.getDialogPane().getContent()).setText("Domain"), true);
    robot.interact(() -> {
      tree.getSelectionModel().select(tree.getRoot().getChildren().getFirst().getChildren().getLast());
      tree.fireEvent(new javafx.scene.input.KeyEvent(javafx.scene.input.KeyEvent.KEY_PRESSED, "", "",
                                                     javafx.scene.input.KeyCode.F2, false, false, false, false));
    });
    final String fromTree = tabs(robot).getSelectionModel().getSelectedItem().getText();
    natives.answer(false);
    UiSupport.menu(robot, "menu.diagram.delete");
    final int kept = tabs(robot).getTabs().size();
    natives.answer(true);
    UiSupport.menu(robot, "menu.diagram.delete");
    final int deleted = tabs(robot).getTabs().size();
    final int questions = natives.questions().size();
    UiSupport.menu(robot, "menu.diagram.delete");
    final javafx.scene.control.MenuItem lastDelete = UiSupport.menuItem(robot, "menu.diagram.delete");
    assertAll(
        () -> assertEquals(2, added),
        () -> assertEquals("Class diagram 2", newName),
        () -> assertEquals("Rename “Class diagram 2”…", renameItem),
        () -> assertEquals("Delete “Class diagram 2”…", deleteItem),
        () -> assertEquals("Twice", fromDoubleClick),
        () -> assertTrue(lastDelete.isDisable()),
        () -> assertEquals("Domain", renamed),
        () -> assertEquals("Domain", blank),
        () -> assertTrue(enterRenames, "Enter renames"),
        () -> assertEquals("Tab", fromTab),
        () -> assertEquals("Domain", fromTree),
        () -> assertEquals(2, kept),
        () -> assertEquals(1, deleted),
        () -> assertEquals(questions, natives.questions().size()),
        () -> assertEquals("Class diagram", tabs(robot).getTabs().getFirst().getText()));
  }

  /**
   * Issue #119: deleting an element shown by another diagram asks first; an element shown only here is deleted at
   * once.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Issue #119: deleting an element shown by another diagram asks first")
  void testDeleteShared(final FxRobot robot) {
    window(robot, AppContext.OsKind.LINUX);
    final DiagramView first = createClass(robot);
    final Diagram main = first.diagram();
    UiSupport.menu(robot, "menu.diagram.new");
    final DiagramView second = view(robot);
    robot.interact(() -> {
      final NodeLayout node = main.getNodes().values().iterator().next();
      second.diagram().putNode(main.getNodes().keySet().iterator().next(), node);
      second.refresh();
      second.selectAll();
    });
    natives.answer(false);
    UiSupport.menu(robot, "menu.edit.delete");
    final int kept = second.figures().entities().size();
    natives.answer(true);
    UiSupport.menu(robot, "menu.edit.delete");
    assertAll(
        () -> assertEquals(1, kept),
        () -> assertEquals("Delete from the whole project?", natives.questions().getFirst().getHeaderText()),
        () -> assertEquals(List.of(), classifiers(robot)));
  }

  /**
   * Issue #116 of GitHub: deleting a note shown by another diagram asks first, then removes it from every diagram.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Issue #116: deleting a note shown by another diagram asks first, then removes it from every diagram")
  void testDeleteSharedNote(final FxRobot robot) {
    window(robot, AppContext.OsKind.LINUX);
    UiSupport.menu(robot, "menu.diagram.new");
    final DiagramView second = view(robot);
    final ch.heig.sipa.slyum.model.project.Project project =
        (ch.heig.sipa.slyum.model.project.Project) robot.lookup("#tree").queryAs(ProjectTree.class).getRoot()
                                                       .getValue();
    final ch.heig.sipa.slyum.model.project.Note note = new ch.heig.sipa.slyum.model.project.Note(
        1, "Shared", new ch.heig.sipa.slyum.geometry.Rectangle(0, 0, 1, 1), ch.heig.sipa.slyum.geometry.Rgb.WHITE,
        List.of());
    robot.interact(() -> {
      project.getDiagrams().getFirst().addNote(note);
      second.diagram().addNote(note);
      second.refresh();
      second.selection().setAll(Selected.note(0));
    });
    natives.answer(false);
    UiSupport.menu(robot, "menu.edit.delete");
    final int kept = second.diagram().getNotes().size();
    robot.interact(() -> second.selection().setAll(Selected.note(0)));
    natives.answer(true);
    UiSupport.menu(robot, "menu.edit.delete");
    assertAll(
        () -> assertEquals(1, kept),
        () -> assertEquals("Delete from the whole project?", natives.questions().getFirst().getHeaderText()),
        () -> assertTrue(project.getNotes().isEmpty()));
  }

  /**
   * The settings change the appearance, the update check and the gradient, and are saved; closing them changes
   * nothing.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the settings are not saved in time.
   */
  @Test
  @DisplayName("The settings change the appearance and are saved")
  void testSettings(final FxRobot robot) throws Exception {
    final MainWindow window = window(robot, AppContext.OsKind.LINUX);
    final List<String> texts = new ArrayList<>();
    natives.answer(false);
    UiSupport.menu(robot, "menu.settings.linux");
    natives.answer(alert -> {
      final TabPane content = (TabPane) alert.getDialogPane().getContent();
      ((RadioButton) field(content, "dark")).setSelected(true);
      for (final String box : List.of("updates", "creationErrors", "gridAutomatic", "autoRoute", "enumValues",
                                      "types")) {
        ((CheckBox) field(content, box)).setSelected(!((CheckBox) field(content, box)).isSelected());
      }
      ((ColorPicker) field(content, "classColor")).setValue(Color.WHITE);
      ((ColorPicker) field(content, "gridColor")).setValue(Color.RED);
      ((Spinner<?>) field(content, "fontSize")).increment(2);
      ((Spinner<?>) field(content, "gridOpacity")).decrement(1);
      ((Spinner<?>) field(content, "recentColors")).increment(1);
      final ComboBox<?> jumps = (ComboBox<?>) field(content, "jumps");
      jumps.getSelectionModel().selectLast();
      final ComboBox<?> entities = (ComboBox<?>) field(content, "entities");
      entities.getSelectionModel().selectLast();
      final ComboBox<?> parameters = (ComboBox<?>) field(content, "parameters");
      parameters.getSelectionModel().selectLast();
      @SuppressWarnings("unchecked")
      final ComboBox<Object> any = (ComboBox<Object>) jumps;
      texts.add(any.getConverter().toString(null));
      texts.add(any.getConverter().toString(any.getValue()));
      texts.add(String.valueOf(any.getConverter().fromString("") == any.getValue()));
    }, true);
    UiSupport.menu(robot, "menu.settings.linux");
    final boolean routed = view(robot).preferences().autoRoute();
    window.shutdown();
    final Settings saved = new SettingsStore(folder.resolve("settings")).load();
    final Drawing drawing = saved.drawing();
    assertAll(
        () -> assertEquals(Settings.Theme.DARK, saved.theme()),
        () -> assertFalse(saved.checkUpdates()),
        () -> assertFalse(drawing.creationErrors()),
        () -> assertFalse(drawing.autoRoute()),
        () -> assertFalse(routed),
        () -> assertEquals(Rgb.WHITE, drawing.classColor()),
        () -> assertEquals(Rgb.parse("#ff0000"), drawing.gridColor()),
        () -> assertEquals(Drawing.FONT_SIZE + 2, drawing.fontSize()),
        () -> assertTrue(drawing.gridOpacity() < Drawing.MAX_OPACITY),
        () -> assertEquals(Drawing.RECENT_COLORS + 1, drawing.recentColors()),
        () -> assertEquals(Drawing.Jumps.LARGE, drawing.jumps()),
        () -> assertEquals(new ClassDisplay(ViewEntity.NOTHING, ParametersView.NOTHING, false, false),
                           drawing.display()),
        () -> assertEquals(List.of("", "Large", "true"), texts),
        () -> assertTrue(stage.getScene().getStylesheets().stream().anyMatch(sheet -> sheet.contains("dark"))));
  }

  /**
   * The menus of the view zoom, show and hide the panels; the selection is reported in the status bar; the tools are
   * chosen from the menu and the tool bar.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The view menus zoom and show the panels; the tools are chosen from the menu and the tool bar")
  void testView(final FxRobot robot) {
    window(robot, AppContext.OsKind.LINUX);
    createClass(robot);
    UiSupport.menu(robot, "menu.view.zoomIn");
    final String zoomed = UiSupport.text(robot, "zoom");
    UiSupport.menu(robot, "menu.view.zoomOut");
    UiSupport.menu(robot, "menu.view.zoomOut");
    UiSupport.menu(robot, "menu.view.zoomReset");
    final String reset = UiSupport.text(robot, "zoom");
    UiSupport.menu(robot, "menu.view.zoomFit");
    UiSupport.menu(robot, "menu.edit.selectAll");
    final String selected = UiSupport.text(robot, "status");
    UiSupport.menu(robot, "menu.edit.selectNone");
    final String none = UiSupport.text(robot, "status");
    final SplitPane outer = (SplitPane) robot.lookup("#tree").query().getParent().getParent();
    final SplitPane inner = (SplitPane) robot.lookup("#properties").query().getParent().getParent();
    final CheckMenuItem treeItem = (CheckMenuItem) UiSupport.menuItem(robot, "menu.view.tree");
    final CheckMenuItem propertiesItem = (CheckMenuItem) UiSupport.menuItem(robot, "menu.view.properties");
    robot.interact(() -> {
      treeItem.setSelected(false);
      propertiesItem.setSelected(false);
    });
    final int hidden = outer.getItems().size();
    robot.interact(() -> {
      treeItem.setSelected(true);
      propertiesItem.setSelected(true);
    });
    UiSupport.menu(robot, "tool.interface");
    final Tool fromMenu = view(robot).toolProperty().get();
    final ToggleButton button = robot.lookup((javafx.scene.Node node) -> "tool.note".equals(node.getId()))
                                     .queryAs(ToggleButton.class);
    robot.interact(button::fire);
    final Tool fromBar = view(robot).toolProperty().get();
    robot.interact(button::fire);
    assertAll(
        () -> assertEquals("Zoom 125 %", zoomed),
        () -> assertEquals("Zoom 100 %", reset),
        () -> assertEquals("1 selected", selected),
        () -> assertEquals("", none),
        () -> assertEquals(1, hidden),
        () -> assertEquals(javafx.geometry.Orientation.HORIZONTAL, inner.getOrientation(), "properties at the right"),
        () -> assertEquals(2, outer.getItems().size()),
        () -> assertEquals(Tool.INTERFACE, fromMenu),
        () -> assertEquals(Tool.NOTE, fromBar),
        () -> assertTrue(button.isSelected() || view(robot).toolProperty().get() == Tool.CURSOR));
  }

  /**
   * The window about Slyum is titled by its name, without header: the logo of Slyum beside the name and version, the
   * description, the copyright and the licences, each on its own line; the logo of the HEIG-VD at the left of Close,
   * below a separator. The pages of the project open in the browser of the system.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Help: the window about Slyum, aired, with the logos of Slyum and HEIG-VD, the pages of the project")
  void testHelp(final FxRobot robot) {
    window(robot, AppContext.OsKind.LINUX);
    UiSupport.menu(robot, "menu.help.about");
    UiSupport.menu(robot, "menu.help.projectPage");
    UiSupport.menu(robot, "menu.help.issues");
    final Alert about = natives.questions().getFirst();
    final List<javafx.scene.Node> pane = ((VBox) about.getDialogPane().getContent()).getChildren();
    final List<javafx.scene.Node> content = ((HBox) pane.getFirst()).getChildren();
    final javafx.scene.image.ImageView logo = (javafx.scene.image.ImageView) content.getFirst();
    final List<String> lines = ((VBox) content.getLast()).getChildren().stream()
                                                         .map(line -> ((Label) line).getText()).toList();
    final List<javafx.scene.Node> footer = ((ButtonBar) about.getDialogPane().lookup(".button-bar")).getButtons();
    final Button close = (Button) about.getDialogPane().lookupButton(about.getButtonTypes().getFirst());
    assertAll(
        () -> assertEquals("About Slyum 6", about.getTitle()),
        () -> assertNull(about.getHeaderText()),
        () -> assertEquals("Slyum", logo.getAccessibleText()),
        () -> assertEquals(LOGO_SIZE, logo.getImage().getWidth()),
        () -> assertEquals(List.of("Slyum 1.0.0", "Editor of UML class diagrams, designed for teaching.",
                                   "© 2011–2026 HEIG-VD",
                                   "MIT licence. Font of the diagrams: Ubuntu (Ubuntu Font Licence)."), lines),
        () -> assertTrue(pane.getLast() instanceof javafx.scene.control.Separator),
        () -> assertEquals("HEIG-VD", footer.getFirst().getAccessibleText()),
        () -> assertEquals(ButtonBar.ButtonData.LEFT, ButtonBar.getButtonData(footer.getFirst())),
        () -> assertEquals("Close", close.getText()),
        () -> assertTrue(close.isDefaultButton()),
        () -> assertEquals(List.of("https://github.com/HEIG-GAPS/slyum",
                                   "https://github.com/HEIG-GAPS/slyum/issues"), natives.opened()));
  }

  /**
   * On macOS, the title names the document and says when it is edited, and the settings are in the menu of the
   * application; ⌫ (the shortcut of the menu) and ⌦ delete.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("DESIGN.md §2.1, §2.2: on macOS the title says “Edited”, the settings and ⌫ ⌦ follow the system")
  void testMac(final FxRobot robot) {
    window(robot, AppContext.OsKind.MAC);
    final String initial = stage.getTitle();
    final DiagramView view = createClass(robot);
    final String edited = stage.getTitle();
    click(robot, view, INSIDE, INSIDE);
    robot.interact(() -> stage.getScene().getAccelerators().get(KeyCombination.valueOf("Delete")).run());
    assertAll(
        () -> assertEquals("Untitled project", initial),
        () -> assertEquals("Untitled project — Edited", edited),
        () -> assertEquals(KeyCombination.valueOf("Backspace"),
                           UiSupport.menuItem(robot, "menu.edit.delete").getAccelerator()),
        () -> assertEquals(0, view(robot).figures().entities().size()),
        () -> assertTrue(UiSupport.find(robot, "menu.settings.mac").isPresent()),
        () -> assertTrue(UiSupport.find(robot, "menu.file.quit").isEmpty()));
  }

  /**
   * On Windows, the settings are in the menu Tools and the application exits from the menu File; Ctrl+Y redoes, and
   * does nothing when there is nothing to redo.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("DESIGN.md §2.1, §2.2: on Windows the settings are in Tools, File ends with Exit, Ctrl+Y redoes")
  void testWindows(final FxRobot robot) {
    window(robot, AppContext.OsKind.WINDOWS);
    final Runnable redo = stage.getScene().getAccelerators().get(KeyCombination.valueOf("Shortcut+Y"));
    robot.interact(redo);
    createClass(robot);
    UiSupport.menu(robot, "menu.edit.undo");
    robot.interact(redo);
    assertAll(
        () -> assertEquals(1, view(robot).figures().entities().size()),
        () -> assertEquals(KeyCombination.valueOf("Delete"),
                           UiSupport.menuItem(robot, "menu.edit.delete").getAccelerator()),
        () -> assertTrue(UiSupport.find(robot, "menu.settings.windows").isPresent()),
        () -> assertTrue(UiSupport.find(robot, "menu.file.exit").isPresent()),
        () -> assertTrue(UiSupport.find(robot, "menu.settings.linux").isEmpty()));
  }

  /**
   * The window is placed as it was left, and its position is saved when it is closed.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the settings cannot be written or saved in time.
   */
  @Test
  @DisplayName("The window opens where it was left, and its position is saved when it is closed")
  void testPlacement(final FxRobot robot) throws Exception {
    final Settings defaults = Settings.DEFAULT;
    new SettingsStore(folder.resolve("settings")).save(defaults.withWindow(SAVED_WINDOW, false, defaults.panels()));
    final MainWindow window = window(robot, AppContext.OsKind.LINUX);
    final double x = stage.getX();
    final double width = stage.getWidth();
    UiSupport.menu(robot, "menu.file.quit");
    window.shutdown();
    assertAll(
        () -> assertEquals(SAVED_WINDOW.x(), x),
        () -> assertEquals(SAVED_WINDOW.width(), width),
        () -> assertFalse(stage.isShowing()),
        () -> assertEquals(SAVED_WINDOW.x(), new SettingsStore(folder.resolve("settings")).load().window().x()));
  }

  /**
   * “Diagram only” hides both side panels, from its menu or its shortcut, and shows them again; the panels hidden are
   * saved when the window is closed.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the settings cannot be saved in time.
   */
  @Test
  @DisplayName("Panels: “Diagram only” hides both panels and shows them again; their visibility is saved")
  void testDiagramOnly(final FxRobot robot) throws Exception {
    final MainWindow window = window(robot, AppContext.OsKind.LINUX);
    final CheckMenuItem only = (CheckMenuItem) UiSupport.menuItem(robot, "menu.view.diagramOnly");
    final CheckMenuItem treeItem = (CheckMenuItem) UiSupport.menuItem(robot, "menu.view.tree");
    UiSupport.menu(robot, "menu.view.diagramOnly");
    final boolean hidden = only.isSelected() && !treeItem.isSelected();
    UiSupport.menu(robot, "menu.view.diagramOnly");
    final boolean shown = !only.isSelected() && treeItem.isSelected();
    robot.interact(() -> stage.getScene().getAccelerators().get(KeyCombination.valueOf("Alt+0")).run());
    final boolean hiddenByKey = only.isSelected();
    robot.interact(() -> treeItem.setSelected(true));
    final boolean oneShown = !only.isSelected();
    UiSupport.menu(robot, "menu.file.quit");
    window.shutdown();
    final Settings.Panels saved = new SettingsStore(folder.resolve("settings")).load().panels();
    assertAll(() -> assertTrue(hidden, "hidden"),
              () -> assertTrue(shown, "shown"),
              () -> assertTrue(hiddenByKey, "hidden by the shortcut"),
              () -> assertTrue(oneShown, "not checked while a panel is shown"),
              () -> assertTrue(saved.treeShown()),
              () -> assertFalse(saved.propertiesShown()),
              () -> assertEquals(KeyCombination.valueOf("Alt+1"), treeItem.getAccelerator()));
  }

  /**
   * The context menu of the tree adds a classifier hidden from the diagram to it again, and a note shown by another
   * diagram (issue #116 of GitHub); selecting a note in the tree selects it in the diagram.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Add to diagram: from the tree, a hidden classifier comes back, a note of another diagram is shown")
  void testAddToDiagram(final FxRobot robot) {
    window(robot, AppContext.OsKind.LINUX);
    final DiagramView view = createClass(robot);
    final ProjectTree tree = robot.lookup("#tree").queryAs(ProjectTree.class);
    final ch.heig.sipa.slyum.model.project.Project project =
        (ch.heig.sipa.slyum.model.project.Project) tree.getRoot().getValue();
    final Classifier shown = project.getModel().getClassifiers().getFirst();
    robot.interact(() -> {
      project.addDiagram(new Diagram("Other")).addNote(new ch.heig.sipa.slyum.model.project.Note(
          project.nextId(), "Shared", new ch.heig.sipa.slyum.geometry.Rectangle(0, 0, 1, 1),
          ch.heig.sipa.slyum.geometry.Rgb.WHITE, List.of()));
      view.diagram().hide(shown.getId());
      tree.show(project);
      tree.getRoot().getChildren().forEach(group -> group.setExpanded(true));
    });
    WaitForAsyncUtils.waitForFxEvents();
    fireTreeMenu(robot, shown);
    final boolean classShown = view.diagram().node(shown.getId()).isPresent();
    final ch.heig.sipa.slyum.model.project.Note note = project.getNotes().getFirst();
    robot.interact(() -> tree.getRoot().getChildren().forEach(group -> group.setExpanded(true)));
    WaitForAsyncUtils.waitForFxEvents();
    fireTreeMenu(robot, note);
    final List<Selected> added = List.copyOf(view.selection());
    robot.interact(() -> {
      view.selection().clear();
      tree.getRoot().getChildren().forEach(group -> group.setExpanded(true));
    });
    WaitForAsyncUtils.waitForFxEvents();
    robot.interact(() -> tree.getSelectionModel().select(
        tree.getRoot().getChildren().getLast().getChildren().getFirst()));
    assertAll(
        () -> assertTrue(classShown),
        () -> assertEquals("Shared", view.diagram().getNotes().getFirst().text()),
        () -> assertEquals(List.of(Selected.note(0)), added),
        () -> assertEquals(List.of(Selected.note(0)), view.selection()));
  }

  /**
   * Fires the item of the context menu of the cell of an element or of a note in the tree of the project.
   *
   * @param robot the TestFX robot.
   * @param element the element or the note.
   */
  private static void fireTreeMenu(final FxRobot robot, final Object element) {
    final TreeCell<?> cell = robot.lookup(".tree-cell").queryAllAs(TreeCell.class).stream()
                                  .filter(candidate -> candidate.getItem() == element).findFirst().orElseThrow();
    robot.interact(() -> cell.getContextMenu().getItems().getFirst().fire());
    WaitForAsyncUtils.waitForFxEvents();
  }

  /**
   * The tool of the n-ary associations says in the status bar how to use it, and the status bar is emptied when
   * another tool is chosen.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("N-ary association: the status bar says how to join the classes while the tool is chosen")
  void testMultiHint(final FxRobot robot) {
    window(robot, AppContext.OsKind.LINUX);
    UiSupport.menu(robot, "tool.multi");
    final String hint = UiSupport.text(robot, "status");
    UiSupport.menu(robot, "tool.class");
    final String after = UiSupport.text(robot, "status");
    assertAll(() -> assertEquals("Click the classes to join, at least 3, then click the background or press Enter; "
                                         + "Escape cancels.", hint),
              () -> assertEquals("", after));
  }

  /**
   * Ctrl+D (Edit › Duplicate) duplicates the selected class, and the duplication is undone in one step.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("DESIGN.md §10: Ctrl+D duplicates the selected classifiers; undo removes the copy")
  void testDuplicate(final FxRobot robot) {
    window(robot, AppContext.OsKind.LINUX);
    createClass(robot);
    final KeyCombination shortcut = UiSupport.menuItem(robot, "menu.edit.duplicate").getAccelerator();
    UiSupport.menu(robot, "menu.edit.duplicate");
    final List<String> duplicated = classifiers(robot);
    final String undo = UiSupport.menuItem(robot, "menu.edit.undo").getText();
    UiSupport.menu(robot, "menu.edit.undo");
    assertAll(
        () -> assertEquals(KeyCombination.valueOf("Shortcut+D"), shortcut),
        () -> assertEquals(List.of("Class", "Class"), duplicated),
        () -> assertEquals("_Undo Duplicate", undo),
        () -> assertEquals(List.of("Class"), classifiers(robot)));
  }

  /**
   * The field of the search selects the elements whose texts hold the query, as the user types; Enter, Shift+Enter and
   * the items of the Edit menu go through the results in a loop; the status bar tells the position of the result;
   * Escape empties the field.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Search (#113): the diagram is searched as the user types, Enter and F3 show the next result")
  void testSearch(final FxRobot robot) {
    window(robot, AppContext.OsKind.LINUX);
    final DiagramView view = createClass(robot);
    final UmlModel model =
        ((ch.heig.sipa.slyum.model.project.Project) robot.lookup("#tree").queryAs(ProjectTree.class).getRoot()
                                                         .getValue()).getModel();
    final int first = model.getClassifiers().getFirst().getId();
    final int second = model.nextId();
    robot.interact(() -> {
      model.add(new UmlClass(second, "ClasseÉtudiant"));
      view.diagram().putNode(second, new NodeLayout(new Rectangle(X, X + X + X, X, 0), Rgb.WHITE,
                                                    ClassifierDisplay.DEFAULT));
      view.refresh();
    });
    final TextField field = robot.lookup("#search").queryAs(TextField.class);
    final MenuItem next = UiSupport.menuItem(robot, "menu.edit.findNext");
    final boolean disabled = next.isDisable();
    UiSupport.type(robot, "search", "CLASS");
    final List<Selected> typed = List.copyOf(view.selection());
    final String found = UiSupport.text(robot, "status");
    UiSupport.menu(robot, "menu.edit.findNext");
    final List<Selected> nextOne = List.copyOf(view.selection());
    final String foundNext = UiSupport.text(robot, "status");
    press(robot, field, javafx.scene.input.KeyCode.ENTER, false);
    final List<Selected> looped = List.copyOf(view.selection());
    press(robot, field, javafx.scene.input.KeyCode.ENTER, true);
    final List<Selected> previous = List.copyOf(view.selection());
    UiSupport.menu(robot, "menu.edit.findPrevious");
    final List<Selected> previousAgain = List.copyOf(view.selection());
    UiSupport.type(robot, "search", "etudiant");
    final List<Selected> accents = List.copyOf(view.selection());
    UiSupport.type(robot, "search", "inexistant");
    final String notFound = UiSupport.text(robot, "status");
    press(robot, field, javafx.scene.input.KeyCode.ESCAPE, false);
    assertAll(
        () -> assertTrue(disabled, "nothing searched"),
        () -> assertEquals(List.of(Selected.element(first)), typed),
        () -> assertEquals("Result 1 of 2", found),
        () -> assertEquals(List.of(Selected.element(second)), nextOne),
        () -> assertEquals("Result 2 of 2", foundNext),
        () -> assertEquals(List.of(Selected.element(first)), looped),
        () -> assertEquals(List.of(Selected.element(second)), previous),
        () -> assertEquals(List.of(Selected.element(first)), previousAgain),
        () -> assertEquals(List.of(Selected.element(second)), accents),
        () -> assertEquals("No result", notFound),
        () -> assertEquals("", field.getText()),
        () -> assertEquals("", UiSupport.text(robot, "status")));
  }

  /**
   * Ctrl+F gives the focus to the field of the search, its text selected; the shortcuts of the next and the previous
   * results are those of each system.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("DESIGN.md §10: Ctrl+F searches; F3 or Ctrl+G, ⌘G on macOS, show the next result")
  void testSearchKeys(final FxRobot robot) {
    window(robot, AppContext.OsKind.LINUX);
    UiSupport.type(robot, "search", "Class");
    final TextField field = robot.lookup("#search").queryAs(TextField.class);
    robot.interact(field::deselect);
    UiSupport.menu(robot, "menu.edit.find");
    final String selected = field.getSelectedText();
    final KeyCombination linuxNext = UiSupport.menuItem(robot, "menu.edit.findNext").getAccelerator();
    final KeyCombination linuxPrevious = UiSupport.menuItem(robot, "menu.edit.findPrevious").getAccelerator();
    final java.util.Set<KeyCombination> extra = Set.copyOf(stage.getScene().getAccelerators().keySet());
    robot.interact(() -> stage.getScene().getAccelerators().get(KeyCombination.valueOf("Shortcut+G")).run());
    window(robot, AppContext.OsKind.MAC);
    assertAll(
        () -> assertEquals("Class", selected),
        () -> assertEquals(KeyCombination.valueOf("F3"), linuxNext),
        () -> assertEquals(KeyCombination.valueOf("Shift+F3"), linuxPrevious),
        () -> assertTrue(extra.containsAll(List.of(KeyCombination.valueOf("Shortcut+G"),
                                                   KeyCombination.valueOf("Shortcut+Shift+G")))),
        () -> assertEquals(KeyCombination.valueOf("Shortcut+G"),
                           UiSupport.menuItem(robot, "menu.edit.findNext").getAccelerator()),
        () -> assertEquals(KeyCombination.valueOf("Shortcut+Shift+G"),
                           UiSupport.menuItem(robot, "menu.edit.findPrevious").getAccelerator()));
  }

  /**
   * Presses a key in a control.
   *
   * @param robot the TestFX robot.
   * @param target the control.
   * @param code the key.
   * @param shift {@code true} to hold Shift down.
   */
  private static void press(final FxRobot robot, final javafx.scene.Node target, final javafx.scene.input.KeyCode code,
                            final boolean shift) {
    robot.interact(() -> target.fireEvent(new javafx.scene.input.KeyEvent(
        javafx.scene.input.KeyEvent.KEY_PRESSED, "", "", code, shift, false, false, false)));
    WaitForAsyncUtils.waitForFxEvents();
  }

  /**
   * The tool bar has a button at each end that shows or hides the side panel of its side, in sync with the View menu.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Panels: a button at each end of the tool bar shows or hides the panel of its side, as the View menu")
  void testPanelButtons(final FxRobot robot) {
    window(robot, AppContext.OsKind.LINUX);
    final ToggleButton treeButton = panelButton(robot, "menu.view.tree");
    final ToggleButton propertiesButton = panelButton(robot, "menu.view.properties");
    final CheckMenuItem treeItem = (CheckMenuItem) UiSupport.menuItem(robot, "menu.view.tree");
    final CheckMenuItem only = (CheckMenuItem) UiSupport.menuItem(robot, "menu.view.diagramOnly");
    final ToolBar bar = robot.lookup(".tool-bar").queryAs(ToolBar.class);
    final boolean shownAtStart = treeButton.isSelected() && propertiesButton.isSelected();
    robot.interact(treeButton::fire);
    final boolean treeHidden = !treeItem.isSelected() && robot.lookup("#tree").tryQuery().isEmpty();
    robot.interact(propertiesButton::fire);
    final boolean alone = only.isSelected() && robot.lookup("#properties").tryQuery().isEmpty();
    UiSupport.menu(robot, "menu.view.diagramOnly");
    final boolean shownByMenu = treeButton.isSelected() && propertiesButton.isSelected();
    assertAll(() -> assertTrue(shownAtStart, "selected while the panels are shown"),
              () -> assertTrue(treeHidden, "tree hidden by its button"),
              () -> assertTrue(alone, "diagram alone once both are hidden"),
              () -> assertTrue(shownByMenu, "in sync with the menu"),
              () -> assertEquals(treeButton, bar.getItems().getFirst(), "tree button at the left"),
              () -> assertEquals(propertiesButton, bar.getItems().getLast(), "properties button at the right"),
              () -> assertEquals("Project tree (" + KeyCombination.valueOf("Alt+1").getDisplayText() + ")",
                                 treeButton.getTooltip().getText()),
              () -> assertEquals("Properties", propertiesButton.getAccessibleText()),
              () -> assertNotNull(propertiesButton.getGraphic(), "icon"));
  }

  /**
   * On macOS, the side panels are shown and hidden with the shortcuts of the sidebar and of the inspector.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("DESIGN.md §10: on macOS the tree is ⌃⌘S, the properties ⌥⌘I, the diagram alone ⌥⌘0")
  void testMacPanels(final FxRobot robot) {
    window(robot, AppContext.OsKind.MAC);
    assertAll(
        () -> assertEquals(KeyCombination.valueOf("Ctrl+Shortcut+S"),
                           UiSupport.menuItem(robot, "menu.view.tree").getAccelerator()),
        () -> assertEquals(KeyCombination.valueOf("Alt+Shortcut+I"),
                           UiSupport.menuItem(robot, "menu.view.properties").getAccelerator()),
        () -> assertEquals(KeyCombination.valueOf("Alt+Shortcut+0"),
                           UiSupport.menuItem(robot, "menu.view.diagramOnly").getAccelerator()));
  }

  /**
   * A new window opens with its own project.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("DESIGN.md §2.1: a new window opens with its own project")
  void testNewWindow(final FxRobot robot) {
    window(robot, AppContext.OsKind.LINUX);
    final long before = Window.getWindows().stream().filter(Window::isShowing).count();
    UiSupport.menu(robot, "menu.file.newWindow");
    final List<Window> shown = Window.getWindows().stream().filter(Window::isShowing).toList();
    robot.interact(() -> shown.stream().filter(other -> other != stage).forEach(Window::hide));
    assertEquals(before + 1, shown.size());
  }

  /**
   * An update is installed once the project of every window is saved or abandoned: the installer is opened and every
   * window closes, so that the application quits; a cancellation keeps every window open and installs nothing. The
   * pending operations of every window are then finished.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("An update closes every window, after their projects are saved or abandoned; a cancellation keeps them")
  void testInstall(final FxRobot robot) {
    final MainWindow main = window(robot, AppContext.OsKind.LINUX);
    UiSupport.menu(robot, "menu.file.newWindow");
    final Window second = Window.getWindows().stream().filter(Window::isShowing).filter(other -> other != stage)
                                .findFirst().orElseThrow();
    final DiagramView view = (DiagramView) ((TabPane) second.getScene().lookup("#diagrams")).getSelectionModel()
                                                                                       .getSelectedItem().getContent();
    robot.interact(() -> view.toolProperty().set(Tool.CLASS));
    click(robot, view, X, X);
    robot.interact(view::commitEdit);
    final Path installer = folder.resolve("slyum.dmg");
    natives.answer(ButtonBar.ButtonData.CANCEL_CLOSE);
    robot.interact(() -> main.install(installer));
    final boolean kept = stage.isShowing() && second.isShowing() && natives.opened().isEmpty();
    natives.answer(ButtonBar.ButtonData.NO);
    robot.interact(() -> main.install(installer));
    robot.interact(() -> {
      try {
        main.shutdown();
      } catch (final InterruptedException e) {
        throw new IllegalStateException(e);
      }
    });
    assertAll(
        () -> assertTrue(kept),
        () -> assertFalse(stage.isShowing()),
        () -> assertFalse(second.isShowing()),
        () -> assertEquals(2, natives.questions().size()),
        () -> assertEquals(List.of(installer.toUri().toString()), natives.opened()));
  }

  /**
   * A damaged project file is explained to the user and the current project stays.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the error is not shown in time.
   */
  @Test
  @DisplayName("A damaged project file is explained, and the current project stays")
  void testDamaged(final FxRobot robot) throws Exception {
    window(robot, AppContext.OsKind.LINUX);
    createClass(robot);
    final Path damaged = Files.writeString(folder.resolve("Damaged.slyum"), "not a zip");
    natives.answer(ButtonBar.ButtonData.NO).choose(damaged.toFile());
    UiSupport.menu(robot, "menu.file.open");
    UiSupport.await(() -> !natives.notices().isEmpty());
    WaitForAsyncUtils.waitForFxEvents();
    assertAll(
        () -> assertEquals(List.of("Something went wrong"), natives.headers()),
        () -> assertEquals(List.of("Class"), classifiers(robot)));
  }

  /**
   * Closing the tab of a diagram is recorded; the tree opens it again.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A closed diagram is opened again from the tree")
  void testReopen(final FxRobot robot) {
    window(robot, AppContext.OsKind.LINUX);
    UiSupport.menu(robot, "menu.diagram.new");
    final Tab tab = tabs(robot).getSelectionModel().getSelectedItem();
    robot.interact(() -> {
      tabs(robot).getTabs().remove(tab);
      tab.getOnClosed().handle(null);
    });
    final int closed = tabs(robot).getTabs().size();
    @SuppressWarnings("unchecked")
    final TreeView<Object> tree = robot.lookup("#tree").queryAs(TreeView.class);
    robot.interact(() -> {
      tree.getSelectionModel().select(tree.getRoot().getChildren().getFirst().getChildren().getLast());
      tree.fireEvent(new javafx.scene.input.KeyEvent(javafx.scene.input.KeyEvent.KEY_PRESSED, "", "",
                                                     javafx.scene.input.KeyCode.ENTER, false, false, false, false));
    });
    assertAll(
        () -> assertEquals(1, closed),
        () -> assertEquals(2, tabs(robot).getTabs().size()));
  }

  /**
   * Selecting a classifier in the tree selects it in the diagram and shows its properties.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A classifier selected in the tree is selected in the diagram")
  void testReveal(final FxRobot robot) {
    window(robot, AppContext.OsKind.LINUX);
    final DiagramView view = createClass(robot);
    robot.interact(() -> view.selection().clear());
    @SuppressWarnings("unchecked")
    final TreeView<Object> tree = robot.lookup("#tree").queryAs(TreeView.class);
    robot.interact(() -> tree.getSelectionModel().select(tree.getRoot().getChildren().get(1).getChildren()
                                                             .getFirst()));
    assertAll(
        () -> assertEquals(1, view.selection().size()),
        () -> assertEquals("1 selected", UiSupport.text(robot, "status")));
  }

  /**
   * Clicking a class with the cursor selects it; the colour menu applies the colour chosen.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The colour of the selection is chosen from the menu")
  void testColor(final FxRobot robot) {
    window(robot, AppContext.OsKind.LINUX);
    final DiagramView view = createClass(robot);
    click(robot, view, INSIDE, INSIDE);
    natives.answer(alert -> pickColor(alert, "#336699"), true);
    UiSupport.menu(robot, "menu.edit.color");
    UiSupport.menu(robot, "menu.edit.hide");
    assertAll(
        () -> assertEquals("Choose a colour", natives.questions().getFirst().getHeaderText()),
        () -> assertEquals(0, view.figures().entities().size()),
        () -> assertEquals(List.of("Class"), classifiers(robot)));
  }

  /**
   * A colour chosen becomes a recent colour, offered by the Edit menu and by the tool bar, as Slyum 5.x; each of them
   * colours the selection; its button of the tool bar has the height and the spacing of the other buttons.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("A colour chosen is offered again by the Edit menu and by the tool bar")
  void testRecentColors(final FxRobot robot) {
    window(robot, AppContext.OsKind.LINUX);
    final Menu recent = (Menu) UiSupport.menuItem(robot, "menu.edit.recentColors");
    final boolean disabledFirst = recent.isDisable();
    final DiagramView view = createClass(robot);
    click(robot, view, INSIDE, INSIDE);
    final int id = view.selectedElements().getFirst().getId();
    natives.answer(alert -> pickColor(alert, "#336699"), true);
    UiSupport.menu(robot, "menu.edit.color");
    robot.interact(view.actions()::resetColor);
    robot.interact(recent.getItems().getFirst()::fire);
    final Rgb fromMenu = view.diagram().node(id).orElseThrow().color();
    robot.interact(view.actions()::resetColor);
    final HBox bar = robot.lookup("#recentColors").queryAs(HBox.class);
    robot.interact(((Button) bar.getChildren().getFirst())::fire);
    final HBox tools = (HBox) bar.getParent();
    final javafx.scene.Node before = tools.getChildren().get(tools.getChildren().indexOf(bar) - 1);
    final Rgb fromBar = view.diagram().node(id).orElseThrow().color();
    assertAll(
        () -> assertTrue(disabledFirst),
        () -> assertFalse(recent.isDisable()),
        () -> assertEquals(List.of("#336699"), recent.getItems().stream().map(MenuItem::getText).toList()),
        () -> assertEquals(List.of(Rgb.parse("#336699")), view.recentColors()),
        () -> assertEquals(Rgb.parse("#336699"), fromMenu),
        () -> assertEquals(Rgb.parse("#336699"), fromBar),
        () -> assertEquals("Apply the colour #336699",
                           ((Button) bar.getChildren().getFirst()).getTooltip().getText()),
        () -> assertEquals(tools.getSpacing(), bar.getSpacing()),
        () -> assertEquals(before.getLayoutBounds().getHeight(),
                           bar.getChildren().getFirst().getLayoutBounds().getHeight()));
  }

  /**
   * Picks a colour in the picker of the colour chooser.
   *
   * @param alert the colour chooser.
   * @param hex the colour, in hexadecimal.
   */
  private static void pickColor(final Alert alert, final String hex) {
    ((ColorPicker) alert.getDialogPane().getContent().lookup(".color-picker")).setValue(Color.web(hex));
  }

  /**
   * As in Slyum 5.x, the View menu shows or hides the dots of the grid (a setting of the application) and the Diagram
   * menu changes the spacing of the grid of the current diagram, which its menu shows.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The View menu hides the grid, the Diagram menu changes its spacing")
  void testGrid(final FxRobot robot) {
    window(robot, AppContext.OsKind.LINUX);
    final DiagramView view = view(robot);
    final javafx.scene.control.RadioMenuItem standard = (javafx.scene.control.RadioMenuItem) UiSupport.menuItem(
        robot, "menu.diagram.grid." + Diagram.DEFAULT_GRID);
    final boolean selectedFirst = standard.isSelected();
    final CheckMenuItem shown = (CheckMenuItem) UiSupport.menuItem(robot, "menu.view.grid");
    robot.interact(() -> shown.setSelected(false));
    final javafx.scene.control.RadioMenuItem none = (javafx.scene.control.RadioMenuItem) UiSupport.menuItem(
        robot, "menu.diagram.grid.0");
    robot.interact(none::fire);
    assertAll(
        () -> assertTrue(selectedFirst),
        () -> assertEquals("No grid", none.getText()),
        () -> assertEquals("10 px", standard.getText()),
        () -> assertFalse(view(robot).isGridVisible()),
        () -> assertFalse(new SettingsStore(folder.resolve("settings")).load().grid()),
        () -> assertEquals(0, view.diagram().getGridSize()),
        () -> assertTrue(none.isSelected()),
        () -> assertFalse(standard.isSelected()));
  }

  /**
   * The menus and the tool bar show the icons of Slyum 5.x; the buttons of the tool bar undo, redo, delete and colour.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("DESIGN.md §8: the menus and the tool bar show the icons of Slyum; the tool bar undoes and deletes")
  void testToolBar(final FxRobot robot) {
    window(robot, AppContext.OsKind.LINUX);
    final Button undo = toolBarButton(robot, "menu.edit.undo");
    final Button redo = toolBarButton(robot, "menu.edit.redo");
    final boolean disabled = undo.isDisable() && redo.isDisable();
    createClass(robot);
    robot.interact(undo::fire);
    final int undone = view(robot).figures().entities().size();
    robot.interact(redo::fire);
    final DiagramView view = view(robot);
    click(robot, view, INSIDE, INSIDE);
    natives.answer(false);
    robot.interact(toolBarButton(robot, "menu.edit.color")::fire);
    robot.interact(toolBarButton(robot, "menu.edit.delete")::fire);
    final ToggleButton note = robot.lookup((javafx.scene.Node node) -> "tool.note".equals(node.getId()))
                                   .queryAs(ToggleButton.class);
    assertAll(
        () -> assertTrue(disabled),
        () -> assertEquals(0, undone),
        () -> assertEquals(0, view.figures().entities().size()),
        () -> assertEquals(1, natives.questions().size()),
        () -> assertNotNull(UiSupport.menuItem(robot, "menu.file.open").getGraphic()),
        () -> assertNotNull(UiSupport.menuItem(robot, "menu.file.export").getGraphic()),
        () -> assertNotNull(note.getGraphic()),
        () -> assertEquals(ContentDisplay.GRAPHIC_ONLY, note.getContentDisplay()),
        () -> assertEquals("Delete", toolBarButton(robot, "menu.edit.delete").getAccessibleText()));
  }

  /**
   * The tooltip of a button of the tool bar appears after half a second, as on Windows and GTK, not after the second of
   * JavaFX.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("DESIGN.md §8: the tooltip of a button of the tool bar appears after half a second")
  void testTooltipDelay(final FxRobot robot) {
    window(robot, AppContext.OsKind.LINUX);
    final Button delete = toolBarButton(robot, "menu.edit.delete");
    robot.moveTo(delete);
    WaitForAsyncUtils.waitForFxEvents();
    assertEquals(javafx.util.Duration.millis(TOOLTIP_DELAY), delete.getTooltip().getShowDelay());
  }

  /**
   * The window shows the icon of Slyum in every size, which the systems that do not take the icon of the application
   * (Linux) show in its title bar and the task bar, and that its dialogs inherit.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("The window shows the icon of Slyum, also under Linux")
  void testWindowIcon(final FxRobot robot) {
    window(robot, AppContext.OsKind.LINUX);
    assertAll(
        () -> assertEquals(ch.heig.sipa.slyum.app.icons.Icons.window(), stage.getIcons()),
        () -> assertFalse(stage.getIcons().isEmpty()));
  }

  /**
   * Returns the toggle button of the tool bar that shows or hides a side panel.
   *
   * @param robot the TestFX robot.
   * @param key the key of the text of its command.
   *
   * @return the button.
   */
  private static ToggleButton panelButton(final FxRobot robot, final String key) {
    return robot.lookup((javafx.scene.Node node) -> ("toolbar." + key).equals(node.getId()))
                .queryAs(ToggleButton.class);
  }

  /**
   * Returns a button of the tool bar.
   *
   * @param robot the TestFX robot.
   * @param key the key of the text of its command.
   *
   * @return the button.
   */
  private static Button toolBarButton(final FxRobot robot, final String key) {
    return robot.lookup((javafx.scene.Node node) -> ("toolbar." + key).equals(node.getId())).queryAs(Button.class);
  }

  /**
   * Saves a project in the folder of the test and shows it in the main window of Linux.
   *
   * @param robot the TestFX robot.
   * @param project the project.
   * @param name the name of its file.
   *
   * @return the window.
   *
   * @throws Exception if the project is not saved or opened in time.
   */
  private MainWindow opened(final FxRobot robot, final Project project, final String name) throws Exception {
    final Path file = folder.resolve(name);
    ProjectFormat.save(project, file);
    final MainWindow window = UiSupport.window(robot, stage, UiSupport.context(folder, natives,
                                                                               AppContext.OsKind.LINUX,
                                                                               FakeUpdater.NONE), file);
    UiSupport.await(() -> !classifiers(robot).isEmpty());
    return window;
  }

  /**
   * Returns a project of one diagram showing classifiers in a row, linked by the relations given.
   *
   * @param entities the classifiers, of a new model.
   * @param relationships the relations between them, of the same model.
   *
   * @return the project.
   */
  private static Project project(final List<Classifier> entities, final List<Relationship> relationships) {
    final Project project = new Project("Shapes");
    final Diagram diagram = project.addDiagram(new Diagram("Main"));
    double x = X;
    for (final Classifier classifier : entities) {
      project.getModel().add(classifier);
      diagram.putNode(classifier.getId(), new NodeLayout(new Rectangle(x, X, X, X), Rgb.WHITE,
                                                         ClassifierDisplay.DEFAULT));
      x += 2 * X;
    }
    for (final Relationship relationship : relationships) {
      project.getModel().add(relationship);
      diagram.putEdge(relationship.getId(), EdgeLayout.of(Rgb.BLACK));
    }
    return project;
  }

  /**
   * The manual opens in the language of the interface; the notes of a release are those of its version on GitHub,
   * those of a development version the history of the changes.
   *
   * @param robot the TestFX robot.
   */
  @Test
  @DisplayName("Help: the manual in the language of the interface, the notes of the version installed")
  void testGuideAndNotes(final FxRobot robot) {
    window(robot, AppContext.OsKind.LINUX);
    UiSupport.menu(robot, "menu.help.guide");
    UiSupport.menu(robot, "menu.help.whatsNew");
    UiSupport.window(robot, stage, UiSupport.context(folder, natives, AppContext.OsKind.MAC, new FakeUpdater(
        Version.parse("6.0.0-SNAPSHOT"), null, null, null)), null);
    UiSupport.menu(robot, "menu.help.whatsNew");
    assertEquals(List.of("https://github.com/HEIG-GAPS/slyum/blob/master/guides/en/README.md",
                         "https://github.com/HEIG-GAPS/slyum/releases/tag/slyum-1.0.0",
                         "https://github.com/HEIG-GAPS/slyum/blob/master/changelog.md"), natives.opened());
  }

  /**
   * The folder of a saved project is shown by the file manager; a project never saved has none, which a notice says.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the project is not saved in time.
   */
  @Test
  @DisplayName("Show in the file manager: the folder of the project, once saved")
  void testShowFolder(final FxRobot robot) throws Exception {
    window(robot, AppContext.OsKind.LINUX);
    UiSupport.menu(robot, "menu.file.reveal.LINUX");
    final String unsaved = UiSupport.text(robot, "status");
    natives.choose(folder.resolve("Shown.slyum").toFile());
    UiSupport.menu(robot, "menu.file.save");
    UiSupport.await(() -> "Shown.slyum – Slyum 6".equals(stage.getTitle()));
    UiSupport.menu(robot, "menu.file.reveal.LINUX");
    assertAll(
        () -> assertEquals("Save the project first: it has no folder yet.", unsaved),
        () -> assertEquals(List.of(folder.toUri().toString()), natives.opened()));
  }

  /**
   * A file changed by another program is opened again on request, with a warning when the changes of the window
   * would be lost; an unchanged or deleted file asks nothing, nor a file only touched by another program, its content
   * being the one opened or saved by the window (alpha 2 feedback: a question after Alt+Tab).
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the project is not opened in time.
   */
  @Test
  @DisplayName("A file changed by another program is opened again on request, as Slyum 5; a file only touched is not")
  void testExternalChange(final FxRobot robot) throws Exception {
    final UmlModel model = new UmlModel();
    final Project first = project(List.of(new UmlClass(model.nextId(), "A")), List.of());
    final MainWindow window = opened(robot, first, "Changed.slyum");
    final Path file = folder.resolve("Changed.slyum");
    checkFile(robot, window);
    touch(file);
    checkFile(robot, window);
    final int unchanged = natives.questions().size();
    final UmlModel other = new UmlModel();
    ProjectFormat.save(project(List.of(new UmlClass(other.nextId(), "A"), new UmlClass(other.nextId(), "B")),
                               List.of()), file);
    touch(file);
    natives.answer(true);
    checkFile(robot, window);
    UiSupport.await(() -> classifiers(robot).size() == 2);
    touch(file);
    checkFile(robot, window);
    final int reopened = natives.questions().size();
    createClass(robot);
    UiSupport.menu(robot, "menu.file.save");
    UiSupport.await(() -> !stage.getTitle().startsWith("*"));
    touch(file);
    checkFile(robot, window);
    final int saved = natives.questions().size();
    createClass(robot);
    ProjectFormat.save(first, file);
    touch(file);
    natives.answer(false);
    checkFile(robot, window);
    checkFile(robot, window);
    Files.delete(file);
    checkFile(robot, window);
    assertAll(
        () -> assertEquals(0, unchanged),
        () -> assertEquals(1, reopened),
        () -> assertEquals(1, saved),
        () -> assertEquals(List.of("Open “Changed.slyum” again?", "Open “Changed.slyum” again and lose your changes?"),
                           natives.questions().stream().map(Alert::getHeaderText).toList()),
        () -> assertEquals(List.of("A", "B", "Class", "Class"), classifiers(robot)));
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

  /**
   * Changes the time of the last change of a file, as a program that touches it, without changing its content.
   *
   * @param file the file.
   *
   * @throws IOException if the time cannot be changed.
   */
  private static void touch(final Path file) throws IOException {
    Files.setLastModifiedTime(file, FileTime.fromMillis(Files.getLastModifiedTime(file).toMillis() + LATER));
  }

  /**
   * A change refused by the model is explained by a message, or by a notice when the settings ask for none; a new
   * project shows its members as the settings ask.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the project is not opened in time.
   */
  @Test
  @DisplayName("A refusal is explained by a message or a notice; a new project takes the display of the settings")
  void testRefusal(final FxRobot robot) throws Exception {
    final UmlModel model = new UmlModel();
    final UmlClass c = new UmlClass(model.nextId(), "C");
    final Interface i = new Interface(model.nextId(), "I");
    final InterfaceRealization realization = new InterfaceRealization(model.nextId(), c, i);
    final Drawing quiet = new Drawing(
        Rgb.WHITE, Rgb.WHITE, null, Drawing.MAX_OPACITY, Drawing.FONT_SIZE, Drawing.Jumps.NONE,
        1, true, false, new ClassDisplay(ViewEntity.NOTHING, ParametersView.NAME, false, false));
    final Project project = project(List.of(c, i), List.of(realization));
    opened(robot, project, "Refused.slyum");
    robot.interact(() -> view(robot).selection().setAll(Selected.element(realization.getId())));
    UiSupport.menu(robot, "menu.diagram.reverse");
    final List<String> messages = natives.notices().stream().map(Alert::getContentText).toList();
    new SettingsStore(folder.resolve("settings")).save(Settings.DEFAULT.withDrawing(quiet));
    opened(robot, project, "Again.slyum");
    robot.interact(() -> view(robot).selection().setAll(Selected.element(realization.getId())));
    UiSupport.menu(robot, "menu.diagram.reverse");
    final String notice = UiSupport.text(robot, "status");
    UiSupport.menu(robot, "menu.file.new");
    natives.choose(folder.resolve("New.slyum").toFile());
    UiSupport.menu(robot, "menu.file.save");
    UiSupport.await(() -> Files.isRegularFile(folder.resolve("New.slyum")));
    assertAll(
        () -> assertTrue(messages.getFirst().startsWith("An interface is realized by a class only")),
        () -> assertEquals(messages.size(), natives.notices().size()),
        () -> assertTrue(notice.startsWith("Not created: An interface is realized by a class only")),
        () -> assertEquals(quiet.display(), ProjectFormat.open(folder.resolve("New.slyum")).getDisplay()));
  }

  /**
   * The overrides of a generalization are chosen in a list of check boxes; a cancelled choice changes nothing; a
   * parent without operation is said to have nothing to redefine.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the project is not opened in time.
   */
  @Test
  @DisplayName("Overrides: the operations of the parent are chosen in check boxes and added to the child")
  void testOverrides(final FxRobot robot) throws Exception {
    final UmlModel model = new UmlModel();
    final UmlClass a = new UmlClass(model.nextId(), "A");
    a.setAbstract(true);
    final Operation area = new Operation("area", Type.VOID, Visibility.PUBLIC);
    area.setAbstract(true);
    a.addOperation(area);
    a.addOperation(new Operation("move", Type.VOID, Visibility.PUBLIC));
    final UmlClass b = new UmlClass(model.nextId(), "B");
    final UmlClass e = new UmlClass(model.nextId(), "E");
    final Generalization generalization = new Generalization(model.nextId(), b, a);
    final Generalization empty = new Generalization(model.nextId(), a, e);
    opened(robot, project(List.of(a, b, e), List.of(generalization, empty)), "Overrides.slyum");
    final DiagramView view = view(robot);
    final List<String> boxes = new ArrayList<>();
    robot.interact(() -> view.selection().setAll(Selected.element(generalization.getId())));
    natives.answer(false);
    UiSupport.menu(robot, "menu.diagram.overrides");
    natives.answer(alert -> {
      final VBox content = (VBox) ((javafx.scene.control.ScrollPane) alert.getDialogPane().getContent()).getContent();
      content.getChildren().stream().map(CheckBox.class::cast).forEach(box -> {
        boxes.add(box.getText());
        box.setSelected(true);
      });
    }, true);
    UiSupport.menu(robot, "menu.diagram.overrides");
    robot.interact(() -> view.selection().setAll(Selected.element(empty.getId())));
    UiSupport.menu(robot, "menu.diagram.overrides");
    UiSupport.menu(robot, "menu.file.save");
    UiSupport.await(() -> "“Overrides.slyum” saved.".equals(UiSupport.text(robot, "status")));
    final Element child = ProjectFormat.open(folder.resolve("Overrides.slyum")).getModel().find(b.getId())
                                          .orElseThrow();
    assertAll(
        () -> assertEquals(List.of("+ area () — A, abstract: to implement", "+ move () — A"), boxes),
        () -> assertEquals(List.of("area", "move"),
                           ((UmlClass) child).getOperations().stream().map(Operation::getName).toList()),
        () -> assertEquals(List.of("Nothing to redefine"), natives.headers()));
  }

  /**
   * The Diagram and View menus arrange the selection and zoom on it.
   *
   * @param robot the TestFX robot.
   *
   * @throws Exception if the project is not opened in time.
   */
  @Test
  @DisplayName("Menus: the selection is aligned, brought to the front and zoomed from the menus")
  void testArrangeMenus(final FxRobot robot) throws Exception {
    final UmlModel model = new UmlModel();
    final UmlClass a = new UmlClass(model.nextId(), "A");
    final UmlClass b = new UmlClass(model.nextId(), "B");
    opened(robot, project(List.of(a, b), List.of()), "Arranged.slyum");
    final DiagramView view = view(robot);
    robot.interact(() -> {
      view.diagram().putNode(b.getId(), view.diagram().node(b.getId()).orElseThrow().withBounds(
          new Rectangle(X + X + X, 2 * X, X, X)));
      view.refresh();
      view.selection().setAll(Selected.element(a.getId()), Selected.element(b.getId()));
    });
    UiSupport.menu(robot, "menu.align.TOP");
    UiSupport.menu(robot, "menu.order.BACK");
    UiSupport.menu(robot, "menu.view.zoomSelection");
    assertAll(
        () -> assertEquals(X, view.diagram().node(b.getId()).orElseThrow().bounds().y()),
        () -> assertEquals(1, view.zoomProperty().get()));
  }

  /**
   * Finds a control of the settings by its identifier, in the pages of their tabs.
   *
   * @param tabs the tabs of the settings.
   * @param id the identifier of the control.
   *
   * @return the control.
   */
  private static Node field(final TabPane tabs, final String id) {
    return tabs.getTabs().stream().map(tab -> tab.getContent().lookup("#" + id)).filter(Objects::nonNull)
               .findFirst().orElseThrow();
  }

}
