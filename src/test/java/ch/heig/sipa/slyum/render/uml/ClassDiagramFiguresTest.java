package ch.heig.sipa.slyum.render.uml;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.Diagram;
import ch.heig.sipa.slyum.model.project.EdgeLayout;
import ch.heig.sipa.slyum.model.project.MultiLayout;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.model.project.Note;
import ch.heig.sipa.slyum.model.project.Project;
import ch.heig.sipa.slyum.model.uml.AggregationKind;
import ch.heig.sipa.slyum.model.uml.AssociationClass;
import ch.heig.sipa.slyum.model.uml.Binary;
import ch.heig.sipa.slyum.model.uml.Relationship;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.Interface;
import ch.heig.sipa.slyum.model.uml.UmlModel;
import ch.heig.sipa.slyum.model.uml.Dependency;
import ch.heig.sipa.slyum.model.uml.Usage;
import ch.heig.sipa.slyum.model.uml.ClassifierDisplay;
import ch.heig.sipa.slyum.model.uml.Generalization;
import ch.heig.sipa.slyum.model.uml.Nesting;
import ch.heig.sipa.slyum.model.uml.InterfaceRealization;
import ch.heig.sipa.slyum.model.uml.Multi;
import ch.heig.sipa.slyum.model.uml.Multiplicity;
import ch.heig.sipa.slyum.model.uml.Navigation;
import ch.heig.sipa.slyum.render.FixedMeasurer;
import ch.heig.sipa.slyum.render.LineStyle;
import ch.heig.sipa.slyum.render.RecordingPainter;
import ch.heig.sipa.slyum.render.TextMeasurer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link ClassDiagramFigures}: the figures laid out from a project, the notation of the links, the order of
 * drawing and the hit test.
 *
 * <p>The diagram of the tests shows Reader (1) and Book (2) side by side, Shelf (3) below Reader and the association
 * class Loan (15) below Book; Hidden (4), Ghost (5) and Phantom (6) are not shown. Reader owns Books (composition 10)
 * and borrows them (association class Loan, its line under the composition); Shelf specializes Reader (11), is an
 * inner class of Loan (12) and is used by Reader (13);
 * the n-ary association 14 joins Reader, Book and Shelf; 16 and 17 join Reader and Hidden; 18 is a loop on Reader;
 * the n-ary associations 19 and 20 involve hidden classifiers; the association classes 21 and 22 have no line.</p>
 */
final class ClassDiagramFiguresTest {

  /** Reader. */
  private static final int READER = 1;
  /** Book. */
  private static final int BOOK = 2;
  /** Shelf. */
  private static final int SHELF = 3;
  /** Hidden, not shown. */
  private static final int HIDDEN = 4;
  /** Ghost, not shown. */
  private static final int GHOST = 5;
  /** Phantom, not shown. */
  private static final int PHANTOM = 6;
  /** The composition Reader - Book. */
  private static final int OWNS = 10;
  /** The generalization Shelf - Reader. */
  private static final int GENERALIZATION = 11;
  /** The inner class Shelf - Loan. */
  private static final int INNER = 12;
  /** The dependency Reader - Shelf. */
  private static final int DEPENDENCY = 13;
  /** The n-ary association of Reader, Book and Shelf. */
  private static final int SALE = 14;
  /** The association class Loan, between Reader and Book as the composition. */
  private static final int LOAN = 15;
  /** An association of Reader with Hidden. */
  private static final int TO_HIDDEN = 16;
  /** An association of Hidden with Reader. */
  private static final int FROM_HIDDEN = 17;
  /** A loop on Reader. */
  private static final int LOOP = 18;
  /** An n-ary association of Reader, Book and Hidden, its diamond placed. */
  private static final int PLACED = 19;
  /** An n-ary association of hidden classifiers. */
  private static final int INVISIBLE = 20;
  /** An association class shown, an end of its association not shown. */
  private static final int ORPHAN_CLASS = 21;
  /** An association class not shown. */
  private static final int HIDDEN_CLASS = 22;
  /** An identifier of no element. */
  private static final int UNKNOWN = 99;
  /** The width of the classifiers. */
  private static final double WIDTH = 100;
  /** The distance between the columns and the rows of classifiers. */
  private static final double STEP = 300;
  /** The place of the diamond placed by the user and of the note, far from the classifiers. */
  private static final double FAR = 600;
  /** The size of the diamond placed by the user. */
  private static final double DIAMOND_SIZE = 20;
  /** The height of the note. */
  private static final double NOTE_HEIGHT = 50;
  /** The number of points of a loop. */
  private static final int LOOP_POINTS = 5;
  /** The number of dashed lines: the dependency, the line of the association class and three lines of the note. */
  private static final int DASHED_LINES = 5;
  /** The ordinate of the line of the composition: the middle of the height of a class without member, on the grid. */
  private static final double LINK_Y = 30;
  /** The abscissa of a point on the line of the composition, away from its labels. */
  private static final double ON_LINK_X = 150;
  /** A point on the line from the diamond of the n-ary association to Shelf. */
  private static final Point ON_MULTI_LINE = new Point(125, 252);
  /** The colour of the links. */
  private static final Rgb COLOR = Rgb.of(0x40, 0x40, 0x40);
  /** The place of a label of an end left by the user. */
  private static final Rectangle PLACED_LABEL = new Rectangle(FAR * 2, FAR * 2, 1, 1);
  /** The style of the tests. */
  private static final DiagramStyle STYLE = DiagramStyle.DEFAULT;
  /** The measure of the tests. */
  private static final TextMeasurer MEASURER = new FixedMeasurer();

