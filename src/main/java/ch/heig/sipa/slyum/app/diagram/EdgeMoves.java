package ch.heig.sipa.slyum.app.diagram;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.EdgeLayout;
import ch.heig.sipa.slyum.model.uml.AssociationClass;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.Multi;
import ch.heig.sipa.slyum.model.uml.Relationship;
import ch.heig.sipa.slyum.render.uml.ClassDiagramFigures;
import ch.heig.sipa.slyum.render.uml.ClassifierFigure;
import ch.heig.sipa.slyum.render.uml.LinkFigure;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The geometry of the routes of the links edited by the view of a diagram: a route following the elements moved (and
 * which of its ends follow them), a route moved as a whole, the segment of a route closest to a point.
 *
 * <p>Stateless, safe for concurrent use.</p>
 */
final class EdgeMoves {

  /** The base of the encoding of a note as an end of a link: {@code NOTE_SOURCE - index}. */
  public static final int NOTE_SOURCE = -2;

  /**
   * Not instantiable.
   */
  private EdgeMoves() {
  }

  /**
   * Returns the layout of a link whose ends follow moved elements.
   *
   * @param edge the layout.
   * @param first {@code true} if the element of the first end moved.
   * @param last {@code true} if the element of the last end moved.
   * @param dx the horizontal offset.
   * @param dy the vertical offset.
   *
   * @return the layout moved as a whole when both ends moved, with its moved end and the labels placed at that end
   *     otherwise (a link without route has no end to move, its labels follow all the same), the same layout when no
   *     end moved.
   */
  static EdgeLayout followed(final EdgeLayout edge, final boolean first, final boolean last, final double dx,
                                     final double dy) {
    if (!first && !last) {
      return edge;
    }
    if (first && last) {
      return translated(edge, dx, dy);
    }
    final List<Point> points = new ArrayList<>(edge.points());
    if (!points.isEmpty()) {
      final int end = first ? 0 : (points.size() - 1);
      points.set(end, points.get(end).translate(dx, dy));
    }
    final int label = first ? 0 : 1;
    return edge.withPoints(points).withLabels(edge.label(), movedAt(edge.roles(), label, dx, dy),
                                              movedAt(edge.multiplicities(), label, dx, dy));
  }

  /**
   * Tells whether the first end of a link follows the moved classifiers: the source of a relation or of the
   * association of an association class; for the dashed line of an association class ({@link Diagram#classLineKey}),
   * its association when both its ends moved, its line then moving as a whole (otherwise the diagram projects the end
   * of the dashed line on the association again, which keeps it in place when the association moves along its own
   * direction).
   *
   * @param model the model of the diagram.
   * @param key the key of the link in the diagram.
   * @param moved the identifiers of the classifiers and diamonds moved.
   *
   * @return {@code true} if the first end of the link moves with the classifiers.
   */
  static boolean firstEndMoved(final UmlModel model, final int key, final Set<Integer> moved) {
    if (key < 0) {
      return relationOf(model, -key).filter(relation -> bothEndsMoved(relation, moved)).isPresent();
    }
    return relationOf(model, key).filter(relation -> moved.contains(relation.getSource().getId())).isPresent();
  }

  /**
   * Tells whether the last end of a link follows the moved classifiers: the target of a relation or of the association
   * of an association class; the class of the dashed line of an association class.
   *
   * @param model the model of the diagram.
   * @param key the key of the link in the diagram.
   * @param moved the identifiers of the classifiers and diamonds moved.
   *
   * @return {@code true} if the last end of the link moves with the classifiers.
   */
  static boolean lastEndMoved(final UmlModel model, final int key, final Set<Integer> moved) {
    if (key < 0) {
      return moved.contains(-key);
    }
    return relationOf(model, key).filter(relation -> moved.contains(relation.getTarget().getId())).isPresent();
  }

  /**
   * Returns the relation drawn by a link: a relation, or the association of an association class.
   *
   * @param model the model of the diagram.
   * @param id the identifier of the element.
   *
   * @return the relation, or nothing for another element.
   */
  static Optional<Relationship> relationOf(final UmlModel model, final int id) {
    return model.find(id).map(element -> element instanceof AssociationClass associationClass
        ? associationClass.getAssociation() : element).filter(Relationship.class::isInstance)
                .map(Relationship.class::cast);
  }

