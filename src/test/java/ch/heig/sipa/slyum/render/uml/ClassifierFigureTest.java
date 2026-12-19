package ch.heig.sipa.slyum.render.uml;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.model.uml.Property;
import ch.heig.sipa.slyum.model.uml.ClassDisplay;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.model.uml.Classifier;
import ch.heig.sipa.slyum.model.uml.ClassifierDisplay;
import ch.heig.sipa.slyum.model.uml.Enumeration;
import ch.heig.sipa.slyum.model.uml.EnumerationLiteral;
import ch.heig.sipa.slyum.model.uml.Interface;
import ch.heig.sipa.slyum.model.uml.Operation;
import ch.heig.sipa.slyum.model.uml.Parameter;
import ch.heig.sipa.slyum.model.uml.ParametersView;
import ch.heig.sipa.slyum.model.uml.Reception;
import ch.heig.sipa.slyum.model.uml.Type;
import ch.heig.sipa.slyum.model.uml.ViewEntity;
import ch.heig.sipa.slyum.model.uml.Visibility;
import ch.heig.sipa.slyum.render.FixedMeasurer;
import ch.heig.sipa.slyum.render.RecordingPainter;
import ch.heig.sipa.slyum.render.TextMeasurer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests of {@link ClassifierFigure}: the layout of a classifier and its drawing, measured with a {@link FixedMeasurer}.
 */
final class ClassifierFigureTest {

  /** The left side of the nodes of the tests. */
  private static final double LEFT = 10;
  /** The top side of the nodes of the tests. */
  private static final double TOP = 20;
  /** A width too small for the name of the tests. */
  private static final double NARROW = 50;
  /** The step of the grid of the tests. */
  private static final double GRID = 25;
  /** The height of the line of the name: a line and its padding. */
  private static final double NAME_HEIGHT = FixedMeasurer.LINE_HEIGHT + ClassifierFigure.LINE_PADDING;
  /** The height of a compartment of one member: a line and a margin above and below it. */
  private static final double COMPARTMENT = 2 * ClassifierFigure.MEMBER_MARGIN + FixedMeasurer.LINE_HEIGHT;
  /** The height of a classifier showing its name only: the gap under the name is the one above a separator. */
  private static final double NAME_ONLY_HEIGHT = ClassifierFigure.TOP_MARGIN + ClassifierFigure.NAME_MARGIN
                                                 + NAME_HEIGHT + ClassifierFigure.COMPARTMENT_GAP;
  /** The index of the line of the method in the figure of the class of the tests. */
  private static final int METHOD_LINE = 2;
  /** The size of the font of the stereotypes of the default style. */
  private static final double STEREOTYPE_SIZE = 11;
  /** A dark colour. */
  private static final Rgb DARK = Rgb.of(0x10, 0x10, 0x40);
  /** The style of the tests. */
  private static final DiagramStyle STYLE = DiagramStyle.DEFAULT;
  /** The measure of the tests. */
  private static final TextMeasurer MEASURER = new FixedMeasurer();
  /** A node at its preferred width, with the compartments of the project. */
  private static final NodeLayout NODE = new NodeLayout(new Rectangle(LEFT, TOP, 0, 0), Rgb.WHITE,
                                                        ClassifierDisplay.DEFAULT);

  /**
   * Returns an abstract class with a static attribute and an abstract operation.
   *
   * @return the class.
   */
  private static UmlClass book() {
    final UmlClass book = new UmlClass(1, "Book");
    book.setAbstract(true);
    final Property count = new Property("count", new Type("int"));
    count.setStatic(true);
    book.addAttribute(count);
    final Operation read = new Operation("read", Type.VOID, Visibility.PUBLIC);
    book.addOperation(read);
    read.setAbstract(true);
    return book;
  }

  /**
   * Lays out a classifier with the display of the project by default.
   *
   * @param classifier the classifier.
   * @param node its node.
   *
   * @return the figure.
   */
  private static ClassifierFigure layout(final Classifier classifier, final NodeLayout node) {
    return ClassifierFigure.layout(classifier, node, ClassDisplay.DEFAULT, STYLE, MEASURER, 0);
  }

