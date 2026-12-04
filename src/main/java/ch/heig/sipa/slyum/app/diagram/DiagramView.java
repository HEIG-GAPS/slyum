package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Dimension;
import ch.heig.sipa.slyum.geometry.Doubles;
import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.EdgeLayout;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.model.project.Note;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml14.AssociationClass;
import ch.heig.sipa.slyum.model.uml14.Attribute;
import ch.heig.sipa.slyum.model.uml14.Binary;
import ch.heig.sipa.slyum.model.uml14.ClassEntity;
import ch.heig.sipa.slyum.model.uml14.ClassModel;
import ch.heig.sipa.slyum.model.uml14.Dependency;
import ch.heig.sipa.slyum.model.uml14.Entity;
import ch.heig.sipa.slyum.model.uml14.EntityDisplay;
import ch.heig.sipa.slyum.model.uml14.EnumEntity;
import ch.heig.sipa.slyum.model.uml14.EnumValue;
import ch.heig.sipa.slyum.model.uml14.Inheritance;
import ch.heig.sipa.slyum.model.uml14.InterfaceEntity;
import ch.heig.sipa.slyum.model.uml14.Member;
import ch.heig.sipa.slyum.model.uml14.Method;
import ch.heig.sipa.slyum.model.uml14.ModelException;
import ch.heig.sipa.slyum.model.uml14.Multiplicity;
import ch.heig.sipa.slyum.model.uml14.Names;
import ch.heig.sipa.slyum.model.uml14.Relation;
import ch.heig.sipa.slyum.model.uml14.SimpleEntity;
import ch.heig.sipa.slyum.model.uml14.Type;
import ch.heig.sipa.slyum.model.uml14.UmlElement;
import ch.heig.sipa.slyum.model.uml14.Visibility;
import ch.heig.sipa.slyum.render.LineStyle;
import ch.heig.sipa.slyum.render.uml14.ClassDiagramFigures;
import ch.heig.sipa.slyum.render.uml14.DiagramStyle;
import ch.heig.sipa.slyum.render.uml14.EntityFigure;
import ch.heig.sipa.slyum.render.uml14.LinkFigure;
import ch.heig.sipa.slyum.render.uml14.NoteFigure;
import ch.heig.sipa.slyum.render.uml14.Routes;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.AccessibleRole;
import javafx.scene.Cursor;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.ContextMenuEvent;
import javafx.scene.input.DataFormat;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.input.ZoomEvent;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Pane;
import javafx.scene.paint.ImagePattern;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.UnaryOperator;

