package ch.heig.sipa.slyum.render.uml;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.EdgeLayout;
import ch.heig.sipa.slyum.render.FixedMeasurer;
import ch.heig.sipa.slyum.render.LineStyle;
import ch.heig.sipa.slyum.render.RecordingPainter;
import ch.heig.sipa.slyum.render.TextMeasurer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link LinkFigure}: the route of a link, the places of its labels, the hit test and the drawing, on a
 * horizontal route from the origin to {@link #END}.
 */
final class LinkFigureTest {

  /** The length of the route of the tests. */
  private static final double LENGTH = 100;
  /** The size of the nodes of the tests. */
  private static final double SIZE = 40;
  /** The end of the route of the tests. */
  private static final Point END = new Point(LENGTH, 0);
  /** The route of the tests. */
  private static final List<Point> ROUTE = List.of(Point.ORIGIN, END);
  /** A distance far from the route. */
  private static final double FAR = 20;
  /** The number of points of a loop. */
  private static final int LOOP_POINTS = 5;
  /** The colour of the link. */
  private static final Rgb COLOR = Rgb.of(0x40, 0x40, 0x40);
  /** The layout of a link routed by the user. */
  private static final EdgeLayout ROUTED = EdgeLayout.of(COLOR).withPoints(ROUTE);
  /** The node of the source. */
  private static final Rectangle SOURCE = new Rectangle(0, 0, SIZE, SIZE);
  /** The node of the source of the route of the tests, whose top right corner is its first point. */
  private static final Rectangle LEFT = new Rectangle(-SIZE, 0, SIZE, SIZE);
  /** The node of the target, on the right of the source. */
  private static final Rectangle TARGET = new Rectangle(LENGTH, 0, SIZE, SIZE);
  /** No end. */
  private static final Ends[] PLAIN = {Ends.NONE, Ends.NONE};
  /** The measure of the tests. */
  private static final TextMeasurer MEASURER = new FixedMeasurer();
  /** The style of the tests. */
  private static final DiagramStyle STYLE = DiagramStyle.DEFAULT;

  /**
   * Lays out a link on the route of the tests.
   *
   * @param edge the layout of the link.
   * @param texts the texts of its labels.
   *
   * @return the figure.
   */
  private static LinkFigure layout(final EdgeLayout edge, final LinkFigure.Texts texts) {
    return LinkFigure.layout(edge, LEFT, TARGET, 0, LineStyle.SOLID, PLAIN, texts, STYLE.font(), MEASURER);
  }

  /**
   * Returns the rectangle of a label of the tests.
   *
   * @param location its top left corner.
   * @param text its text.
   *
   * @return the rectangle.
   */
  private static Rectangle label(final Point location, final String text) {
    return new Rectangle(location.x(), location.y(), MEASURER.width(text, STYLE.font()), FixedMeasurer.LINE_HEIGHT);
  }

  /**
   * Returns the width of the label of a text.
   *
   * @param text the text.
   *
   * @return its width.
   */
  private static double width(final String text) {
    return MEASURER.width(text, STYLE.font());
  }

  /**
   * The route left by the user is kept; otherwise the link goes from border to border towards the centres.
   */
  @Test
  @DisplayName("Link: the route of the user is kept, otherwise it goes from border to border")
  void testRoute() {
    assertAll(
        () -> assertEquals(ROUTE, LinkFigure.route(ROUTED, LEFT, TARGET, 0)),
        () -> assertEquals(List.of(new Point(SIZE, SIZE / 2), new Point(LENGTH, SIZE / 2)),
                           LinkFigure.route(EdgeLayout.of(COLOR), SOURCE, TARGET, 0)));
  }

  /**
   * The ends of a route left by the user are brought back on the borders of their nodes, which may have changed since
   * (a classifier of Slyum 5.x drawn with another height, a classifier moved or resized).
   */
  @Test
  @DisplayName("Link: the ends of a route are brought back on the borders of their nodes")
  void testAnchor() {
    final Point up = new Point(SIZE / 2, -LENGTH);
    final Point gap = new Point(SIZE / 2, SIZE + FAR);
    final Point inside = new Point(SIZE / 2, SIZE / 2);
    final Point beside = new Point(-FAR, SIZE / 2);
    assertAll(
        () -> assertEquals(new Point(SIZE / 2, SIZE), LinkFigure.anchor(SOURCE, gap, new Point(SIZE / 2, LENGTH))),
        () -> assertEquals(new Point(SIZE / 2, 0), LinkFigure.anchor(SOURCE, inside, up)),
        () -> assertEquals(new Point(0, SIZE / 2), LinkFigure.anchor(SOURCE, beside, new Point(-LENGTH, SIZE / 2))),
        () -> assertEquals(gap, LinkFigure.anchor(SOURCE, gap, inside)),
        () -> assertEquals(Point.ORIGIN, LinkFigure.anchor(Rectangle.EMPTY, gap, up)),
        () -> assertEquals(gap, LinkFigure.anchor(new Rectangle(0, 0, 0, SIZE), gap, new Point(0, SIZE / 2))),
        () -> assertEquals(List.of(new Point(SIZE, 0), END), LinkFigure.route(ROUTED, SOURCE, TARGET, 0)));
  }

  /**
   * A line of a note attaches to the point of a link closest to its end.
   */
  @Test
  @DisplayName("Link: the point of the route closest to a point is found")
  void testNearest() {
    final LinkFigure figure = LinkFigure.layout(EdgeLayout.of(COLOR).withPoints(List.of(Point.ORIGIN,
                                                                                      new Point(0, LENGTH), END)),
                                                Rectangle.EMPTY, new Rectangle(END.x(), END.y(), 0, 0), 0,
                                                LineStyle.SOLID, PLAIN, LinkFigure.Texts.NONE, STYLE.font(), MEASURER);
    assertAll(
        () -> assertEquals(new Point(0, FAR), figure.nearest(new Point(-FAR, FAR))),
        () -> assertEquals(new Point(FAR, 0), LinkFigure.closest(new Point(FAR, -FAR), Point.ORIGIN, END)),
        () -> assertEquals(END, LinkFigure.closest(Point.ORIGIN, END, END)));
  }

  /**
   * A link of a classifier with itself is a loop around its top right corner.
   */
  @Test
  @DisplayName("Link: a link of a classifier with itself is a loop around its top right corner")
  void testLoop() {
    final List<Point> loop = LinkFigure.route(EdgeLayout.of(COLOR), SOURCE, SOURCE, 0);
    final double x = SIZE - SIZE / (2 * 2);
    assertAll(
        () -> assertEquals(LOOP_POINTS, loop.size()),
        () -> assertEquals(new Point(x, 0), loop.getFirst()),
        () -> assertEquals(new Point(x, -LinkFigure.LOOP), loop.get(1)),
        () -> assertEquals(new Point(SIZE + LinkFigure.LOOP, -LinkFigure.LOOP), loop.get(2)),
        () -> assertEquals(new Point(SIZE, SIZE / (2 * 2)), loop.getLast()));
  }

  /**
   * The name is placed next to the middle of the route, unless the user placed it.
   */
  @Test
  @DisplayName("Link: the name is next to the middle of the route, unless the user placed it")
  void testName() {
    final Rectangle placed = new Rectangle(FAR, FAR, 1, 1);
    final LinkFigure automatic = layout(ROUTED, new LinkFigure.Texts("owns", List.of(), List.of()));
    final LinkFigure moved = layout(ROUTED.withLabels(placed, List.of(), List.of()),
                                    new LinkFigure.Texts("owns", List.of(), List.of()));
    final Point middle = new Point(LENGTH / 2 + LinkFigure.LABEL_GAP, -LinkFigure.LABEL_GAP);
    assertAll(
        () -> assertEquals(List.of(new LinkFigure.Label("owns", label(middle, "owns"), LinkFigure.LabelKind.NAME, 0)),
                           automatic.labels()),
        () -> assertEquals(label(placed.location(), "owns"), moved.labels().getFirst().bounds()),
        () -> assertTrue(layout(ROUTED, LinkFigure.Texts.NONE).labels().isEmpty()));
  }

  /**
   * The roles are above the line next to their end, the multiplicities below; the empty texts have no label (they
   * are slots). A label
   * of an end whose line leaves towards the left ends before the end, so that it is not drawn under its node (alpha 2
   * feedback).
   */
  @Test
  @DisplayName("Link: the roles are above the line at their end, the multiplicities below, never under their node")
  void testEndLabels() {
    final LinkFigure figure = layout(ROUTED, new LinkFigure.Texts("", List.of("-reader", "-book"), List.of("", "*")));
    final double height = FixedMeasurer.LINE_HEIGHT;
    final double offset = LinkFigure.END_LABEL_OFFSET;
    assertAll(
        () -> assertEquals(List.of(
            new LinkFigure.Label("-reader", label(new Point(offset, -height), "-reader"), LinkFigure.LabelKind.ROLE, 0),
            new LinkFigure.Label("-book", label(new Point(LENGTH - offset - width("-book"), -height), "-book"),
                                 LinkFigure.LabelKind.ROLE, 1),
            new LinkFigure.Label("*", label(new Point(LENGTH - offset - width("*"), LinkFigure.LABEL_GAP), "*"),
                                 LinkFigure.LabelKind.MULTIPLICITY, 1)), figure.labels()));
  }

  /**
   * A label of an end placed automatically never overlaps its node, even when the line leaves it upwards or downwards:
   * it slides along the line, away from the node (issue 126 of GitLab); a label placed by the user stays where it is.
   */
  @Test
  @DisplayName("Link: a label of an end placed automatically slides along the line out of its node")
  void testEndLabelsOutOfNodes() {
    final Rectangle top = new Rectangle(0, -LENGTH - SIZE, SIZE, SIZE);
    final Rectangle bottom = new Rectangle(0, LENGTH, SIZE, SIZE);
    final LinkFigure.Texts texts = new LinkFigure.Texts("", List.of("-up", "-down"), List.of("1", "*"));
    final LinkFigure figure = LinkFigure.layout(EdgeLayout.of(COLOR), top, bottom, 0, LineStyle.SOLID, PLAIN, texts,
                                                STYLE.font(), MEASURER);
    final Rectangle placed = new Rectangle(0, LENGTH, 1, 1);
    final LinkFigure kept = LinkFigure.layout(EdgeLayout.of(COLOR).withLabels(null, List.of(), List.of(
        Rectangle.EMPTY, placed)), top, bottom, 0, LineStyle.SOLID, PLAIN, texts, STYLE.font(), MEASURER);
    assertAll(
        () -> assertEquals(2 + 2, figure.labels().size()),
        () -> assertTrue(figure.labels().stream().noneMatch(label -> label.bounds().intersects(top)
                                                                     || label.bounds().intersects(bottom))),
        () -> assertEquals(placed.location(), kept.labels().getLast().bounds().location()));
  }

  /**
   * A link with a name to give and roles without name has slots, as the empty text boxes of Slyum 5.x (issue 126 of
   * GitLab): {@value LinkFigure#SLOT_WIDTH} wide, at the place of their label, never drawn nor found among the labels;
   * each label points to the middle of the route (name) or to its end (role, multiplicity).
   */
  @Test
  @DisplayName("Link: an empty name to give and empty roles are slots, each pointing to its place on the link")
  void testSlots() {
    final LinkFigure figure = layout(ROUTED, new LinkFigure.Texts("", List.of("", "-book"), List.of("1", "*"), true));
    final List<LinkFigure.Label> slots = figure.slots();
    final double height = FixedMeasurer.LINE_HEIGHT;
    assertAll(
        () -> assertEquals(List.of(LinkFigure.LabelKind.NAME, LinkFigure.LabelKind.ROLE),
                           slots.stream().map(LinkFigure.Label::kind).toList()),
        () -> assertEquals(new Rectangle(LENGTH / 2 + LinkFigure.LABEL_GAP, -LinkFigure.LABEL_GAP,
                                         LinkFigure.SLOT_WIDTH, height), slots.getFirst().bounds()),
        () -> assertEquals(new Rectangle(LinkFigure.END_LABEL_OFFSET, -height, LinkFigure.SLOT_WIDTH, height),
                           slots.getLast().bounds()),
        () -> assertEquals(List.of("-book", "1", "*"), figure.labels().stream().map(LinkFigure.Label::text).toList()),
        () -> assertEquals(LinkFigure.middle(figure.points()), figure.anchorOf(slots.getFirst())),
        () -> assertEquals(figure.points().getFirst(), figure.anchorOf(slots.getLast())),
        () -> assertEquals(figure.points().getLast(), figure.anchorOf(figure.labels().getFirst())),
        () -> assertTrue(layout(ROUTED, new LinkFigure.Texts("", List.of(), List.of())).slots().isEmpty()),
        () -> assertEquals(figure.slots(), figure.over(List.of(), 0).slots()));
  }

  /**
   * A single label of an end is at the first end, and the places left by the user are used.
   */
  @Test
  @DisplayName("Link: a single end label is at the first end, and a place left by the user is used")
  void testSingleEndLabel() {
    final Rectangle placed = new Rectangle(FAR, FAR, 1, 1);
    final LinkFigure single = layout(ROUTED, new LinkFigure.Texts("", List.of("-reader"), List.of()));
    final LinkFigure moved = layout(ROUTED.withLabels(null, List.of(placed), List.of()),
                                    new LinkFigure.Texts("", List.of("-reader", "-book"), List.of()));
    assertAll(
        () -> assertEquals(LinkFigure.END_LABEL_OFFSET, single.labels().getFirst().bounds().x()),
        () -> assertEquals(placed.location(), moved.labels().getFirst().bounds().location()),
        () -> assertEquals(LENGTH - LinkFigure.END_LABEL_OFFSET - width("-book"), moved.labels().get(1).bounds().x()));
  }

  /**
   * An end label of a route whose first segment has no length is placed at the end itself.
   */
  @Test
  @DisplayName("Link: an end label of a segment of length zero is placed at the end")
  void testZeroSegmentLabel() {
    final LinkFigure figure = layout(ROUTED.withPoints(List.of(Point.ORIGIN, Point.ORIGIN, END)),
                                     new LinkFigure.Texts("", List.of(), List.of("1")));
    assertEquals(new Point(0, LinkFigure.LABEL_GAP), figure.labels().getFirst().bounds().location());
  }

  /**
   * The middle of a route is measured along it, skipping the segments of length zero.
   */
  @Test
  @DisplayName("Link: the middle is measured along the route, skipping the segments of length zero")
  void testMiddle() {
    assertAll(
        () -> assertEquals(new Point(LENGTH / 2, 0), LinkFigure.middle(ROUTE)),
        () -> assertEquals(new Point(LENGTH, LENGTH / 2),
                           LinkFigure.middle(List.of(Point.ORIGIN, Point.ORIGIN, END, new Point(LENGTH, LENGTH),
                                                     new Point(LENGTH, LENGTH * 2)))),
        () -> assertEquals(END, LinkFigure.middle(List.of(END, END))));
  }

  /**
   * A point is on the link when it is close to a segment; the distance to a segment of length zero is the distance to
   * its point.
   */
  @Test
  @DisplayName("Link: a point close to a segment is on the link, a point far from it is not")
  void testContains() {
    final LinkFigure figure = layout(ROUTED, LinkFigure.Texts.NONE);
    assertAll(
        () -> assertTrue(figure.contains(new Point(LENGTH / 2, LinkFigure.HIT_DISTANCE))),
        () -> assertFalse(figure.contains(new Point(LENGTH / 2, FAR))),
        () -> assertFalse(figure.contains(new Point(-FAR, 0))),
        () -> assertEquals(FAR, LinkFigure.distance(new Point(0, FAR), Point.ORIGIN, Point.ORIGIN)),
        () -> assertEquals(FAR, LinkFigure.distance(new Point(LENGTH + FAR, 0), Point.ORIGIN, END)));
  }

  /**
   * The label at a point is found, nothing elsewhere.
   */
  @Test
  @DisplayName("Link: the label at a point is found, nothing elsewhere")
  void testLabelAt() {
    final LinkFigure figure = layout(ROUTED, new LinkFigure.Texts("owns", List.of(), List.of()));
    final Point onLabel = figure.labels().getFirst().bounds().center();
    assertAll(
        () -> assertEquals("owns", figure.labelAt(onLabel).orElseThrow().text()),
        () -> assertTrue(figure.labelAt(Point.ORIGIN).isEmpty()),
        () -> assertEquals(ROUTE, figure.points()));
  }

  /**
   * The line is drawn in its colour and style, with its ends at both tips and its labels on their baseline.
   */
  @Test
  @DisplayName("Link: drawn in its colour and style, with an end at each tip and its labels")
  void testPaint() {
    final LinkFigure figure = LinkFigure.layout(ROUTED, LEFT, TARGET, 0, LineStyle.DASHED,
                                                new Ends[] {Ends.FILLED_DIAMOND, Ends.TRIANGLE},
                                                new LinkFigure.Texts("owns", List.of(), List.of()), STYLE.font(),
                                                MEASURER);
    final RecordingPainter painter = new RecordingPainter();
    figure.paint(painter, STYLE);
    final List<RecordingPainter.Call> polygons = painter.calls(RecordingPainter.FILL_POLYGON);
    final Rectangle name = figure.labels().getFirst().bounds();
    assertAll(
        () -> assertEquals(ROUTE, painter.calls(RecordingPainter.STROKE_POLYLINE).getFirst().argument(0, List.class)),
        () -> assertEquals(LineStyle.DASHED, painter.calls(RecordingPainter.STROKE_POLYLINE).getFirst().style()),
        () -> assertEquals(COLOR, painter.calls(RecordingPainter.STROKE_POLYLINE).getFirst().stroke()),
        () -> assertEquals(2, polygons.size()),
        () -> assertEquals(Point.ORIGIN, polygons.getFirst().argument(0, List.class).getFirst()),
        () -> assertEquals(COLOR, polygons.getFirst().fill()),
        () -> assertEquals(END, polygons.getLast().argument(0, List.class).getFirst()),
        () -> assertEquals(STYLE.background(), polygons.getLast().fill()),
        () -> assertEquals(new Point(name.x(), name.y() + FixedMeasurer.ASCENT),
                           painter.calls(RecordingPainter.FILL_TEXT).getFirst().argument(1, Point.class)),
        () -> assertEquals(STYLE.text(), painter.calls(RecordingPainter.FILL_TEXT).getFirst().fill()));
  }

  /**
   * The texts of the labels require a name and copy their lists.
   */
  @Test
  @DisplayName("Link: the texts of the labels require a name")
  void testTexts() {
    assertAll(
        () -> assertThrows(NullPointerException.class, () -> new LinkFigure.Texts(null, List.of(), List.of())),
        () -> assertEquals("", LinkFigure.Texts.NONE.name()));
  }

  /**
   * With a grid, an end on the border of a node follows the grid along that border, within it; an end off the border,
   * at a point (node of size zero) or without grid is unchanged; a straight link between nodes has its ends on the
   * grid.
   */
  @Test
  @DisplayName("Figures: the ends of a link on the borders of its nodes follow the grid")
  void testGrid() {
    final double grid = SIZE / 4;
    final double half = SIZE / 2 + grid / 2 + 1;
    final double snapped = SIZE / 2 + grid;
    final Point top = new Point(half, 0);
    final Point inside = Point.ORIGIN.translate(1, 1);
    final List<Point> straight = LinkFigure.route(EdgeLayout.of(COLOR), SOURCE, new Rectangle(0, LENGTH, SIZE, SIZE),
                                                  grid);
    assertAll(
        () -> assertEquals(new Point(snapped, 0), LinkFigure.onGrid(SOURCE, top, grid)),
        () -> assertEquals(new Point(snapped, SIZE), LinkFigure.onGrid(SOURCE, new Point(half, SIZE), grid)),
        () -> assertEquals(new Point(SIZE, snapped), LinkFigure.onGrid(SOURCE, new Point(SIZE, half), grid)),
        () -> assertEquals(new Point(0, SIZE), LinkFigure.onGrid(SOURCE, new Point(0, SIZE - 1), SIZE)),
        () -> assertEquals(inside, LinkFigure.onGrid(SOURCE, inside, grid)),
        () -> assertEquals(top, LinkFigure.onGrid(Rectangle.EMPTY, top, grid)),
        () -> assertEquals(top, LinkFigure.onGrid(SOURCE, top, 0)),
        () -> assertEquals(List.of(new Point(SIZE / 2, SIZE), new Point(SIZE / 2, LENGTH)), straight),
        () -> assertEquals(List.of(new Point(SIZE, 0), END), LinkFigure.route(ROUTED, SOURCE, TARGET, grid)));
  }


}