  /**
   * The name is bold, centred, in italics for an abstract classifier, then a compartment per kind of member.
   */
  @Test
  @DisplayName("Classifier: abstract names in italics, bold and centred, then the compartments of the members")
  void testLayout() {
    final UmlClass book = book();
    final ClassifierFigure figure = layout(book, NODE);
    final ClassifierFigure.Line name = figure.lines().getFirst();
    final double width = figure.bounds().width();
    assertAll(
        () -> assertEquals(new Rectangle(LEFT, TOP, width, NAME_ONLY_HEIGHT + 2 * COMPARTMENT), figure.bounds()),
        () -> assertEquals(ClassifierFigure.preferredWidth(book, NODE, ClassDisplay.DEFAULT, STYLE, MEASURER), width),
        () -> assertEquals("Book", name.text()),
        () -> assertEquals(ClassifierFigure.NAME, name.index()),
        () -> assertTrue(name.font().bold()),
        () -> assertTrue(name.font().italic()),
        () -> assertEquals(LEFT + (width - MEASURER.width("Book", name.font())) / 2, name.baseline().x()),
        () -> assertEquals(new Rectangle(LEFT, TOP + ClassifierFigure.TOP_MARGIN + ClassifierFigure.NAME_MARGIN, width,
                                         NAME_HEIGHT), name.bounds()),
        () -> assertEquals(book.getAttributes().getFirst().toText(), figure.lines().get(1).text()),
        () -> assertEquals(LEFT + ClassifierFigure.MEMBER_INDENT, figure.lines().get(1).baseline().x()),
        () -> assertEquals(0, figure.lines().get(1).index()),
        () -> assertEquals(1, figure.lines().get(METHOD_LINE).index()));
  }

  /**
   * When the display of the project hides the types, an attribute is shown without its type.
   */
  @Test
  @DisplayName("Classifier: the types of the attributes are hidden when the display hides the types")
  void testHiddenTypes() {
    final UmlClass book = book();
    final ClassDisplay display = new ClassDisplay(ViewEntity.ALL, ParametersView.TYPE_AND_NAME, true, false);
    final ClassifierFigure figure = ClassifierFigure.layout(book, NODE, display, STYLE, MEASURER, 0);
    assertEquals(book.getAttributes().getFirst().toTextWithoutType(), figure.lines().get(1).text());
  }

  /**
   * A static member is underlined; an abstract operation is followed by {@code {abstract}}, upright: UML 2.5.1 has no
   * italics for an operation (decided by the maintainer on 2026-12-10).
   */
  @Test
  @DisplayName("Classifier: static members are underlined, abstract operations upright with {abstract}")
  void testMembers() {
    final ClassifierFigure figure = layout(book(), NODE);
    final ClassifierFigure.Line attribute = figure.lines().get(1);
    final ClassifierFigure.Line method = figure.lines().get(METHOD_LINE);
    assertAll(
        () -> assertTrue(attribute.underline()),
        () -> assertFalse(attribute.font().italic()),
        () -> assertFalse(method.underline()),
        () -> assertFalse(method.font().italic()),
        () -> assertTrue(method.text().endsWith(Operation.ABSTRACT)),
        () -> assertFalse(method.font().bold()));
  }

  /**
   * A concrete class has its name upright and no stereotype.
   */
  @Test
  @DisplayName("Classifier: a concrete class has an upright name and no stereotype")
  void testConcrete() {
    final ClassifierFigure figure = layout(new UmlClass(1, "Shelf"), NODE);
    assertAll(
        () -> assertFalse(figure.lines().getFirst().font().italic()),
        () -> assertEquals(ClassifierFigure.NAME, figure.lines().getFirst().index()));
  }