  /**
   * Tells whether an element to which a line is attached moves with the moved classifiers and diamonds: the element
   * itself, or a relation between two classifiers both moved, its line then moving as a whole.
   *
   * @param model the model of the diagram.
   * @param id the identifier of the element.
   * @param moved the identifiers of the classifiers and diamonds moved.
   *
   * @return {@code true} if the element moves.
   */
  static boolean followsMoved(final UmlModel model, final int id, final Set<Integer> moved) {
    return moved.contains(id) || relationOf(model, id).filter(relation -> bothEndsMoved(relation, moved)).isPresent();
  }

  /**
   * Tells whether a relation, not an n-ary association, has both its ends moved, its line then moving as a whole.
   *
   * @param relationship the relation.
   * @param moved the identifiers of the classifiers and diamonds moved.
   *
   * @return {@code true} if it is not a {@link Multi} and both its ends are moved.
   */
  private static boolean bothEndsMoved(final Relationship relationship, final Set<Integer> moved) {
    return !(relationship instanceof Multi) && moved.contains(relationship.getSource().getId())
           && moved.contains(relationship.getTarget().getId());
  }

  /**
   * Returns a route without its bend closest to a point.
   *
   * @param route the route, with at least one bend (three points).
   * @param point the point.
   *
   * @return the route without the bend (neither end) closest to the point.
   */
  static List<Point> withoutClosestBend(final List<Point> route, final Point point) {
    final List<Point> points = new ArrayList<>(route);
    int closest = 1;
    for (int index = closest + 1; index < points.size() - 1; index++) {
      if (points.get(index).distance(point) < points.get(closest).distance(point)) {
        closest = index;
      }
    }
    points.remove(closest);
    return points;
  }

  /**
   * Returns the layout of a link whose labels placed by the user follow its route reshaped (issue 126 of GitLab): the
   * labels of an end (role, multiplicity) move as that end, the name as the middle of the route; a label placed
   * automatically follows the route anyway.
   *
   * @param edge the layout, with its new route.
   * @param before the route drawn before the change, at least two points.
   * @param after the route drawn after the change, at least two points.
   *
   * @return the layout, its labels moved.
   */
  static EdgeLayout labelsFollowing(final EdgeLayout edge, final List<Point> before, final List<Point> after) {
    final Point first = offset(before.getFirst(), after.getFirst());
    final Point last = offset(before.getLast(), after.getLast());
    final Point middle = offset(LinkFigure.middle(before), LinkFigure.middle(after));
    return edge.withLabels(edge.label() == null ? null : edge.label().translate(middle.x(), middle.y()),
                           movedAt(movedAt(edge.roles(), 0, first.x(), first.y()), 1, last.x(), last.y()),
                           movedAt(movedAt(edge.multiplicities(), 0, first.x(), first.y()), 1, last.x(), last.y()));
  }

  /**
   * Returns the offset from a point to another one.
   *
   * @param from the first point.
   * @param to the second point.
   *
   * @return the offset, as a point.
   */
  private static Point offset(final Point from, final Point to) {
    return new Point(to.x() - from.x(), to.y() - from.y());
  }

  /**
   * Returns the places of the labels of the ends of a link, the one of an end moved by an offset.
   *
   * @param boxes the places, one per end, or empty.
   * @param end the index of the end moved.
   * @param dx the horizontal offset.
   * @param dy the vertical offset.
   *
   * @return the places, the one of the end moved.
   */
  static List<Rectangle> movedAt(final List<Rectangle> boxes, final int end, final double dx,
                                         final double dy) {
    final List<Rectangle> result = new ArrayList<>(boxes);
    if (end < result.size()) {
      result.set(end, result.get(end).translate(dx, dy));
    }
    return result;
  }