  /**
   * Returns the layout of a node.
   *
   * @param x the left side.
   * @param y the top side.
   *
   * @return the layout, of the width of the tests.
   */
  private static NodeLayout node(final double x, final double y) {
    return new NodeLayout(new Rectangle(x, y, WIDTH, 0), Rgb.WHITE, ClassifierDisplay.DEFAULT);
  }

  /**
   * Builds the model of the tests.
   *
   * @param model the model.
   */
  private static void model(final UmlModel model) {
    final UmlClass reader = model.add(new UmlClass(READER, "Reader"));
    final UmlClass book = model.add(new UmlClass(BOOK, "Book"));
    final UmlClass shelf = model.add(new UmlClass(SHELF, "Shelf"));
    final UmlClass hidden = model.add(new UmlClass(HIDDEN, "Hidden"));
    final UmlClass ghost = model.add(new UmlClass(GHOST, "Ghost"));
    final UmlClass phantom = model.add(new UmlClass(PHANTOM, "Phantom"));
    final Binary owns = model.add(new Binary(OWNS, AggregationKind.COMPOSITION, reader, book));
    owns.setName("owns");
    final AssociationClass loan = model.add(new AssociationClass(LOAN, "Loan", reader, book));
    model.add(new Generalization(GENERALIZATION, shelf, reader));
    model.add(new Nesting(INNER, shelf, loan));
    model.add(new Dependency(DEPENDENCY, reader, shelf));
    model.add(new Multi(SALE, List.of(reader, book, shelf)));
    model.add(new Binary(TO_HIDDEN, AggregationKind.NONE, reader, hidden));
    model.add(new Binary(FROM_HIDDEN, AggregationKind.NONE, hidden, reader));
    model.add(new Binary(LOOP, AggregationKind.NONE, reader, reader));
    model.add(new Multi(PLACED, List.of(reader, book, hidden)));
    model.add(new Multi(INVISIBLE, List.of(hidden, ghost, phantom)));
    model.add(new AssociationClass(ORPHAN_CLASS, "Orphan", reader, hidden));
    model.add(new AssociationClass(HIDDEN_CLASS, "Secret", reader, reader));
  }