  /**
   * An interface shows its keyword in guillemets above its name (UML 2.5.1, §9.2.4), in a smaller font; its name is
   * upright.
   */
  @Test
  @DisplayName("Classifier: an interface shows «interface» above its upright name, in a smaller font")
  void testStereotype() {
    final ClassifierFigure figure = layout(new Interface(1, "Readable"), NODE);
    final ClassifierFigure.Line stereotype = figure.lines().getFirst();
    assertAll(
        () -> assertEquals("«interface»", stereotype.text()),
        () -> assertFalse(figure.lines().get(1).font().italic()),
        () -> assertEquals(ClassifierFigure.STEREOTYPE, stereotype.index()),
        () -> assertEquals(STEREOTYPE_SIZE, stereotype.font().size()),
        () -> assertEquals(TOP + ClassifierFigure.TOP_MARGIN, stereotype.bounds().y()),
        () -> assertEquals(FixedMeasurer.LINE_HEIGHT, stereotype.bounds().height()),
        () -> assertEquals("Readable", figure.lines().get(1).text()),
        () -> assertEquals(TOP + ClassifierFigure.TOP_MARGIN + FixedMeasurer.LINE_HEIGHT + ClassifierFigure.NAME_MARGIN,
                           figure.lines().get(1).bounds().y()));
  }

  /**
   * The texts wider than a node of a given width are shortened with an ellipsis.
   */
  @Test
  @DisplayName("Classifier: the texts wider than the node are shortened with an ellipsis")
  void testTruncate() {
    final ClassifierFigure figure = layout(new UmlClass(1, "Encyclopedia"),
                                       NODE.withBounds(new Rectangle(LEFT, TOP, NARROW, 0)));
    assertAll(
        () -> assertEquals(NARROW, figure.bounds().width()),
        () -> assertTrue(figure.lines().getFirst().text().endsWith("…")),
        () -> assertTrue(MEASURER.width(figure.lines().getFirst().text(), STYLE.font())
                         <= NARROW - ClassifierFigure.TEXT_MARGINS));
  }

  /**
   * The preferred width shows the widest text, its margins and the indent of a member.
   */
  @Test
  @DisplayName("Classifier: the preferred width shows the widest text without shortening it")
  void testPreferredWidth() {
    final UmlClass entity = new UmlClass(1, "Catalogue");
    final Property property = new Property("numberOfBooksOnTheShelf", new Type("int"));
    entity.addAttribute(property);
    final double expected = Math.ceil(MEASURER.width(property.toText(), STYLE.font())
                                      + ClassifierFigure.MEMBER_INDENT + ClassifierFigure.TEXT_MARGINS);
    assertAll(
        () -> assertEquals(expected, ClassifierFigure.preferredWidth(entity, NODE, ClassDisplay.DEFAULT, STYLE,
                                                                 MEASURER)),
        () -> assertEquals(expected, layout(entity, NODE).bounds().width()),
        () -> assertEquals(ClassifierFigure.MIN_WIDTH, ClassifierFigure.preferredWidth(new UmlClass(2, "A"), NODE,
                                                                                ClassDisplay.DEFAULT, STYLE,
                                                                                MEASURER)));
  }

  /**
   * A node that hides its compartments shows the name only, centred vertically: as much room above the line of the
   * name as below it (issue 126 of GitLab).
   */
  @Test
  @DisplayName("Classifier: a node hiding its compartments shows its name only, centred vertically")
  void testHiddenCompartments() {
    final ClassifierFigure figure = layout(book(), NODE.withDisplay(new ClassifierDisplay(false, false, false,
                                                                                  ClassifierDisplay.EnumValues.HIDE)));
    final Rectangle name = figure.lines().getFirst().bounds();
    assertAll(
        () -> assertEquals(1, figure.lines().size()),
        () -> assertEquals(NAME_ONLY_HEIGHT, figure.bounds().height()),
        () -> assertEquals(name.y() - figure.bounds().y(), figure.bounds().maxY() - name.maxY()));
  }

  /**
   * The literals of an enumeration are shown or hidden.
   */
  @Test
  @DisplayName("Classifier: the literals of an enumeration are shown or hidden")
  void testEnumeration() {
    final Enumeration status = new Enumeration(1, "Status");
    status.addLiteral(new EnumerationLiteral("NEW"));
    status.addLiteral(new EnumerationLiteral("SOLD"));
    final ClassifierFigure shown = layout(status, NODE.withDisplay(
        new ClassifierDisplay(true, true, true, ClassifierDisplay.EnumValues.VISIBLE)));
    final ClassifierFigure hidden = layout(status, NODE.withDisplay(
        new ClassifierDisplay(true, true, true, ClassifierDisplay.EnumValues.HIDE)));
    assertAll(
        () -> assertEquals("«enumeration»", shown.lines().getFirst().text()),
        () -> assertEquals(List.of("NEW", "SOLD"), shown.lines().subList(2, shown.lines().size()).stream()
                                                        .map(ClassifierFigure.Line::text).toList()),
        () -> assertEquals(1, shown.lines().getLast().index()),
        () -> assertEquals(2, hidden.lines().size()));
  }

