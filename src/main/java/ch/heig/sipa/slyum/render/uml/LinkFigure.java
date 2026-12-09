package ch.heig.sipa.slyum.render.uml;

import ch.heig.sipa.slyum.geometry.Doubles;
import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.EdgeLayout;
import ch.heig.sipa.slyum.render.FontSpec;
import ch.heig.sipa.slyum.render.LineStyle;
import ch.heig.sipa.slyum.render.Painter;
import ch.heig.sipa.slyum.render.TextMeasurer;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The figure of a link of a class diagram: a relation, the dashed line of an association class, a line of an n-ary
 * association or of a note, with its ends ({@link Ends}) and its labels (name, roles, multiplicities).
 *
 * <p><b>Route</b> ({@link #route}): the points of the layout when the user placed them, their ends brought back on
 * the borders of their nodes ({@link #anchor}); otherwise a straight segment
 * between the borders of both nodes, towards their centres, or a loop around the top right corner when both ends are
 * the same node (a relation of a classifier with itself).</p>
 *
 * <p><b>Labels</b>: each label is drawn where the user left it (layout of the link), otherwise next to the middle of
 * the route (name) or next to its ends (roles above the line, multiplicities below).</p>
 *
 * <p>Immutable, safe for concurrent use once laid out.</p>
 */
public final class LinkFigure {

  /** The size of the loop of a link of a node with itself. */
  public static final double LOOP = 30;
  /** The distance between a label placed automatically and the line. */
  public static final double LABEL_GAP = 4;
  /** The distance from the end of the route of a label of an end placed automatically. */
  public static final double END_LABEL_OFFSET = 10;
  /** The distance from the route under which a point is on the link. */
  public static final double HIT_DISTANCE = 4;
  /** The offset from the size of a route to its point before the last one. */
  private static final int BEFORE_LAST = 2;
  /** The factor of the half of a length. */
  private static final double HALF = 0.5;

  /**
   * A label of the link.
   *
   * @param text the text.
   * @param bounds its rectangle, where it is drawn, clicked and edited.
   * @param kind what the label shows.
   * @param end the index of the end of a role or a multiplicity, 0 for the name.
   */
  public record Label(String text, Rectangle bounds, LabelKind kind, int end) {
  }

  /**
   * What a label shows.
   */
  public enum LabelKind {

    /** The name of the relation. */
    NAME,

    /** The name of a role. */
    ROLE,

    /** A multiplicity. */
    MULTIPLICITY

  }

  /**
   * The texts of the labels of a link.
   *
   * @param name the name, empty for none.
   * @param roles the names of the roles, one per end in order, or empty.
   * @param multiplicities the multiplicities, one per end in order, or empty.
   */
  public record Texts(String name, List<String> roles, List<String> multiplicities) {

    /** No label. */
    public static final Texts NONE = new Texts("", List.of(), List.of());

    /**
     * Copies the lists.
     *
     * @param name the name.
     * @param roles the roles.
     * @param multiplicities the multiplicities.
     */
    public Texts {
      Objects.requireNonNull(name, "name");
      roles = List.copyOf(roles);
      multiplicities = List.copyOf(multiplicities);
    }

  }

  /** The route. */
  private final List<Point> points;
  /** The line drawn: the route with its jumps over the links under it ({@link Jumps}). */
  private final List<Point> line;
  /** The colour of the line. */
  private final Rgb color;
  /** The style of the line. */
  private final LineStyle style;
  /** The end at the first point. */
  private final Ends start;
  /** The end at the last point. */
  private final Ends end;
  /** The labels. */
  private final List<Label> labels;

  /**
   * Creates a figure laid out.
   *
   * @param points the route.
   * @param color the colour.
   * @param style the style of the line.
   * @param start the end at the first point.
   * @param end the end at the last point.
   * @param labels the labels.
   * @param line the line drawn, the route with its jumps.
   */
  private LinkFigure(final List<Point> points, final Rgb color, final LineStyle style, final Ends start,
                     final Ends end, final List<Label> labels, final List<Point> line) {
    this.points = List.copyOf(points);
    this.line = List.copyOf(line);
    this.color = color;
    this.style = style;
    this.start = start;
    this.end = end;
    this.labels = List.copyOf(labels);
  }

  /**
   * Lays out a link.
   *
   * @param edge the layout of the link.
   * @param source the bounds of the node of the source.
   * @param target the bounds of the node of the target.
   * @param style the style of the line.
   * @param ends the ends at the first and at the last point.
   * @param texts the texts of the labels.
   * @param font the font of the labels.
   * @param measurer the measure of the texts.
   *
   * @return the figure.
   */
  public static LinkFigure layout(final EdgeLayout edge, final Rectangle source, final Rectangle target,
                                  final LineStyle style, final Ends[] ends, final Texts texts, final FontSpec font,
                                  final TextMeasurer measurer) {
    final List<Point> route = route(edge, source, target);
    final List<Label> labels = new ArrayList<>();
    if (!texts.name().isEmpty()) {
      final Point middle = middle(route);
      labels.add(new Label(texts.name(), place(edge.label(), texts.name(), middle.translate(LABEL_GAP, -LABEL_GAP),
                                               font, measurer), LabelKind.NAME, 0));
    }
    endLabels(labels, LabelKind.ROLE, texts.roles(), edge.roles(), route, -1, font, measurer);
    endLabels(labels, LabelKind.MULTIPLICITY, texts.multiplicities(), edge.multiplicities(), route, 1, font, measurer);
    return new LinkFigure(route, edge.color(), style, ends[0], ends[1], labels, route);
  }

  /**
   * Returns this figure jumping over the links under it, at each crossing of its route with theirs, as Slyum 5.x.
   *
   * @param under the routes of the links drawn before it, over which it jumps.
   * @param radius the radius of a jump, positive, or zero for no jump.
   *
   * @return the figure, with the same route, ends and labels.
   */
  public LinkFigure over(final List<List<Point>> under, final double radius) {
    return new LinkFigure(points, color, style, start, end, labels, Jumps.path(points, under, radius));
  }

  /**
   * Returns the line drawn: the route with its jumps.
   *
   * @return the points of the line, unmodifiable.
   */
  public List<Point> line() {
    return line;
  }

  /**
   * Returns the style of the line.
   *
   * @return solid or dashed.
   */
  public LineStyle style() {
    return style;
  }

  /**
   * Returns the route of a link.
   *
   * @param edge the layout of the link.
   * @param source the bounds of the node of the source.
   * @param target the bounds of the node of the target.
   *
   * @return the points of the layout, or a segment between the borders, or a loop for the same node.
   */
  public static List<Point> route(final EdgeLayout edge, final Rectangle source, final Rectangle target) {
    if (!edge.points().isEmpty()) {
      final List<Point> points = new ArrayList<>(edge.points());
      points.set(0, anchor(source, points.getFirst(), points.get(1)));
      points.set(points.size() - 1, anchor(target, points.getLast(), points.get(points.size() - BEFORE_LAST)));
      return List.copyOf(points);
    }
    if (source.equals(target)) {
      final double x = source.maxX() - source.width() / 4;
      final double y = source.y() + source.height() / 4;
      return List.of(new Point(x, source.y()), new Point(x, source.y() - LOOP),
                     new Point(source.maxX() + LOOP, source.y() - LOOP), new Point(source.maxX() + LOOP, y),
                     new Point(source.maxX(), y));
    }
    return List.of(source.borderTowards(target.center()), target.borderTowards(source.center()));
  }

  /**
   * Places an end of a route on the border of its node, as the magnetic grips of Slyum 5.x: the end kept by the
   * layout is brought inside the node, then joined to its neighbour; the end is where that segment enters the node.
   * The routes saved by Slyum 5.x, or kept while their node moved or changed size, so always touch their node.
   *
   * @param node the bounds of the node; a rectangle of size zero for a point (the middle of an association).
   * @param end the end kept by the layout.
   * @param neighbour the next point of the route.
   *
   * @return the end on the border; the point of a node of size zero; the end itself when the neighbour is inside the
   *     node (overlapping nodes).
   */
  static Point anchor(final Rectangle node, final Point end, final Point neighbour) {
    if (Doubles.isZero(node.width()) && Doubles.isZero(node.height())) {
      return node.location();
    }
    if (node.contains(neighbour)) {
      return end;
    }
    return node.entry(neighbour, node.clamp(end));
  }

  /**
   * Returns the point of the route closest to a point: where a line of a note attaches to this link.
   *
   * @param point a point of the diagram.
   *
   * @return the closest point of the segments of the route.
   */
  public Point nearest(final Point point) {
    Point best = points.getFirst();
    for (int index = 1; index < points.size(); index++) {
      final Point candidate = closest(point, points.get(index - 1), points.get(index));
      if (candidate.distance(point) < best.distance(point)) {
        best = candidate;
      }
    }
    return best;
  }

  /**
   * Adds the labels of the ends: roles or multiplicities. A label is placed beyond the end of the route, away from its
   * node: when the line leaves the node towards the left, rather horizontally, the label ends there instead of starting
   * there, so that it is not drawn under the node (alpha 2 feedback).
   *
   * @param labels receives the labels.
   * @param kind the kind of the labels.
   * @param texts the texts, one per end.
   * @param placed the places left by the user, one per end, or empty.
   * @param route the route.
   * @param side -1 to place them above the line, 1 below.
   * @param font the font.
   * @param measurer the measure of the texts.
   */
  private static void endLabels(final List<Label> labels, final LabelKind kind, final List<String> texts,
                                final List<Rectangle> placed, final List<Point> route, final int side,
                                final FontSpec font, final TextMeasurer measurer) {
    for (int index = 0; index < texts.size(); index++) {
      final String text = texts.get(index);
      if (text.isEmpty()) {
        continue;
      }
      final boolean last = index == texts.size() - 1 && texts.size() > 1;
      final Point tip = last ? route.getLast() : route.getFirst();
      final Point next = last ? route.get(route.size() - BEFORE_LAST) : route.get(1);
      final double length = Math.max(1, tip.distance(next));
      final double ux = (next.x() - tip.x()) / length;
      final double uy = (next.y() - tip.y()) / length;
      final double height = measurer.lineHeight(font);
      final double before = (ux < 0 && Math.abs(ux) > Math.abs(uy)) ? measurer.width(text, font) : 0;
      final Point anchor = new Point(tip.x() + ux * END_LABEL_OFFSET - uy * side * LABEL_GAP - before,
                                     tip.y() + uy * END_LABEL_OFFSET + (side < 0 ? -height : LABEL_GAP));
      labels.add(new Label(text, place(index < placed.size() ? placed.get(index) : null, text, anchor, font,
                                       measurer), kind, index));
    }
  }

  /**
   * Returns the rectangle of a label: the one left by the user, resized to the text, or one at a point.
   *
   * @param placed the rectangle left by the user, or {@code null}; an empty one (no width, as
   *     {@link Rectangle#EMPTY}) is the place of an end the user did not move, as {@code null}.
   * @param text the text.
   * @param fallback the top left corner when the user left none.
   * @param font the font.
   * @param measurer the measure of the texts.
   *
   * @return the rectangle of the label.
   */
  private static Rectangle place(final Rectangle placed, final String text, final Point fallback,
                                 final FontSpec font, final TextMeasurer measurer) {
    final Point location = (placed == null || Doubles.isZero(placed.width())) ? fallback : placed.location();
    return new Rectangle(location.x(), location.y(), measurer.width(text, font), measurer.lineHeight(font));
  }

  /**
   * Returns the middle of a route, measured along it.
   *
   * @param route the route, at least two points.
   *
   * @return the point at half of its length.
   */
  public static Point middle(final List<Point> route) {
    double total = 0;
    for (int index = 1; index < route.size(); index++) {
      total += route.get(index - 1).distance(route.get(index));
    }
    double remaining = total * HALF;
    for (int index = 1; index < route.size(); index++) {
      final Point from = route.get(index - 1);
      final Point to = route.get(index);
      final double length = from.distance(to);
      if (length > 0 && remaining <= length) {
        final double ratio = remaining / length;
        return new Point(from.x() + (to.x() - from.x()) * ratio, from.y() + (to.y() - from.y()) * ratio);
      }
      remaining -= length;
    }
    return route.getFirst();
  }

  /**
   * Returns the route.
   *
   * @return the points, unmodifiable.
   */
  public List<Point> points() {
    return points;
  }

  /**
   * Returns the labels.
   *
   * @return the labels, unmodifiable.
   */
  public List<Label> labels() {
    return labels;
  }

  /**
   * Returns the label at a point.
   *
   * @param point a point of the diagram.
   *
   * @return the label whose rectangle holds the point, or nothing.
   */
  public Optional<Label> labelAt(final Point point) {
    return labels.stream().filter(label -> label.bounds().contains(point)).findFirst();
  }

  /**
   * Tells whether a point is on the line.
   *
   * @param point a point of the diagram.
   *
   * @return {@code true} if the point is closer than {@value #HIT_DISTANCE} to a segment of the route.
   */
  public boolean contains(final Point point) {
    for (int index = 1; index < points.size(); index++) {
      if (distance(point, points.get(index - 1), points.get(index)) <= HIT_DISTANCE) {
        return true;
      }
    }
    return false;
  }

  /**
   * Returns the distance between a point and a segment.
   *
   * @param point the point.
   * @param from the start of the segment.
   * @param to the end of the segment.
   *
   * @return the distance to the closest point of the segment.
   */
  static double distance(final Point point, final Point from, final Point to) {
    return point.distance(closest(point, from, to));
  }

  /**
   * Returns the point of a segment closest to a point.
   *
   * @param point the point.
   * @param from the start of the segment.
   * @param to the end of the segment.
   *
   * @return the projection of the point on the segment, within its ends.
   */
  public static Point closest(final Point point, final Point from, final Point to) {
    final double dx = to.x() - from.x();
    final double dy = to.y() - from.y();
    final double squared = (dx * dx) + (dy * dy);
    if (Doubles.isZero(squared)) {
      return from;
    }
    final double ratio = Math.clamp(((point.x() - from.x()) * dx + (point.y() - from.y()) * dy) / squared, 0, 1);
    return new Point(from.x() + ratio * dx, from.y() + ratio * dy);
  }

  /**
   * Draws the link: its line, its ends and its labels.
   *
   * @param painter the surface.
   * @param diagram the style of the diagram (colour of the texts, background inside the hollow ends).
   */
  public void paint(final Painter painter, final DiagramStyle diagram) {
    painter.setStroke(color, Ends.LINE_WIDTH, style);
    painter.strokePolyline(line);
    start.paint(painter, points.get(1), points.getFirst(), color, diagram.background());
    end.paint(painter, points.get(points.size() - BEFORE_LAST), points.getLast(), color, diagram.background());
    painter.setFill(diagram.text());
    for (final Label label : labels) {
      painter.fillText(label.text(), new Point(label.bounds().x(), label.bounds().y()
                                                                   + painter.measurer().ascent(diagram.font())),
                       diagram.font());
    }
  }

}