  /**
   * Builds the diagram of the tests, with layouts of elements that are not drawn.
   *
   * @return the diagram.
   */
  private static Diagram diagram() {
    final Diagram diagram = new Diagram("Main");
    diagram.putNode(READER, node(0, 0));
    diagram.putNode(BOOK, node(STEP, 0));
    diagram.putNode(SHELF, node(0, STEP));
    diagram.putNode(LOAN, node(STEP, STEP));
    diagram.putNode(ORPHAN_CLASS, node(FAR, STEP));
    diagram.putNode(OWNS, node(FAR, FAR));
    diagram.putNode(UNKNOWN, node(FAR, FAR));
    final EdgeLayout placedLabels = EdgeLayout.of(COLOR).withLabels(null, List.of(), List.of(PLACED_LABEL));
    diagram.putMulti(SALE, new MultiLayout(Rectangle.EMPTY, COLOR, Map.of(READER, placedLabels)));
    diagram.putMulti(PLACED, new MultiLayout(new Rectangle(FAR, FAR, DIAMOND_SIZE, DIAMOND_SIZE), COLOR, Map.of()));
    diagram.putMulti(INVISIBLE, new MultiLayout(Rectangle.EMPTY, COLOR, Map.of()));
    diagram.putMulti(OWNS, new MultiLayout(Rectangle.EMPTY, COLOR, Map.of()));
    for (final int id : new int[] {LOAN, ORPHAN_CLASS, HIDDEN_CLASS, OWNS, GENERALIZATION, INNER, DEPENDENCY,
                                   TO_HIDDEN, FROM_HIDDEN, LOOP, READER, SALE, -LOAN, -ORPHAN_CLASS,
                                   -HIDDEN_CLASS}) {
      diagram.putEdge(id, EdgeLayout.of(COLOR));
    }
    final EdgeLayout route = EdgeLayout.of(COLOR);
    diagram.addNote(new Note(1, "Remember", new Rectangle(FAR, 0, WIDTH, NOTE_HEIGHT), Rgb.WHITE,
                             List.of(new Note.Link(READER, route), new Note.Link(SALE, route),
                                     new Note.Link(OWNS, route), new Note.Link(HIDDEN, route))));
    return diagram;
  }

  /**
   * Lays out the figures of the diagram of the tests.
   *
   * @return the figures.
   */
  private static ClassDiagramFigures figures() {
    final Project project = new Project("Library");
    model(project.getModel());
    return ClassDiagramFigures.layout(project, diagram(), STYLE, MEASURER);
  }

  /**
   * Only the classifiers, links and diamonds whose elements are shown are laid out.
   */
  @Test
  @DisplayName("Figures: only the classifiers, links and diamonds of shown elements are laid out")
  void testLayout() {
    final ClassDiagramFigures figures = figures();
    assertAll(
        () -> assertEquals(Set.of(READER, BOOK, SHELF, LOAN, ORPHAN_CLASS), figures.entities().keySet()),
        () -> assertEquals(Set.of(OWNS, LOAN, -LOAN, GENERALIZATION, INNER, DEPENDENCY, LOOP),
                           figures.links().keySet()),
        () -> assertEquals(Set.of(SALE, PLACED, INVISIBLE), figures.diamonds().keySet()));
  }

  /**
   * A link of a classifier with itself is a loop.
   */
  @Test
  @DisplayName("Figures: a link of a classifier with itself is a loop")
  void testLoop() {
    assertEquals(LOOP_POINTS, figures().links().get(LOOP).points().size());
  }

  /**
   * The diamond of an n-ary association not placed yet is at the centre of its classifiers; a diamond placed stays;
   * a diamond without classifier shown stays where it is.
   */
  @Test
  @DisplayName("Figures: an n-ary diamond not placed is at the centre of its classifiers")
  void testDiamond() {
    final ClassDiagramFigures figures = figures();
    final Point centre = Rectangle.union(List.of(figures.entities().get(READER).bounds(),
                                                 figures.entities().get(BOOK).bounds(),
                                                 figures.entities().get(SHELF).bounds())).center();
    assertAll(
        () -> assertEquals(centre, figures.diamonds().get(SALE).center()),
        () -> assertEquals(ClassDiagramFigures.DIAMOND, figures.diamonds().get(SALE).width()),
        () -> assertEquals(new Rectangle(FAR, FAR, DIAMOND_SIZE, DIAMOND_SIZE), figures.diamonds().get(PLACED)),
        () -> assertEquals(Rectangle.EMPTY, figures.diamonds().get(INVISIBLE)));
  }

  /**
   * The line of an association class goes from the middle of its association.
   */
  @Test
  @DisplayName("Figures: the line of an association class goes from the middle of its association")
  void testAssociationClass() {
    final ClassDiagramFigures figures = figures();
    assertAll(
        () -> assertEquals(LinkFigure.middle(figures.links().get(LOAN).points()),
                           figures.links().get(Diagram.classLineKey(LOAN)).points().getFirst()),
        () -> assertTrue(figures.links().get(LOAN).labels().stream()
                             .noneMatch(label -> label.kind() == LinkFigure.LabelKind.NAME),
                         "the association class has one name"));
  }