/**
 * The view of a class diagram: a canvas in a scroll pane, drawing the figures of the diagram
 * ({@link ClassDiagramFigures}) through an {@link FxPainter}, and the interactions of DESIGN.md §7: selection (click,
 * Shift or Shortcut click, rubber band), moving the selection (drag, arrows), resizing a classifier or a note (drag of
 * its bottom right corner), creating with the current {@link Tool} (click for a classifier or a note; for a link, a
 * drag from an element to another, or a click on each of them, issue #123), inline edition of a name, a member, a
 * label or a note (double-click, F2, Enter;
 * Enter or the loss of the focus validates, Escape cancels), context menus, deletion and zoomFactor.
 *
 * <p><b>Changes</b>: the view changes the project directly; each action ends with a call of the recorder given at
 * the construction ({@code recorder.accept(actionKey)}), which takes a snapshot for the history (one per gesture, not
 * per movement of the mouse). After any change of the project, {@link #refresh()} lays out the figures again and
 * redraws.</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
@SuppressWarnings("java:S1820")
public final class DiagramView extends ScrollPane {

  /** The smallest zoomFactor. */
  public static final double MIN_ZOOM = 0.25;
  /** The largest zoomFactor. */
  public static final double MAX_ZOOM = 4;
  /** The factor of a step of zoomFactor. */
  public static final double ZOOM_STEP = 1.25;
  /** The margin around the drawing, in the units of the diagram. */
  private static final double MARGIN = 200;
  /** The size of the handle of resizing, and of the grips of the selection, on the screen. */
  private static final double HANDLE = 8;
  /** The smallest width of the field of edition of a note, in pixels. */
  public static final double NOTE_EDITOR_WIDTH = 320;
  /** The smallest height of the field of edition of a note, in pixels. */
  public static final double NOTE_EDITOR_HEIGHT = 200;
  /** The width of a new classifier, as Slyum 5.x. */
  private static final double NEW_WIDTH = AddToDiagram.NEW_WIDTH;
  /** The size of a new note. */
  private static final Dimension NEW_NOTE = new Dimension(150, 60);
  /** The width of the frame of the selection. */
  private static final double SELECTION_WIDTH = 2;
  /** The opacity of the rubber band. */
  private static final int RUBBER_ALPHA = 48;
  /** The base of the encoding of a note as the start of a link: {@code NOTE_SOURCE - index}. */
  private static final int NOTE_SOURCE = -2;
  /** The default colour of a new classifier, as Slyum 5.x (white). */
  public static final Rgb NEW_COLOR = AddToDiagram.NEW_COLOR;
  /** The default colour of a new link, as Slyum 5.x. */
  public static final Rgb NEW_LINK_COLOR = AddToDiagram.NEW_LINK_COLOR;
  /** The default colour of a new note, as Slyum 5.x (light yellow). */
  public static final Rgb NEW_NOTE_COLOR = Rgb.parse("#fffee0");
  /** The colour of the dots of the grid on a light background, as the automatic colour of Slyum 5.x. */
  public static final Rgb GRID_ON_LIGHT = Rgb.of(100, 100, 100);
  /** The colour of the dots of the grid on a dark background. */
  public static final Rgb GRID_ON_DARK = Rgb.of(200, 200, 200);
  /** The distance between the dots of the grid, on the screen, under which they are not drawn. */
  private static final double MIN_GRID_STEP = 4;
  /** The distance from the top left corner of the visible part of the diagram where an element is added. */
  public static final double ADD_OFFSET = 100;
  /** The factor giving the half of a length. */
  private static final double HALF = 0.5;
  /** The number of clicks of a double-click. */
  private static final int DOUBLE_CLICK = 2;
  /** The number of points of a route without bend: its two ends. */
  private static final int ENDS = 2;
  /** The prefix of the keys of the names of the actions adding an element. */
  private static final String ACTION_ADD = "action.add.";
  /** The key of the name of the action renaming an element. */
  private static final String ACTION_RENAME = "action.rename";
  /** The format of the identifier of an element of the model dragged from the tree of the project. */
  public static final DataFormat ELEMENT = new DataFormat("application/x-slyum-element");

  /** The canvas. */
  private final Canvas canvas = new Canvas();
  /** The content of the scroll pane: the canvas and the field of inline edition. */
  private final Pane content = new Pane(canvas);
  /** The measure of the texts. */
  private final FxTextMeasurer measurer;
  /** Gives the texts of the user interface by key. */
  private final UnaryOperator<String> texts;
  /** Records the end of an action, by the key of its name. */
  private final java.util.function.Consumer<String> recorder;
  /** Opens the colour chooser and gives the colour chosen, for a list of selections. */
  private final BiConsumer<Rgb, java.util.function.Consumer<Rgb>> colorChooser;
  /** The currentTool. */
  private final ObjectProperty<Tool> currentTool = new SimpleObjectProperty<>(this, "tool", Tool.CURSOR);
  /** The zoomFactor. */
  private final DoubleProperty zoomFactor = new SimpleDoubleProperty(this, "zoom", 1);
  /** The selection. */
  private final ObservableList<Selected> selection = FXCollections.observableArrayList();
  /** The colours chosen last, offered by the context menu. */
  private final ObservableList<Rgb> recent = FXCollections.observableArrayList();
  /** The style of the drawing. */
  private DiagramStyle style;
  /** The project. */
  private Project project;
  /** The diagram. */
  private Diagram diagram;
  /** The figures laid out. */
  private ClassDiagramFigures figures;
  /** The gesture in progress. */
  private Gesture gesture = Gesture.NONE;
  /** The point where the gesture started, in the diagram. */
  private Point start = Point.ORIGIN;
  /** The current point of the gesture, in the diagram. */
  private Point current = Point.ORIGIN;
  /** The element where a link started, or -1. */
  private int linkSource = -1;
  /** {@code true} when a link started by a click waits for the click on its second element (issue #123). */
  private boolean linkPending;
  /** The classes chosen for an n-ary association by the tool {@link Tool#MULTI}. */
  private final MultiEnds multiEnds = new MultiEnds();
  /** The field of inline edition, or {@code null}. */
  private TextInputControl editor;
  /** The open context menu, or {@code null}. */
  private ContextMenu menu;
  /** The link or line whose route is shaped by the gesture {@link Gesture#BEND}, or {@code null}. */
  private Selected bendLine;
  /** The route being shaped by the gesture {@link Gesture#BEND}. */
  private List<Point> bendRoute = List.of();
  /** The index of the point of {@link #bendRoute} that the gesture moves. */
  private int bendIndex;
  /** {@code true} once the gesture {@link Gesture#BEND} moved its point. */
  private boolean bendMoved;
  /** {@code true} if the dots of the grid are drawn. */
  private boolean gridVisible = true;

  /**
   * Creates the view of a diagram.
   *
   * @param project the project of the diagram.
   * @param diagram the diagram.
   * @param style the style of the drawing.
   * @param measurer the measure of the texts.
   * @param texts gives the texts of the user interface by key.
   * @param recorder records the end of an action, by the key of its name.
   * @param colorChooser opens the colour chooser with a colour, and hands the colour chosen.
   */
  public DiagramView(final Project project, final Diagram diagram, final DiagramStyle style,
                     final FxTextMeasurer measurer, final UnaryOperator<String> texts,
                     final java.util.function.Consumer<String> recorder,
                     final BiConsumer<Rgb, java.util.function.Consumer<Rgb>> colorChooser) {
    this.project = project;
    this.diagram = diagram;
    this.style = style;
    this.measurer = measurer;
    this.texts = texts;
    this.recorder = recorder;
    this.colorChooser = colorChooser;
    setContent(content);
    setPannable(false);
    getStyleClass().add("diagram");
    canvas.setFocusTraversable(true);
    canvas.setAccessibleRole(AccessibleRole.LIST_VIEW);
    canvas.setAccessibleText(diagram.getName());
    canvas.addEventHandler(MouseEvent.MOUSE_PRESSED, this::pressed);
    canvas.addEventHandler(MouseEvent.MOUSE_DRAGGED, this::dragged);
    canvas.addEventHandler(MouseEvent.MOUSE_RELEASED, this::released);
    canvas.addEventHandler(MouseEvent.MOUSE_MOVED, this::moved);
    canvas.addEventHandler(MouseEvent.MOUSE_CLICKED, this::clicked);
    canvas.addEventHandler(ContextMenuEvent.CONTEXT_MENU_REQUESTED, this::contextMenu);
    canvas.addEventHandler(KeyEvent.KEY_PRESSED, this::keyPressed);
    canvas.setOnDragOver(event -> {
      if (event.getDragboard().hasContent(ELEMENT)) {
        event.acceptTransferModes(TransferMode.COPY);
        event.consume();
      }
    });
    canvas.setOnDragDropped(event -> {
      event.setDropCompleted(drop(event.getDragboard().getContent(ELEMENT), new Point(
          event.getX() / zoomFactor.get(), event.getY() / zoomFactor.get())));
      event.consume();
    });
    addEventFilter(ScrollEvent.SCROLL, this::scrolled);
    addEventFilter(ZoomEvent.ZOOM, this::pinched);
    zoomFactor.addListener((observable, before, after) -> refresh());
    viewportBoundsProperty().addListener((observable, before, after) -> resize());
    selection.addListener((javafx.collections.ListChangeListener<Selected>) change -> paint());
    currentTool.addListener((observable, before, after) -> {
      canvas.setCursor(after == Tool.CURSOR ? Cursor.DEFAULT : Cursor.CROSSHAIR);
      if (after != Tool.MULTI && multiEnds.clear()) {
        paint();
      }
    });
    refresh();
  }

  // *******************************************************************************************************************
  // Properties
  // *******************************************************************************************************************

  /**
   * Returns the currentTool.
   *
   * @return the property of the current currentTool.
   */
  public ObjectProperty<Tool> toolProperty() {
    return currentTool;
  }

  /**
   * Returns the zoomFactor.
   *
   * @return the property of the zoom, 1 for 100 %.
   */
  public DoubleProperty zoomProperty() {
    return zoomFactor;
  }

  /**
   * Returns the selection.
   *
   * @return the list of the selected elements and notes.
   */
  @SuppressWarnings("java:S2384")
  public ObservableList<Selected> selection() {
    return selection;
  }

  /**
   * Returns the colours chosen last, offered by the context menu, the most recent first.
   *
   * @return the modifiable list, set by the window.
   */
  @SuppressWarnings("java:S2384")
  public ObservableList<Rgb> recentColors() {
    return recent;
  }


  /**
   * Returns the diagram.
   *
   * @return the diagram shown.
   */
  public Diagram diagram() {
    return diagram;
  }

  /**
   * Returns the figures as laid out last.
   *
   * @return the figures.
   */
  public ClassDiagramFigures figures() {
    return figures;
  }

  /**
   * Returns the canvas, to give it the focus.
   *
   * @return the canvas.
   */
  public Canvas canvas() {
    return canvas;
  }

  /**
   * Shows another project and diagram, after undo or redo; the selection is cleared.
   *
   * @param newProject the project.
   * @param newDiagram the diagram.
   */
  public void show(final Project newProject, final Diagram newDiagram) {
    project = newProject;
    diagram = newDiagram;
    selection.clear();
    refresh();
  }

  /**
   * Changes the style of the drawing.
   *
   * @param newStyle the style.
   */
  public void setDiagramStyle(final DiagramStyle newStyle) {
    style = newStyle;
    refresh();
  }

  // *******************************************************************************************************************
  // Drawing
  // *******************************************************************************************************************

  /**
   * Lays out the figures of the diagram again, and redraws.
   */
  public void refresh() {
    figures = ClassDiagramFigures.layout(project, diagram, style, measurer);
    selection.removeIf(selected -> !exists(selected));
    resize();
  }

  /**
   * Tells whether a selection is still in the diagram, after a change.
   *
   * @param selected the selection.
   *
   * @return {@code true} if its element is shown, if its note exists, or if its line is drawn.
   */
  private boolean exists(final Selected selected) {
    return switch (selected.kind()) {
      case ELEMENT -> diagram.shows(selected.id());
      case NOTE -> selected.note() < diagram.getNotes().size();
      case LINE, NOTE_LINE -> lineOf(selected).isPresent();
    };
  }

  /**
   * Sizes the canvas to the drawing and to the viewport, then redraws.
   */
  private void resize() {
    final Rectangle drawing = figures.bounds();
    final double width = Math.max(getViewportBounds().getWidth(), (drawing.maxX() + MARGIN) * zoomFactor.get());
    final double height = Math.max(getViewportBounds().getHeight(), (drawing.maxY() + MARGIN) * zoomFactor.get());
    canvas.setWidth(width);
    canvas.setHeight(height);
    content.setPrefSize(width, height);
    paint();
  }

  /**
   * Draws the background, the grid, the figures and the selection.
   */
  void paint() {
    final FxPainter painter = new FxPainter(canvas.getGraphicsContext2D(), measurer);
    painter.save();
    painter.setFill(style.background());
    painter.fillRectangle(new Rectangle(0, 0, canvas.getWidth(), canvas.getHeight()));
    paintGrid();
    painter.scale(zoomFactor.get());
    figures.paint(painter);
    paintSelection(painter);
    multiEnds.paint(painter, figures, FxPainter.rgb(javafx.application.Platform.getPreferences().getAccentColor()),
                    SELECTION_WIDTH / zoomFactor.get());
    switch (gesture) {
      case RUBBER -> paintRubber(painter);
      case LINK -> {
        painter.setStroke(style.border(), 1, LineStyle.DASHED);
        painter.strokeLine(start, current);
      }
      default -> {
        // The other gestures draw nothing more.
      }
    }
    painter.restore();
  }

  /**
   * Draws the rubber band between the start and the current point of the gesture: a translucent blue rectangle with
   * a border of one pixel.
   *
   * @param painter the surface, at the scale of the zoom.
   */
  private void paintRubber(final FxPainter painter) {
    final Rectangle band = Rectangle.between(start, current);
    painter.setFill(Rgb.parse("#3478f6").withAlpha(RUBBER_ALPHA));
    painter.fillRectangle(band);
    painter.setStroke(Rgb.parse("#3478f6"), 1 / zoomFactor.get(), LineStyle.SOLID);
    painter.strokeRectangle(band);
  }

  /**
   * Draws the dots of the grid, one at each point where the elements snap, as Slyum 5.x: a pattern of one dot per
   * step of the grid, at the scale of the zoom, filling the canvas. Nothing is drawn when the grid is hidden, when the
   * diagram has no grid, or when the dots would be closer than {@value #MIN_GRID_STEP} pixels.
   */
  private void paintGrid() {
    final double step = diagram.getGridSize() * zoomFactor.get();
    if (!gridVisible || diagram.getGridSize() <= 0 || step < MIN_GRID_STEP) {
      return;
    }
    final int tile = (int) Math.ceil(step);
    final WritableImage dot = new WritableImage(tile, tile);
    dot.getPixelWriter().setArgb(0, 0, (style.background().isDark() ? GRID_ON_DARK : GRID_ON_LIGHT).argb());
    final GraphicsContext graphics = canvas.getGraphicsContext2D();
    graphics.setFill(new ImagePattern(dot, 0, 0, step, step, false));
    graphics.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
  }

  /**
   * Shows or hides the dots of the grid.
   *
   * @param visible {@code true} to draw them.
   */
  public void setGridVisible(final boolean visible) {
    gridVisible = visible;
    paint();
  }

  /**
   * Tells whether the dots of the grid are drawn.
   *
   * @return {@code true} if they are drawn.
   */
  public boolean isGridVisible() {
    return gridVisible;
  }

  /**
   * Changes the step of the grid of the diagram, where its elements snap, and records it.
   *
   * @param size the step, in pixels; 0 for no grid.
   */
  public void setGridSize(final int size) {
    if (size == diagram.getGridSize()) {
      return;
    }
    diagram.setGridSize(size);
    recorder.accept("action.grid");
    paint();
  }

  /**
   * Draws the frames of the selection, in the accent colour of the system, and the handles of resizing.
   *
   * @param painter the surface.
   */
  private void paintSelection(final FxPainter painter) {
    final Rgb accent = FxPainter.rgb(javafx.application.Platform.getPreferences().getAccentColor());
    painter.setStroke(accent, SELECTION_WIDTH / zoomFactor.get(), LineStyle.SOLID);
    painter.setFill(accent);
    for (final Selected selected : selection) {
      final Optional<Rectangle> bounds = boundsOf(selected);
      if (bounds.isPresent()) {
        painter.strokeRectangle(bounds.get().grow(SELECTION_WIDTH / zoomFactor.get()));
        if (resizable(selected)) {
          painter.fillRectangle(handle(bounds.get()));
        }
      } else {
        lineOf(selected).ifPresent(link -> {
          final double size = HANDLE / zoomFactor.get();
          for (final Point point : link.points()) {
            painter.fillRectangle(new Rectangle(point.x() - size * HALF, point.y() - size * HALF, size, size));
          }
        });
      }
    }
  }

  /**
   * Returns the bounds of a selected classifier, note or diamond.
   *
   * @param selected the selection.
   *
   * @return its bounds, those of the figure of a note (taller than the note if its text needs it); nothing for a
   *     link or a line.
   */
  private Optional<Rectangle> boundsOf(final Selected selected) {
    if (selected.is(Selected.Kind.NOTE)) {
      return Optional.of(figures.notes().get(selected.note()).bounds());
    }
    if (!selected.is(Selected.Kind.ELEMENT)) {
      return Optional.empty();
    }
    final EntityFigure entity = figures.entities().get(selected.id());
    if (entity != null) {
      return Optional.of(entity.bounds());
    }
    return Optional.ofNullable(figures.diamonds().get(selected.id()));
  }

  /**
   * Tells whether a selection can be resized: a classifier or a note.
   *
   * @param selected the selection.
   *
   * @return {@code true} if it has a handle of resizing.
   */
  private boolean resizable(final Selected selected) {
    return selected.is(Selected.Kind.NOTE)
           || (selected.is(Selected.Kind.ELEMENT) && figures.entities().containsKey(selected.id()));
  }

  /**
   * Returns the figure of a selected link or line, whose route the user shapes.
   *
   * @param selected the selection.
   *
   * @return the figure of a relation, of the line of an association class or of the line of a note; nothing for a
   *     classifier, a diamond or a note, or if it is not drawn.
   */
  private Optional<LinkFigure> lineOf(final Selected selected) {
    return switch (selected.kind()) {
      case ELEMENT -> figures.entities().containsKey(selected.id()) ? Optional.empty()
                                                                    : Optional.ofNullable(figures.links()
                                                                                                 .get(selected.id()));
      case LINE -> Optional.ofNullable(figures.links().get(selected.id()));
      case NOTE_LINE -> Optional.ofNullable(figures.noteLines().get(new ClassDiagramFigures.NoteLine(
          selected.note(), selected.link())));
      case NOTE -> Optional.empty();
    };
  }

  /**
   * Returns the layout of the route of a selected link or line.
   *
   * @param selected the selection.
   *
   * @return the layout of a relation or of the line of an association class, the route of the line of a note;
   *     nothing for a classifier, a diamond or a note.
   */
  private Optional<EdgeLayout> routeOf(final Selected selected) {
    if (selected.is(Selected.Kind.NOTE_LINE)) {
      return Optional.of(diagram.getNotes().get(selected.note()).links().get(selected.link()).route());
    }
    return diagram.edge(selected.id());
  }

  /**
   * Changes the layout of the route of a selected link or line.
   *
   * @param selected the selection: a relation, the line of an association class or of a note.
   * @param edge the new layout.
   */
  private void putRoute(final Selected selected, final EdgeLayout edge) {
    if (!selected.is(Selected.Kind.NOTE_LINE)) {
      diagram.putEdge(selected.id(), edge);
      return;
    }
    final Note note = diagram.getNotes().get(selected.note());
    final List<Note.Link> links = new ArrayList<>(note.links());
    links.set(selected.link(), new Note.Link(links.get(selected.link()).elementId(), edge));
    diagram.setNote(selected.note(), note.withLinks(links));
  }

  /**
   * Returns the handle of resizing of bounds: a square at the bottom right corner.
   *
   * @param bounds the bounds.
   *
   * @return the handle, in the units of the diagram.
   */
  private Rectangle handle(final Rectangle bounds) {
    final double size = HANDLE / zoomFactor.get();
    return new Rectangle(bounds.maxX() - size * HALF, bounds.maxY() - size * HALF, size, size);
  }

  // *******************************************************************************************************************
  // Mouse
  // *******************************************************************************************************************

  /**
   * Converts a position of the mouse into a point of the diagram.
   *
   * @param event the event.
   *
   * @return the point, in the units of the diagram.
   */
  private Point point(final MouseEvent event) {
    return new Point(event.getX() / zoomFactor.get(), event.getY() / zoomFactor.get());
  }

  /**
   * Starts a gesture: creation, link, resizing, moving or rubber band. The event is consumed, so that the scroll pane
   * does not take the focus from a field of edition opened by the gesture.
   *
   * @param event the event.
   */
  private void pressed(final MouseEvent event) {
    event.consume();
    hideMenu();
    canvas.requestFocus();
    commitEdit();
    if (event.getButton() != MouseButton.PRIMARY) {
      return;
    }
    start = point(event);
    current = start;
    final Tool tool = currentTool.get();
    if (tool.isLink()) {
      pressedWithLink();
    } else if (tool == Tool.MULTI) {
      figures.hit(start).ifPresent(chosen -> multiEnds.toggle(chosen, project.getModel()));
      paint();
    } else if (tool == Tool.CURSOR) {
      pressedWithCursor(event.isShiftDown() || event.isShortcutDown());
    } else {
      create(start);
    }
  }

  /**
   * Starts or ends a link at the point pressed: a link waiting for its second element (issue #123) ends there;
   * otherwise the drawing of a link starts from the classifier, the link or the note pressed (a note being encoded
   * as {@code NOTE_SOURCE - index} in {@link #linkSource}), and no gesture starts elsewhere.
   */
  private void pressedWithLink() {
    if (linkPending) {
      linkPending = false;
      gesture = Gesture.NONE;
      link(start);
      paint();
      return;
    }
    final Optional<ClassDiagramFigures.Hit> hit = figures.hit(start);
    linkSource = hit.map(ClassDiagramFigures.Hit::elementId).orElse(-1);
    final boolean onNote = hit.filter(ClassDiagramFigures.NoteHit.class::isInstance).isPresent();
    gesture = (linkSource >= 0 || onNote) ? Gesture.LINK : Gesture.NONE;
    if (hit.orElse(null) instanceof ClassDiagramFigures.NoteHit(final int index)) {
      linkSource = NOTE_SOURCE - index;
    }
  }

  /**
   * Starts a gesture of the cursor at the point pressed, by order of priority: shaping the route of a selected link,
   * resizing with a handle, a rubber band on the background, or moving the element pressed after selecting it.
   *
   * @param extend {@code true} if Shift or Shortcut is down: the selection is extended instead of replaced, and no
   *     route is shaped.
   */
  private void pressedWithCursor(final boolean extend) {
    final Optional<ClassDiagramFigures.Hit> hit = figures.hit(start);
    if (!extend && startBend(start, hit.orElse(null))) {
      gesture = Gesture.BEND;
      return;
    }
    final Optional<Selected> resized = resizableAt(start);
    if (resized.isPresent()) {
      selection.setAll(resized.get());
      gesture = Gesture.RESIZE;
      return;
    }
    if (hit.isEmpty()) {
      if (!extend) {
        selection.clear();
      }
      gesture = Gesture.RUBBER;
      return;
    }
    select(selectionOf(hit.get()), extend);
    gesture = Gesture.MOVE;
  }

  /**
   * Returns the first selection whose handle of resizing is under a point.
   *
   * @param point the point, in the diagram.
   *
   * @return the classifier or the note whose handle, grown by its size, contains the point; nothing otherwise.
   */
  private Optional<Selected> resizableAt(final Point point) {
    return selection.stream().filter(this::resizable)
                    .filter(selected -> boundsOf(selected).map(this::handle)
                        .filter(box -> box.grow(HANDLE / zoomFactor.get()).contains(point)).isPresent())
                    .findFirst();
  }

  /**
   * Selects an element pressed: toggles it in the selection when it is extended, otherwise selects it alone unless
   * it is selected already (so that a selection of several elements can be moved together).
   *
   * @param selected the element, note or line pressed.
   * @param extend {@code true} if Shift or Shortcut is down.
   */
  private void select(final Selected selected, final boolean extend) {
    if (extend) {
      if (!selection.remove(selected)) {
        selection.add(selected);
      }
      return;
    }
    if (!selection.contains(selected)) {
      selection.setAll(selected);
    }
  }

  /**
   * Continues a gesture.
   *
   * @param event the event.
   */
  private void dragged(final MouseEvent event) {
    final Point point = point(event);
    switch (gesture) {
      case MOVE -> {
        final Point snapped = snap(point);
        final Point previous = snap(current);
        moveSelection(snapped.x() - previous.x(), snapped.y() - previous.y());
      }
      case RESIZE -> resizeSelection(snap(point));
      case BEND -> moveBend(snap(point));
      case RUBBER, LINK -> paint();
      default -> {
        // No gesture to continue.
      }
    }
    linkPending = false;
    current = point;
    if (gesture == Gesture.RUBBER || gesture == Gesture.LINK) {
      paint();
    }
  }

  /**
   * Ends a gesture: records a move or a resizing, selects the elements of a rubber band, creates a link.
   *
   * @param event the event.
   */
  private void released(final MouseEvent event) {
    final Gesture ended = gesture;
    gesture = Gesture.NONE;
    current = point(event);
    switch (ended) {
      case MOVE -> endMove();
      case RESIZE -> recorder.accept("action.resize");
      case BEND -> endBend();
      case RUBBER -> selectIn(Rectangle.between(start, current));
      case LINK -> endLink();
      default -> {
        // No gesture to end.
      }
    }
    paint();
  }

  /**
   * Ends a move of the selection: records it, unless the pointer came back to its start.
   */
  private void endMove() {
    if (!current.equals(start)) {
      recorder.accept("action.move");
    }
  }

  /**
   * Ends the drawing of a link at the current point: a click (the pointer barely moved) waits for the click on the
   * second element (issue #123); a drag creates the link at once.
   */
  private void endLink() {
    if (current.distance(start) * zoomFactor.get() < HANDLE) {
      linkPending = true;
      gesture = Gesture.LINK;
    } else {
      link(current);
    }
  }

  /**
   * Shows the cursor of resizing over a handle, or follows the pointer while a link waits for its second element.
   *
   * @param event the event.
   */
  private void moved(final MouseEvent event) {
    if (linkPending) {
      current = point(event);
      paint();
      return;
    }
    if (currentTool.get() != Tool.CURSOR) {
      return;
    }
    canvas.setCursor(resizableAt(point(event)).isPresent() ? Cursor.SE_RESIZE : Cursor.DEFAULT);
  }

  /**
   * Opens the inline edition on a double-click.
   *
   * @param event the event.
   */
  private void clicked(final MouseEvent event) {
    if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == DOUBLE_CLICK
        && currentTool.get() == Tool.CURSOR) {
      edit(point(event));
    }
  }

  /**
   * Zooms with Shortcut and the wheel (DESIGN.md §7).
   *
   * @param event the event.
   */
  private void scrolled(final ScrollEvent event) {
    if (event.isShortcutDown() && !Doubles.isZero(event.getDeltaY())) {
      zoomBy((event.getDeltaY() > 0) ? ZOOM_STEP : (1 / ZOOM_STEP));
      event.consume();
    }
  }

  /**
   * Zooms with a pinch of a touchpad or of a touch screen (DESIGN.md §7).
   *
   * @param event the event, with the factor of the pinch since its previous event.
   */
  private void pinched(final ZoomEvent event) {
    zoomBy(event.getZoomFactor());
    event.consume();
  }

  /**
   * Multiplies the zoom, within its bounds.
   *
   * @param factor the factor.
   */
  public void zoomBy(final double factor) {
    zoomFactor.set(Math.clamp(zoomFactor.get() * factor, MIN_ZOOM, MAX_ZOOM));
  }

  /**
   * Zooms so that the whole drawing fits in the viewport, at most 100 %.
   */
  public void zoomToFit() {
    final Rectangle drawing = figures.bounds();
    if (Doubles.isZero(drawing.width()) || Doubles.isZero(drawing.height())) {
      zoomFactor.set(1);
      return;
    }
    final double fit = Math.min(getViewportBounds().getWidth() / (drawing.maxX() + HANDLE),
                                getViewportBounds().getHeight() / (drawing.maxY() + HANDLE));
    zoomFactor.set(Math.clamp(fit, MIN_ZOOM, 1));
  }

  /**
   * Snaps a point to the grid of the diagram.
   *
   * @param point the point.
   *
   * @return the point snapped, or the point itself without grid.
   */
  private Point snap(final Point point) {
    return diagram.getGridSize() > 0 ? point.snap(diagram.getGridSize()) : point;
  }

  // *******************************************************************************************************************
  // Selection
  // *******************************************************************************************************************

  /**
   * Returns the selection of a hit.
   *
   * @param hit the hit.
   *
   * @return the selection of its element, of its note, of the line of a note, or of the dashed line of an association
   *     class (the line itself, not the class).
   */
  private Selected selectionOf(final ClassDiagramFigures.Hit hit) {
    return switch (hit) {
      case ClassDiagramFigures.NoteHit(final int index) -> Selected.note(index);
      case ClassDiagramFigures.NoteLineHit(final int note, final int link) -> Selected.noteLine(note, link);
      case ClassDiagramFigures.LinkHit(final int id, var _) when project.getModel().find(id).orElse(null)
                                                                       instanceof AssociationClass -> Selected.line(id);
      default -> Selected.element(hit.elementId());
    };
  }

  /**
   * Selects the classifiers, diamonds and notes inside a rectangle, added to the selection.
   *
   * @param band the rectangle of the rubber band.
   */
  private void selectIn(final Rectangle band) {
    final Set<Selected> selected = new LinkedHashSet<>(selection);
    figures.entities().forEach((id, figure) -> {
      if (band.contains(figure.bounds())) {
        selected.add(Selected.element(id));
      }
    });
    figures.diamonds().forEach((id, bounds) -> {
      if (band.contains(bounds)) {
        selected.add(Selected.element(id));
      }
    });
    final List<NoteFigure> notes = figures.notes();
    for (int index = 0; index < notes.size(); index++) {
      if (band.contains(notes.get(index).bounds())) {
        selected.add(Selected.note(index));
      }
    }
    selection.setAll(selected);
  }

  /**
   * Selects every classifier, diamond and note of the diagram.
   */
  public void selectAll() {
    selectIn(new Rectangle(-Double.MAX_VALUE * HALF, -Double.MAX_VALUE * HALF, Double.MAX_VALUE,
                           Double.MAX_VALUE));
    figures.links().keySet().forEach(id -> selection.add(Selected.element(id)));
  }

  /**
   * Returns the elements of the model selected.
   *
   * @return the elements, in the order of the selection.
   */
  public List<UmlElement> selectedElements() {
    final ClassModel model = project.getModel();
    return selection.stream().filter(selected -> selected.is(Selected.Kind.ELEMENT))
                    .map(selected -> model.find(selected.id()))
                    .flatMap(Optional::stream).toList();
  }

  /**
   * Selects an element of the model, if the diagram shows it, and centres the diagram on it.
   *
   * @param id the identifier of the element.
   */
  public void reveal(final int id) {
    if (!diagram.shows(id)) {
      return;
    }
    selection.setAll(Selected.element(id));
    boundsOf(Selected.element(id)).ifPresent(bounds -> centerOn(bounds, false));
  }

  /**
   * Scrolls the diagram so that a rectangle is at the centre of the visible part ({@link Scrolling}).
   *
   * @param bounds the rectangle, in the diagram.
   * @param smooth {@code true} for a smooth scroll (DESIGN.md §9), {@code false} at once.
   */
  public void centerOn(final Rectangle bounds, final boolean smooth) {
    final Point center = bounds.center();
    Scrolling.center(this, canvas.getWidth(), canvas.getHeight(),
                     new Point(center.x() * zoomFactor.get(), center.y() * zoomFactor.get()), smooth);
  }

  /**
   * Adds an element of the model that this diagram does not show ({@link AddToDiagram}) near the top left corner of
   * the visible part of the diagram, records it and selects it; selects it when the diagram shows it already.
   *
   * @param element a classifier or a relation of the model.
   *
   * @return what happened.
   */
  public AddToDiagram.Result addExisting(final UmlElement element) {
    return addExisting(element, new Point(
        (getHvalue() * Math.max(0, canvas.getWidth() - getViewportBounds().getWidth())) / zoomFactor.get()
        + ADD_OFFSET,
        (getVvalue() * Math.max(0, canvas.getHeight() - getViewportBounds().getHeight())) / zoomFactor.get()
        + ADD_OFFSET));
  }

  /**
   * Adds an element of the model that this diagram does not show ({@link AddToDiagram}) at a point, snapped to the
   * grid, records it and selects it; selects it when the diagram shows it already.
   *
   * @param element a classifier or a relation of the model.
   * @param at the top left corner of a classifier.
   *
   * @return what happened.
   */
  public AddToDiagram.Result addExisting(final UmlElement element, final Point at) {
    final AddToDiagram.Result result = AddToDiagram.add(project, diagram, element, snap(at));
    if (result == AddToDiagram.Result.ADDED) {
      recorder.accept("action.add.existing");
      refresh();
    }
    reveal(element.getId());
    return result;
  }

  /**
   * Adds the element dropped from the tree of the project at a point.
   *
   * @param content the content dropped: the identifier of an element of the model.
   * @param point the point of the drop, in the diagram.
   *
   * @return {@code true} if the element is added.
   */
  boolean drop(final Object content, final Point point) {
    return content instanceof Integer id && project.getModel().find(id).map(
        element -> addExisting(element, point) == AddToDiagram.Result.ADDED).orElse(false);
  }

  // *******************************************************************************************************************
  // Moving and resizing
  // *******************************************************************************************************************

  /**
   * Moves the selected classifiers, diamonds and notes, and the grips of the links between moved nodes.
   *
   * @param dx the horizontal offset.
   * @param dy the vertical offset.
   */
  void moveSelection(final double dx, final double dy) {
    if (Doubles.isZero(dx) && Doubles.isZero(dy)) {
      return;
    }
    final Set<Integer> moved = new LinkedHashSet<>();
    final Set<Integer> notes = new LinkedHashSet<>();
    for (final Selected selected : List.copyOf(selection)) {
      switch (selected.kind()) {
        case NOTE -> {
          final Note note = diagram.getNotes().get(selected.note());
          diagram.setNote(selected.note(), note.withBounds(note.bounds().translate(dx, dy)));
          notes.add(selected.note());
        }
        case ELEMENT -> moveElement(selected.id(), dx, dy, moved);
        default -> {
          // A link or a line follows its ends, it does not move alone.
        }
      }
    }
    rerouteLinks(moved, notes, dx, dy);
    refresh();
  }

  /**
   * Moves a selected element: a classifier (remembered as moved, for its links) or the diamond of an n-ary
   * association, whose lines are drawn again from scratch; a relation has no position of its own.
   *
   * @param id the identifier of the element.
   * @param dx the horizontal offset.
   * @param dy the vertical offset.
   * @param moved the identifiers of the classifiers moved, to which the classifier is added.
   */
  private void moveElement(final int id, final double dx, final double dy, final Set<Integer> moved) {
    final Optional<NodeLayout> node = diagram.node(id);
    if (node.isPresent()) {
      diagram.putNode(id, node.get().withBounds(node.get().bounds().translate(dx, dy)));
      moved.add(id);
      return;
    }
    diagram.multi(id).ifPresent(multi -> {
      final Rectangle bounds = figures.diamonds().getOrDefault(id, multi.bounds());
      diagram.putMulti(id, multi.withBounds(bounds.translate(dx, dy)).withLines(Map.of()));
    });
  }

  /**
   * Updates the routes of the links of moved classifiers and notes, as the magnetic grips of Slyum 5.x: a link
   * between two moved elements moves with them, with its labels; the end of another link at a moved element follows
   * it (the diagram brings it back on the border), with the labels of that end, and its bends stay where they are.
   *
   * @param moved the identifiers of the classifiers moved.
   * @param notes the positions of the notes moved.
   * @param dx the horizontal offset.
   * @param dy the vertical offset.
   */
  private void rerouteLinks(final Set<Integer> moved, final Set<Integer> notes, final double dx, final double dy) {
    for (final Map.Entry<Integer, EdgeLayout> entry : diagram.getEdges().entrySet()) {
      final UmlElement element = project.getModel().find(entry.getKey()).orElse(null);
      final boolean first = element instanceof Relation relation && moved.contains(relation.getSource().getId());
      final boolean last = element instanceof Relation relation ? moved.contains(relation.getTarget().getId())
                                                                : moved.contains(entry.getKey());
      final EdgeLayout edge = EdgeMoves.followed(entry.getValue(), first, last, dx, dy);
      if (!edge.equals(entry.getValue())) {
        diagram.putEdge(entry.getKey(), edge);
      }
    }
    for (int index = 0; index < diagram.getNotes().size(); index++) {
      final Note note = diagram.getNotes().get(index);
      final boolean first = notes.contains(index);
      final List<Note.Link> links = note.links().stream().map(link -> new Note.Link(
          link.elementId(), EdgeMoves.followed(link.route(), first, moved.contains(link.elementId()), dx, dy)))
                                            .toList();
      if (!links.equals(note.links())) {
        diagram.setNote(index, note.withLinks(links));
      }
    }
  }



  // *******************************************************************************************************************
  // Routes of the links
  // *******************************************************************************************************************

  /**
   * Starts shaping the route of a selected link or line, as Slyum 5.x: on one of its points (a bend or an end), or on
   * one of its segments, where a new bend is inserted. The route is written to the layout only once the point moves.
   *
   * @param point the point pressed, in the diagram.
   * @param hit what is under the point, or {@code null} for nothing.
   *
   * @return {@code true} if the point is on a point or on a segment of a selected link or line.
   */
  private boolean startBend(final Point point, final ClassDiagramFigures.Hit hit) {
    final double reach = HANDLE / zoomFactor.get();
    final Optional<Selected> pressed = Optional.ofNullable(hit)
        .filter(found -> !(found instanceof ClassDiagramFigures.LinkHit link && link.label().isPresent()))
        .map(this::selectionOf);
    for (final Selected selected : selection) {
      final Optional<LinkFigure> link = lineOf(selected);
      if (link.isEmpty()) {
        continue;
      }
      final List<Point> route = link.get().points();
      for (int index = 0; index < route.size(); index++) {
        if (route.get(index).distance(point) <= reach) {
          beginBend(selected, route, index);
          return true;
        }
      }
      if (pressed.filter(selected::equals).isPresent()) {
        final int segment = EdgeMoves.segmentAt(route, point);
        final List<Point> bent = new ArrayList<>(route);
        bent.add(segment, point);
        beginBend(selected, bent, segment);
        return true;
      }
    }
    return false;
  }

  /**
   * Remembers the route shaped by a gesture.
   *
   * @param line the link or line.
   * @param route its route, as drawn.
   * @param index the index of the point moved.
   */
  private void beginBend(final Selected line, final List<Point> route, final int index) {
    bendLine = line;
    bendRoute = new ArrayList<>(route);
    bendIndex = index;
    bendMoved = false;
  }



  /**
   * Moves the point of the route being shaped.
   *
   * @param point the new place of the point, on the grid.
   */
  private void moveBend(final Point point) {
    bendRoute.set(bendIndex, point);
    bendMoved = true;
    putRoute(bendLine, routeOf(bendLine).orElseThrow().withPoints(bendRoute));
    refresh();
  }

  /**
   * Ends the shaping of a route: tidies it ({@link Routes#tidy}) and records the action, if the point moved.
   */
  private void endBend() {
    if (bendMoved) {
      final LinkFigure link = lineOf(bendLine).orElseThrow();
      final Rectangle[] nodes = EdgeMoves.nodesOf(figures, diagram, project.getModel(), bendLine, link);
      putRoute(bendLine, routeOf(bendLine).orElseThrow().withPoints(Routes.tidy(link.points(), nodes[0], nodes[1])));
      recorder.accept("action.bend");
      refresh();
    }
    bendLine = null;
  }

  /**
   * Adds a bend to the route of a link or line, on its segment closest to a point.
   *
   * @param line the link or line, drawn by the diagram.
   * @param point the point.
   */
  void addBend(final Selected line, final Point point) {
    final List<Point> route = new ArrayList<>(lineOf(line).orElseThrow().points());
    final int segment = EdgeMoves.segmentAt(route, point);
    route.add(segment, snap(LinkFigure.closest(point, route.get(segment - 1), route.get(segment))));
    putRoute(line, routeOf(line).orElseThrow().withPoints(route));
    recorder.accept("action.bend.add");
    refresh();
  }

  /**
   * Removes the bend of the route of a link or line closest to a point.
   *
   * @param line the link or line.
   * @param point the point.
   */
  void removeBend(final Selected line, final Point point) {
    final Optional<EdgeLayout> edge = routeOf(line);
    if (edge.isEmpty() || edge.get().points().size() <= ENDS) {
      return;
    }
    final List<Point> route = new ArrayList<>(edge.get().points());
    int closest = 1;
    for (int index = closest + 1; index < route.size() - 1; index++) {
      if (route.get(index).distance(point) < route.get(closest).distance(point)) {
        closest = index;
      }
    }
    route.remove(closest);
    putRoute(line, edge.get().withPoints(route));
    recorder.accept("action.bend.remove");
    refresh();
  }

  /**
   * Routes the selected generalizations automatically ({@link Routes#autopath}), as the "Autopath" of Slyum 5.x.
   */
  public void autopath() {
    boolean routed = false;
    for (final Selected selected : List.copyOf(selection)) {
      if (project.getModel().find(selected.id()).orElse(null) instanceof Inheritance inheritance) {
        autopath(inheritance);
        routed = true;
      }
    }
    if (routed) {
      recorder.accept("action.autopath");
      refresh();
    }
  }

  /**
   * Routes a generalization automatically.
   *
   * @param inheritance the generalization, whose classifiers the diagram shows.
   */
  private void autopath(final Inheritance inheritance) {
    final Map<Integer, EntityFigure> entities = figures.entities();
    final Rectangle child = entities.get(inheritance.getSource().getId()).bounds();
    final Rectangle parent = entities.get(inheritance.getTarget().getId()).bounds();
    diagram.edge(inheritance.getId()).ifPresent(edge -> diagram.putEdge(inheritance.getId(), edge.withPoints(
        Routes.autopath(child, parent))));
  }


  /**
   * Resizes the selected classifier (its width) or note (its size) to a corner.
   *
   * @param corner the new bottom right corner.
   */
  private void resizeSelection(final Point corner) {
    if (selection.isEmpty()) {
      return;
    }
    final Selected selected = selection.getFirst();
    final double minimum = 2 * HANDLE;
    if (selected.is(Selected.Kind.NOTE)) {
      final Note note = diagram.getNotes().get(selected.note());
      final Rectangle bounds = note.bounds();
      diagram.setNote(selected.note(), note.withBounds(bounds.resize(
          new Dimension(Math.max(minimum, corner.x() - bounds.x()), Math.max(minimum, corner.y() - bounds.y())))));
    } else {
      diagram.node(selected.id()).ifPresent(node -> {
        final Rectangle bounds = node.bounds();
        diagram.putNode(selected.id(), node.withBounds(bounds.resize(
            new Dimension(Math.max(minimum, corner.x() - bounds.x()), bounds.height()))));
      });
    }
    refresh();
  }

  // *******************************************************************************************************************
  // Creation
  // *******************************************************************************************************************

  /**
   * Creates a classifier or a note at a point with the current tool, then opens the edition of its name.
   *
   * @param point the point.
   */
  private void create(final Point point) {
    final Point location = snap(point);
    final Tool used = currentTool.get();
    currentTool.set(Tool.CURSOR);
    if (used == Tool.NOTE) {
      final int index = diagram.addNote(new Note("", Rectangle.of(location, NEW_NOTE), NEW_NOTE_COLOR, List.of()));
      recorder.accept("action.add.note");
      refresh();
      selection.setAll(Selected.note(index));
      edit(Rectangle.of(location, NEW_NOTE).center());
      return;
    }
    final ClassModel model = project.getModel();
    final int id = model.nextId();
    final Entity entity = switch (used) {
      case INTERFACE -> new InterfaceEntity(id, texts.apply("default.interface"));
      case ENUMERATION -> new EnumEntity(id, texts.apply("default.enumeration"));
      default -> new ClassEntity(id, texts.apply("default.class"));
    };
    model.add(entity);
    diagram.putNode(id, new NodeLayout(new Rectangle(location.x(), location.y(), NEW_WIDTH, 0), NEW_COLOR,
                                       EntityDisplay.DEFAULT));
    recorder.accept(ACTION_ADD + used.name().toLowerCase(java.util.Locale.ROOT));
    selection.setAll(Selected.element(id));
    refresh();
    figures.entities().get(id).lines().stream().filter(line -> line.index() == EntityFigure.NAME).findFirst()
           .ifPresent(line -> edit(line.bounds().center()));
  }

  /**
   * Ends the drawing of a link on a point: creates the relation, the association class or the link of a note between
   * the element where the drag started and the element under the point.
   *
   * @param point the point where the drag ended.
   */
  private void link(final Point point) {
    final Tool used = currentTool.get();
    currentTool.set(Tool.CURSOR);
    figures.hit(point).ifPresent(hit -> linkTo(used, hit, point));
  }

  /**
   * Creates the link of a tool between the element where the drag started and an element; the figures are laid out
   * again when the model rejects the link.
   *
   * @param used the tool of the link.
   * @param hit the element under the point where the drag ended.
   * @param point the point where the drag ended.
   *
   * @throws ModelException if the relation breaks a rule of UML (e.g. an interface inheriting from a class).
   */
  private void linkTo(final Tool used, final ClassDiagramFigures.Hit hit, final Point point) {
    try {
      if (used == Tool.NOTE_LINK) {
        linkNote(hit);
        return;
      }
      final ClassModel model = project.getModel();
      final Optional<Entity> source = model.find(linkSource).filter(Entity.class::isInstance)
                                           .map(Entity.class::cast);
      final Optional<Entity> target = model.find(hit.elementId()).filter(Entity.class::isInstance)
                                           .map(Entity.class::cast);
      if (source.isEmpty() || target.isEmpty()) {
        return;
      }
      final Relation relation = used.relation(model.nextId(), source.get(), target.get());
      model.add(relation);
      diagram.putEdge(relation.getId(), EdgeLayout.of(NEW_LINK_COLOR));
      if (used == Tool.ASSOCIATION_CLASS) {
        final AssociationClass associationClass = new AssociationClass(model.nextId(), texts.apply("default.class"),
                                                                       (Binary) relation);
        model.add(associationClass);
        final Point middle = source.get() == target.get() ? point : point.middle(start);
        diagram.putNode(associationClass.getId(), new NodeLayout(
            new Rectangle(middle.x() - NEW_WIDTH * HALF, middle.y() + MARGIN * HALF, NEW_WIDTH, 0), NEW_COLOR,
            EntityDisplay.DEFAULT));
        diagram.putEdge(associationClass.getId(), EdgeLayout.of(NEW_LINK_COLOR));
      }
      if (relation instanceof Inheritance inheritance) {
        autopath(inheritance);
      }
      recorder.accept(ACTION_ADD + used.name().toLowerCase(java.util.Locale.ROOT));
      selection.setAll(Selected.element(relation.getId()));
      refresh();
    } catch (final ModelException e) {
      refresh();
      throw e;
    }
  }

  /**
   * Creates the n-ary association of the classes chosen by the tool {@link Tool#MULTI} and selects it; with fewer than
   * three classes, nothing is created and the tool stays.
   */
  private void createMulti() {
    multiEnds.create(project.getModel(), diagram, NEW_LINK_COLOR).ifPresent(multi -> {
      currentTool.set(Tool.CURSOR);
      recorder.accept("action.add.multi");
      selection.setAll(Selected.element(multi.getId()));
      refresh();
    });
  }

  /**
   * Attaches the note where the drag started to an element.
   *
   * @param hit the element under the end of the drag.
   */
  private void linkNote(final ClassDiagramFigures.Hit hit) {
    final int target = hit.elementId();
    if (linkSource > NOTE_SOURCE || target < 0) {
      return;
    }
    final int index = NOTE_SOURCE - linkSource;
    final Note note = diagram.getNotes().get(index);
    final List<Note.Link> links = new ArrayList<>(note.links());
    links.add(new Note.Link(target, EdgeLayout.of(NEW_LINK_COLOR)));
    diagram.setNote(index, note.withLinks(links));
    recorder.accept("action.add.note_link");
    refresh();
  }

  /**
   * Adds a member to a classifier of the selection and opens its edition: an attribute, an operation or a literal.
   *
   * @param id the identifier of the classifier.
   * @param kind {@code attribute}, {@code method} or {@code value}.
   */
  void addMember(final int id, final String kind) {
    final Optional<UmlElement> element = project.getModel().find(id);
    if (element.isEmpty()) {
      return;
    }
    final Member member;
    if (element.get() instanceof EnumEntity enumeration) {
      final EnumValue value = new EnumValue(texts.apply("default.value"));
      enumeration.addValue(value);
      member = value;
    } else if ("method".equals(kind)) {
      final Method method = new Method(texts.apply("default.method"), Type.VOID, Visibility.PUBLIC);
      final SimpleEntity entity = (SimpleEntity) element.get();
      entity.addMethod(method);
      member = method;
    } else {
      final Attribute attribute = new Attribute(texts.apply("default.attribute"), new Type("int"));
      ((SimpleEntity) element.get()).addAttribute(attribute);
      member = attribute;
    }
    recorder.accept(ACTION_ADD + kind);
    refresh();
    final int index = ((Entity) element.get()).getMembers().indexOf(member);
    figures.entities().get(id).lines().stream().filter(line -> line.index() == index).findFirst()
           .ifPresent(line -> edit(line.bounds().center()));
  }

  // *******************************************************************************************************************
  // Inline edition
  // *******************************************************************************************************************

  /**
   * Opens the inline edition of what is at a point: the name or a member of a classifier, a label of a link, a note.
   *
   * @param point the point.
   */
  private void edit(final Point point) {
    final Optional<ClassDiagramFigures.Hit> hit = figures.hit(point);
    if (hit.isEmpty()) {
      return;
    }
    switch (hit.get()) {
      case ClassDiagramFigures.EntityHit(final int id, final Optional<EntityFigure.Line> line) ->
          line.filter(found -> found.index() != EntityFigure.STEREOTYPE).ifPresent(found -> editEntityLine(id, found));
      case ClassDiagramFigures.LinkHit link -> editLink(link);
      case ClassDiagramFigures.NoteHit(final int index) -> editNote(index);
      case ClassDiagramFigures.MultiHit _, ClassDiagramFigures.NoteLineHit _ -> {
        // The diamond and the line of a note have no text.
      }
    }
  }

  /**
   * Opens the edition of a line of a classifier.
   *
   * @param id the identifier of the classifier.
   * @param line the line.
   */
  private void editEntityLine(final int id, final EntityFigure.Line line) {
    final Entity entity = (Entity) project.getModel().find(id).orElseThrow();
    if (line.index() == EntityFigure.NAME) {
      open(new TextField(entity.getName()), line.bounds(), text -> entity.setName(Names.sanitize(text)),
           ACTION_RENAME);
      return;
    }
    final Member member = entity.getMembers().get(line.index());
    switch (member) {
      case Attribute attribute -> open(new TextField(attribute.toText().replace(" {const}", "")), line.bounds(),
                                       attribute::setText, "action.edit.attribute");
      case Method method -> open(new TextField(method.toText(ch.heig.sipa.slyum.model.uml14.ParametersView.DEFAULT,
                                                             true)), line.bounds(), method::setText,
                                 "action.edit.method");
      case EnumValue value -> open(new TextField(value.getValue()), line.bounds(),
                                   text -> value.setValue(Names.sanitize(text)), "action.edit.value");
    }
  }

  /**
   * Opens the edition of a label of a link: the name of an association or of a dependency, a role, a multiplicity.
   *
   * @param link the link and its label.
   */
  private void editLink(final ClassDiagramFigures.LinkHit link) {
    final Optional<UmlElement> element = project.getModel().find(link.id());
    if (element.isEmpty() || link.label().isEmpty()) {
      return;
    }
    final LinkFigure.Label label = link.label().get();
    switch (element.get()) {
      case Binary binary -> editBinaryLabel(binary, label);
      case Dependency dependency -> open(new TextField(dependency.getLabel()), label.bounds(), dependency::setLabel,
                                         ACTION_RENAME);
      default -> {
        // The other links have no label.
      }
    }
  }

  /**
   * Opens the edition of a label of a binary association: its name, the name of a role, or a multiplicity.
   *
   * @param binary the association.
   * @param label the label, with the end of its role or multiplicity.
   */
  private void editBinaryLabel(final Binary binary, final LinkFigure.Label label) {
    switch (label.kind()) {
      case NAME -> open(new TextField(binary.getName()), label.bounds(), binary::setName, ACTION_RENAME);
      case ROLE -> open(new TextField(binary.getRoles().get(label.end()).getName()), label.bounds(),
                        text -> binary.getRoles().get(label.end()).setName(Names.sanitize(text)), "action.edit.role");
      default -> open(new TextField(binary.getRoles().get(label.end()).getMultiplicity().toString()), label.bounds(),
                      text -> binary.getRoles().get(label.end()).setMultiplicity(Multiplicity.parse(text)),
                      "action.edit.multiplicity");
    }
  }

  /**
   * Opens the edition of the text of a note, on several lines, over the note: at least {@value #NOTE_EDITOR_WIDTH} by
   * {@value #NOTE_EDITOR_HEIGHT} pixels, so that the text stays readable whatever the size of the note.
   *
   * @param index the position of the note.
   */
  private void editNote(final int index) {
    final Note note = diagram.getNotes().get(index);
    final TextArea area = new TextArea(note.text());
    area.setWrapText(true);
    open(area, figures.notes().get(index).bounds(),
         text -> diagram.setNote(index, diagram.getNotes().get(index).withText(text)), "action.edit.note");
    area.setPrefWidth(Math.max(area.getPrefWidth(), NOTE_EDITOR_WIDTH));
    area.setPrefHeight(Math.max(area.getPrefHeight(), NOTE_EDITOR_HEIGHT));
  }

  /**
   * Places a field of edition over a rectangle of the diagram and gives it the focus; Enter (Shortcut+Enter in a
   * note) or the loss of the focus applies the text, Escape cancels.
   *
   * @param field the field, holding the current text.
   * @param bounds the rectangle, in the units of the diagram.
   * @param apply applies the text typed; a {@link ModelException} keeps the field open with an error style.
   * @param actionKey the key of the name of the action, for the history.
   */
  private void open(final TextInputControl field, final Rectangle bounds,
                    final java.util.function.Consumer<String> apply, final String actionKey) {
    commitEdit();
    editor = field;
    field.getStyleClass().add("inline-editor");
    field.setUserData(new Object[] {apply, actionKey});
    field.relocate(bounds.x() * zoomFactor.get(), bounds.y() * zoomFactor.get());
    field.setPrefWidth(Math.max(bounds.width() * zoomFactor.get(), HANDLE * HANDLE));
    if (field instanceof TextArea) {
      field.setPrefHeight(Math.max(bounds.height() * zoomFactor.get(), HANDLE * HANDLE));
    }
    field.setAccessibleText(texts.apply(actionKey));
    field.addEventHandler(KeyEvent.KEY_PRESSED, event -> editorKeyPressed(field, event));
    field.focusedProperty().addListener((observable, before, focused) -> {
      if (Boolean.FALSE.equals(focused) && editor == field) {
        commitEdit();
      }
    });
    content.getChildren().add(field);
    field.requestFocus();
    field.selectAll();
  }

  /**
   * Handles a key of a field of edition: Escape cancels; Enter applies the text of a field of one line, Shortcut+Enter
   * that of a note (Enter alone starts a new line of the note).
   *
   * @param field the field of edition.
   * @param event the key pressed, consumed when it cancels or applies.
   */
  private void editorKeyPressed(final TextInputControl field, final KeyEvent event) {
    if (event.getCode() == KeyCode.ESCAPE) {
      cancelEdit();
      event.consume();
      return;
    }
    if (event.getCode() == KeyCode.ENTER && (field instanceof TextField || event.isShortcutDown())) {
      commitEdit();
      event.consume();
    }
  }

  /**
   * Applies the text of the field of edition and closes it, unless the text is rejected by the model.
   */
  @SuppressWarnings("unchecked")
  public void commitEdit() {
    if (editor == null) {
      return;
    }
    final TextInputControl field = editor;
    final Object[] data = (Object[]) field.getUserData();
    try {
      ((java.util.function.Consumer<String>) data[0]).accept(field.getText());
    } catch (final ModelException e) {
      field.getStyleClass().add("error");
      field.setTooltip(new javafx.scene.control.Tooltip(texts.apply("error.validation." + e.getError().name())));
      return;
    }
    editor = null;
    content.getChildren().remove(field);
    widenToContent();
    recorder.accept((String) data[1]);
    refresh();
    canvas.requestFocus();
  }

  /**
   * Widens the selected classifiers whose texts no longer fit, after an edition (issue #115); a classifier is never
   * narrowed automatically, its width being chosen by the user.
   */
  private void widenToContent() {
    for (final Selected selected : elements()) {
      diagram.node(selected.id()).ifPresent(node -> project.getModel().find(selected.id())
          .filter(Entity.class::isInstance).map(Entity.class::cast).ifPresent(entity -> {
            final double preferred = EntityFigure.preferredWidth(entity, node, project.getDisplay(), style, measurer);
            if (preferred > node.bounds().width()) {
              diagram.putNode(selected.id(), node.withBounds(node.bounds().resize(
                  new Dimension(preferred, node.bounds().height()))));
            }
          }));
    }
  }

  /**
   * Closes the field of edition without applying its text.
   */
  private void cancelEdit() {
    if (editor != null) {
      content.getChildren().remove(editor);
      editor = null;
      canvas.requestFocus();
    }
  }

  // *******************************************************************************************************************
  // Keyboard and context menu
  // *******************************************************************************************************************

  /**
   * Handles the keys of the diagram (DESIGN.md §10): the letters of the tools, Escape, the arrows, F2 and Enter.
   *
   * @param event the event.
   */
  private void keyPressed(final KeyEvent event) {
    if (event.isShortcutDown() || event.isAltDown()) {
      return;
    }
    final double step = keyStep(event.isShiftDown());
    switch (event.getCode()) {
      case ESCAPE -> escape();
      case LEFT -> moveByKey(-step, 0);
      case RIGHT -> moveByKey(step, 0);
      case UP -> moveByKey(0, -step);
      case DOWN -> moveByKey(0, step);
      case ENTER -> enter();
      case F2 -> selection.stream().findFirst().ifPresent(this::editSelected);
      default -> {
        chooseTool(event);
        return;
      }
    }
    event.consume();
  }

  /**
   * Returns the distance of a move of the selection by an arrow key.
   *
   * @param large {@code true} if Shift is down.
   *
   * @return the square of the default step of the grid with Shift; otherwise the step of the grid, at least 1.
   */
  private double keyStep(final boolean large) {
    if (large) {
      return Diagram.DEFAULT_GRID * Diagram.DEFAULT_GRID;
    }
    return Math.max(1, diagram.getGridSize());
  }

  /**
   * Cancels everything in progress with Escape: the link waiting for its second element, the gesture, the tool (back
   * to the cursor) and the selection.
   */
  private void escape() {
    linkPending = false;
    gesture = Gesture.NONE;
    currentTool.set(Tool.CURSOR);
    selection.clear();
  }

  /**
   * Handles Enter: creates the n-ary association with the tool {@link Tool#MULTI}, otherwise opens the edition of the
   * first selection.
   */
  private void enter() {
    if (currentTool.get() == Tool.MULTI) {
      createMulti();
    } else {
      selection.stream().findFirst().ifPresent(this::editSelected);
    }
  }

  /**
   * Chooses the tool whose letter is pressed, if any, and consumes the event then.
   *
   * @param event the key pressed.
   */
  private void chooseTool(final KeyEvent event) {
    for (final Tool candidate : Tool.values()) {
      if (candidate.key() == event.getCode()) {
        currentTool.set(candidate);
        event.consume();
        return;
      }
    }
  }

  /**
   * Opens the edition of a selection from the keyboard: the name of a classifier, the text of a note; a link, a line or
   * a diamond has no edition from the keyboard.
   *
   * @param selected the selection.
   */
  private void editSelected(final Selected selected) {
    if (selected.is(Selected.Kind.NOTE)) {
      editNote(selected.note());
      return;
    }
    final EntityFigure entity = figures.entities().get(selected.id());
    if (selected.is(Selected.Kind.ELEMENT) && entity != null) {
      entity.lines().stream().filter(line -> line.index() == EntityFigure.NAME).findFirst()
            .ifPresent(line -> editEntityLine(selected.id(), line));
    }
  }

  /**
   * Moves the selection by the keyboard and records it.
   *
   * @param dx the horizontal offset.
   * @param dy the vertical offset.
   */
  private void moveByKey(final double dx, final double dy) {
    if (!selection.isEmpty()) {
      moveSelection(dx, dy);
      recorder.accept("action.move");
    }
  }

  /**
   * Hides the context menu, if it is open: a press on the diagram closes it, as everywhere else.
   */
  private void hideMenu() {
    if (menu != null) {
      menu.hide();
    }
  }

  /**
   * Shows the context menu of the element under the pointer (or of the selection, from the keyboard).
   *
   * @param event the event.
   */
  private void contextMenu(final ContextMenuEvent event) {
    hideMenu();
    final Point point = new Point(event.getX() / zoomFactor.get(), event.getY() / zoomFactor.get());
    final Optional<ClassDiagramFigures.Hit> hit = event.isKeyboardTrigger() ? Optional.empty() : figures.hit(point);
    hit.map(this::selectionOf).filter(selected -> !selection.contains(selected))
       .ifPresent(selection::setAll);
    if (selection.isEmpty()) {
      return;
    }
    final Selected first = selection.getFirst();
    final UmlElement element = first.is(Selected.Kind.ELEMENT) ? project.getModel().find(first.id()).orElse(null)
                                                               : null;
    final DiagramMenu items = new DiagramMenu(this, texts);
    items.element(first.id(), element);
    lineOf(first).ifPresent(link -> items.bends(
        first, event.isKeyboardTrigger() ? LinkFigure.middle(link.points()) : point,
        routeOf(first).map(edge -> edge.points().size() > ENDS).orElse(false), element instanceof Inheritance));
    items.colors(recent);
    items.removal(first);
    menu = items.menu();
    menu.show(canvas, event.getScreenX(), event.getScreenY());
    event.consume();
  }

  /**
   * Adjusts the width of the selected classifiers to their content, as Slyum 5.x.
   */
  public void adjustWidth() {
    for (final Selected selected : elements()) {
      diagram.node(selected.id()).ifPresent(node -> project.getModel().find(selected.id())
          .filter(Entity.class::isInstance).map(Entity.class::cast).ifPresent(entity -> diagram.putNode(
              selected.id(), node.withBounds(node.bounds().resize(new Dimension(
                  EntityFigure.preferredWidth(entity, node, project.getDisplay(), style, measurer),
                  node.bounds().height()))))));
    }
    recorder.accept("action.adjust.width");
    refresh();
  }

  /**
   * Opens the colour chooser and colours the selection.
   */
  public void chooseColor() {
    if (selection.isEmpty()) {
      return;
    }
    final Selected first = selection.getFirst();
    final Rgb initial = switch (first.kind()) {
      case NOTE -> diagram.getNotes().get(first.note()).color();
      case LINE, NOTE_LINE -> routeOf(first).map(EdgeLayout::color).orElse(NEW_LINK_COLOR);
      case ELEMENT -> diagram.node(first.id()).map(NodeLayout::color)
                             .or(() -> diagram.edge(first.id()).map(EdgeLayout::color)).orElse(NEW_COLOR);
    };
    colorChooser.accept(initial, this::applyColor);
  }

  /**
   * Colours the selection, if any.
   *
   * @param color the colour.
   */
  public void applyColor(final Rgb color) {
    if (selection.isEmpty()) {
      return;
    }
    recolor(color, color, color);
  }

  /**
   * Gives the selection back its default colour (issue #117).
   */
  public void resetColor() {
    recolor(NEW_COLOR, NEW_LINK_COLOR, NEW_NOTE_COLOR);
  }

  /**
   * Colours the selection and records it: a classifier, its links (the line of an association class with its class)
   * and the lines of the n-ary associations, a note, a line alone.
   *
   * @param nodeColor the colour of a classifier.
   * @param linkColor the colour of a link, of a line or of an n-ary association.
   * @param noteColor the colour of a note.
   */
  private void recolor(final Rgb nodeColor, final Rgb linkColor, final Rgb noteColor) {
    for (final Selected selected : List.copyOf(selection)) {
      switch (selected.kind()) {
        case NOTE -> diagram.setNote(selected.note(), diagram.getNotes().get(selected.note()).withColor(noteColor));
        case LINE, NOTE_LINE -> routeOf(selected).ifPresent(edge -> putRoute(selected, edge.withColor(linkColor)));
        default -> recolorElement(selected.id(), nodeColor, linkColor);
      }
    }
    recorder.accept("action.color");
    refresh();
  }

  /**
   * Colours an element of the diagram: its classifier, its link or the lines of its n-ary association, whichever the
   * diagram shows.
   *
   * @param id the identifier of the element.
   * @param nodeColor the colour of a classifier.
   * @param linkColor the colour of a link or of an n-ary association.
   */
  private void recolorElement(final int id, final Rgb nodeColor, final Rgb linkColor) {
    diagram.node(id).ifPresent(node -> diagram.putNode(id, node.withColor(nodeColor)));
    diagram.edge(id).ifPresent(edge -> diagram.putEdge(id, edge.withColor(linkColor)));
    diagram.multi(id).ifPresent(multi -> diagram.putMulti(id, multi.withColor(linkColor)));
  }

  /**
   * Returns the elements of the model selected.
   *
   * @return the selections of elements, in the order of the selection.
   */
  private List<Selected> elements() {
    return selection.stream().filter(selected -> selected.is(Selected.Kind.ELEMENT)).toList();
  }

  /**
   * Hides the selected elements from this diagram, they stay in the model and in the other diagrams, and removes the
   * selected notes; a line is not hidden alone.
   */
  public void hideSelection() {
    final List<Selected> selected = List.copyOf(selection);
    final List<Selected> elements = elements();
    selection.clear();
    removeNotes(selected);
    elements.forEach(item -> diagram.hide(item.id()));
    recorder.accept("action.hide");
    refresh();
  }

  /**
   * Duplicates the selected classifiers ({@link Duplicate}), records it and selects the copies.
   */
  public void duplicateSelection() {
    final List<Integer> copies = Duplicate.duplicate(project, diagram, elements().stream().map(Selected::id).toList());
    if (!copies.isEmpty()) {
      recorder.accept("action.duplicate");
      refresh();
      selection.setAll(copies.stream().map(Selected::element).toList());
    }
  }

  /**
   * Deletes the selected elements from the model (and so from every diagram), the selected notes and the selected
   * lines of notes; the line of an association class is not deleted alone.
   */
  public void deleteSelection() {
    final List<Selected> selected = List.copyOf(selection);
    final List<Selected> elements = elements();
    selection.clear();
    selected.stream().filter(item -> item.is(Selected.Kind.NOTE_LINE))
            .sorted(java.util.Comparator.comparingInt(Selected::link).reversed()).forEach(item -> {
              final Note note = diagram.getNotes().get(item.note());
              final List<Note.Link> links = new ArrayList<>(note.links());
              links.remove(item.link());
              diagram.setNote(item.note(), note.withLinks(links));
            });
    removeNotes(selected);
    elements.stream().map(item -> project.getModel().find(item.id())).flatMap(Optional::stream)
            .forEach(project.getModel()::remove);
    recorder.accept("action.delete");
    refresh();
  }

  /**
   * Removes the selected notes from the diagram, the last one first so that the positions stay valid.
   *
   * @param selected the selection.
   */
  private void removeNotes(final List<Selected> selected) {
    selected.stream().filter(item -> item.is(Selected.Kind.NOTE)).map(Selected::note)
            .sorted(java.util.Comparator.reverseOrder()).forEach(diagram::removeNote);
  }

}