  /**
   * The line at a point is found, nothing outside the lines.
   */
  @Test
  @DisplayName("Classifier: the line of text at a point is found, nothing elsewhere")
  void testLineAt() {
    final ClassifierFigure figure = layout(book(), NODE);
    final Point onName = figure.lines().getFirst().bounds().center();
    assertAll(
        () -> assertEquals(ClassifierFigure.NAME, figure.lineAt(onName).orElseThrow().index()),
        () -> assertTrue(figure.lineAt(Point.ORIGIN).isEmpty()));
  }

  /**
   * The classifier is filled with its colour, outlined, its compartments separated, and its static members
   * underlined.
   */
  @Test
  @DisplayName("Classifier: drawn filled, outlined, with separators, static members underlined")
  void testPaint() {
    final ClassifierFigure figure = layout(book(), NODE);
    final RecordingPainter painter = new RecordingPainter();
    figure.paint(painter, STYLE);
    final Rectangle bounds = figure.bounds();
    final ClassifierFigure.Line attribute = figure.lines().get(1);
    final Point start = attribute.baseline().translate(0, ClassifierFigure.LINE_PADDING / 2);
    final List<?> underline = List.of(start, start.translate(MEASURER.width(attribute.text(), attribute.font()), 0));
    final List<RecordingPainter.Call> lines = painter.calls(RecordingPainter.STROKE_POLYLINE);
    assertAll(
        () -> assertEquals(bounds, painter.calls(RecordingPainter.FILL_RECTANGLE).getFirst()
                                          .argument(0, Rectangle.class)),
        () -> assertEquals(Rgb.WHITE, painter.calls(RecordingPainter.FILL_RECTANGLE).getFirst().fill()),
        () -> assertEquals(STYLE.border(), painter.calls(RecordingPainter.STROKE_RECTANGLE).getFirst().stroke()),
        () -> assertEquals(2 + 1, lines.size()),
        () -> assertEquals(bounds.x(), ((Point) lines.getFirst().argument(0, List.class).getFirst()).x()),
        () -> assertEquals(underline, lines.getLast().argument(0, List.class)),
        () -> assertEquals(List.of("Book", attribute.text(), figure.lines().get(METHOD_LINE).text()),
                           painter.texts()),
        () -> assertEquals(STYLE.text(), painter.calls(RecordingPainter.FILL_TEXT).getFirst().fill()),
        () -> assertFalse(painter.calls(RecordingPainter.FILL_RECTANGLE).isEmpty()));
  }

  /**
   * A classifier is filled with its colour; on a dark colour, its texts are white.
   */
  @Test
  @DisplayName("Classifier: a classifier is filled with its colour, the texts are white on a dark colour")
  void testDarkFill() {
    final ClassifierFigure figure = ClassifierFigure.layout(new UmlClass(1, "Shelf"), NODE.withColor(DARK),
                                                    ClassDisplay.DEFAULT, STYLE, MEASURER, 0);
    final RecordingPainter painter = new RecordingPainter();
    figure.paint(painter, STYLE);
    assertAll(
        () -> assertEquals(DARK, painter.calls(RecordingPainter.FILL_RECTANGLE).getFirst().fill()),
        () -> assertEquals(Rgb.WHITE, painter.calls(RecordingPainter.FILL_TEXT).getFirst().fill()));
  }

  /**
   * With a grid, the width and the height of a classifier are rounded up to multiples of its step, the content kept.
   */
  @Test
  @DisplayName("Figures: the width and the height of a classifier fill whole steps of the grid")
  void testGrid() {
    final UmlClass book = book();
    final ClassifierFigure free = layout(book, NODE);
    final ClassifierFigure snapped = ClassifierFigure.layout(book, NODE, ClassDisplay.DEFAULT, STYLE, MEASURER, GRID);
    assertAll(
        () -> assertEquals(Math.ceil(free.bounds().width() / GRID) * GRID, snapped.bounds().width()),
        () -> assertEquals(Math.ceil(free.bounds().height() / GRID) * GRID, snapped.bounds().height()),
        () -> assertEquals(free.bounds().location(), snapped.bounds().location()),
        () -> assertEquals(free.lines().size(), snapped.lines().size()));
  }