  /**
   * The line of an association class with a route starts at the point of its association closest to its first point,
   * so that it slides along the association.
   */
  @Test
  @DisplayName("Figures: the line of an association class slides along its association")
  void testAssociationClassSlide() {
    final Project project = new Project("Library");
    model(project.getModel());
    final Diagram diagram = diagram();
    diagram.putEdge(-LOAN, EdgeLayout.of(COLOR).withPoints(List.of(new Point(ON_LINK_X, STEP),
                                                                 new Point(STEP + WIDTH / 2, STEP))));
    final ClassDiagramFigures figures = ClassDiagramFigures.layout(project, diagram, STYLE, MEASURER);
    assertEquals(new Point(ON_LINK_X, LINK_Y), figures.links().get(-LOAN).points().getFirst());
  }

  /**
   * The drawing holds every figure, the labels left by the user included; an empty diagram has empty bounds.
   */
  @Test
  @DisplayName("Figures: the bounds hold every figure and label; an empty diagram has empty bounds")
  void testBounds() {
    final Rectangle bounds = figures().bounds();
    final Project empty = new Project("Empty");
    assertAll(
        () -> assertTrue(bounds.contains(PLACED_LABEL.location())),
        () -> assertTrue(bounds.contains(new Point(FAR + WIDTH, NOTE_HEIGHT))),
        () -> assertEquals(Rectangle.EMPTY, ClassDiagramFigures.layout(empty, new Diagram("Empty"), STYLE, MEASURER)
                                                               .bounds()));
  }

  /**
   * The links are drawn first, then the classifiers, the diamonds, the lines of the notes and the notes; the
   * dependency, the line of the association class and the lines of the note are dashed.
   */
  @Test
  @DisplayName("Figures: drawn in order links, classifiers, diamonds, notes; dependencies and note lines dashed")
  void testPaint() {
    final RecordingPainter painter = new RecordingPainter();
    figures().paint(painter);
    final List<RecordingPainter.Call> calls = painter.calls();
    final int firstClassifier = calls.indexOf(painter.calls(RecordingPainter.FILL_RECTANGLE).getFirst());
    final List<RecordingPainter.Call> polygons = painter.calls(RecordingPainter.FILL_POLYGON);
    final RecordingPainter.Call diamond = polygons.stream().filter(call -> call.argument(0, List.class).size() == 2 * 2
                                                                           && STYLE.background().equals(call.fill())
                                                                           && calls.indexOf(call) > firstClassifier)
                                                  .findFirst().orElseThrow();
    final RecordingPainter.Call note = polygons.getLast();
    assertAll(
        () -> assertTrue(calls.indexOf(painter.calls(RecordingPainter.STROKE_POLYLINE).getFirst()) < firstClassifier),
        () -> assertTrue(calls.indexOf(diamond) > firstClassifier),
        () -> assertTrue(calls.indexOf(note) > calls.indexOf(diamond)),
        () -> assertEquals(LOOP_POINTS, note.argument(0, List.class).size()),
        () -> assertEquals("Remember", painter.texts().getLast()),
        () -> assertEquals(DASHED_LINES, painter.calls(RecordingPainter.STROKE_POLYLINE).stream()
                                                .filter(call -> call.style().dashed()).count()));
  }

  /**
   * The figure at a point is the one drawn last: a note, a diamond, a classifier and its line, a link and its label, a
   * line of an n-ary association, or nothing.
   */
  @Test
  @DisplayName("Figures: the hit test finds the figure drawn last at a point")
  void testHit() {
    final ClassDiagramFigures figures = figures();
    final ClassifierFigure reader = figures.entities().get(READER);
    final LinkFigure.Label name = figures.links().get(OWNS).labels().getFirst();
    assertAll(
        () -> assertEquals(Optional.of(new ClassDiagramFigures.NoteHit(0)),
                           figures.hit(new Point(FAR + 1, 1))),
        () -> assertEquals(Optional.of(new ClassDiagramFigures.MultiHit(SALE)),
                           figures.hit(figures.diamonds().get(SALE).center())),
        () -> assertEquals(Optional.of(new ClassDiagramFigures.EntityHit(READER,
                                                                         Optional.of(reader.lines().getFirst()))),
                           figures.hit(reader.lines().getFirst().bounds().center())),
        () -> assertEquals(Optional.of(new ClassDiagramFigures.EntityHit(READER, Optional.empty())),
                           figures.hit(new Point(1, reader.bounds().maxY() - 1))),
        () -> assertEquals(Optional.of(new ClassDiagramFigures.LinkHit(OWNS, Optional.of(name))),
                           figures.hit(name.bounds().center())),
        () -> assertEquals(Optional.of(new ClassDiagramFigures.LinkHit(OWNS, Optional.empty())),
                           figures.hit(new Point(ON_LINK_X, LINK_Y))),
        () -> assertEquals(Optional.of(new ClassDiagramFigures.MultiHit(SALE)), figures.hit(ON_MULTI_LINE)),
        () -> assertEquals(Optional.empty(), figures.hit(new Point(FAR * 2 * 2, FAR * 2 * 2))));
  }

