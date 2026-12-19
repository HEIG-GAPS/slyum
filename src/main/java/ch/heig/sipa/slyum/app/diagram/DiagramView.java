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
import ch.heig.sipa.slyum.model.uml.AssociationClass;
import ch.heig.sipa.slyum.model.uml.Property;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.Classifier;
import ch.heig.sipa.slyum.model.uml.ClassifierDisplay;
import ch.heig.sipa.slyum.model.uml.Enumeration;
import ch.heig.sipa.slyum.model.uml.EnumerationLiteral;
import ch.heig.sipa.slyum.model.uml.Interface;
import ch.heig.sipa.slyum.model.uml.Member;
import ch.heig.sipa.slyum.model.uml.Operation;
import ch.heig.sipa.slyum.model.uml.ModelException;
import ch.heig.sipa.slyum.model.uml.ValidationError;
import ch.heig.sipa.slyum.model.uml.SimpleClassifier;
import ch.heig.sipa.slyum.model.uml.Specialization;
import ch.heig.sipa.slyum.model.uml.Type;
import ch.heig.sipa.slyum.model.uml.Element;
import ch.heig.sipa.slyum.model.uml.Visibility;
import ch.heig.sipa.slyum.render.LineStyle;
import ch.heig.sipa.slyum.render.uml.ClassDiagramFigures;
import ch.heig.sipa.slyum.render.uml.DiagramStyle;
import ch.heig.sipa.slyum.render.uml.ClassifierFigure;
import ch.heig.sipa.slyum.render.uml.LinkFigure;
import ch.heig.sipa.slyum.render.uml.NoteFigure;
import ch.heig.sipa.slyum.render.uml.Routes;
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
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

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
  /** The width of a new classifier, as Slyum 5.x. */
  private static final double NEW_WIDTH = AddToDiagram.NEW_WIDTH;
  /** The size of a new note. */
  private static final Dimension NEW_NOTE = new Dimension(150, 60);
  /** The width of the frame of the selection. */
  private static final double SELECTION_WIDTH = 2;
  /** The opacity of the rubber band. */
  private static final int RUBBER_ALPHA = 48;
  /** The default colour of a new classifier, as Slyum 5.x (cream), unless the settings choose another one. */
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
  /**
   * The format of the identifier of an element of the model dragged from the tree of the project, written in decimal:
   * JavaFX turns back into an object only a text dropped, any other content arriving as bytes.
   */
  public static final DataFormat ELEMENT = new DataFormat("application/x-slyum-element");
  /** The identifier of an element dropped, in decimal, short enough to be an {@code int}. */
  private static final Pattern IDENTIFIER = Pattern.compile("\\d{1,9}");
  /** The start of the content of a note dragged from the tree of the project ({@link #ELEMENT}), before its id. */
  public static final String NOTE_PREFIX = "note:";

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
  private final BiConsumer<Rgb, java.util.function.Consumer<Optional<Rgb>>> colorChooser;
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
  /** The element grabbed by a move, placed on the grid, or {@code null} (a link grabbed). */
  private Grab grab;
  /** The element where a link started, or -1. */
  private int linkSource = -1;
  /** {@code true} when a link started by a click waits for the click on its second element (issue #123). */
  private boolean linkPending;
  /** The classes chosen for an n-ary association by the tool {@link Tool#MULTI}. */
  private final MultiEnds multiEnds = new MultiEnds();
  /** The field of inline edition, or {@code null}. */
  private TextInputControl editor;
  /** The shadow of the classifier that the tool chosen creates. */
  private final Ghost ghost = new Ghost();
  /** Chooses what a double-click edits. */
  private final InlineEdits edits = new InlineEdits(this, this::open);
  /** The open context menu, or {@code null}. */
  private ContextMenu menu;
  /** The gestures on the links and lines: shaping a route, moving a label. */
  private final LineDrags drags = new LineDrags(this);
  /** {@code true} if the dots of the grid are drawn. */
  private boolean gridVisible = true;
  /** The preferences of the settings applied by the view. */
  private ViewPreferences preferences = ViewPreferences.DEFAULT;
  /** The actions on the selection of the view. */
  private final SelectionActions actions = new SelectionActions(this);
  /** Explains a creation refused by the model; by default, the refusal is thrown to the caller. */
  private java.util.function.Consumer<ModelException> refused = error -> {
    throw error;
  };

  /**
   * Creates the view of a diagram.
   *
   * @param project the project of the diagram.
   * @param diagram the diagram.
   * @param style the style of the drawing.
   * @param measurer the measure of the texts.
   * @param texts gives the texts of the user interface by key.
   * @param recorder records the end of an action, by the key of its name.
   * @param colorChooser opens the colour chooser with a colour, and hands the colour chosen, nothing for the default
   *                     colour.
   */
  public DiagramView(final Project project, final Diagram diagram, final DiagramStyle style,
                     final FxTextMeasurer measurer, final UnaryOperator<String> texts,
                     final java.util.function.Consumer<String> recorder,
                     final BiConsumer<Rgb, java.util.function.Consumer<Optional<Rgb>>> colorChooser) {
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
      event.setDropCompleted(drop(event.getDragboard().getContent(ELEMENT), toDiagram(event.getX(), event.getY())));
      event.consume();
    });
    addEventFilter(ScrollEvent.SCROLL, this::scrolled);
    addEventFilter(ZoomEvent.ZOOM, this::pinched);
    zoomFactor.addListener((observable, before, after) -> refresh());
    viewportBoundsProperty().addListener((observable, before, after) -> resize());
    hvalueProperty().addListener((observable, before, after) -> place());
    vvalueProperty().addListener((observable, before, after) -> place());
    selection.addListener((javafx.collections.ListChangeListener<Selected>) change -> paint());
    currentTool.addListener((observable, before, after) -> {
      canvas.setCursor(after == Tool.CURSOR ? Cursor.DEFAULT : Cursor.CROSSHAIR);
      final boolean cleared = after != Tool.MULTI && multiEnds.clear();
      if (ghost.hide() || cleared) {
        paint();
      }
    });
    canvas.addEventHandler(MouseEvent.MOUSE_EXITED, event -> {
      if (ghost.hide()) {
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
   * Sizes the content to the drawing and to the viewport, then places the canvas and redraws.
   */
  private void resize() {
    final Rectangle drawing = figures.bounds();
    content.setPrefSize(Math.max(getViewportBounds().getWidth(), (drawing.maxX() + MARGIN) * zoomFactor.get()),
                        Math.max(getViewportBounds().getHeight(), (drawing.maxY() + MARGIN) * zoomFactor.get()));
    place();
  }

  /**
   * Places the canvas on the visible part of the content, of the size of the viewport, and redraws: the canvas never
   * exceeds the size of a texture of the graphics card, however large the diagram and the zoom. The skin of the scroll
   * pane places the content at its offset rounded to the pixels of the screen ({@code snapPositionX}); the canvas is
   * placed at the opposite of that rounded position, so that it lies exactly on the pixels of the screen: at a
   * fraction of a pixel, its image would be resampled, and the diagram blurred.
   */
  private void place() {
    canvas.setWidth(Math.min(getViewportBounds().getWidth(), content.getPrefWidth()));
    canvas.setHeight(Math.min(getViewportBounds().getHeight(), content.getPrefHeight()));
    canvas.relocate(-snapPositionX(-Scrolling.offset(getHvalue(), content.getPrefWidth(),
                                                     getViewportBounds().getWidth())),
                    -snapPositionY(-Scrolling.offset(getVvalue(), content.getPrefHeight(),
                                                     getViewportBounds().getHeight())));
    paint();
  }

  /**
   * Returns the point of the diagram under a point of the canvas.
   *
   * @param x the abscissa on the canvas.
   * @param y the ordinate on the canvas.
   *
   * @return the point of the diagram, never above nor left of its origin.
   */
  private Point toDiagram(final double x, final double y) {
    return new Point(Math.max(0, (x + canvas.getLayoutX()) / zoomFactor.get()),
                     Math.max(0, (y + canvas.getLayoutY()) / zoomFactor.get()));
  }

  /**
   * Draws the background, the grid, the figures and the selection.
   */
  void paint() {
    final FxPainter painter = new FxPainter(canvas.getGraphicsContext2D(), measurer);
    painter.save();
    painter.setFill(style.background());
    painter.fillRectangle(new Rectangle(0, 0, canvas.getWidth(), canvas.getHeight()));
    painter.translate(-canvas.getLayoutX(), -canvas.getLayoutY());
    paintGrid();
    painter.scale(zoomFactor.get());
    selection.forEach(selected -> lineOf(selected).ifPresent(
        link -> LabelBoxes.paint(painter, link, 1 / zoomFactor.get())));
    figures.paint(painter);
    paintSelection(painter);
    ghost.paint(painter, preferences.classColor(), 1 / zoomFactor.get());
    multiEnds.paint(painter, figures, FxPainter.rgb(javafx.application.Platform.getPreferences().getAccentColor()),
                    SELECTION_WIDTH / zoomFactor.get());
    drags.paint(painter, FxPainter.rgb(javafx.application.Platform.getPreferences().getAccentColor()),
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
   * step of the grid, at the scale of the zoom, filling the canvas (the visible part of the content). Nothing is drawn
   * when the grid is hidden, when the diagram has no grid, or when the dots would be closer than
   * {@value #MIN_GRID_STEP} pixels.
   */
  private void paintGrid() {
    final double step = diagram.getGridSize() * zoomFactor.get();
    if (!gridVisible || diagram.getGridSize() <= 0 || step < MIN_GRID_STEP) {
      return;
    }
    final int tile = (int) Math.ceil(step);
    final WritableImage dot = new WritableImage(tile, tile);
    dot.getPixelWriter().setArgb(0, 0, preferences.dots(style.background(), GRID_ON_LIGHT, GRID_ON_DARK).argb());
    final GraphicsContext graphics = canvas.getGraphicsContext2D();
    graphics.setFill(new ImagePattern(dot, 0, 0, step, step, false));
    graphics.fillRect(canvas.getLayoutX(), canvas.getLayoutY(), canvas.getWidth(), canvas.getHeight());
  }

  /**
   * Applies the preferences of the settings: the colour of the new classifiers, the colour and the opacity of the dots
   * of the grid, the automatic route of the new generalizations.
   *
   * @param newPreferences the preferences.
   */
  public void setPreferences(final ViewPreferences newPreferences) {
    preferences = Objects.requireNonNull(newPreferences, "preferences");
    paint();
  }

  /**
   * Returns the preferences of the settings applied.
   *
   * @return the preferences.
   */
  public ViewPreferences preferences() {
    return preferences;
  }

  /**
   * Sets what explains a creation refused by the model (e.g. an interface inheriting from a class), once the figures
   * are laid out again.
   *
   * @param handler receives the refusal.
   */
  public void setOnRefused(final java.util.function.Consumer<ModelException> handler) {
    refused = Objects.requireNonNull(handler, "handler");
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
   * Draws the frames of the selection, in the accent colour of the system, and the handles of resizing; a selected
   * link shows the handles of its route (the boxes of its labels are drawn under the figures, {@link LabelBoxes}).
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
      }
      lineOf(selected).ifPresent(link -> {
        final double size = HANDLE / zoomFactor.get();
        for (final Point point : link.points()) {
          painter.fillRectangle(new Rectangle(point.x() - size * HALF, point.y() - size * HALF, size, size));
        }
      });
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
  Optional<Rectangle> boundsOf(final Selected selected) {
    if (selected.is(Selected.Kind.NOTE)) {
      return Optional.of(figures.notes().get(selected.note()).bounds());
    }
    if (!selected.is(Selected.Kind.ELEMENT)) {
      return Optional.empty();
    }
    final ClassifierFigure entity = figures.entities().get(selected.id());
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
   * @return the figure of a relation, of the line of the association of an association class (the association class
   *     selected), of its dashed line or of the line of a note; nothing for another classifier, a diamond or a note,
   *     or if it is not drawn.
   */
  Optional<LinkFigure> lineOf(final Selected selected) {
    return switch (selected.kind()) {
      case ELEMENT, LINE -> Optional.ofNullable(figures.links().get(selected.id()));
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
  Optional<EdgeLayout> routeOf(final Selected selected) {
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
  void putRoute(final Selected selected, final EdgeLayout edge) {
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
    start = toDiagram(event.getX(), event.getY());
    current = start;
    final Tool tool = currentTool.get();
    if (tool.isLink()) {
      pressedWithLink();
    } else if (tool == Tool.MULTI) {
      pressedWithMulti();
    } else if (tool == Tool.CURSOR) {
      pressedWithCursor(event.isShiftDown() || event.isShortcutDown());
    } else {
      create(start);
    }
  }

  /**
   * Answers a click with the tool of the n-ary associations: a click on a class chooses it or leaves it out
   * ({@link MultiEnds#toggle}); a click on the background ends the tool (issue 126 of GitLab), creating the association
   * of the classes chosen when there are enough of them, cancelling it otherwise.
   */
  private void pressedWithMulti() {
    final Optional<ClassDiagramFigures.Hit> hit = figures.hit(start);
    if (hit.isEmpty()) {
      createMulti();
      currentTool.set(Tool.CURSOR);
      return;
    }
    multiEnds.toggle(hit.get(), project.getModel());
    paint();
  }

  /**
   * Starts or ends a link at the point pressed: a link waiting for its second element (issue #123) ends there;
   * otherwise the drawing of a link starts from the classifier, the link or the note pressed
   * ({@link EdgeMoves#endOf}), and no gesture starts elsewhere.
   */
  private void pressedWithLink() {
    if (linkPending) {
      linkPending = false;
      gesture = Gesture.NONE;
      link(start);
      paint();
      return;
    }
    linkSource = figures.hit(start).map(EdgeMoves::endOf).orElse(-1);
    gesture = linkSource == -1 ? Gesture.NONE : Gesture.LINK;
  }

  /**
   * Starts a gesture of the cursor at the point pressed, by order of priority: moving a point of the route of a
   * selected link, resizing with a handle, a rubber band on the background, or, after selecting what is pressed,
   * moving a label of a link, a segment of a link (as Slyum 5.x, issue 126 of GitLab) or the element.
   *
   * @param extend {@code true} if Shift or Shortcut is down: the selection is extended instead of replaced, and no
   *     route nor label is shaped.
   */
  private void pressedWithCursor(final boolean extend) {
    if (!extend && drags.startBend(start, HANDLE / zoomFactor.get())) {
      gesture = Gesture.BEND;
      return;
    }
    final Optional<Selected> resized = resizableAt(start);
    if (resized.isPresent()) {
      selection.setAll(resized.get());
      gesture = Gesture.RESIZE;
      return;
    }
    final Optional<ClassDiagramFigures.Hit> hit = hitAt(start);
    if (hit.isEmpty()) {
      if (!extend) {
        selection.clear();
      }
      gesture = Gesture.RUBBER;
      return;
    }
    final Selected pressed = selectionOf(hit.get());
    select(pressed, extend);
    grab = selection.contains(pressed) ? boundsOf(pressed).map(bounds -> Grab.of(pressed, bounds, start)).orElse(null)
                                       : null;
    if (extend) {
      gesture = Gesture.MOVE;
    } else if (drags.startLabel(start, hit.get())) {
      gesture = Gesture.LABEL;
    } else {
      gesture = drags.startSegment(start, hit.get()) ? Gesture.SEGMENT : Gesture.MOVE;
    }
  }

  /**
   * Returns the first selection whose handle of resizing is under a point.
   *
   * @param point the point, in the diagram.
   *
   * @return the classifier or the note whose handle, grown by its size, contains the point; nothing otherwise.
   */
  private Optional<Selected> resizableAt(final Point point) {
    return selection.stream().filter(this::resizable).filter(selected -> boundsOf(selected).map(this::handle)
                        .filter(box -> box.grow(HANDLE / zoomFactor.get()).contains(point)).isPresent()).findFirst();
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
    final Point point = toDiagram(event.getX(), event.getY());
    switch (gesture) {
      case MOVE -> moveTo(point);
      case RESIZE -> resizeSelection(snap(point));
      case BEND -> drags.moveBend(point);
      case SEGMENT -> drags.moveSegment(point);
      case LABEL -> drags.moveLabel(point);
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
    current = toDiagram(event.getX(), event.getY());
    switch (ended) {
      case MOVE -> endMove();
      case RESIZE -> recorder.accept("action.resize");
      case BEND, SEGMENT -> drags.endRoute();
      case LABEL -> drags.endLabel();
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
      current = toDiagram(event.getX(), event.getY());
      paint();
      return;
    }
    if (ghost.follow(currentTool.get(), snap(toDiagram(event.getX(), event.getY())))) {
      paint();
    }
    if (currentTool.get() != Tool.CURSOR) {
      return;
    }
    final boolean resizable = resizableAt(toDiagram(event.getX(), event.getY())).isPresent();
    canvas.setCursor(resizable ? Cursor.SE_RESIZE : Cursor.DEFAULT);
  }

  /**
   * Opens the inline edition on a double-click.
   *
   * @param event the event.
   */
  private void clicked(final MouseEvent event) {
    if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == DOUBLE_CLICK
        && currentTool.get() == Tool.CURSOR) {
      edit(toDiagram(event.getX(), event.getY()));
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
   * Moves the selection to the pointer: the element grabbed placed on the grid under the pointer ({@link Grab#offset}),
   * or, without element grabbed, by the move of the pointer snapped to the grid.
   *
   * @param point the point of the pointer, in the diagram.
   */
  private void moveTo(final Point point) {
    final Point offset = Optional.ofNullable(grab).flatMap(
        grabbed -> boundsOf(grabbed.element()).map(bounds -> grabbed.offset(bounds, point, diagram.getGridSize())))
        .orElseGet(() -> snap(point).translate(-snap(current).x(), -snap(current).y()));
    moveSelection(offset.x(), offset.y());
  }

  /**
   * Snaps a point to the grid of the diagram.
   *
   * @param point the point.
   *
   * @return the point snapped, or the point itself without grid.
   */
  Point snap(final Point point) {
    return diagram.getGridSize() > 0 ? point.snap(diagram.getGridSize()) : point;
  }

  // *******************************************************************************************************************
  // Selection
  // *******************************************************************************************************************

  /**
   * Returns what is at a point for the cursor: an empty label of a selected link (a slot, {@link LabelBoxes}), then
   * what the figures find there.
   *
   * @param point the point, in the diagram.
   *
   * @return the hit, or nothing.
   */
  private Optional<ClassDiagramFigures.Hit> hitAt(final Point point) {
    return LabelBoxes.slotAt(selection, this::lineOf, point).or(() -> figures.hit(point));
  }

  /**
   * Returns the selection of a hit.
   *
   * @param hit the hit.
   *
   * @return the selection of its element, of its note, of the line of a note, or of the dashed line of an association
   *     class (the line itself, not the class).
   */
  @SuppressWarnings("java:S6878")
  static Selected selectionOf(final ClassDiagramFigures.Hit hit) {
    return switch (hit) {
      case ClassDiagramFigures.NoteHit note -> Selected.note(note.index());
      case ClassDiagramFigures.NoteLineHit line -> Selected.noteLine(line.note(), line.link());
      case ClassDiagramFigures.LinkHit link when link.id() < 0 -> Selected.line(link.id());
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
   * Selects every classifier, diamond, note and link of the diagram; the dashed line of an association class, which
   * has the identifier of its class, is selected as a line ({@link #selectionOf}), so that the class is not selected
   * twice (it would move twice as far as the other elements); an element selected already is not added again.
   */
  public void selectAll() {
    selectIn(new Rectangle(-Double.MAX_VALUE * HALF, -Double.MAX_VALUE * HALF, Double.MAX_VALUE, Double.MAX_VALUE));
    final Set<Selected> all = new LinkedHashSet<>(selection);
    figures.links().keySet().forEach(id -> all.add(id < 0 ? Selected.line(id) : Selected.element(id)));
    selection.setAll(all);
  }

  /**
   * Returns the elements of the model selected.
   *
   * @return the elements, in the order of the selection.
   */
  public List<Element> selectedElements() {
    final UmlModel model = project.getModel();
    return selection.stream().filter(selected -> selected.is(Selected.Kind.ELEMENT))
                    .map(selected -> model.find(selected.id())).flatMap(Optional::stream).toList();
  }

  /**
   * Selects an element of the model, if the diagram shows it, and centres the diagram on it: on the middle of its route
   * for a relation (issue 127 of GitLab).
   *
   * @param id the identifier of the element.
   */
  public void reveal(final int id) {
    project.getModel().find(id).filter(element -> AddToDiagram.isShown(diagram, element))
           .ifPresent(element -> revealSelected(Selected.element(id)));
  }

  /**
   * Selects a note of the project, if the diagram shows it, and centres the diagram on it.
   *
   * @param id the identifier of the note.
   */
  public void revealNote(final int id) {
    diagram.indexOfNote(id).ifPresent(index -> revealSelected(Selected.note(index)));
  }

  /**
   * Selects something the diagram shows and centres the diagram on it.
   *
   * @param selected what is selected.
   */
  private void revealSelected(final Selected selected) {
    selection.setAll(selected);
    EdgeMoves.placeOf(this, selected).ifPresent(bounds -> centerOn(bounds, false));
  }

  /**
   * Returns the shadow of the classifier that the tool chosen creates ({@link Ghost}).
   *
   * @return its rectangle in the diagram, or nothing when it is hidden.
   */
  Optional<Rectangle> ghost() {
    return ghost.bounds();
  }

  /**
   * Returns the notes selected.
   *
   * @return the notes, in the order of the selection.
   */
  public List<Note> selectedNotes() {
    return selection.stream().filter(selected -> selected.is(Selected.Kind.NOTE))
                    .map(selected -> diagram.getNotes().get(selected.note())).toList();
  }

  /**
   * Scrolls the diagram so that a rectangle is at the centre of the visible part ({@link Scrolling}).
   *
   * @param bounds the rectangle, in the diagram.
   * @param smooth {@code true} for a smooth scroll (DESIGN.md §9), {@code false} at once.
   */
  public void centerOn(final Rectangle bounds, final boolean smooth) {
    final Point center = bounds.center();
    Scrolling.center(this, content.getPrefWidth(), content.getPrefHeight(),
                     new Point(center.x() * zoomFactor.get(), center.y() * zoomFactor.get()), smooth);
  }

  /**
   * Adds an element of the model or a note of the project that this diagram does not show ({@link AddToDiagram}) near
   * the top left corner of the visible part of the diagram, records it and selects it; selects it when the diagram
   * shows it already.
   *
   * @param element a classifier, a relation of the model, or a {@link Note} of the project.
   *
   * @return what happened.
   */
  public AddToDiagram.Result addExisting(final Object element) {
    final Point corner = new Point(canvas.getLayoutX() / zoomFactor.get() + ADD_OFFSET,
                                   canvas.getLayoutY() / zoomFactor.get() + ADD_OFFSET);
    return element instanceof Note note ? addExisting(note, corner) : addExisting((Element) element, corner);
  }

  /**
   * Shows a note of the project in this diagram at a point, snapped to the grid ({@link AddToDiagram#addNote}),
   * records it and selects it; selects it when the diagram shows it already.
   *
   * @param note a note of the project.
   * @param at the top left corner of the note.
   *
   * @return what happened.
   */
  public AddToDiagram.Result addExisting(final Note note, final Point at) {
    final AddToDiagram.Result result = AddToDiagram.addNote(project, diagram, note.id(), snap(at));
    if (result == AddToDiagram.Result.ADDED) {
      recorder.accept("action.add.existing");
      refresh();
    }
    revealNote(note.id());
    return result;
  }

  /**
   * Adds an element of the model that this diagram does not show ({@link AddToDiagram}) at a point, snapped to the
   * grid, records it and selects it; selects it when the diagram shows it already; explains why a relation cannot be
   * shown without its classifiers.
   *
   * @param element a classifier or a relation of the model.
   * @param at the top left corner of a classifier.
   *
   * @return what happened.
   */
  public AddToDiagram.Result addExisting(final Element element, final Point at) {
    final AddToDiagram.Result result = AddToDiagram.add(project, diagram, element, snap(at), preferences.classColor());
    if (result == AddToDiagram.Result.ADDED) {
      recorder.accept("action.add.existing");
      refresh();
    }
    if (result == AddToDiagram.Result.MISSING_ENDS) {
      refuse(new ModelException(ValidationError.RELATION_ENDS_HIDDEN));
    }
    reveal(element.getId());
    return result;
  }

  /**
   * Adds the element dropped from the tree of the project at a point.
   *
   * @param content the content dropped: the identifier of an element of the model, in decimal, or that of a note
   *     after {@value #NOTE_PREFIX}.
   * @param point the point of the drop, in the diagram.
   *
   * @return {@code true} if the element is added; {@code false} for another content or an unknown element.
   */
  boolean drop(final Object content, final Point point) {
    if (content instanceof String text && text.startsWith(NOTE_PREFIX)
        && IDENTIFIER.matcher(text.substring(NOTE_PREFIX.length())).matches()) {
      return project.note(Integer.parseInt(text.substring(NOTE_PREFIX.length())))
                    .map(note -> addExisting(note, point) == AddToDiagram.Result.ADDED).orElse(false);
    }
    return content instanceof String text && IDENTIFIER.matcher(text).matches()
        && project.getModel().find(Integer.parseInt(text)).map(
            element -> addExisting(element, point) == AddToDiagram.Result.ADDED).orElse(false);
  }

  // *******************************************************************************************************************
  // Moving and resizing
  // *******************************************************************************************************************

  /**
   * Moves the selected classifiers, diamonds and notes, and the grips of the links between moved nodes, never above
   * nor left of the origin of the diagram ({@link Grab#bounded}).
   *
   * @param x the horizontal offset.
   * @param y the vertical offset.
   */
  void moveSelection(final double x, final double y) {
    final Point offset = Grab.bounded(selection.stream().map(this::boundsOf).flatMap(Optional::stream).toList(), x, y);
    final double dx = offset.x();
    final double dy = offset.y();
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
   * association, whose lines are routed again, their labels kept where the user left them (issue 126 of GitLab); a
   * relation has no position of its own.
   *
   * @param id the identifier of the element.
   * @param dx the horizontal offset.
   * @param dy the vertical offset.
   * @param moved the identifiers of the classifiers and diamonds moved, to which the element is added.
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
      final Map<Integer, EdgeLayout> lines = new LinkedHashMap<>(multi.lines());
      lines.replaceAll((entity, line) -> line.withPoints(List.of()));
      diagram.putMulti(id, multi.withBounds(bounds.translate(dx, dy)).withLines(lines));
      moved.add(id);
    });
  }

  /**
   * Updates the routes of the links of moved classifiers and notes, as the magnetic grips of Slyum 5.x: a link
   * between two moved elements moves with them, with its labels; the end of another link at a moved element follows
   * it (the diagram brings it back on the border), with the labels of that end, and its bends stay where they are; a
   * line attached to an association whose two ends moved (line of an association class or of a note) follows it.
   *
   * @param moved the identifiers of the classifiers and diamonds moved.
   * @param notes the positions of the notes moved.
   * @param dx the horizontal offset.
   * @param dy the vertical offset.
   */
  private void rerouteLinks(final Set<Integer> moved, final Set<Integer> notes, final double dx, final double dy) {
    for (final Map.Entry<Integer, EdgeLayout> entry : diagram.getEdges().entrySet()) {
      final boolean first = EdgeMoves.firstEndMoved(project.getModel(), entry.getKey(), moved);
      final boolean last = EdgeMoves.lastEndMoved(project.getModel(), entry.getKey(), moved);
      final EdgeLayout edge = EdgeMoves.followed(entry.getValue(), first, last, dx, dy);
      if (!edge.equals(entry.getValue())) {
        diagram.putEdge(entry.getKey(), edge);
      }
    }
    for (int index = 0; index < diagram.getNotes().size(); index++) {
      final Note note = diagram.getNotes().get(index);
      final boolean first = notes.contains(index);
      final List<Note.Link> links = note.links().stream().map(link -> new Note.Link(
          link.elementId(), EdgeMoves.followed(link.route(), first,
                                               EdgeMoves.followsMoved(project.getModel(), link.elementId(), moved),
                                               dx, dy))).toList();
      if (!links.equals(note.links())) {
        diagram.setNote(index, note.withLinks(links));
      }
    }
  }

  // *******************************************************************************************************************
  // Routes of the links
  // *******************************************************************************************************************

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
    putRoute(line, edge.get().withPoints(EdgeMoves.withoutClosestBend(edge.get().points(), point)));
    recorder.accept("action.bend.remove");
    refresh();
  }

  /**
   * Routes the selected generalizations automatically ({@link Routes#autopath}), as the "Autopath" of Slyum 5.x.
   */
  public void autopath() {
    boolean routed = false;
    for (final Selected selected : List.copyOf(selection)) {
      if (project.getModel().find(selected.id()).orElse(null) instanceof Specialization generalization) {
        autopath(generalization);
        routed = true;
      }
    }
    if (routed) {
      recorder.accept("action.autopath");
      refresh();
    }
  }

  /**
   * Routes a generalization automatically, its bends on the grid.
   *
   * @param generalization the generalization, whose classifiers the diagram shows.
   */
  private void autopath(final Specialization generalization) {
    final Rectangle child = figures.entities().get(generalization.getSpecific().getId()).bounds();
    final Rectangle parent = figures.entities().get(generalization.getGeneral().getId()).bounds();
    diagram.edge(generalization.getId()).ifPresent(edge -> diagram.putEdge(generalization.getId(), edge.withPoints(
        Routes.autopath(child, parent, diagram.getGridSize()))));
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
      final int index = diagram.addNote(new Note(project.nextId(), "", Rectangle.of(location, NEW_NOTE),
                                                 NEW_NOTE_COLOR, List.of()));
      recorder.accept("action.add.note");
      refresh();
      selection.setAll(Selected.note(index));
      edit(Rectangle.of(location, NEW_NOTE).center());
      return;
    }
    final UmlModel model = project.getModel();
    final int id = model.nextId();
    final Classifier classifier = switch (used) {
      case INTERFACE -> new Interface(id, texts.apply("default.interface"));
      case ENUMERATION -> new Enumeration(id, texts.apply("default.enumeration"));
      default -> new UmlClass(id, texts.apply("default.class"));
    };
    model.add(classifier);
    diagram.putNode(id, new NodeLayout(new Rectangle(location.x(), location.y(), NEW_WIDTH, 0),
                                       preferences.classColor(), ClassifierDisplay.DEFAULT));
    recorder.accept(ACTION_ADD + used.name().toLowerCase(java.util.Locale.ROOT));
    selection.setAll(Selected.element(id));
    refresh();
    figures.entities().get(id).lines().stream().filter(line -> line.index() == ClassifierFigure.NAME).findFirst()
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
    figures.hit(point).ifPresent(hit -> linkTo(used, hit));
  }

  /**
   * Creates the link of a tool between the element where the drag started and an element, or attaches a class to an
   * association with the tool of the association classes ({@link #attach}); when the model rejects the link, the
   * figures are laid out again and the refusal is explained ({@link #setOnRefused}).
   *
   * @param used the tool of the link.
   * @param hit the element under the point where the drag ended.
   */
  private void linkTo(final Tool used, final ClassDiagramFigures.Hit hit) {
    try {
      if (used == Tool.NOTE_LINK) {
        linkNote(hit);
        return;
      }
      final UmlModel model = project.getModel();
      if (used == Tool.ASSOCIATION_CLASS && attach(model.find(linkSource).orElse(null),
                                                   model.find(hit.elementId()).orElse(null))) {
        return;
      }
      final Optional<Classifier> source = model.find(linkSource, Classifier.class);
      final Optional<Classifier> target = model.find(hit.elementId(), Classifier.class);
      if (source.isEmpty() || target.isEmpty()) {
        return;
      }
      final Element created = model.add(used == Tool.ASSOCIATION_CLASS
          ? new AssociationClass(model.nextId(), texts.apply("default.class"), source.get(), target.get())
          : used.relation(model.nextId(), source.get(), target.get()));
      diagram.putEdge(created.getId(), EdgeLayout.of(NEW_LINK_COLOR));
      if (created instanceof AssociationClass) {
        placeAssociationClass(created.getId(), figures.entities().get(source.get().getId()).bounds(),
                              figures.entities().get(target.get().getId()).bounds());
      }
      if (created instanceof Specialization generalization && preferences.autoRoute()) {
        autopath(generalization);
      }
      AddToDiagram.spread(project, created);
      recorder.accept(ACTION_ADD + used.name().toLowerCase(java.util.Locale.ROOT));
      selection.setAll(Selected.element(created.getId()));
      refresh();
    } catch (final ModelException e) {
      refresh();
      refused.accept(e);
    }
  }

  /**
   * Makes a class the association class of a binary association, with the tool of the association classes, the drag
   * going from the class to the association or the other way round (alpha 2 feedback): the class keeps its place,
   * its members and its relations ({@link UmlModel#attach}), it appears with its dashed line in every diagram showing
   * the association ({@link AddToDiagram#spread}), and it is selected.
   *
   * @param from the element where the drag started, or {@code null}.
   * @param to the element where the drag ended, or {@code null}.
   *
   * @return {@code true} if one is a class and the other a binary association; {@code false} otherwise, nothing done.
   *
   * @throws ModelException if the model refuses the association class ({@link UmlModel#attach}).
   */
  private boolean attach(final Element from, final Element to) {
    final List<Element> ends = Stream.of(from, to).filter(Objects::nonNull).toList();
    final Optional<UmlClass> entity = ends.stream().filter(UmlClass.class::isInstance)
                                             .map(UmlClass.class::cast).findFirst();
    final Optional<Binary> association = ends.stream().filter(Binary.class::isInstance).map(Binary.class::cast)
                                             .findFirst();
    if (entity.isEmpty() || association.isEmpty()) {
      return false;
    }
    final AssociationClass attached = project.attach(entity.get(), association.get());
    AddToDiagram.spread(project, attached);
    recorder.accept("action.attach");
    selection.setAll(Selected.element(attached.getId()));
    refresh();
    return true;
  }

  /**
   * Places a new association class next to the middle of its association, away from its line, whatever the points
   * where the link started and ended (a drag, or two clicks, issue #123): below the middle of an association rather
   * horizontal, to its right, centred on it, for one rather vertical, below the classifier for a reflexive one; so
   * that its dashed line is seen joining the association (alpha 2 feedback), not hidden behind an end.
   *
   * @param id the identifier of the association class.
   * @param source the bounds of the source of its association.
   * @param target the bounds of the target of its association.
   */
  private void placeAssociationClass(final int id, final Rectangle source, final Rectangle target) {
    final Point from = source.center();
    final Point to = target.center();
    final boolean vertical = Math.abs(to.y() - from.y()) > Math.abs(to.x() - from.x());
    final Point middle = source.equals(target) ? new Point(from.x(), source.maxY()) : from.middle(to);
    final Point corner = vertical ? new Point(middle.x() + MARGIN * HALF, middle.y())
                                  : new Point(middle.x() - NEW_WIDTH * HALF, middle.y() + MARGIN * HALF);
    final NodeLayout node = new NodeLayout(new Rectangle(corner.x(), corner.y(), NEW_WIDTH, 0),
                                           preferences.classColor(), ClassifierDisplay.DEFAULT);
    diagram.putNode(id, node);
    diagram.putEdge(Diagram.classLineKey(id), EdgeLayout.of(NEW_LINK_COLOR));
    if (vertical) {
      refresh();
      final double height = figures.entities().get(id).bounds().height();
      diagram.putNode(id, node.withBounds(node.bounds().translate(0, -height * HALF)));
    }
  }

  /**
   * Creates the n-ary association of the classes chosen by the tool {@link Tool#MULTI} and selects it; with fewer than
   * three classes, nothing is created and the tool stays.
   */
  private void createMulti() {
    multiEnds.create(project.getModel(), diagram, NEW_LINK_COLOR).ifPresent(multi -> {
      AddToDiagram.spread(project, multi);
      currentTool.set(Tool.CURSOR);
      recorder.accept("action.add.multi");
      selection.setAll(Selected.element(multi.getId()));
      refresh();
    });
  }

  /**
   * Attaches a note to an element, whichever the drag started from (as Slyum 5.x), in every diagram that shows the note
   * ({@link Project#attachNote}); nothing between two notes or two elements.
   *
   * @param hit the element under the end of the drag.
   */
  private void linkNote(final ClassDiagramFigures.Hit hit) {
    final int note = Math.min(linkSource, EdgeMoves.endOf(hit));
    final int target = Math.max(linkSource, EdgeMoves.endOf(hit));
    if (note > EdgeMoves.NOTE_SOURCE || target < 0) {
      return;
    }
    project.attachNote(diagram.getNotes().get(EdgeMoves.NOTE_SOURCE - note).id(), target, NEW_LINK_COLOR);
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
    final Optional<Element> element = project.getModel().find(id);
    if (element.isEmpty()) {
      return;
    }
    final Member member;
    if (element.get() instanceof Enumeration enumeration) {
      final EnumerationLiteral value = new EnumerationLiteral(texts.apply("default.value"));
      enumeration.addLiteral(value);
      member = value;
    } else if ("method".equals(kind)) {
      final Operation operation = new Operation(texts.apply("default.method"), Type.VOID, Visibility.PUBLIC);
      final SimpleClassifier entity = (SimpleClassifier) element.get();
      entity.addOperation(operation);
      member = operation;
    } else {
      final Property property = new Property(texts.apply("default.attribute"), new Type("int"));
      ((SimpleClassifier) element.get()).addAttribute(property);
      member = property;
    }
    recorder.accept(ACTION_ADD + kind);
    refresh();
    final int index = ((Classifier) element.get()).getMembers().indexOf(member);
    figures.entities().get(id).lines().stream().filter(line -> line.index() == index).findFirst()
           .ifPresent(line -> edit(line.bounds().center()));
  }

  // *******************************************************************************************************************
  // Inline edition
  // *******************************************************************************************************************

  /**
   * Opens the inline edition of what is at a point ({@link InlineEdits}).
   *
   * @param point the point.
   */
  void edit(final Point point) {
    hitAt(point).ifPresent(edits::edit);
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
      diagram.node(selected.id()).ifPresent(node -> project.getModel().find(selected.id(), Classifier.class)
          .ifPresent(entity -> {
            final double preferred = ClassifierFigure.preferredWidth(entity, node, project.getDisplay(), style,
                                                                     measurer);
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
      return (double) Diagram.DEFAULT_GRID * Diagram.DEFAULT_GRID;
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
      edits.editNote(selected.note());
      return;
    }
    final ClassifierFigure entity = figures.entities().get(selected.id());
    if (selected.is(Selected.Kind.ELEMENT) && entity != null) {
      entity.lines().stream().filter(line -> line.index() == ClassifierFigure.NAME).findFirst()
            .ifPresent(line -> edits.editEntityLine(selected.id(), line));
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
    final Point point = toDiagram(event.getX(), event.getY());
    final Optional<ClassDiagramFigures.Hit> hit = event.isKeyboardTrigger() ? Optional.empty() : figures.hit(point);
    hit.map(DiagramView::selectionOf).filter(selected -> !selection.contains(selected)).ifPresent(selection::setAll);
    if (selection.isEmpty()) {
      return;
    }
    final Selected first = selection.getFirst();
    final Element element = first.is(Selected.Kind.ELEMENT) ? project.getModel().find(first.id()).orElse(null)
                                                               : null;
    final DiagramMenu items = new DiagramMenu(this, texts);
    if (element instanceof Classifier classifier && hit.orElse(null) instanceof ClassDiagramFigures.EntityHit at) {
      at.line().filter(line -> line.index() >= 0)
        .ifPresent(line -> items.member(classifier, classifier.getMembers().get(line.index())));
    }
    items.element(first.id(), element);
    lineOf(first).filter(link -> !(hit.orElse(null) instanceof ClassDiagramFigures.EntityHit)).ifPresent(
        link -> items.bends(first, event.isKeyboardTrigger() ? LinkFigure.middle(link.points()) : point,
                            routeOf(first).map(edge -> edge.points().size() > ENDS).orElse(false),
                            element instanceof Specialization));
    items.colors(recent);
    items.removal(first);
    menu = items.menu();
    menu.show(canvas, event.getScreenX(), event.getScreenY());
    event.consume();
  }

  // *******************************************************************************************************************
  // Hooks of the actions on the selection
  // *******************************************************************************************************************

  /**
   * Returns the actions on the selection of this view ({@link SelectionActions}).
   *
   * @return the actions.
   */
  public SelectionActions actions() {
    return actions;
  }

  /**
   * Opens the colour chooser given at the construction.
   *
   * @param initial the colour shown first.
   * @param chosen receives the colour chosen, nothing for the default colour.
   */
  void chooseColor(final Rgb initial, final java.util.function.Consumer<Optional<Rgb>> chosen) {
    colorChooser.accept(initial, chosen);
  }

  /**
   * Returns the measure of the texts.
   *
   * @return the measure.
   */
  FxTextMeasurer measurer() {
    return measurer;
  }

  /**
   * Returns the style of the drawing.
   *
   * @return the style.
   */
  DiagramStyle style() {
    return style;
  }

  /**
   * Returns the project shown.
   *
   * @return the project.
   */
  public Project project() {
    return project;
  }

  /**
   * Moves one classifier or note, and the links that end at it.
   *
   * @param selected the classifier or the note.
   * @param dx the horizontal offset.
   * @param dy the vertical offset.
   */
  void moveOne(final Selected selected, final double dx, final double dy) {
    final Set<Integer> moved = new LinkedHashSet<>();
    final Set<Integer> notes = new LinkedHashSet<>();
    if (selected.is(Selected.Kind.NOTE)) {
      final Note note = diagram.getNotes().get(selected.note());
      diagram.setNote(selected.note(), note.withBounds(note.bounds().translate(dx, dy)));
      notes.add(selected.note());
    } else {
      moveElement(selected.id(), dx, dy, moved);
    }
    rerouteLinks(moved, notes, dx, dy);
  }

  /**
   * Records the end of an action and lays the figures out again.
   *
   * @param actionKey the key of the name of the action.
   */
  void recordAction(final String actionKey) {
    recorder.accept(actionKey);
    refresh();
  }

  /**
   * Explains a change refused by the model ({@link #setOnRefused}).
   *
   * @param refusal the refusal.
   */
  void refuse(final ModelException refusal) {
    refused.accept(refusal);
  }

  /**
   * Returns the elements of the model selected.
   *
   * @return the selections of elements, in the order of the selection.
   */
  List<Selected> elements() {
    return selection.stream().filter(selected -> selected.is(Selected.Kind.ELEMENT)).toList();
  }

}
