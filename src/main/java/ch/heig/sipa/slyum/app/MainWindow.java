package ch.heig.sipa.slyum.app;

import ch.heig.sipa.slyum.app.diagram.Align;
import ch.heig.sipa.slyum.app.diagram.DiagramSearch;
import ch.heig.sipa.slyum.app.diagram.DiagramClipboard;
import ch.heig.sipa.slyum.app.diagram.DiagramView;
import ch.heig.sipa.slyum.app.diagram.FxTextMeasurer;
import ch.heig.sipa.slyum.app.diagram.Overrides;
import ch.heig.sipa.slyum.app.diagram.SelectionActions;
import ch.heig.sipa.slyum.app.diagram.Selected;
import ch.heig.sipa.slyum.app.diagram.Tool;
import ch.heig.sipa.slyum.app.diagram.ViewPreferences;
import ch.heig.sipa.slyum.app.icons.Icons;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.Note;
import ch.heig.sipa.slyum.model.project.DiagramType;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.project.ZOrder;
import ch.heig.sipa.slyum.model.uml.Operation;
import ch.heig.sipa.slyum.model.uml.ModelException;
import ch.heig.sipa.slyum.model.uml.Element;
import ch.heig.sipa.slyum.persistence.ProjectFormat;
import ch.heig.sipa.slyum.persistence.Drawing;
import ch.heig.sipa.slyum.persistence.Settings;
import ch.heig.sipa.slyum.persistence.SettingsStore;
import ch.heig.sipa.slyum.persistence.legacy.LegacyConversion;
import ch.heig.sipa.slyum.persistence.legacy.Notice;
import ch.heig.sipa.slyum.persistence.legacy.SlyImporter;
import ch.heig.sipa.slyum.render.export.DiagramExport;
import ch.heig.sipa.slyum.render.export.ExportName;
import ch.heig.sipa.slyum.render.uml.DiagramStyle;
import ch.heig.sipa.slyum.update.Version;
import javafx.application.HostServices;
import javafx.beans.property.BooleanProperty;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.ToolBar;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The main window of Slyum (DESIGN.md §6): menus at the place of each system, the tools, the tree of the project, the
 * diagrams in tabs, the properties panel and the status bar; one window per project.
 *
 * <p><b>Projects</b>: a new project has one empty diagram; a project file opens in the background
 * ({@link Worker}); a file of Slyum 5.x is converted after a warning that the converted project no longer opens in
 * Slyum 5.x, and a copy of the original is made first (AGENTS.md §1); a project not saved is saved through "Save as".
 * Closing a modified project asks first (DESIGN.md §2.3).</p>
 *
 * <p><b>History</b>: every action of the views ends with {@link Session#recordAction(String)}; undo and redo replace
 * the project, and the views show the new one.</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
@SuppressWarnings({"java:S1820", "java:S6539"})
final class MainWindow {

  /** The smallest width of the window (DESIGN.md §2.1). */
  private static final double MIN_WIDTH = 960;
  /** The smallest height of the window. */
  private static final double MIN_HEIGHT = 600;
  /** The width of the window at the first start. */
  private static final double DEFAULT_WIDTH = 1280;
  /** The height of the window at the first start. */
  private static final double DEFAULT_HEIGHT = 800;
  /** The time a notice stays in the status bar, in milliseconds (DESIGN.md §7). */
  private static final long NOTICE_MILLIS = 6000;
  /** The scale of the image exports (PNG, JPEG): twice the size of the screen. */
  private static final double IMAGE_SCALE = 2;
  /** The resolution of the image exports (PNG, JPEG). */
  private static final double IMAGE_DPI = 144;
  /** The percentage of a zoom of 1. */
  private static final double PERCENT = 100;
  /** The width of the field of the search, in characters. */
  private static final int SEARCH_COLUMNS = 16;
  /** The key of the text of undo, alone or followed by the action undone. */
  private static final String UNDO = "menu.edit.undo";
  /** The key of the text of redo, alone or followed by the action redone. */
  private static final String REDO = "menu.edit.redo";
  /** The key of the name of a new diagram. */
  private static final String DEFAULT_DIAGRAM = "default.diagram";
  /** The style class of a secondary text. */
  private static final String CAPTION = "caption";

  /**
   * A button of the tool bar showing the icon of a command, drawn again when the appearance changes.
   *
   * @param button the button.
   * @param key the key of the text of the command, which has an icon.
   */
  private record IconButton(ButtonBase button, String key) {
  }

  /**
   * A project read from its file, with its format version and the corrections of its conversion, and the content of
   * the file, kept to tell a real change of the file by another program from a mere change of its time.
   *
   * @param loaded the project, its format version and the corrections of its conversion.
   * @param content the bytes of the file, read-only.
   */
  private record Opened(ProjectFormat.Loaded loaded, ByteBuffer content) {
  }

  /** The window. */
  private final Stage stage;
  /** The texts. */
  private final Messages messages;
  /** The environment. */
  private final AppContext context;
  /** The services of the host (browser). */
  private final HostServices host;
  /** The dialogs. */
  private final Dialogs dialogs;
  /** The errors of the actions of the user, explained by the dialogs. */
  private final ActionErrors errors;
  /** The background queue of the operations on the files. */
  private final Worker worker;
  /** The store of the settings. */
  private final SettingsStore settingsStore;
  /** The measure of the texts of the diagrams. */
  private final FxTextMeasurer measurer = new FxTextMeasurer();
  /** The tabs of the diagrams. */
  private final TabPane tabs = new TabPane();
  /** The tree of the project. */
  private final ProjectTree tree;
  /** The commands on the diagrams: new, rename, duplicate, delete (issue 126 of GitLab). */
  private final DiagramCommands diagramCommands;
  /** The item of the Diagram menu that renames the diagram shown, named after it. */
  private final MenuItem renameDiagramItem;
  /** The item of the Diagram menu that deletes the diagram shown, named after it. */
  private final MenuItem deleteDiagramItem;
  /** The properties panel. */
  private final PropertiesPanel properties;
  /** The message of the status bar. */
  private final Label status = new Label();
  /** The zoom of the status bar. */
  private final Label zoomLabel = new Label();
  /** The group of the toggle buttons of the tools. */
  private final ToggleGroup tools = new ToggleGroup();
  /** The menu of the recent projects. */
  private final Menu recentMenu;
  /** The part of a diagram copied last, pasted into the diagrams of the project. */
  private final DiagramClipboard clipboard = new DiagramClipboard();
  /** The colours offered again: their menu and their buttons. */
  private final UsedColors usedColors;
  /** The sizes of the grid offered by the menu, as the slider of Slyum 5.x; 0 for no grid. */
  private static final int[] GRID_SIZES = {0, 10, 15, 20, 25, 30, 35, 40, 45, 50};
  /** The group of the sizes of the grid of the current diagram. */
  private final ToggleGroup gridSizes = new ToggleGroup();
  /** The field of the search in the diagram (DESIGN.md §6). */
  private final TextField searchField = new TextField();
  /** The item of the menu undo. */
  private final MenuItem undoItem;
  /** The item of the menu redo. */
  private final MenuItem redoItem;
  /** The side panels around the diagrams: tree and properties; built with the window. */
  private SidePanels panels;
  /** The settings. */
  private Settings settings;
  /** The theme of the window. */
  private Theme theme;
  /** The veil of the area of the diagrams while a project is opened or converted. */
  private final LoadingOverlay loading = new LoadingOverlay();
  /** The buttons of the tool bar showing the icon of a command. */
  private final List<IconButton> iconButtons = new ArrayList<>();
  /** The project open. */
  private Session session;
  /** The file of the project as the window last read or wrote it. */
  private final KnownFile known = new KnownFile();
  /** The main windows of the application, this one included once started, in their order of start; shared. */
  private final List<MainWindow> windows;

  /**
   * Creates the main window.
   *
   * @param stage the stage of the window.
   * @param messages the texts.
   * @param context the environment.
   * @param host the services of the host.
   */
  MainWindow(final Stage stage, final Messages messages, final AppContext context, final HostServices host) {
    this(stage, messages, context, host, new ArrayList<>());
  }

  /**
   * Creates a main window of a group of windows of the application.
   *
   * @param stage the stage of the window.
   * @param messages the texts.
   * @param context the environment.
   * @param host the services of the host.
   * @param windows the windows of the application, to which this one is added when it starts.
   */
  private MainWindow(final Stage stage, final Messages messages, final AppContext context, final HostServices host,
                     final List<MainWindow> windows) {
    this.windows = windows;
    this.stage = stage;
    this.messages = messages;
    this.context = context;
    this.host = host;
    this.dialogs = new Dialogs(() -> stage, messages, context.natives());
    this.errors = new ActionErrors(dialogs);
    this.worker = new Worker(errors::explain);
    this.settingsStore = new SettingsStore(context.folders().settings());
    this.settings = settingsStore.load();
    this.diagramCommands = new DiagramCommands(messages, dialogs, () -> session.project(), this::view,
                                               this::recordAction, this::openDiagram, this::showProject);
    this.renameDiagramItem = item("menu.diagram.rename", null, diagramCommands::renameShown);
    this.deleteDiagramItem = item("menu.diagram.delete", null, diagramCommands::deleteShown);
    this.tree = new ProjectTree(messages, this::openDiagram, diagramCommands, this::reveal, this::addToDiagram,
                                this::deleteElement);
    this.properties = new PropertiesPanel(messages, this::recordAction);
    this.recentMenu = new Menu(messages.get("menu.file.recent"));
    this.undoItem = item(UNDO, "Shortcut+Z", () -> session.undo());
    this.redoItem = item(REDO, "Shortcut+Shift+Z", () -> session.redo());
    recentMenu.setId("menu.file.recent");
    this.usedColors = new UsedColors(messages, menu("menu.edit.recentColors"),
                                     color -> act(actions -> actions.applyColor(color)));
    tabs.setId("diagrams");
    diagramCommands.watch(tabs);
    tree.setId("tree");
    properties.setId("properties");
  }

  // *******************************************************************************************************************
  // Start and stop
  // *******************************************************************************************************************

  /**
   * Adds the window to the windows of the application, builds and shows it, with a file to open or an empty project,
   * then looks for an update.
   *
   * @param file the file to open, or {@code null} for an empty project.
   */
  void start(final Path file) {
    windows.add(this);
    final BorderPane root = new BorderPane();
    final VBox diagrams = new VBox(tabs);
    VBox.setVgrow(tabs, Priority.ALWAYS);
    panels = new SidePanels(tree, loading.over(diagrams), properties, settings.panels());
    final MenuBar menus = menus();
    menus.setUseSystemMenuBar(context.system() == AppContext.OsKind.MAC);
    root.setTop(new VBox(menus, toolBar()));
    root.setCenter(panels.node());
    root.setBottom(statusBar());
    final Scene scene = new Scene(root);
    nativeKeys(scene);
    theme = new Theme(scene);
    theme.setOnChange(this::refreshToolBarIcons);
    theme.setMode(settings.theme());
    scene.setOnDragOver(event -> {
      if (event.getDragboard().hasFiles()) {
        event.acceptTransferModes(TransferMode.COPY);
      }
    });
    scene.setOnDragDropped(event -> {
      event.getDragboard().getFiles().stream().findFirst().ifPresent(dropped -> open(dropped.toPath()));
      event.setDropCompleted(true);
    });
    stage.setScene(scene);
    stage.getIcons().setAll(Icons.window());
    stage.setMinWidth(MIN_WIDTH);
    stage.setMinHeight(MIN_HEIGHT);
    placeWindow();
    stage.setOnCloseRequest(event -> {
      event.consume();
      closeWindow();
    });
    tabs.getSelectionModel().selectedItemProperty().addListener((observable, before, after) -> selectionChanged());
    stage.focusedProperty().addListener((observable, before, focused) -> focusChanged(focused));
    setSession(new Session(emptyProject(), null, null));
    stage.show();
    if (file != null) {
      open(file);
    }
    if (settings.checkUpdates()) {
      new UpdateController(this, context.updater()).check();
    }
  }

  /**
   * Adds the second shortcuts of the system that a menu item cannot show (DESIGN.md §2.2): Ctrl+Y redoes on Windows,
   * ⌦ deletes on macOS (⌫ being the shortcut of the menu), Ctrl+G and Ctrl+Shift+G find the next and the previous
   * result elsewhere (F3 and Shift+F3 being those of the menu, DESIGN.md §10). A shortcut of the scene acts only when
   * the focused control has not used the key, so that a text field keeps them.
   *
   * @param scene the scene of the window.
   */
  private void nativeKeys(final Scene scene) {
    if (context.system() == AppContext.OsKind.WINDOWS) {
      scene.getAccelerators().put(KeyCombination.valueOf("Shortcut+Y"), () -> {
        if (!redoItem.isDisable()) {
          session.redo();
        }
      });
    }
    if (context.system() == AppContext.OsKind.MAC) {
      scene.getAccelerators().put(KeyCombination.valueOf("Delete"), () -> errors.run(this::deleteSelection));
    } else {
      scene.getAccelerators().put(KeyCombination.valueOf("Shortcut+G"), () -> search(1));
      scene.getAccelerators().put(KeyCombination.valueOf("Shortcut+Shift+G"), () -> search(-1));
    }
  }

  /**
   * Places the window as it was left, on a screen that still exists, or centred at its default size.
   */
  private void placeWindow() {
    final Rectangle saved = settings.window();
    final boolean visible = saved != null && !Screen.getScreensForRectangle(
        new Rectangle2D(saved.x(), saved.y(), Math.max(1, saved.width()), Math.max(1, saved.height()))).isEmpty();
    if (visible) {
      stage.setX(saved.x());
      stage.setY(saved.y());
      stage.setWidth(saved.width());
      stage.setHeight(saved.height());
    } else {
      stage.setWidth(DEFAULT_WIDTH);
      stage.setHeight(DEFAULT_HEIGHT);
      stage.centerOnScreen();
    }
    stage.setMaximized(settings.maximized());
  }

  /**
   * Lets the pending operations on the files of every window of the application finish, and stops their background
   * threads, so that the application can exit.
   *
   * @throws InterruptedException if the wait is interrupted.
   */
  void shutdown() throws InterruptedException {
    for (final MainWindow window : List.copyOf(windows)) {
      window.worker.finish(Worker.CLOSE_TIMEOUT);
    }
  }

  /**
   * Saves the settings and the state of the window, without blocking on a failure.
   */
  private void saveSettings() {
    settings = settings.withWindow(new Rectangle(stage.getX(), stage.getY(), Math.max(0, stage.getWidth()),
                                                 Math.max(0, stage.getHeight())), stage.isMaximized(),
                                   panels.panels());
    final Settings toSave = settings;
    worker.submit(() -> {
      settingsStore.save(toSave);
      return null;
    }, ignored -> { });
  }

  // *******************************************************************************************************************
  // Accessors for the controllers
  // *******************************************************************************************************************

  /**
   * Returns the dialogs of the window.
   *
   * @return the dialogs.
   */
  Dialogs dialogs() {
    return dialogs;
  }

  /**
   * Returns the texts.
   *
   * @return the texts.
   */
  Messages messages() {
    return messages;
  }

  /**
   * Returns the number of operations on the files of the window in progress or waiting (open, save, export, check of
   * the file), so that one can wait for them.
   *
   * @return the number, changed on the JavaFX Application Thread.
   */
  javafx.beans.property.ReadOnlyIntegerProperty pendingFiles() {
    return worker.pending();
  }

  /**
   * Opens the installer of an update once the project of every open window is saved or abandoned, then closes every
   * window, so that the application quits and the installer can replace it. If the user cancels the closing of a
   * window, nothing is installed and every window stays open.
   *
   * @param installer the installer, checked.
   */
  void install(final Path installer) {
    final List<MainWindow> open = Stream.concat(Stream.of(this),
                                                windows.stream().filter(window -> window != this
                                                                                  && window.stage.isShowing()))
                                        .toList();
    whenAllClosable(open, () -> {
      browse(installer.toUri().toString());
      for (final MainWindow window : open) {
        window.saveSettings();
        window.stage.close();
      }
    });
  }

  /**
   * Asks each window in turn to save or abandon its project, then runs an action; a cancellation stops there.
   *
   * @param pending the windows still to ask.
   * @param proceed the action, once every window can be closed.
   */
  private static void whenAllClosable(final List<MainWindow> pending, final Runnable proceed) {
    if (pending.isEmpty()) {
      proceed.run();
      return;
    }
    pending.getFirst().whenClosable(() -> whenAllClosable(pending.subList(1, pending.size()), proceed));
  }

  /**
   * Opens a web page or a file with the application of the system, on an explicit action of the user.
   *
   * @param uri the address.
   */
  private void browse(final String uri) {
    context.natives().opener().accept(host, uri);
  }

  // *******************************************************************************************************************
  // Menus and tools
  // *******************************************************************************************************************

  /**
   * Builds the menus, at the place of each system (DESIGN.md §2.1, §14).
   *
   * @return the menu bar.
   */
  private MenuBar menus() {
    final boolean mac = context.system() == AppContext.OsKind.MAC;
    final List<Menu> all = new ArrayList<>(List.of(fileMenu(mac), editMenu(mac), viewMenu(mac), diagramMenu()));
    if (context.system() == AppContext.OsKind.WINDOWS) {
      all.add(menu("menu.tools", item("menu.settings.windows", null, this::showSettings)));
    }
    all.add(menu("menu.help",
        item("menu.help.guide", mac ? null : "F1", () -> browse(messages.get("url.guide"))),
        item("menu.help.whatsNew", null, () -> browse(releaseNotes())),
        new SeparatorMenuItem(),
        item("menu.help.update", null, () -> new UpdateController(this, context.updater()).checkNow()),
        item("menu.help.projectPage", null, () -> browse(messages.get("url.project"))),
        item("menu.help.issues", null, () -> browse(messages.get("url.issues"))),
        new SeparatorMenuItem(),
        item("menu.help.about", null, this::showAbout)));
    return new MenuBar(all.toArray(Menu[]::new));
  }

  /**
   * Builds the menu File; it ends with the settings on macOS, with exit (Windows) or quit (Linux) elsewhere.
   *
   * @param mac {@code true} on macOS.
   *
   * @return the menu.
   */
  private Menu fileMenu(final boolean mac) {
    final Menu file = menu("menu.file",
        item("menu.file.new", "Shortcut+N", this::newProject),
        item("menu.file.newWindow", "Shortcut+Shift+N", this::newWindow),
        item("menu.file.open", "Shortcut+O", this::chooseAndOpen),
        recentMenu,
        new SeparatorMenuItem(),
        item("menu.file.save", "Shortcut+S", this::save),
        item("menu.file.saveAs", "Shortcut+Shift+S", this::saveAs),
        item("menu.file.reveal." + context.system().name(), null, this::revealFile),
        new SeparatorMenuItem(),
        menu("menu.file.export",
             item("menu.file.export.png", null, () -> exportImage(false)),
             item("menu.file.export.jpg", null, () -> exportImage(true)),
             item("menu.file.export.svg", null, () -> exportVector(DiagramExport.Format.SVG)),
             item("menu.file.export.eps", null, () -> exportVector(DiagramExport.Format.EPS)),
             item("menu.file.export.pdf", null, () -> exportVector(DiagramExport.Format.PDF))),
        new SeparatorMenuItem(),
        item("menu.file.pageSetup", null, this::pageSetup),
        item("menu.file.print", "Shortcut+P", this::print),
        new SeparatorMenuItem(),
        item("menu.file.convertFolder", null, this::convertFolder),
        new SeparatorMenuItem(),
        item("menu.file.close", "Shortcut+W", this::closeWindow));
    file.getItems().add(new SeparatorMenuItem());
    if (mac) {
      file.getItems().add(item("menu.settings.mac", "Shortcut+,", this::showSettings));
      return file;
    }
    final boolean onWindows = context.system() == AppContext.OsKind.WINDOWS;
    final String quitKey = onWindows ? "menu.file.exit" : "menu.file.quit";
    final String quitShortcut = onWindows ? null : "Shortcut+Q";
    file.getItems().add(item(quitKey, quitShortcut, this::closeWindow));
    return file;
  }

  /**
   * Builds the menu Edit; on Linux, it ends with the settings.
   *
   * @param mac {@code true} on macOS, whose shortcuts of deletion and of search differ.
   *
   * @return the menu.
   */
  private Menu editMenu(final boolean mac) {
    final String deleteShortcut = mac ? "Backspace" : "Delete";
    final String nextShortcut = mac ? "Shortcut+G" : "F3";
    final String previousShortcut = mac ? "Shortcut+Shift+G" : "Shift+F3";
    final Menu edit = menu("menu.edit", undoItem, redoItem, new SeparatorMenuItem(),
                           item("menu.edit.selectAll", "Shortcut+A", () -> view().ifPresent(DiagramView::selectAll)),
                           item("menu.edit.selectNone", "Shortcut+Shift+A",
                                () -> view().ifPresent(view -> view.selection().clear())),
                           new SeparatorMenuItem(),
                           item("menu.edit.copy", "Shortcut+C",
                                () -> CopyPaste.copy(stage.getScene().getFocusOwner(), view().orElse(null))),
                           item("menu.edit.paste", "Shortcut+V",
                                () -> CopyPaste.paste(stage.getScene().getFocusOwner(), view().orElse(null))),
                           item("menu.edit.color", null, () -> view().ifPresent(v -> v.actions().chooseColor())),
                           usedColors.menu(),
                           item("menu.edit.duplicate", "Shortcut+D",
                                () -> view().ifPresent(v -> v.actions().duplicateSelection())),
                           item("menu.edit.hide", null, () -> view().ifPresent(v -> v.actions().hideSelection())),
                           item("menu.edit.delete", deleteShortcut, this::deleteSelection),
                           new SeparatorMenuItem(),
                           item("menu.edit.find", "Shortcut+F", this::focusSearch),
                           searchItem("menu.edit.findNext", nextShortcut, 1),
                           searchItem("menu.edit.findPrevious", previousShortcut, -1));
    if (context.system() == AppContext.OsKind.LINUX) {
      edit.getItems().addAll(new SeparatorMenuItem(), item("menu.settings.linux", null, this::showSettings));
    }
    return edit;
  }

  /**
   * Builds the menu View: zoom, panels, grid and full screen.
   *
   * @param mac {@code true} on macOS, whose shortcuts of the panels and of the full screen differ.
   *
   * @return the menu.
   */
  private Menu viewMenu(final boolean mac) {
    final String fullScreenKey = mac ? "Ctrl+Shortcut+F" : "F11";
    return menu("menu.view",
        item("menu.view.zoomIn", "Shortcut+Plus", () -> view().ifPresent(diagram -> diagram.zoomBy(
            DiagramView.ZOOM_STEP))),
        item("menu.view.zoomOut", "Shortcut+Minus", () -> view().ifPresent(diagram -> diagram.zoomBy(
            1 / DiagramView.ZOOM_STEP))),
        item("menu.view.zoomReset", "Shortcut+0", () -> view().ifPresent(diagram -> diagram.zoomProperty().set(1))),
        item("menu.view.zoomFit", "Shortcut+Shift+0", () -> view().ifPresent(DiagramView::zoomToFit)),
        item("menu.view.zoomSelection", null, () -> act(SelectionActions::zoomToSelection)),
        new SeparatorMenuItem(),
        panels.item(SidePanels.TREE, messages, mac),
        panels.item(SidePanels.PROPERTIES, messages, mac),
        panels.item(SidePanels.DIAGRAM_ONLY, messages, mac),
        new SeparatorMenuItem(),
        gridToggle(),
        new SeparatorMenuItem(),
        item("menu.view.fullScreen", fullScreenKey, () -> stage.setFullScreen(!stage.isFullScreen())));
  }

  /**
   * Builds the menu Diagram: the diagrams of the project, the grid, then the tools.
   *
   * @return the menu.
   */
  private Menu diagramMenu() {
    final Menu diagram = menu("menu.diagram",
        item("menu.diagram.new", null, diagramCommands::newDiagram), renameDiagramItem,
        item("menu.diagram.duplicate", null, diagramCommands::duplicateShown), deleteDiagramItem,
        new SeparatorMenuItem(),
        gridMenu(),
        item("menu.diagram.adjustWidth", null, () -> act(SelectionActions::adjustWidth)),
        arrangeMenu(),
        item("menu.diagram.reverse", null, () -> act(SelectionActions::reverseSelection)),
        item("menu.diagram.overrides", null, () -> act(SelectionActions::overridesOfSelection)),
        new SeparatorMenuItem());
    for (final Tool tool : Tool.values()) {
      diagram.getItems().add(item(tool.textKey(), null, () -> view().ifPresent(v -> v.toolProperty().set(tool))));
    }
    return diagram;
  }

  /**
   * Creates the menu of the arrangement of the selection of the current view: its alignments ({@link Align}) and its
   * orders of drawing ({@link ZOrder}).
   *
   * @return the menu.
   */
  private Menu arrangeMenu() {
    final Menu arrange = menu("menu.arrange");
    for (final Align align : Align.values()) {
      arrange.getItems().add(item("menu.align." + align.name(), null, () -> act(actions -> actions.align(align))));
    }
    arrange.getItems().add(new SeparatorMenuItem());
    for (final ZOrder order : ZOrder.values()) {
      arrange.getItems().add(item("menu.order." + order.name(), null, () -> act(actions -> actions.order(order))));
    }
    return arrange;
  }

  /**
   * Runs an action on the selection of the current view, if a diagram is open.
   *
   * @param action the action.
   */
  private void act(final Consumer<SelectionActions> action) {
    view().ifPresent(current -> action.accept(current.actions()));
  }

  /**
   * Creates the item showing or hiding the dots of the grid of every diagram, a setting of the application.
   *
   * @return the item.
   */
  private CheckMenuItem gridToggle() {
    return toggle("menu.view.grid", settings.grid(), shown -> {
      settings = settings.withGrid(shown);
      saveSettings();
      for (final Tab tab : tabs.getTabs()) {
        ((DiagramView) tab.getContent()).setGridVisible(shown);
      }
    });
  }

  /**
   * Creates the menu of the size of the grid of the current diagram, where its elements snap.
   *
   * @return the menu, its items selected by {@link #updateGridMenu}.
   */
  private Menu gridMenu() {
    final Menu menu = menu("menu.diagram.grid");
    for (final int size : GRID_SIZES) {
      final RadioMenuItem item = new RadioMenuItem(size == 0 ? messages.get("menu.diagram.grid.none")
                                                             : messages.get("menu.diagram.grid.size", size));
      item.setId("menu.diagram.grid." + size);
      item.setUserData(size);
      item.setToggleGroup(gridSizes);
      item.setOnAction(event -> view().ifPresent(current -> current.setGridSize(size)));
      menu.getItems().add(item);
    }
    return menu;
  }

  /**
   * Selects the size of the grid of the current diagram in its menu.
   */
  private void updateGridMenu() {
    final int size = view().map(current -> current.diagram().getGridSize()).orElse(-1);
    gridSizes.getToggles().forEach(toggle -> toggle.setSelected(toggle.getUserData().equals(size)));
  }

  /**
   * Creates a menu.
   *
   * @param key the key of its text, with its mnemonic.
   * @param items its items.
   *
   * @return the menu.
   */
  private Menu menu(final String key, final MenuItem... items) {
    final Menu menu = new Menu(messages.get(key), null, items);
    menu.setId(key);
    menu.setMnemonicParsing(true);
    Icons.of(key, menusAppearance()).ifPresent(menu::setGraphic);
    menu.setOnShowing(event -> refreshIcons(menu));
    return menu;
  }

  /**
   * Gives the items of a menu new views of their icons, for the current appearance of the menus, just before the menu
   * opens: the menu bar of macOS copies the pixels of an icon when its graphic changes, and showed no icon at the first
   * opening of the menus otherwise; the appearance may have changed since the menu was last open.
   *
   * @param menu the menu opening.
   */
  private void refreshIcons(final Menu menu) {
    final Icons.Appearance appearance = menusAppearance();
    for (final MenuItem item : menu.getItems()) {
      Optional.ofNullable(item.getId()).flatMap(id -> Icons.of(id, appearance)).ifPresent(item::setGraphic);
    }
  }

  /**
   * Returns the appearance of the menus: the menu bar of macOS follows the appearance of the
   * system, whatever the choice of the user; the menus drawn by JavaFX follow the appearance of the window.
   *
   * @return the appearance of their icons; the light one while the menus are built, before the window has its theme:
   *         the icons are drawn again when a menu opens.
   */
  private Icons.Appearance menusAppearance() {
    if (theme == null) {
      return Icons.Appearance.LIGHT;
    }
    return context.system() == AppContext.OsKind.MAC ? theme.systemAppearance() : theme.appearance();
  }

  /**
   * Draws again the icons of the tool bar for the appearance of the window, after it changed.
   */
  private void refreshToolBarIcons() {
    final Icons.Appearance appearance = theme.appearance();
    iconButtons.forEach(icon -> Icons.of(icon.key(), appearance).ifPresent(icon.button()::setGraphic));
  }

  /**
   * Creates an item of a menu.
   *
   * @param key the key of its text, with its mnemonic.
   * @param accelerator its shortcut ({@code Shortcut+…}), or {@code null}.
   * @param action its action.
   *
   * @return the item.
   */
  private MenuItem item(final String key, final String accelerator, final Runnable action) {
    final MenuItem item = new MenuItem(messages.get(key));
    item.setId(key);
    item.setMnemonicParsing(true);
    Icons.of(key, menusAppearance()).ifPresent(item::setGraphic);
    if (accelerator != null) {
      item.setAccelerator(KeyCombination.valueOf(accelerator));
    }
    item.setOnAction(event -> errors.run(action));
    return item;
  }

  /**
   * Creates an item that can be checked.
   *
   * @param key the key of its text.
   * @param selected its state.
   * @param action applies the state.
   *
   * @return the item.
   */
  private CheckMenuItem toggle(final String key, final boolean selected,
                               final Consumer<Boolean> action) {
    final CheckMenuItem item = new CheckMenuItem(messages.get(key));
    item.setId(key);
    item.setSelected(selected);
    item.selectedProperty().addListener((observable, before, after) -> action.accept(after));
    return item;
  }

  /**
   * Builds the tool bar, as Slyum 5.x, between the buttons of the side panels (the tree at the left, the properties at
   * the right): undo and redo; the tools of the diagram as toggle buttons with their icon, their name and shortcut in a
   * tooltip (DESIGN.md §6); duplicate, delete, colour and the colours of the project for the selection; the field of
   * the search.
   *
   * @return the tool bar.
   */
  private ToolBar toolBar() {
    final ToolBar bar = new ToolBar();
    final ToggleButton treeButton = panelButton(SidePanels.TREE, panels.treeShownProperty());
    final ToggleButton propertiesButton = panelButton(SidePanels.PROPERTIES, panels.propertiesShownProperty());
    final Button undo = button(UNDO, () -> session.undo());
    undo.disableProperty().bind(undoItem.disableProperty());
    final Button redo = button(REDO, () -> session.redo());
    redo.disableProperty().bind(redoItem.disableProperty());
    bar.getItems().addAll(treeButton, new Separator(), undo, redo, new Separator());
    for (final Tool tool : Tool.values()) {
      final ToggleButton button = new ToggleButton(messages.plain(tool.textKey()));
      button.setId(tool.textKey());
      button.setToggleGroup(tools);
      button.setUserData(tool);
      decorate(button, tool.textKey(), messages.plain(tool.textKey()) + " (" + tool.key().getName() + ")");
      button.setOnAction(event -> view().ifPresent(view -> {
        view.toolProperty().set(button.isSelected() ? tool : Tool.CURSOR);
        view.canvas().requestFocus();
      }));
      bar.getItems().add(button);
    }
    final Region spacer = new Region();
    HBox.setHgrow(spacer, Priority.ALWAYS);
    bar.getItems().addAll(new Separator(),
                          button("menu.edit.duplicate", () -> view().ifPresent(v -> v.actions().duplicateSelection())),
                          button("menu.edit.delete", this::deleteSelection),
                          button("menu.edit.color", () -> view().ifPresent(v -> v.actions().chooseColor())),
                          usedColors.bar(), spacer, searchField(), new Separator(), propertiesButton);
    return bar;
  }

  /**
   * Creates the toggle button of the tool bar that shows or hides a side panel, placed on the side of its panel and
   * kept in sync with its visibility: selected while the panel is shown.
   *
   * @param key the key of the text of the command ({@link SidePanels#TREE} or {@link SidePanels#PROPERTIES}), also the
   *     key of its icon.
   * @param shown the visibility of the panel.
   *
   * @return the button.
   */
  private ToggleButton panelButton(final String key, final BooleanProperty shown) {
    final ToggleButton button = new ToggleButton(messages.plain(key));
    button.setId("toolbar." + key);
    final String shortcut = SidePanels.shortcut(key, context.system() == AppContext.OsKind.MAC);
    decorate(button, key, messages.plain(key) + " (" + KeyCombination.valueOf(shortcut).getDisplayText() + ")");
    button.selectedProperty().bindBidirectional(shown);
    return button;
  }

  /**
   * Builds the field of the search, at the right of the tool bar: the diagram is searched as the user types; Enter
   * shows the next result, Shift+Enter the previous one, Escape empties the field and gives the focus back to the
   * diagram.
   *
   * @return the field.
   */
  private TextField searchField() {
    searchField.setId("search");
    searchField.setPromptText(messages.plain("search.prompt"));
    searchField.setAccessibleText(messages.plain("search.prompt"));
    searchField.setPrefColumnCount(SEARCH_COLUMNS);
    searchField.textProperty().addListener((observable, before, after) -> search(0));
    searchField.setOnKeyPressed(this::searchKeyPressed);
    return searchField;
  }

  /**
   * Answers a key pressed in the field of the search: Enter shows the next result (Shift+Enter the previous one),
   * Escape clears the search and gives the focus back to the diagram.
   *
   * @param event the key pressed.
   */
  private void searchKeyPressed(final KeyEvent event) {
    if (event.getCode() == KeyCode.ENTER) {
      search(event.isShiftDown() ? -1 : 1);
      event.consume();
      return;
    }
    if (event.getCode() == KeyCode.ESCAPE) {
      searchField.clear();
      view().ifPresent(view -> view.canvas().requestFocus());
      event.consume();
    }
  }

  /**
   * Builds the item of the Edit menu that shows the next or the previous result, disabled while nothing is searched.
   *
   * @param key the key of its text, also its identifier.
   * @param shortcut its shortcut.
   * @param step {@code 1} for the next result, {@code -1} for the previous one.
   *
   * @return the item.
   */
  private MenuItem searchItem(final String key, final String shortcut, final int step) {
    final MenuItem item = item(key, shortcut, () -> search(step));
    item.disableProperty().bind(searchField.textProperty().isEmpty());
    return item;
  }

  /**
   * Gives the focus to the field of the search, its text selected.
   */
  private void focusSearch() {
    searchField.requestFocus();
    searchField.selectAll();
  }

  /**
   * Searches the current diagram for the text of the field ({@link DiagramSearch}), selects the result and centres the
   * diagram on it, and tells its position in the status bar.
   *
   * @param step {@code 0} to keep the selected result, or show the first one; {@code 1} for the next result;
   *     {@code -1} for the previous one.
   */
  private void search(final int step) {
    final String query = searchField.getText();
    view().ifPresent(view -> {
      final List<DiagramSearch.Found> found = DiagramSearch.find(session.project().getModel(),
                                                                  view.diagram().getNotes(), view.figures(), query);
      if (found.isEmpty()) {
        status.setText(query.isBlank() ? "" : messages.get("status.notFound"));
        return;
      }
      final int index = DiagramSearch.step(found, view.selection(), step);
      view.selection().setAll(found.get(index).selected());
      view.centerOn(found.get(index).bounds(), true);
      status.setText(messages.get("status.found", index + 1, found.size()));
    });
  }

  /**
   * Creates a button of the tool bar for a command of a menu.
   *
   * @param key the key of the text of the command, which has an icon.
   * @param action its action.
   *
   * @return the button, with the icon only and the name of the command as tooltip and accessible text.
   */
  private Button button(final String key, final Runnable action) {
    final Button button = new Button(messages.plain(key));
    button.setId("toolbar." + key);
    decorate(button, key, messages.plain(key));
    button.setOnAction(event -> errors.run(action));
    return button;
  }

  /**
   * Shows the icon of a command alone on a button, its name as tooltip and accessible text (DESIGN.md §8).
   *
   * @param button the button.
   * @param key the key of the text of the command, which has an icon.
   * @param tooltip the text of the tooltip.
   */
  private void decorate(final ButtonBase button, final String key, final String tooltip) {
    iconButtons.add(new IconButton(button, key));
    Icons.of(key).ifPresent(button::setGraphic);
    button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
    button.setTooltip(new Tooltip(tooltip));
    button.setAccessibleText(button.getText());
  }

  /**
   * Builds the status bar: the message, the zoom.
   *
   * @return the status bar.
   */
  private HBox statusBar() {
    final Region spacer = new Region();
    HBox.setHgrow(spacer, Priority.ALWAYS);
    status.setId("status");
    zoomLabel.setId("zoom");
    status.getStyleClass().add(CAPTION);
    zoomLabel.getStyleClass().add(CAPTION);
    final HBox bar = new HBox(status, spacer, zoomLabel);
    bar.getStyleClass().add("status-bar");
    return bar;
  }

  // *******************************************************************************************************************
  // Session and views
  // *******************************************************************************************************************

  /**
   * Returns a new project with one empty diagram, showing the members as the settings ask.
   *
   * @return the project.
   */
  private Project emptyProject() {
    final Project project = new Project(messages.get("project.unnamed"));
    project.setDisplay(settings.drawing().display());
    project.addDiagram(new Diagram(diagramCommands.defaultName(DiagramType.DEFAULT)));
    return project;
  }

  /**
   * Shows a session in the window.
   *
   * @param newSession the session.
   */
  private void setSession(final Session newSession) {
    session = newSession;
    known.reset(newSession.file());
    clipboard.clear();
    tree.reset();
    session.onReplaced(this::projectRestored);
    session.onState(this::updateState);
    showProject();
    updateState();
  }

  /**
   * Shows the project of the session: its tree and a tab per open diagram.
   */
  private void showProject() {
    final Project project = session.project();
    tabs.getTabs().clear();
    project.getDiagrams().stream().filter(Diagram::isOpen).forEach(this::openDiagram);
    if (tabs.getTabs().isEmpty() && !project.getDiagrams().isEmpty()) {
      openDiagram(project.getDiagrams().getFirst());
    }
    project.getSelectedDiagram().filter(Diagram::isOpen).ifPresent(this::openDiagram);
    tree.show(project);
    updateColors();
    selectionChanged();
  }

  /**
   * Shows the project restored by undo or redo in place of the one shown, the current diagram staying in front: each
   * tab shows the restored state of its diagram, with its zoom and its scroll, the tabs of the diagrams closed by the
   * restored state are removed and those of the diagrams it opens are added behind. The diagrams have no identity
   * across the snapshots of the history: a diagram is the one at the same index of the project, when the restored
   * project has as many diagrams; otherwise (a diagram added or deleted is undone) the tabs are built again, the
   * diagram of the same name as the current one brought to the front.
   *
   * @param restored the project restored.
   */
  private void projectRestored(final Project restored) {
    final String currentName = view().map(view -> view.diagram().getName()).orElse(null);
    final List<Diagram> diagrams = restored.getDiagrams();
    final boolean sameDiagrams = tabs.getTabs().stream().map(tab -> (DiagramView) tab.getContent())
                                     .allMatch(view -> view.project().getDiagrams().size() == diagrams.size());
    if (!sameDiagrams) {
      showProject();
      tabs.getTabs().stream().filter(tab -> ((DiagramView) tab.getContent()).diagram().getName().equals(currentName))
          .findFirst().ifPresent(tab -> tabs.getSelectionModel().select(tab));
      return;
    }
    final Tab current = tabs.getSelectionModel().getSelectedItem();
    final List<Diagram> shown = new ArrayList<>();
    for (final Tab tab : List.copyOf(tabs.getTabs())) {
      final DiagramView view = (DiagramView) tab.getContent();
      final Diagram diagram = diagrams.get(view.project().getDiagrams().indexOf(view.diagram()));
      if (diagram.isOpen()) {
        view.show(restored, diagram);
        tab.setText(diagram.getName());
        shown.add(diagram);
      } else {
        tabs.getTabs().remove(tab);
      }
    }
    diagrams.stream().filter(Diagram::isOpen).filter(diagram -> !shown.contains(diagram)).forEach(this::openDiagram);
    if (tabs.getTabs().contains(current)) {
      tabs.getSelectionModel().select(current);
    }
    tree.show(restored);
    updateColors();
    selectionChanged();
  }

  /**
   * Opens the tab of a diagram, or selects it if open.
   *
   * @param diagram the diagram.
   */
  private void openDiagram(final Diagram diagram) {
    for (final Tab tab : tabs.getTabs()) {
      if (((DiagramView) tab.getContent()).diagram() == diagram) {
        tabs.getSelectionModel().select(tab);
        return;
      }
    }
    final DiagramView view = new DiagramView(session.project(), diagram, style(), measurer, messages::get,
                                             this::recordAction, this::chooseColor);
    view.selection().addListener((javafx.collections.ListChangeListener<Selected>) c -> selectionChanged());
    view.recentColors().setAll(usedColors.colors());
    view.setGridVisible(settings.grid());
    view.setPreferences(preferences());
    view.setOnRefused(this::refused);
    view.actions().setOverridesChooser(this::chooseOverrides);
    view.actions().setClipboard(clipboard);
    view.zoomProperty().addListener((observable, before, after) -> updateZoom());
    view.toolProperty().addListener((observable, before, after) -> toolChanged(before, after));
    final Tab tab = new Tab(diagram.getName(), view);
    final MenuItem rename = item("menu.diagram.rename", null, () -> diagramCommands.rename(view.diagram()));
    rename.setId("tab.rename");
    final MenuItem duplicate = item("menu.diagram.duplicate", null, () -> diagramCommands.duplicate(view.diagram()));
    duplicate.setId("tab.duplicate");
    tab.setContextMenu(new ContextMenu(rename, duplicate));
    tab.setOnClosed(event -> {
      view.diagram().setOpen(false);
      recordAction("action.close.diagram");
    });
    diagram.setOpen(true);
    tabs.getTabs().add(tab);
    tabs.getSelectionModel().select(tab);
  }

  /**
   * Returns the style of the drawing, from the settings.
   *
   * @return the style.
   */
  private DiagramStyle style() {
    final DiagramStyle defaults = DiagramStyle.DEFAULT;
    final Drawing drawing = settings.drawing();
    return new DiagramStyle(defaults.font().withSize(drawing.fontSize()), defaults.text(), defaults.border(),
                            drawing.background(), drawing.jumps().radius());
  }

  /**
   * Returns the preferences of the views, from the settings.
   *
   * @return the preferences.
   */
  private ViewPreferences preferences() {
    final Drawing drawing = settings.drawing();
    return new ViewPreferences(drawing.classColor(), drawing.gridColor(),
                               drawing.gridOpacity() / (double) Drawing.MAX_OPACITY, drawing.autoRoute());
  }

  /**
   * Explains a creation refused by the model: a message when the settings ask for it, as Slyum 5.x, a notice in the
   * status bar otherwise.
   *
   * @param refusal the refusal.
   */
  private void refused(final ModelException refusal) {
    if (settings.drawing().creationErrors()) {
      errors.explain(refusal);
    } else {
      notice("status.refused", messages.error(refusal));
    }
  }

  /**
   * Returns the view of the selected tab.
   *
   * @return the view, or nothing if no diagram is open.
   */
  private Optional<DiagramView> view() {
    return Optional.ofNullable(tabs.getSelectionModel().getSelectedItem()).map(tab -> (DiagramView) tab.getContent());
  }

  /**
   * Records the end of an action and refreshes the views, the tree and the properties.
   *
   * @param actionKey the key of the name of the action.
   */
  private void recordAction(final String actionKey) {
    session.recordAction(messages.get(actionKey));
    tabs.getTabs().forEach(tab -> {
      final DiagramView view = (DiagramView) tab.getContent();
      view.refresh();
      tab.setText(view.diagram().getName());
    });
    tree.show(session.project());
    updateColors();
    selectionChanged();
  }

  /**
   * Shows the properties of the selection of the current view.
   */
  private void selectionChanged() {
    final List<Element> selection = view().map(DiagramView::selectedElements).orElse(List.of());
    properties.show(session.project(), view().map(DiagramView::diagram).orElse(null), selection);
    diagramCommands.label(renameDiagramItem, deleteDiagramItem);
    tree.mark(view().map(DiagramView::diagram).orElse(null));
    updateZoom();
    updateGridMenu();
    status.setText(selection.isEmpty() ? "" : messages.get("status.selection", selection.size()));
  }

  /**
   * Shows the zoom of the current view.
   */
  private void updateZoom() {
    zoomLabel.setText(view().map(view -> messages.get("status.zoom", Math.round(view.zoomProperty().get()
                                                                                * PERCENT)))
                            .orElse(""));
  }

  /**
   * Shows the tool chosen in a diagram: its button is selected; the status bar explains the tool of the n-ary
   * associations while it is chosen.
   *
   * @param before the tool chosen before.
   * @param after the tool chosen.
   */
  private void toolChanged(final Tool before, final Tool after) {
    tools.getToggles().forEach(toggle -> toggle.setSelected(toggle.getUserData() == after));
    if (after == Tool.MULTI) {
      status.setText(messages.get("status.multi"));
      return;
    }
    if (before == Tool.MULTI) {
      status.setText("");
    }
  }

  /**
   * Returns the title of the window, in the style of each system: "Name — Edited" on macOS, "*Name – Slyum 6"
   * elsewhere, the name of the application taken from the texts ({@code application.title}).
   *
   * @param name the name of the project or of its file.
   * @param modified {@code true} if the project has changes not saved.
   *
   * @return the title.
   */
  private String title(final String name, final boolean modified) {
    if (context.system() == AppContext.OsKind.MAC) {
      return modified ? (name + " — " + messages.get("title.edited")) : name;
    }
    return (modified ? "*" : "") + name + " – " + messages.get("application.title");
  }

  /**
   * Updates the title, the commands undo and redo, after a change of the state of the session (DESIGN.md §2.1).
   */
  private void updateState() {
    final String name = session.file() == null ? session.project().getName()
                                               : session.file().getFileName().toString();
    stage.setTitle(title(name, session.isModified()));
    undoItem.setText(session.history().undoAction().map(action -> messages.get("menu.edit.undoAction", action))
                            .orElse(messages.get(UNDO)));
    redoItem.setText(session.history().redoAction().map(action -> messages.get("menu.edit.redoAction", action))
                            .orElse(messages.get(REDO)));
    undoItem.setDisable(!session.history().canUndo());
    redoItem.setDisable(!session.history().canRedo());
    updateRecent();
  }

  /**
   * Shows an element of the model or a note of the project in the current diagram, if it is there.
   *
   * @param element a classifier, a relation or a {@link Note}.
   */
  private void reveal(final Object element) {
    view().ifPresent(view -> {
      if (element instanceof Note note) {
        view.revealNote(note.id());
      } else {
        view.reveal(((Element) element).getId());
      }
    });
  }

  /**
   * Adds an element of the model or a note of the project to the current diagram, from the tree of the project.
   *
   * @param element a classifier, a relation or a {@link Note}.
   */
  private void addToDiagram(final Object element) {
    view().ifPresent(view -> view.addExisting(element));
  }

  /**
   * Deletes an element of the model or a note that no diagram shows from the project, from the tree of the project
   * (issue 127 of GitLab), with the relations of a classifier; without confirmation, as it can be undone.
   *
   * @param element a classifier, a relation or a {@link Note}.
   */
  private void deleteElement(final Object element) {
    if (element instanceof Note note) {
      session.project().removeNote(note.id());
    } else {
      session.project().getModel().remove((Element) element);
    }
    recordAction("action.delete");
  }

  /**
   * Opens the colour chooser (DESIGN.md §2.3), its palette shown at once ({@link ColorPalette}), and hands the colour
   * chosen, which becomes a recent colour; the default colour is handed as nothing and is no recent colour.
   *
   * @param initial the colour selected first.
   * @param chosen receives the colour chosen, nothing for the default colour; not called if cancelled.
   */
  private void chooseColor(final Rgb initial, final Consumer<Optional<Rgb>> chosen) {
    final ColorPalette palette = new ColorPalette(messages, initial);
    if (!dialogs.panel("color.title", palette.root(), "color.action")) {
      return;
    }
    final Optional<Rgb> color = palette.chosen();
    color.ifPresent(rgb -> {
      settings = settings.withColor(rgb);
      saveSettings();
      updateColors();
    });
    chosen.accept(color);
  }

  /**
   * Shows the colours of the project ({@link UsedColors}) in the Edit menu, in the tool bar and in the context menus of
   * the views.
   */
  private void updateColors() {
    usedColors.show(session.project(), settings);
    tabs.getTabs().forEach(tab -> ((DiagramView) tab.getContent()).recentColors().setAll(usedColors.colors()));
  }

  // *******************************************************************************************************************
  // Files
  // *******************************************************************************************************************

  /**
   * Replaces the project by a new one, once the current one is saved or abandoned.
   */
  private void newProject() {
    whenClosable(() -> setSession(new Session(emptyProject(), null, null)));
  }

  /**
   * Opens a new window with a new project (DESIGN.md §2.1: one window per project).
   */
  private void newWindow() {
    new MainWindow(new Stage(), messages, context, host, windows).start(null);
  }

  /**
   * Asks for a file and opens it.
   */
  private void chooseAndOpen() {
    dialogs.openFile("open.title", "open.filter", "*." + ProjectFormat.EXTENSION + ";*."
                                                  + LegacyConversion.LEGACY_EXTENSION).ifPresent(this::open);
  }

  /**
   * Opens a project file or a file of Slyum 5.x, once the current project is saved or abandoned.
   *
   * @param file the file.
   */
  void open(final Path file) {
    whenClosable(() -> openNow(file));
  }

  /**
   * Opens a project file or a file of Slyum 5.x in place of the current project; a project file of an older format
   * version is converted once the user accepts it, its corrections listed.
   *
   * @param file the file.
   */
  private void openNow(final Path file) {
    if (LegacyConversion.isLegacy(file)) {
      convert(file);
      return;
    }
    loading.show(messages.get("loading.open", file.getFileName().toString()));
    worker.submit(() -> new Opened(ProjectFormat.load(file), KnownFile.contentOf(file)), opened -> {
      loading.hide();
      if (opened.loaded().converted() && !dialogs.confirm("convertAlpha", file.getFileName().toString())) {
        return;
      }
      setSession(new Session(opened.loaded().project(), file, null));
      known.known(file, opened.content());
      remember(file);
      showNotices(opened.loaded().notices());
    }, loading::hide);
  }

  /**
   * Converts a file of Slyum 5.x: a warning first, then a copy of the original, then the import; the project is then
   * modified, until it is saved in the project format (AGENTS.md §1).
   *
   * @param file the file of Slyum 5.x.
   */
  private void convert(final Path file) {
    if (!dialogs.confirm("convert", file.getFileName().toString())) {
      return;
    }
    final LegacyConversion conversion = new LegacyConversion(context.folders().backups());
    final String diagramName = messages.get(DEFAULT_DIAGRAM);
    loading.show(messages.get("loading.convert", file.getFileName().toString()));
    worker.submit(() -> {
      final SlyImporter.Result result = SlyImporter.read(file, diagramName);
      final Path copy = conversion.backup(file);
      return new Object[] {result, copy};
    }, done -> {
      final SlyImporter.Result result = (SlyImporter.Result) done[0];
      setSession(new Session(result.project(), null, file));
      loading.hide();
      notice("convert.done", ((Path) done[1]).getFileName().toString());
      showNotices(result.notices());
    }, loading::hide);
  }

  /**
   * Shows the corrections of the conversion of an older file, one line per correction, if there are any.
   *
   * @param notices the corrections.
   */
  private void showNotices(final List<Notice> notices) {
    if (!notices.isEmpty()) {
      dialogs.information("convert.notices", notices.stream().map(notice -> messages.get(
          "notice." + notice.kind().name(), notice.arguments())).collect(Collectors.joining("\n")));
    }
  }

  /**
   * Converts every file of Slyum 5.x of a folder chosen by the user, and reports the result.
   */
  private void convertFolder() {
    final Optional<Path> folder = dialogs.openFolder("convertFolder.title", settings.lastFolder());
    if (folder.isEmpty() || !dialogs.confirm("convertFolder", folder.get().getFileName())) {
      return;
    }
    final LegacyConversion conversion = new LegacyConversion(context.folders().backups());
    final String diagramName = messages.get(DEFAULT_DIAGRAM);
    worker.submit(() -> conversion.convertFolder(folder.get(), diagramName), outcomes -> {
      final long converted = outcomes.stream().filter(outcome -> outcome.target() != null).count();
      final long skipped = outcomes.stream().filter(LegacyConversion.Outcome::skipped).count();
      final long failed = outcomes.stream().filter(outcome -> outcome.error() != null).count();
      dialogs.information("convertFolder.done", converted, skipped, failed);
    });
  }

  /**
   * Saves the project in its file, or asks for one.
   */
  private void save() {
    save(() -> { });
  }

  /**
   * Saves the project in its file, or asks for one, then goes on.
   *
   * @param then run once the project is saved; not run if the user cancels or the save fails.
   */
  private void save(final Runnable then) {
    if (session.file() == null) {
      saveAs(then);
    } else {
      saveTo(session.file(), then);
    }
  }

  /**
   * Asks for a file and saves the project in it.
   */
  private void saveAs() {
    saveAs(() -> { });
  }

  /**
   * Asks for a file and saves the project in it, then goes on.
   *
   * @param then run once the project is saved; not run if the user cancels or the save fails.
   */
  private void saveAs(final Runnable then) {
    final String proposed = session.legacy() != null ? LegacyConversion.projectFileOf(session.legacy())
                                                                       .getFileName().toString()
                                                     : (session.project().getName() + "." + ProjectFormat.EXTENSION);
    dialogs.saveFile("save.title", proposed, "save.filter", "*." + ProjectFormat.EXTENSION)
           .map(MainWindow::withExtension).ifPresent(file -> saveTo(file, then));
  }

  /**
   * Adds the extension of the project format to a file named without it (DESIGN.md §2.3).
   *
   * @param file the file chosen.
   *
   * @return the file with the extension.
   */
  static Path withExtension(final Path file) {
    final String name = file.getFileName().toString();
    return name.endsWith("." + ProjectFormat.EXTENSION) ? file : file.resolveSibling(name + "."
                                                                                      + ProjectFormat.EXTENSION);
  }

  /**
   * Saves the project in a file, in the background, then goes on.
   *
   * @param file the file.
   * @param then run once the project is saved; not run if the save fails.
   */
  private void saveTo(final Path file, final Runnable then) {
    final byte[] snapshot = Session.snapshot(session.project());
    final Session saving = session;
    worker.submit(() -> {
      writeAtomically(file, snapshot);
      return file;
    }, saved -> {
      saving.saved(saved);
      if (saving == session) {
        known.known(saved, KnownFile.of(snapshot));
      }
      remember(saved);
      notice("save.done", saved.getFileName().toString());
      then.run();
    });
  }

  /**
   * Adds a file to the recent projects.
   *
   * @param file the file.
   */
  private void remember(final Path file) {
    settings = settings.withRecent(file);
    saveSettings();
    updateRecent();
  }

  /**
   * Updates the menu of the recent projects.
   */
  private void updateRecent() {
    recentMenu.getItems().clear();
    for (final Path file : settings.recent()) {
      final MenuItem item = new MenuItem(file.getFileName().toString());
      item.setMnemonicParsing(false);
      item.setOnAction(event -> open(file));
      recentMenu.getItems().add(item);
    }
    recentMenu.getItems().addAll(new SeparatorMenuItem(), item("menu.file.recent.clear", null, () -> {
      settings = settings.withoutRecent();
      saveSettings();
      updateRecent();
    }));
  }

  /**
   * Goes on with an action that closes the project once it is not modified, saved, or abandoned by the user
   * (DESIGN.md §2.3): a modified project asks first; "Save" saves it, then goes on.
   *
   * @param proceed the action, not run if the user cancels or the save fails.
   */
  private void whenClosable(final Runnable proceed) {
    session.project().setSelectedDiagram(view().map(DiagramView::diagram).orElse(null));
    if (!session.isModified()) {
      rememberSelectedDiagram();
      proceed.run();
      return;
    }
    final Alert alert = new Alert(Alert.AlertType.WARNING);
    alert.initOwner(stage);
    alert.setHeaderText(messages.get("close.title", session.project().getName()));
    alert.setContentText(messages.get(session.legacy() != null ? "close.text.legacy" : "close.text"));
    final ButtonType save = new ButtonType(messages.get("close.save"), ButtonBar.ButtonData.YES);
    final ButtonType discard = new ButtonType(messages.get("close.discard"), ButtonBar.ButtonData.NO);
    final ButtonType cancel = new ButtonType(messages.get("button.cancel"), ButtonBar.ButtonData.CANCEL_CLOSE);
    alert.getButtonTypes().setAll(save, discard, cancel);
    final Optional<ButtonType> answer = context.natives().question().apply(alert);
    if (answer.isEmpty() || answer.get() == cancel) {
      return;
    }
    if (answer.get() == save) {
      save(proceed);
    } else {
      rememberSelectedDiagram();
      proceed.run();
    }
  }

  /**
   * Writes silently the diagram in front into the file of the project, so that the project opens again on it
   * (decided by the maintainer on 2026-12-11), without the changes abandoned: the file is read again, its diagram of
   * the same name selected, and it is saved again in the background when the selection changes. Nothing happens for a
   * project never saved, a file of an older format version (never converted without the user), a file that cannot be
   * written or a failure, which nothing shows. The content written is known, so that it is not taken for a change by
   * another program when the project stays open (the next file refused or not readable).
   */
  private void rememberSelectedDiagram() {
    final Path file = session.file();
    final String name = view().map(view -> view.diagram().getName()).orElse(null);
    if (file == null || name == null || !Files.isWritable(file)) {
      return;
    }
    worker.submit(() -> SelectedDiagram.write(file, name), written -> written.ifPresent(
        contents -> known.rewritten(file, contents.before(), contents.after())));
  }

  /**
   * Closes the window, once the project is saved or abandoned.
   */
  private void closeWindow() {
    whenClosable(() -> {
      saveSettings();
      stage.close();
    });
  }

  // *******************************************************************************************************************
  // Exports
  // *******************************************************************************************************************

  /**
   * Returns the options of the exports and of the printing: the title block when the project has one, without the
   * background colour of the diagram, as Slyum 5.x exported them.
   *
   * @param view the view exported.
   *
   * @return the options.
   */
  private DiagramExport.Options exportOptions(final DiagramView view) {
    final Project project = session.project();
    return new DiagramExport.Options(DiagramExport.MARGIN,
                                     project.hasTitleBlock() ? titleBlock(messages, project, view.diagram())
                                                             : DiagramExport.TitleBlock.NONE, false);
  }

  /**
   * Returns the title block of a diagram: the name of the project, the name of the view, the type of the diagram, its
   * version, the authors of the project and, when there is one, the description of the project.
   *
   * @param messages the texts of the labels.
   * @param project the project.
   * @param diagram the diagram.
   *
   * @return the title block.
   */
  static DiagramExport.TitleBlock titleBlock(final Messages messages, final Project project, final Diagram diagram) {
    final DiagramType type = diagram.getType();
    final List<DiagramExport.Field> fields = new ArrayList<>(List.of(
        new DiagramExport.Field(messages.get("titleBlock.project"), project.getName()),
        new DiagramExport.Field(messages.get("titleBlock.view"), diagram.getName()),
        new DiagramExport.Field(messages.get("titleBlock.type"),
                                messages.get("titleBlock.type.value", messages.get("notation." + type.notation().id()),
                                             messages.get("diagram.type." + type.id() + ".long"))),
        new DiagramExport.Field(messages.get("titleBlock.version"), diagram.getVersion()),
        new DiagramExport.Field(messages.get("titleBlock.authors"), project.getAuthors())));
    if (!project.getDescription().isBlank()) {
      fields.add(new DiagramExport.Field(messages.get("titleBlock.description"), project.getDescription().strip()));
    }
    return new DiagramExport.TitleBlock(fields);
  }

  /**
   * Exports the current diagram as SVG, EPS or PDF: drawn on the JavaFX thread (the texts are measured by JavaFX),
   * written in the background, atomically. A document that cannot be drawn fails the action with an
   * {@link java.io.UncheckedIOException}, explained to the user ({@link ActionErrors#run}).
   *
   * @param format the format.
   */
  private void exportVector(final DiagramExport.Format format) {
    final Optional<DiagramView> current = view();
    if (current.isEmpty()) {
      return;
    }
    final DiagramView view = current.get();
    final Optional<Path> file = dialogs.saveFile("export.title", exportFolder(),
                                                 exportName(view, format.extension()),
                                                 "export.filter." + format.name(), "*." + format.extension());
    if (file.isEmpty()) {
      return;
    }
    final byte[] bytes = Unchecked.io(() -> {
      final java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
      DiagramExport.write(format, view.figures(), style(), measurer, exportOptions(view), out);
      return out.toByteArray();
    });
    worker.submit(() -> {
      writeAtomically(file.get(), bytes);
      return file.get();
    }, saved -> notice("export.done", saved.getFileName().toString()));
  }

  /**
   * Returns the folder where the chooser of an export starts: the folder of the project, as an export is often saved
   * next to it.
   *
   * @return the folder of the file of the project, or {@code null} for a project never saved.
   */
  private Path exportFolder() {
    return session.file() == null ? null : session.file().toAbsolutePath().getParent();
  }

  /**
   * Returns the name proposed for an export of a diagram: the project, the diagram and its version (issue 126).
   *
   * @param view the view of the diagram.
   * @param extension the extension of the format, without dot.
   *
   * @return the name of the file ({@link ExportName#of}).
   */
  private String exportName(final DiagramView view, final String extension) {
    return ExportName.of(session.project().getName(), view.diagram().getName(), view.diagram().getVersion(), extension);
  }

  /**
   * Exports the current diagram as a PNG image, transparent, or a JPEG image, on white, at twice the size of the screen
   * (144 dpi), drawn tile by tile ({@link ImageTiles}) so that a large diagram never exceeds the graphics card.
   *
   * @param jpeg {@code true} for a JPEG image, {@code false} for a PNG image.
   */
  private void exportImage(final boolean jpeg) {
    final Optional<DiagramView> current = view();
    if (current.isEmpty()) {
      return;
    }
    final DiagramView view = current.get();
    final String extension = jpeg ? "jpg" : "png";
    final Optional<Path> file = dialogs.saveFile("export.title", exportFolder(), exportName(view, extension),
                                                 jpeg ? "export.filter.JPEG" : "export.filter.PNG",
                                                 jpeg ? "*.jpg;*.jpeg" : "*.png");
    if (file.isEmpty()) {
      return;
    }
    final DiagramExport.Options options = exportOptions(view);
    final ch.heig.sipa.slyum.geometry.Dimension size = DiagramExport.size(view.figures(), style(), measurer, options);
    final int width = (int) Math.ceil(size.width() * IMAGE_SCALE);
    final int height = (int) Math.ceil(size.height() * IMAGE_SCALE);
    final int[] pixels = ImageTiles.pixels(width, height, measurer, painter -> {
      painter.scale(IMAGE_SCALE);
      DiagramExport.paint(painter, view.figures(), style(), options);
    });
    worker.submit(() -> {
      if (jpeg) {
        DiagramExport.saveJpeg(pixels, width, height, IMAGE_DPI, file.get());
      } else {
        DiagramExport.savePng(pixels, width, height, IMAGE_DPI, file.get());
      }
      return file.get();
    }, saved -> notice("export.done", saved.getFileName().toString()));
  }

  // *******************************************************************************************************************
  // Printing
  // *******************************************************************************************************************

  /**
   * Shows the page setup dialog of the system; the page setup accepted is kept for the next printings.
   */
  private void pageSetup() {
    printed(printing().pageSetup(stage), null);
  }

  /**
   * Prints the current diagram on one page, as its exports, after the print dialog of the system.
   */
  private void print() {
    view().ifPresent(view -> {
      final String name = view.diagram().getName();
      printed(printing().print(stage, name, view.figures(), style(), measurer, exportOptions(view)), name);
    });
  }

  /**
   * Returns the printing of the window, on the printer of the system.
   *
   * @return the printing.
   */
  private Printing printing() {
    return new Printing(context.natives().printer());
  }

  /**
   * Tells the user the outcome of a printing or of a page setup: a notice when a diagram was printed, a message box
   * when the system has no printer or the printer refused the job, nothing otherwise.
   *
   * @param outcome the outcome.
   * @param name the name of the diagram printed, or {@code null} for a page setup.
   */
  private void printed(final Printing.Outcome outcome, final String name) {
    if (outcome == Printing.Outcome.NO_PRINTER) {
      dialogs.information("print.noPrinter");
      return;
    }
    if (outcome == Printing.Outcome.FAILED) {
      dialogs.information("print.failed");
      return;
    }
    if (outcome == Printing.Outcome.DONE && name != null) {
      notice("print.done", name);
    }
  }

  /**
   * Writes a file atomically: a temporary file of the same folder, then a move.
   *
   * @param file the file.
   * @param bytes its content.
   *
   * @throws java.io.IOException if the file cannot be written.
   */
  static void writeAtomically(final Path file, final byte[] bytes) throws IOException {
    final Path temporary = Files.createTempFile(file.toAbsolutePath().getParent(), ".slyum-", ".tmp");
    try {
      Files.write(temporary, bytes);
      Files.move(temporary, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    } finally {
      Files.deleteIfExists(temporary);
    }
  }

  // *******************************************************************************************************************
  // Diagrams
  // *******************************************************************************************************************

  /**
   * Deletes the selection of the current view from the project, after a confirmation when an element or a note
   * selected is shown by another diagram too (issues #119 and #116 of GitHub).
   */
  private void deleteSelection() {
    view().ifPresent(view -> {
      if (view.selection().isEmpty()) {
        return;
      }
      final List<Diagram> others = session.project().getDiagrams().stream()
                                          .filter(diagram -> diagram != view.diagram()).toList();
      final long shownElsewhere = view.selectedElements().stream().filter(
          element -> others.stream().anyMatch(diagram -> diagram.shows(element.getId()))).count()
          + view.selectedNotes().stream().filter(
              note -> others.stream().anyMatch(diagram -> diagram.indexOfNote(note.id()).isPresent())).count();
      if (shownElsewhere > 0 && !dialogs.confirmDestructive("delete.shared", shownElsewhere)) {
        return;
      }
      view.actions().deleteSelection();
    });
  }

  // *******************************************************************************************************************
  // File of the project, help, overrides
  // *******************************************************************************************************************

  /**
   * Shows the folder of the project in the file manager of the system (Finder, Explorer, the file manager of the
   * desktop), as "Locate" of Slyum 5.x; a project never saved has no folder, which a notice says.
   */
  private void revealFile() {
    if (session.file() == null) {
      notice("reveal.unsaved");
      return;
    }
    browse(session.file().toAbsolutePath().getParent().toUri().toString());
  }

  /**
   * Returns the address of the notes of the version installed: its release on GitHub, or the history of the changes
   * for a development version, which has no release.
   *
   * @return the address.
   */
  private String releaseNotes() {
    final Version current = context.updater().current();
    return current.development() ? messages.get("url.changelog") : messages.get("url.release", current.toString());
  }

  /**
   * Answers a change of the focus of the window: the window that comes back in front checks the file of its project
   * ({@link #checkExternalChange}); the window that loses the focus does nothing.
   *
   * @param focused {@code true} if the window has the focus now.
   */
  void focusChanged(final boolean focused) {
    if (focused) {
      checkExternalChange();
    }
  }

  /**
   * Offers to open again the file of the project when another program changed it since it was opened or saved, as
   * Slyum 5.x; the question warns when the changes of the window would be lost. The file is read in the background,
   * behind the saves in progress, and only when its time changed: a file whose content is the one opened or saved by
   * the window asks nothing, so that a program that only touches it (a synchronisation of the cloud, an antivirus, a
   * save still in progress when the window comes back in front) is not taken for a change. The time of the change is
   * remembered, so that the question is asked once per change.
   */
  void checkExternalChange() {
    final Session checked = session;
    known.check().ifPresent(check -> worker.submit(check, change -> externalChange(checked, change)));
  }

  /**
   * Offers to open again the file of the project if its content changed, once its state is read: nothing is asked if
   * the window shows another project since, or if this change is known already ({@link KnownFile#changed}).
   *
   * @param checked the session whose file was read.
   * @param change the state of the file, or {@code null} if it did not change.
   */
  private void externalChange(final Session checked, final KnownFile.Change change) {
    if (checked != session || !known.changed(change)) {
      return;
    }
    final Path file = change.file();
    final String name = file.getFileName().toString();
    if (session.isModified() ? dialogs.confirmDestructive("reload.modified", name) : dialogs.confirm("reload", name)) {
      openNow(file);
    }
  }

  /**
   * Asks the user which inherited operations the child of a generalization redefines ({@link Overrides}): a check box
   * per operation, checked when the child has it, the abstract ones to implement marked.
   *
   * @param candidates the operations offered.
   *
   * @return the operations chosen, or nothing if the user cancelled or there is nothing to choose.
   */
  private Optional<List<Operation>> chooseOverrides(final List<Overrides.Candidate> candidates) {
    if (candidates.isEmpty()) {
      dialogs.information("overrides.none");
      return Optional.empty();
    }
    final VBox content = new VBox();
    content.getStyleClass().add("settings-page");
    content.setId("overrides");
    final List<CheckBox> boxes = new ArrayList<>();
    for (final Overrides.Candidate candidate : candidates) {
      final Operation operation = candidate.operation();
      final CheckBox box = new CheckBox(messages.get(
          operation.isAbstract() ? "overrides.item.abstract" : "overrides.item", candidate.owner().getName(),
          operation.toSignatureText()));
      box.setSelected(candidate.present());
      box.setUserData(operation);
      boxes.add(box);
    }
    content.getChildren().addAll(boxes);
    if (!dialogs.panel("overrides.title", new ScrollPane(content), "overrides.action")) {
      return Optional.empty();
    }
    return Optional.of(boxes.stream().filter(CheckBox::isSelected).map(box -> (Operation) box.getUserData()).toList());
  }

  // *******************************************************************************************************************
  // Settings, about, notices
  // *******************************************************************************************************************

  /**
   * Shows the settings ({@link SettingsForm}) and applies them: the appearance, the style and the preferences of the
   * open views, the number of recent colours.
   */
  private void showSettings() {
    final SettingsForm form = SettingsForm.load(messages, settings);
    if (dialogs.panel("settings.title", form.root(), "settings.action")) {
      settings = form.apply(settings);
      theme.setMode(settings.theme());
      for (final Tab tab : tabs.getTabs()) {
        final DiagramView view = (DiagramView) tab.getContent();
        view.setPreferences(preferences());
        view.setDiagramStyle(style());
      }
      saveSettings();
      updateColors();
    }
  }

  /**
   * Shows the window about Slyum: the logo of Slyum at the left of the name and version, the description, the
   * copyright and the licences, each on its own line; below a separator, the logo of the HEIG-VD at the left of Close.
   */
  private void showAbout() {
    final Label name = aboutLine("about.name", "about-name", context.updater().current().toString());
    final VBox text = new VBox(name, aboutLine("about.description", "about-description"),
                               aboutLine("about.copyright", CAPTION), aboutLine("about.licence", CAPTION));
    text.getStyleClass().add("about-text");
    final javafx.scene.image.ImageView logo = Icons.logo();
    logo.setAccessibleText(messages.get("about.logo"));
    final HBox content = new HBox(logo, text);
    content.getStyleClass().add("about");
    content.setId("about");
    final javafx.scene.image.ImageView school = Icons.school();
    school.setAccessibleText(messages.get("about.school"));
    dialogs.about(content, school);
  }

  /**
   * Creates a line of the window about Slyum, wrapped when it is too long.
   *
   * @param key the key of its text.
   * @param style the style class of the line.
   * @param arguments the arguments of the text.
   *
   * @return the label.
   */
  private Label aboutLine(final String key, final String style, final Object... arguments) {
    final Label line = new Label(messages.get(key, arguments));
    line.setWrapText(true);
    line.getStyleClass().add(style);
    return line;
  }

  /**
   * Shows a notice in the status bar for a few seconds (DESIGN.md §7).
   *
   * @param key the key of the text.
   * @param arguments its arguments.
   */
  private void notice(final String key, final Object... arguments) {
    final String text = messages.get(key, arguments);
    status.setText(text);
    final javafx.animation.PauseTransition pause = new javafx.animation.PauseTransition(
        javafx.util.Duration.millis(NOTICE_MILLIS));
    pause.setOnFinished(event -> {
      if (text.equals(status.getText())) {
        status.setText("");
      }
    });
    pause.play();
  }

}