  /**
   * A hit on a classifier, a link or a diamond names its element of the model; a hit on a note or its line names none.
   */
  @Test
  @DisplayName("Figures: a hit names its element of the model, a note or its line none")
  void testHitElement() {
    assertAll(
        () -> assertEquals(READER, new ClassDiagramFigures.EntityHit(READER, Optional.empty()).elementId()),
        () -> assertEquals(OWNS, new ClassDiagramFigures.LinkHit(OWNS, Optional.empty()).elementId()),
        () -> assertEquals(SALE, new ClassDiagramFigures.MultiHit(SALE).elementId()),
        () -> assertEquals(-1, new ClassDiagramFigures.NoteHit(0).elementId()),
        () -> assertEquals(-1, new ClassDiagramFigures.NoteLineHit(0, 0).elementId()));
  }

  /**
   * Composition: a filled diamond at the aggregate (first end); aggregation: a hollow one; navigability: an arrow at
   * the navigable end.
   */
  @Test
  @DisplayName("Notation: composition a filled diamond at the aggregate (first end), aggregation a hollow one")
  void testAssociationEnds() {
    final UmlClass first = new UmlClass(READER, "Reader");
    final UmlClass second = new UmlClass(BOOK, "Book");
    final Binary binary = new Binary(OWNS, AggregationKind.COMPOSITION, first, second);
    final Ends[] composition = ClassDiagramFigures.endsOf(binary);
    binary.setNavigation(Navigation.FIRST_TO_SECOND);
    final Ends[] navigableComposition = ClassDiagramFigures.endsOf(binary);
    binary.setKind(AggregationKind.AGGREGATION);
    final Ends[] aggregation = ClassDiagramFigures.endsOf(binary);
    binary.setKind(AggregationKind.NONE);
    final Ends[] forward = ClassDiagramFigures.endsOf(binary);
    binary.setNavigation(Navigation.SECOND_TO_FIRST);
    final Ends[] backward = ClassDiagramFigures.endsOf(binary);
    binary.setNavigation(Navigation.BIDIRECTIONAL);
    final Ends[] plain = ClassDiagramFigures.endsOf(binary);
    assertAll(
        () -> assertArrayEquals(new Ends[] {Ends.FILLED_DIAMOND, Ends.NONE}, composition),
        () -> assertArrayEquals(new Ends[] {Ends.FILLED_DIAMOND, Ends.ARROW}, navigableComposition),
        () -> assertArrayEquals(new Ends[] {Ends.HOLLOW_DIAMOND, Ends.ARROW}, aggregation),
        () -> assertArrayEquals(new Ends[] {Ends.NONE, Ends.ARROW}, forward),
        () -> assertArrayEquals(new Ends[] {Ends.ARROW, Ends.NONE}, backward),
        () -> assertArrayEquals(new Ends[] {Ends.NONE, Ends.NONE}, plain));
  }

  /**
   * Generalization: a hollow triangle at the parent; inner class: an anchor at the enclosing classifier; dependency:
   * an arrow at the supplier; n-ary association: no end.
   */
  @Test
  @DisplayName("Notation: generalization a triangle at the parent, inner class an anchor, dependency an arrow")
  void testOtherEnds() {
    final UmlClass child = new UmlClass(READER, "Reader");
    final UmlClass parent = new UmlClass(BOOK, "Book");
    final UmlClass third = new UmlClass(SHELF, "Shelf");
    assertAll(
        () -> assertArrayEquals(new Ends[] {Ends.NONE, Ends.TRIANGLE},
                                ClassDiagramFigures.endsOf(new Generalization(GENERALIZATION, child, parent))),
        () -> assertArrayEquals(new Ends[] {Ends.NONE, Ends.ANCHOR},
                                ClassDiagramFigures.endsOf(new Nesting(INNER, child, parent))),
        () -> assertArrayEquals(new Ends[] {Ends.NONE, Ends.ARROW},
                                ClassDiagramFigures.endsOf(new Dependency(DEPENDENCY, child, parent))),
        () -> assertArrayEquals(new Ends[] {Ends.NONE, Ends.TRIANGLE},
                                ClassDiagramFigures.endsOf(Dependency.of(DEPENDENCY, child, parent, "realize"))),
        () -> assertArrayEquals(new Ends[] {Ends.NONE, Ends.ARROW},
                                ClassDiagramFigures.endsOf(Dependency.of(DEPENDENCY, child, parent, "substitute"))),
        () -> assertArrayEquals(new Ends[] {Ends.NONE, Ends.NONE},
                                ClassDiagramFigures.endsOf(new Multi(SALE, List.of(child, parent, third)))));
  }