  /**
   * Returns a layout of a link moved by an offset, with its labels.
   *
   * @param edge the layout.
   * @param dx the horizontal offset.
   * @param dy the vertical offset.
   *
   * @return the layout moved.
   */
  static EdgeLayout translated(final EdgeLayout edge, final double dx, final double dy) {
    return edge.withPoints(edge.points().stream().map(point -> point.translate(dx, dy)).toList())
               .withLabels(edge.label() == null ? null : edge.label().translate(dx, dy),
                           edge.roles().stream().map(box -> box.translate(dx, dy)).toList(),
                           edge.multiplicities().stream().map(box -> box.translate(dx, dy)).toList());
  }

  /**
   * Returns the segment of a route closest to a point.
   *
   * @param route the route, at least two points.
   * @param point the point.
   *
   * @return the index of the second point of the segment, where a bend at the point is inserted.
   */
  static int segmentAt(final List<Point> route, final Point point) {
    int best = 1;
    for (int index = best + 1; index < route.size(); index++) {
      if (distanceTo(route, index, point) < distanceTo(route, best, point)) {
        best = index;
      }
    }
    return best;
  }

  /**
   * Returns the distance between a point and a segment of a route.
   *
   * @param route the route.
   * @param index the index of the second point of the segment.
   * @param point the point.
   *
   * @return the distance.
   */
  static double distanceTo(final List<Point> route, final int index, final Point point) {
    return LinkFigure.closest(point, route.get(index - 1), route.get(index)).distance(point);
  }

  /**
   * Returns the bounds of the nodes at both ends of a link or line.
   *
   * @param figures the figures of the diagram, as laid out.
   * @param diagram the diagram.
   * @param model the model of the project.
   * @param line the link or line, drawn.
   * @param link its figure.
   *
   * @return the bounds at the first and at the last point: the classifiers of a relation; the point of the association
   *     (a rectangle of size zero) and the classifier of an association class; the note and the element of the line
   *     of a note (a rectangle of size zero at its last point for a link). The line is drawn, so are its ends.
   */
  static Rectangle[] nodesOf(final ClassDiagramFigures figures, final Diagram diagram, final UmlModel model,
                             final Selected line, final LinkFigure link) {
    final Map<Integer, ClassifierFigure> entities = figures.entities();
    if (line.is(Selected.Kind.NOTE_LINE)) {
      final int target = diagram.getNotes().get(line.note()).links().get(line.link()).elementId();
      final Rectangle element = Optional.ofNullable(entities.get(target)).map(ClassifierFigure::bounds)
                                        .or(() -> Optional.ofNullable(figures.diamonds().get(target)))
                                        .orElseGet(() -> around(link.points().getLast()));
      return new Rectangle[] {figures.notes().get(line.note()).bounds(), element};
    }
    if (line.is(Selected.Kind.LINE)) {
      return new Rectangle[] {around(link.points().getFirst()), entities.get(-line.id()).bounds()};
    }
    final Relationship relationship = relationOf(model, line.id()).orElseThrow();
    return new Rectangle[] {entities.get(relationship.getSource().getId()).bounds(),
                            entities.get(relationship.getTarget().getId()).bounds()};
  }

  /**
   * Returns the end of a link on what is under a point.
   *
   * @param hit what is under the point.
   *
   * @return the identifier of an element, {@code NOTE_SOURCE - index} for a note, -1 for the line of a note.
   */
  @SuppressWarnings("java:S6878")
  static int endOf(final ClassDiagramFigures.Hit hit) {
    return hit instanceof ClassDiagramFigures.NoteHit note ? (NOTE_SOURCE - note.index()) : hit.elementId();
  }

  /**
   * Returns the place of something selected, where a view is centred.
   *
   * @param view the view.
   * @param selected the selection.
   *
   * @return the bounds of a classifier, a note or a diamond ({@link DiagramView#boundsOf}), the middle of the route of
   *     a link or of a line (a rectangle of size zero), or nothing if it is not drawn.
   */
  static Optional<Rectangle> placeOf(final DiagramView view, final Selected selected) {
    return view.boundsOf(selected).or(() -> view.lineOf(selected).map(
        link -> around(LinkFigure.middle(link.points()))));
  }

  /**
   * Returns a rectangle of size zero at a point: the end of a line on a link.
   *
   * @param point the point.
   *
   * @return the rectangle.
   */
  private static Rectangle around(final Point point) {
    return new Rectangle(point.x(), point.y(), 0, 0);
  }

}
