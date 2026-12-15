package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.model.project.EdgeLayout;
import ch.heig.sipa.slyum.model.project.MultiLayout;
import ch.heig.sipa.slyum.render.uml.ClassDiagramFigures;
import ch.heig.sipa.slyum.render.uml.LabelPlaces;
import ch.heig.sipa.slyum.render.uml.LinkFigure;
import ch.heig.sipa.slyum.render.uml.Routes;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The gestures of the cursor of a {@link DiagramView} on the links and lines: moving a point of a route (gesture
 * {@link Gesture#BEND}), moving a segment of a route (gesture {@link Gesture#SEGMENT}), as Slyum 5.x, and moving a
 * label of a link, its name, a role or a multiplicity, or of an n-ary association, a role or a multiplicity at one of
 * its classifiers (gesture {@link Gesture#LABEL}, alpha 2 feedback and issue 126 of GitLab).
 *
 * <p><b>Algorithm</b>: a gesture starts on a press, remembers what it shapes, writes the layout of the link at each
 * move of the pointer, and records one step of the history when it ends, only if the pointer moved. A segment pressed
 * moves as a whole, its two points following the pointer, and no bend is added: a bend is added only from the context
 * menu, as Slyum 5.x (issue 126 of GitLab). While a route changes, the labels placed by the user follow it: those of
 * an end as that end, the name as the middle of the route ({@link EdgeMoves#labelsFollowing}). When the route is left,
 * a label that crosses its line or hides behind an element of the diagram is moved to the closest free place
 * ({@link LabelPlaces}). A label moved is placed where the user leaves it ({@link EdgeLayout#roles()},
 * {@link EdgeLayout#multiplicities()}, one place per end); the place of an end before it that the user did not move is
 * kept empty ({@link Rectangle#EMPTY}), so that it stays placed automatically ({@link LinkFigure}).</p>
 *
 * <p>Confined to the JavaFX Application Thread.</p>
 */
final class LineDrags {

  // *******************************************************************************************************************
  // Attributes
  // *******************************************************************************************************************

  /** The view. */
  private final DiagramView view;
  /** The link or line shaped by the gesture, or {@code null}. */
  private Selected line;
  /** The route drawn when the gesture started. */
  private List<Point> route = List.of();
  /** The layout of the link or line when the gesture started. */
  private EdgeLayout initial;
  /** The bounds of the nodes at both ends of the link or line, when the gesture started. */
  private Rectangle[] nodes = new Rectangle[0];
  /** The index of the point of {@link #route} that the gesture moves, or of the second point of its segment. */
  private int index;
  /** The label moved by the gesture {@link Gesture#LABEL}, as drawn when it started, or {@code null}. */
  private LinkFigure.Label label;
  /** The classifier of the role of the label of an n-ary association moved, or -1 for the label of a link. */
  private int multiEnd = -1;
  /** The point where the gesture started. */
  private Point origin = Point.ORIGIN;
  /** {@code true} once the gesture moved its point, its segment or its label. */
  private boolean moved;

  // *******************************************************************************************************************
  // Construction & Initialization
  // *******************************************************************************************************************

  /**
   * Creates the gestures of a view.
   *
   * @param view the view.
   */
  LineDrags(final DiagramView view) {
    this.view = view;
  }

  // *******************************************************************************************************************
  // Routes
  // *******************************************************************************************************************

  /**
   * Starts moving a point of the route of a selected link or line, as Slyum 5.x: one of its bends or one of its ends,
   * whose handles are shown.
   *
   * @param point the point pressed, in the diagram.
   * @param reach the distance from a point of the route within which it is pressed, in the units of the diagram.
   *
   * @return {@code true} if the point is on a point of the route of a selected link or line.
   */
  boolean startBend(final Point point, final double reach) {
    for (final Selected selected : view.selection()) {
      final Optional<LinkFigure> link = view.lineOf(selected);
      if (link.isEmpty()) {
        continue;
      }
      final List<Point> points = link.get().points();
      for (int at = 0; at < points.size(); at++) {
        if (points.get(at).distance(point) <= reach) {
          begin(selected, link.get(), at, point);
          return true;
        }
      }
    }
    return false;
  }

  /**
   * Starts moving the segment of a link or line pressed, outside of its labels, as Slyum 5.x (issue 126 of GitLab).
   *
   * @param point the point pressed, in the diagram.
   * @param hit what is under the point.
   *
   * @return {@code true} if the point is on a segment of a link or line whose route can be shaped; the box of an
   *     association class, which has a line too, is moved, not shaped.
   */
  @SuppressWarnings("java:S6878")
  boolean startSegment(final Point point, final ClassDiagramFigures.Hit hit) {
    if ((hit instanceof ClassDiagramFigures.LinkHit link && link.label().isPresent())
        || hit instanceof ClassDiagramFigures.EntityHit) {
      return false;
    }
    final Selected pressed = DiagramView.selectionOf(hit);
    final Optional<LinkFigure> link = view.lineOf(pressed);
    if (link.isEmpty()) {
      return false;
    }
    begin(pressed, link.get(), EdgeMoves.segmentAt(link.get().points(), point), point);
    return true;
  }

  /**
   * Remembers the route shaped by a gesture.
   *
   * @param shaped the link or line.
   * @param link its figure.
   * @param at the index of the point moved, or of the second point of the segment moved.
   * @param pressed the point pressed.
   */
  private void begin(final Selected shaped, final LinkFigure link, final int at, final Point pressed) {
    line = shaped;
    route = List.copyOf(link.points());
    initial = view.routeOf(shaped).orElseThrow();
    nodes = EdgeMoves.nodesOf(view.figures(), view.diagram(), view.project().getModel(), shaped, link);
    index = at;
    origin = pressed;
    moved = false;
  }

  /**
   * Moves the point of the route being shaped.
   *
   * @param point the new place of the point, on the grid.
   */
  void moveBend(final Point point) {
    final List<Point> points = new ArrayList<>(route);
    points.set(index, point);
    reshape(points);
  }

  /**
   * Moves the segment of the route being shaped with the pointer, by steps of the grid.
   *
   * @param point the point of the pointer, in the diagram.
   */
  void moveSegment(final Point point) {
    final Point from = view.snap(origin);
    final Point to = view.snap(point);
    final double dx = to.x() - from.x();
    final double dy = to.y() - from.y();
    final List<Point> points = new ArrayList<>(route);
    points.set(index - 1, route.get(index - 1).translate(dx, dy));
    points.set(index, route.get(index).translate(dx, dy));
    reshape(points);
  }

  /**
   * Writes a new route of the link or line being shaped, its labels placed by the user following it, and redraws.
   *
   * @param points the new route.
   */
  private void reshape(final List<Point> points) {
    final EdgeLayout edge = initial.withPoints(points);
    view.putRoute(line, EdgeMoves.labelsFollowing(edge, route, LinkFigure.route(edge, nodes[0], nodes[1],
                                                                                  view.diagram().getGridSize())));
    moved = true;
    view.refresh();
  }

  /**
   * Ends the move of a point or of a segment of a route, if it changed: tidies the route ({@link Routes#tidy}), moves
   * its labels that cross its line or hide behind an element to a free place ({@link #freed}), and records one action.
   */
  void endRoute() {
    if (moved) {
      final LinkFigure link = view.lineOf(line).orElseThrow();
      view.putRoute(line, view.routeOf(line).orElseThrow().withPoints(Routes.tidy(link.points(), nodes[0],
                                                                                    nodes[1])));
      view.refresh();
      view.putRoute(line, freed(view.routeOf(line).orElseThrow(), view.lineOf(line).orElseThrow()));
      view.recordAction("action.bend");
    }
    line = null;
  }

  /**
   * Returns the layout of a link whose labels neither cross its line nor hide behind an element of the diagram (a
   * classifier, a note, the diamond of an n-ary association, or a label of the link placed before).
   *
   * @param edge the layout of the link.
   * @param link its figure, as laid out with the layout.
   *
   * @return the layout, its labels that were not free placed at the closest free place ({@link LabelPlaces#free}).
   */
  private EdgeLayout freed(final EdgeLayout edge, final LinkFigure link) {
    final ClassDiagramFigures figures = view.figures();
    final List<Rectangle> obstacles = new ArrayList<>();
    figures.entities().values().forEach(entity -> obstacles.add(entity.bounds()));
    figures.notes().forEach(note -> obstacles.add(note.bounds()));
    obstacles.addAll(figures.diamonds().values());
    EdgeLayout result = edge;
    for (final LinkFigure.Label shown : link.labels()) {
      final Rectangle place = LabelPlaces.free(shown.bounds(), link.points(), obstacles);
      if (!place.equals(shown.bounds())) {
        result = placed(result, shown, place);
      }
      obstacles.add(place);
    }
    return result;
  }

  // *******************************************************************************************************************
  // Labels
  // *******************************************************************************************************************

  /**
   * Starts moving the label of a link pressed: its name, a role or a multiplicity; or a role or a multiplicity of an
   * n-ary association, at one of its classifiers (issue 126 of GitLab).
   *
   * @param point the point pressed, in the diagram.
   * @param hit what is under the point.
   *
   * @return {@code true} if the point is on a label of a link or of an n-ary association.
   */
  @SuppressWarnings("java:S6878")
  boolean startLabel(final Point point, final ClassDiagramFigures.Hit hit) {
    switch (hit) {
      case ClassDiagramFigures.MultiLabelHit multi -> {
        line = Selected.element(multi.id());
        label = multi.label();
        multiEnd = multi.entityId();
      }
      case ClassDiagramFigures.LinkHit link when link.label().isPresent() -> {
        line = Selected.element(link.id());
        label = link.label().get();
        multiEnd = -1;
      }
      default -> {
        return false;
      }
    }
    origin = point;
    moved = false;
    return true;
  }

  /**
   * Moves the label being moved with the pointer; the label of a role of an n-ary association is the only label of
   * the end of its line, saved as its first one (see {@link ClassDiagramFigures}).
   *
   * @param point the point of the pointer, in the diagram.
   */
  void moveLabel(final Point point) {
    final Rectangle bounds = label.bounds().translate(point.x() - origin.x(), point.y() - origin.y());
    if (multiEnd < 0) {
      view.putRoute(line, placed(view.routeOf(line).orElseThrow(), label, bounds));
    } else {
      final MultiLayout multi = view.diagram().multi(line.id()).orElseThrow();
      final Map<Integer, EdgeLayout> lines = new LinkedHashMap<>(multi.lines());
      lines.put(multiEnd, placed(lines.getOrDefault(multiEnd, EdgeLayout.of(multi.color())),
                                 new LinkFigure.Label(label.text(), label.bounds(), label.kind(), 0), bounds));
      view.diagram().putMulti(line.id(), multi.withLines(lines));
    }
    moved = true;
    view.refresh();
  }

  /**
   * Ends the move of a label: records the action, if the label moved.
   */
  void endLabel() {
    if (moved) {
      view.recordAction("action.label");
    }
    line = null;
    label = null;
  }

  /**
   * Returns the layout of a link with a label placed by the user.
   *
   * @param edge the layout.
   * @param moving the label, as drawn.
   * @param bounds its new place.
   *
   * @return the layout, the label at its place.
   */
  static EdgeLayout placed(final EdgeLayout edge, final LinkFigure.Label moving, final Rectangle bounds) {
    return switch (moving.kind()) {
      case NAME -> edge.withLabels(bounds, edge.roles(), edge.multiplicities());
      case ROLE -> edge.withLabels(edge.label(), at(edge.roles(), moving.end(), bounds), edge.multiplicities());
      case MULTIPLICITY -> edge.withLabels(edge.label(), edge.roles(), at(edge.multiplicities(), moving.end(),
                                                                            bounds));
    };
  }

  /**
   * Returns the places of the labels of the ends with one of them changed.
   *
   * @param places the places, one per end, possibly fewer.
   * @param end the index of the end.
   * @param bounds the place of its label.
   *
   * @return the places, the ends before it without place left empty.
   */
  private static List<Rectangle> at(final List<Rectangle> places, final int end, final Rectangle bounds) {
    final List<Rectangle> result = new ArrayList<>(places);
    while (result.size() <= end) {
      result.add(Rectangle.EMPTY);
    }
    result.set(end, bounds);
    return result;
  }

}