  /**
   * As UML 1.4 and Slyum 5.x, a realization (generalization of a class towards an interface) is dashed, with the long
   * dashes of a dependency; a generalization between classes or between interfaces, and the other relations, are solid.
   */
  @Test
  @DisplayName("Notation: a realization (class towards an interface) is dashed, a generalization solid")
  void testRealization() {
    final UmlClass type = new UmlClass(READER, "Reader");
    final UmlClass parent = new UmlClass(BOOK, "Book");
    final Interface contract =
        new Interface(SHELF, "Contract");
    final Interface general =
        new Interface(HIDDEN, "General");
    assertAll(
        () -> assertEquals(LineStyle.LONG_DASHED,
                           ClassDiagramFigures.styleOf(new InterfaceRealization(GENERALIZATION, type, contract))),
        () -> assertEquals(LineStyle.SOLID,
                           ClassDiagramFigures.styleOf(new Generalization(GENERALIZATION, type, parent))),
        () -> assertEquals(LineStyle.SOLID,
                           ClassDiagramFigures.styleOf(new Generalization(GENERALIZATION, contract, general))),
        () -> assertEquals(LineStyle.LONG_DASHED,
                           ClassDiagramFigures.styleOf(new Dependency(DEPENDENCY, type, parent))),
        () -> assertEquals(LineStyle.SOLID,
                           ClassDiagramFigures.styleOf(new Binary(OWNS, AggregationKind.NONE, type, parent))));
  }

  /**
   * An association shows its name, its roles and its multiplicities; a dependency its label; the other relations
   * nothing.
   */
  @Test
  @DisplayName("Notation: an association shows its name, roles and multiplicities, a dependency its label")
  void testTexts() {
    final UmlClass first = new UmlClass(READER, "Reader");
    final UmlClass second = new UmlClass(BOOK, "Book");
    final Binary binary = new Binary(OWNS, AggregationKind.NONE, first, second);
    binary.setName("borrows");
    binary.getFirst().setName("reader");
    binary.getMemberEnds().getLast().setMultiplicity(Multiplicity.ZERO_OR_MORE);
    final LinkFigure.Texts texts = ClassDiagramFigures.texts(binary);
    assertAll(
        () -> assertEquals("borrows", texts.name()),
        () -> assertEquals(List.of(binary.getFirst().toEndText(), ""), texts.roles()),
        () -> assertEquals(List.of("1", Multiplicity.ZERO_OR_MORE.toString()), texts.multiplicities()),
        () -> assertEquals(new LinkFigure.Texts("«use»", List.of(), List.of(), true),
                           ClassDiagramFigures.texts(new Usage(DEPENDENCY, first, second))),
        () -> assertEquals(LinkFigure.Texts.NONE,
                           ClassDiagramFigures.texts(new Generalization(GENERALIZATION, first, second))));
  }

  /**
   * A diamond is inscribed in its rectangle.
   */
  @Test
  @DisplayName("Figures: a diamond is inscribed in its rectangle")
  void testDiamondShape() {
    final Rectangle bounds = new Rectangle(0, 0, DIAMOND_SIZE, DIAMOND_SIZE);
    final double half = DIAMOND_SIZE / 2;
    assertEquals(List.of(new Point(half, 0), new Point(DIAMOND_SIZE, half), new Point(half, DIAMOND_SIZE),
                         new Point(0, half)), ClassDiagramFigures.diamondOf(bounds));
  }