  /**
   * The first member of a compartment is as far from the separator above it as the last one from the separator or
   * the side below it, so that it does not touch the separator.
   */
  @Test
  @DisplayName("Classifier: the members of a compartment are as far from the separator above as from the line below")
  void testMemberMargins() {
    final UmlClass book = book();
    final ClassifierFigure figure = layout(book, NODE);
    final RecordingPainter painter = new RecordingPainter();
    figure.paint(painter, STYLE);
    final List<Double> separators = painter.calls(RecordingPainter.STROKE_POLYLINE).stream()
                                           .map(call -> ((Point) call.argument(0, List.class).getFirst()).y())
                                           .limit(2).toList();
    final double attribute = figure.lines().get(1).bounds().y();
    final double method = figure.lines().get(METHOD_LINE).bounds().y();
    assertAll(
        () -> assertEquals(ClassifierFigure.MEMBER_MARGIN, attribute - separators.getFirst()),
        () -> assertEquals(ClassifierFigure.MEMBER_MARGIN,
                           separators.getLast() - (attribute + FixedMeasurer.LINE_HEIGHT)),
        () -> assertEquals(ClassifierFigure.MEMBER_MARGIN, method - separators.getLast()),
        () -> assertEquals(ClassifierFigure.MEMBER_MARGIN,
                           figure.bounds().maxY() - (method + FixedMeasurer.LINE_HEIGHT)));
  }

  /**
   * With a grid, the room added to fill whole steps is shared between the top and the bottom of the figure, its
   * content centred, instead of all of it under the last member.
   */
  @Test
  @DisplayName("Figures: the content of a classifier is centred vertically in the room added by the grid")
  void testGridCentred() {
    final UmlClass book = book();
    final ClassifierFigure free = layout(book, NODE);
    final ClassifierFigure snapped = ClassifierFigure.layout(book, NODE, ClassDisplay.DEFAULT, STYLE, MEASURER, GRID);
    final double added = snapped.bounds().height() - free.bounds().height();
    final ClassifierFigure.Line first = snapped.lines().getFirst();
    final ClassifierFigure.Line last = snapped.lines().getLast();
    assertAll(
        () -> assertTrue(added > 0),
        () -> assertEquals(free.lines().getFirst().bounds().y() + added / 2, first.bounds().y()),
        () -> assertEquals(free.lines().getFirst().baseline().y() + added / 2, first.baseline().y()),
        () -> assertEquals(free.bounds().maxY() - free.lines().getLast().bounds().y() + added / 2,
                           snapped.bounds().maxY() - last.bounds().y()));
  }

  /**
   * The receptions of a class are shown in a compartment below its operations (§10.3.4), with them: hidden when the
   * operations are hidden; a class without reception has no such compartment.
   */
  @Test
  @DisplayName("Classifier: the receptions are shown below the operations, «signal» name (parameters)")
  void testReceptions() {
    final UmlClass book = book();
    final Reception returned = new Reception("Returned");
    returned.setParameters(List.of(new Parameter("late", new Type("boolean"))));
    book.addReception(returned);
    final ClassifierFigure figure = layout(book, NODE);
    final ClassifierFigure.Line reception = figure.lines().get(METHOD_LINE + 1);
    final ClassifierFigure hidden = layout(book, NODE.withDisplay(new ClassifierDisplay(false, true, false,
                                                                                ClassifierDisplay.EnumValues.HIDE)));
    assertAll(
        () -> assertEquals(NAME_ONLY_HEIGHT + COMPARTMENT + COMPARTMENT + COMPARTMENT, figure.bounds().height()),
        () -> assertEquals("«signal» + Returned (late : boolean)", reception.text()),
        () -> assertEquals(2, reception.index()),
        () -> assertFalse(reception.underline()),
        () -> assertEquals(2, hidden.lines().size()));
  }

}
