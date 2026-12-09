package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.model.project.EdgeLayout;
import ch.heig.sipa.slyum.render.uml.ClassDiagramFigures;
import ch.heig.sipa.slyum.render.uml.LinkFigure;
import ch.heig.sipa.slyum.render.uml.Routes;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The gestures of the cursor of a {@link DiagramView} on the links and lines: shaping a route (gesture
 * {@link Gesture#BEND}), as Slyum 5.x, and moving a label of a link, its name, a role or a multiplicity (gesture
 * {@link Gesture#LABEL}, alpha 2 feedback).
 *
 * <p><b>Algorithm</b>: a gesture starts on a press, remembers what it shapes, writes the layout of the link at each
 * move of the pointer, and records one step of the history when it ends, only if the pointer moved. A label moved is
 * placed where the user leaves it ({@link EdgeLayout#roles()}, {@link EdgeLayout#multiplicities()}, one place per
 * end); the place of an end before it that the user did not move is kept empty ({@link Rectangle#EMPTY}), so that it
 * stays placed automatically ({@link LinkFigure}).</p>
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
  /** The route being shaped by the gesture {@link Gesture#BEND}. */
  private List<Point> route = List.of();
  /** The index of the point of {@link #route} that the gesture moves. */
  private int index;
  /** The label moved by the gesture {@link Gesture#LABEL}, as drawn when it started, or {@code null}. */
  private LinkFigure.Label label;
  /** The point where the gesture {@link Gesture#LABEL} started. */
  private Point origin = Point.ORIGIN;
  /** {@code true} once the gesture moved its point or its label. */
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
   * Starts shaping the route of a selected link or line, as Slyum 5.x: on one of its points (a bend or an end), or on
   * one of its segments, where a new bend is inserted. The route is written to the layout only once the point moves.
   *
   * @param point the point pressed, in the diagram.
   * @param hit what is under the point, or {@code null} for nothing.
   * @param reach the distance from a point of the route within which it is pressed, in the units of the diagram.
   *
   * @return {@code true} if the point is on a point or on a segment of a selected link or line.
   */
  boolean startBend(final Point point, final ClassDiagramFigures.Hit hit, final double reach) {
    final Optional<Selected> pressed = Optional.ofNullable(hit)
        .filter(found -> !(found instanceof ClassDiagramFigures.LinkHit link && link.label().isPresent()))
        .map(view::selectionOf);
    for (final Selected selected : view.selection()) {
      final Optional<LinkFigure> link = view.lineOf(selected);
      if (link.isEmpty()) {
        continue;
      }
      final List<Point> points = link.get().points();
      for (int at = 0; at < points.size(); at++) {
        if (points.get(at).distance(point) <= reach) {
          beginBend(selected, points, at);
          return true;
        }
      }
      if (pressed.filter(selected::equals).isPresent()) {
        final int segment = EdgeMoves.segmentAt(points, point);
        final List<Point> bent = new ArrayList<>(points);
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
   * @param shaped the link or line.
   * @param points its route, as drawn.
   * @param at the index of the point moved.
   */
  private void beginBend(final Selected shaped, final List<Point> points, final int at) {
    line = shaped;
    route = new ArrayList<>(points);
    index = at;
    moved = false;
  }

  /**
   * Moves the point of the route being shaped.
   *
   * @param point the new place of the point, on the grid.
   */
  void moveBend(final Point point) {
    route.set(index, point);
    moved = true;
    view.putRoute(line, view.routeOf(line).orElseThrow().withPoints(route));
    view.refresh();
  }

  /**
   * Ends the shaping of a route: tidies it ({@link Routes#tidy}) and records the action, if the point moved.
   */
  void endBend() {
    if (moved) {
      final LinkFigure link = view.lineOf(line).orElseThrow();
      final Rectangle[] nodes = EdgeMoves.nodesOf(view.figures(), view.diagram(), view.project().getModel(), line,
                                                  link);
      view.putRoute(line, view.routeOf(line).orElseThrow().withPoints(Routes.tidy(link.points(), nodes[0],
                                                                                    nodes[1])));
      view.recordAction("action.bend");
    }
    line = null;
  }

  // *******************************************************************************************************************
  // Labels
  // *******************************************************************************************************************

  /**
   * Starts moving the label of a link pressed: its name, a role or a multiplicity.
   *
   * @param point the point pressed, in the diagram.
   * @param hit what is under the point.
   *
   * @return {@code true} if the point is on a label of a link.
   */
  @SuppressWarnings("java:S6878")
  boolean startLabel(final Point point, final ClassDiagramFigures.Hit hit) {
    if (!(hit instanceof ClassDiagramFigures.LinkHit link) || link.label().isEmpty()) {
      return false;
    }
    line = Selected.element(link.id());
    label = link.label().get();
    origin = point;
    moved = false;
    return true;
  }

  /**
   * Moves the label being moved with the pointer.
   *
   * @param point the point of the pointer, in the diagram.
   */
  void moveLabel(final Point point) {
    final Rectangle bounds = label.bounds().translate(point.x() - origin.x(), point.y() - origin.y());
    view.putRoute(line, placed(view.routeOf(line).orElseThrow(), label, bounds));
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