  /**
   * Lays out four classes at the corners of a square, joined by two links along its diagonals, which cross.
   *
   * @param first adds the first link, from the top left to the bottom right classifier, drawn first.
   * @param second adds the second link, from the top right to the bottom left classifier, drawn over it.
   *
   * @return the figures.
   */
  private static ClassDiagramFigures crossing(final BiFunction<UmlClass, UmlClass, Relationship> first,
                                              final BiFunction<UmlClass, UmlClass, Relationship> second) {
    final Project project = new Project("Crossing");
    final UmlModel model = project.getModel();
    final UmlClass topLeft = model.add(new UmlClass(READER, "TopLeft"));
    final UmlClass topRight = model.add(new UmlClass(BOOK, "TopRight"));
    final UmlClass bottomLeft = model.add(new UmlClass(SHELF, "BottomLeft"));
    final UmlClass bottomRight = model.add(new UmlClass(HIDDEN, "BottomRight"));
    model.add(first.apply(topLeft, bottomRight));
    model.add(second.apply(topRight, bottomLeft));
    final Diagram diagram = new Diagram("Crossing");
    diagram.putNode(READER, node(0, 0));
    diagram.putNode(BOOK, node(STEP, 0));
    diagram.putNode(SHELF, node(0, STEP));
    diagram.putNode(HIDDEN, node(STEP, STEP));
    diagram.putEdge(OWNS, EdgeLayout.of(COLOR));
    diagram.putEdge(GENERALIZATION, EdgeLayout.of(COLOR));
    return ClassDiagramFigures.layout(project, diagram, STYLE, MEASURER);
  }

  /**
   * As Slyum 5.x, a link jumps over the links of the same style drawn before it, with a half circle; the link under
   * keeps its straight line; a solid line does not jump over a dashed one.
   */
  @Test
  @DisplayName("Crossings: a link jumps over a link of the same style drawn before it, not over a dashed one")
  void testJump() {
    final ClassDiagramFigures associations = crossing(
        (from, to) -> new Binary(OWNS, AggregationKind.NONE, from, to),
        (from, to) -> new Binary(GENERALIZATION, AggregationKind.NONE, from, to));
    final ClassDiagramFigures mixed = crossing((from, to) -> new Dependency(OWNS, from, to),
                                               (from, to) -> new Binary(GENERALIZATION, AggregationKind.NONE, from,
                                                                        to));
    final LinkFigure over = associations.links().get(GENERALIZATION);
    assertAll(
        () -> assertEquals(over.points().size() + Jumps.STEPS + 1, over.line().size()),
        () -> assertEquals(associations.links().get(OWNS).points(), associations.links().get(OWNS).line()),
        () -> assertEquals(LineStyle.SOLID, over.style()),
        () -> assertEquals(mixed.links().get(GENERALIZATION).points(), mixed.links().get(GENERALIZATION).line()));
  }

  /**
   * As Slyum 5.x, a generalization does not jump over another generalization, but over an association.
   */
  @Test
  @DisplayName("Crossings: a generalization does not jump over a generalization")
  void testInheritanceJump() {
    final ClassDiagramFigures generalizations = crossing((from, to) -> new Generalization(OWNS, from, to),
                                                         (from, to) -> new Generalization(GENERALIZATION, from, to));
    final ClassDiagramFigures overAssociation = crossing(
        (from, to) -> new Binary(OWNS, AggregationKind.NONE, from, to),
        (from, to) -> new Generalization(GENERALIZATION, from, to));
    final LinkFigure under = generalizations.links().get(GENERALIZATION);
    final LinkFigure over = overAssociation.links().get(GENERALIZATION);
    assertAll(() -> assertEquals(under.points(), under.line()),
              () -> assertEquals(over.points().size() + Jumps.STEPS + 1, over.line().size()));
  }

  /**
   * The keys of the lines of the notes are ordered by note, then by line.
   */
  @Test
  @DisplayName("Figures: the keys of the lines of the notes are ordered by note, then by line")
  void testNoteLineOrder() {
    final ClassDiagramFigures.NoteLine first = new ClassDiagramFigures.NoteLine(0, 1);
    assertAll(() -> assertEquals(0, first.compareTo(new ClassDiagramFigures.NoteLine(0, 1))),
              () -> assertTrue(first.compareTo(new ClassDiagramFigures.NoteLine(0, 2)) < 0),
              () -> assertTrue(first.compareTo(new ClassDiagramFigures.NoteLine(1, 0)) < 0),
              () -> assertTrue(new ClassDiagramFigures.NoteLine(1, 0).compareTo(first) > 0));
  }

}
