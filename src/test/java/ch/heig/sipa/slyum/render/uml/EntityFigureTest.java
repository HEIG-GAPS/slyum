package ch.heig.sipa.slyum.render.uml;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.model.uml.Attribute;
import ch.heig.sipa.slyum.model.uml.ClassDisplay;
import ch.heig.sipa.slyum.model.uml.ClassEntity;
import ch.heig.sipa.slyum.model.uml.Entity;
import ch.heig.sipa.slyum.model.uml.EntityDisplay;
import ch.heig.sipa.slyum.model.uml.EnumEntity;
import ch.heig.sipa.slyum.model.uml.EnumValue;
import ch.heig.sipa.slyum.model.uml.InterfaceEntity;
import ch.heig.sipa.slyum.model.uml.Method;
import ch.heig.sipa.slyum.model.uml.ParametersView;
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
 * Tests of {@link EntityFigure}: the layout of a classifier and its drawing, measured with a {@link FixedMeasurer}.
 */
final class EntityFigureTest {

  /** The left side of the nodes of the tests. */
  private static final double LEFT = 10;
  /** The top side of the nodes of the tests. */
  private static final double TOP = 20;
  /** A width too small for the name of the tests. */
  private static final double NARROW = 50;
  /** The step of the grid of the tests. */
  private static final double GRID = 25;
  /** The height of the line of the name: a line and its padding. */
  private static final double NAME_HEIGHT = FixedMeasurer.LINE_HEIGHT + EntityFigure.LINE_PADDING;
  /** The height of a compartment of one member: its gap and a line. */
  private static final double COMPARTMENT = EntityFigure.COMPARTMENT_GAP + FixedMeasurer.LINE_HEIGHT;
  /** The height of a classifier without compartment. */
  private static final double EMPTY_HEIGHT = EntityFigure.TOP_MARGIN + EntityFigure.NAME_MARGIN + NAME_HEIGHT
                                             + EntityFigure.BOTTOM_MARGIN;
  /** The height of a classifier showing its name only: the gap under the name is the one above a separator. */
  private static final double NAME_ONLY_HEIGHT = EntityFigure.TOP_MARGIN + EntityFigure.NAME_MARGIN + NAME_HEIGHT
                                                 + EntityFigure.COMPARTMENT_GAP;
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
                                                        EntityDisplay.DEFAULT);

  /**
   * Returns an abstract class with a static attribute and an abstract operation.
   *
   * @return the class.
   */
  private static ClassEntity book() {
    final ClassEntity book = new ClassEntity(1, "Book");
    book.setAbstract(true);
    final Attribute count = new Attribute("count", new Type("int"));
    count.setStatic(true);
    book.addAttribute(count);
    final Method read = new Method("read", Type.VOID, Visibility.PUBLIC);
    book.addMethod(read);
    read.setAbstract(true);
    return book;
  }

  /**
   * Lays out a classifier with the display of the project by default.
   *
   * @param entity the classifier.
   * @param node its node.
   *
   * @return the figure.
   */
  private static EntityFigure layout(final Entity entity, final NodeLayout node) {
    return EntityFigure.layout(entity, node, ClassDisplay.DEFAULT, STYLE, MEASURER, 0);
  }

  /**
   * The name is bold, centred, in italics for an abstract classifier, then a compartment per kind of member.
   */
  @Test
  @DisplayName("Classifier: abstract names in italics, bold and centred, then the compartments of the members")
  void testLayout() {
    final ClassEntity book = book();
    final EntityFigure figure = layout(book, NODE);
    final EntityFigure.Line name = figure.lines().getFirst();
    final double width = figure.bounds().width();
    assertAll(
        () -> assertEquals(new Rectangle(LEFT, TOP, width, EMPTY_HEIGHT + 2 * COMPARTMENT), figure.bounds()),
        () -> assertEquals(EntityFigure.preferredWidth(book, NODE, ClassDisplay.DEFAULT, STYLE, MEASURER), width),
        () -> assertEquals("Book", name.text()),
        () -> assertEquals(EntityFigure.NAME, name.index()),
        () -> assertTrue(name.font().bold()),
        () -> assertTrue(name.font().italic()),
        () -> assertEquals(LEFT + (width - MEASURER.width("Book", name.font())) / 2, name.baseline().x()),
        () -> assertEquals(new Rectangle(LEFT, TOP + EntityFigure.TOP_MARGIN + EntityFigure.NAME_MARGIN, width,
                                         NAME_HEIGHT), name.bounds()),
        () -> assertEquals(book.getAttributes().getFirst().toText(), figure.lines().get(1).text()),
        () -> assertEquals(LEFT + EntityFigure.MEMBER_INDENT, figure.lines().get(1).baseline().x()),
        () -> assertEquals(0, figure.lines().get(1).index()),
        () -> assertEquals(1, figure.lines().get(METHOD_LINE).index()));
  }

  /**
   * When the display of the project hides the types, an attribute is shown without its type.
   */
  @Test
  @DisplayName("Classifier: the types of the attributes are hidden when the display hides the types")
  void testHiddenTypes() {
    final ClassEntity book = book();
    final ClassDisplay display = new ClassDisplay(ViewEntity.ALL, ParametersView.TYPE_AND_NAME, true, false);
    final EntityFigure figure = EntityFigure.layout(book, NODE, display, STYLE, MEASURER, 0);
    assertEquals(book.getAttributes().getFirst().toTextWithoutType(), figure.lines().get(1).text());
  }

  /**
   * A static member is underlined; an abstract operation is followed by {@code {abstract}}, upright: UML 2.5.1 has no
   * italics for an operation (decided by the maintainer on 2026-12-10).
   */
  @Test
  @DisplayName("Classifier: static members are underlined, abstract operations upright with {abstract}")
  void testMembers() {
    final EntityFigure figure = layout(book(), NODE);
    final EntityFigure.Line attribute = figure.lines().get(1);
    final EntityFigure.Line method = figure.lines().get(METHOD_LINE);
    assertAll(
        () -> assertTrue(attribute.underline()),
        () -> assertFalse(attribute.font().italic()),
        () -> assertFalse(method.underline()),
        () -> assertFalse(method.font().italic()),
        () -> assertTrue(method.text().endsWith(Method.ABSTRACT)),
        () -> assertFalse(method.font().bold()));
  }

  /**
   * A concrete class has its name upright and no stereotype.
   */
  @Test
  @DisplayName("Classifier: a concrete class has an upright name and no stereotype")
  void testConcrete() {
    final EntityFigure figure = layout(new ClassEntity(1, "Shelf"), NODE);
    assertAll(
        () -> assertFalse(figure.lines().getFirst().font().italic()),
        () -> assertEquals(EntityFigure.NAME, figure.lines().getFirst().index()));
  }

  /**
   * An interface shows its keyword in guillemets above its name (UML 2.5.1, §9.2.4), in a smaller font; its name is
   * upright.
   */
  @Test
  @DisplayName("Classifier: an interface shows «interface» above its upright name, in a smaller font")
  void testStereotype() {
    final EntityFigure figure = layout(new InterfaceEntity(1, "Readable"), NODE);
    final EntityFigure.Line stereotype = figure.lines().getFirst();
    assertAll(
        () -> assertEquals("«interface»", stereotype.text()),
        () -> assertFalse(figure.lines().get(1).font().italic()),
        () -> assertEquals(EntityFigure.STEREOTYPE, stereotype.index()),
        () -> assertEquals(STEREOTYPE_SIZE, stereotype.font().size()),
        () -> assertEquals(TOP + EntityFigure.TOP_MARGIN, stereotype.bounds().y()),
        () -> assertEquals(FixedMeasurer.LINE_HEIGHT, stereotype.bounds().height()),
        () -> assertEquals("Readable", figure.lines().get(1).text()),
        () -> assertEquals(TOP + EntityFigure.TOP_MARGIN + FixedMeasurer.LINE_HEIGHT + EntityFigure.NAME_MARGIN,
                           figure.lines().get(1).bounds().y()));
  }

  /**
   * The texts wider than a node of a given width are shortened with an ellipsis.
   */
  @Test
  @DisplayName("Classifier: the texts wider than the node are shortened with an ellipsis")
  void testTruncate() {
    final EntityFigure figure = layout(new ClassEntity(1, "Encyclopedia"),
                                       NODE.withBounds(new Rectangle(LEFT, TOP, NARROW, 0)));
    assertAll(
        () -> assertEquals(NARROW, figure.bounds().width()),
        () -> assertTrue(figure.lines().getFirst().text().endsWith("…")),
        () -> assertTrue(MEASURER.width(figure.lines().getFirst().text(), STYLE.font())
                         <= NARROW - EntityFigure.TEXT_MARGINS));
  }

  /**
   * The preferred width shows the widest text, its margins and the indent of a member.
   */
  @Test
  @DisplayName("Classifier: the preferred width shows the widest text without shortening it")
  void testPreferredWidth() {
    final ClassEntity entity = new ClassEntity(1, "Catalogue");
    final Attribute attribute = new Attribute("numberOfBooksOnTheShelf", new Type("int"));
    entity.addAttribute(attribute);
    final double expected = Math.ceil(MEASURER.width(attribute.toText(), STYLE.font())
                                      + EntityFigure.MEMBER_INDENT + EntityFigure.TEXT_MARGINS);
    assertAll(
        () -> assertEquals(expected, EntityFigure.preferredWidth(entity, NODE, ClassDisplay.DEFAULT, STYLE,
                                                                 MEASURER)),
        () -> assertEquals(expected, layout(entity, NODE).bounds().width()),
        () -> assertEquals(EntityFigure.MIN_WIDTH, EntityFigure.preferredWidth(new ClassEntity(2, "A"), NODE,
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
    final EntityFigure figure = layout(book(), NODE.withDisplay(new EntityDisplay(false, false, false,
                                                                                  EntityDisplay.EnumValues.HIDE)));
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
    final EnumEntity status = new EnumEntity(1, "Status");
    status.addValue(new EnumValue("NEW"));
    status.addValue(new EnumValue("SOLD"));
    final EntityFigure shown = layout(status, NODE.withDisplay(new EntityDisplay(true, true, true,
                                                                                 EntityDisplay.EnumValues.VISIBLE)));
    final EntityFigure hidden = layout(status, NODE.withDisplay(new EntityDisplay(true, true, true,
                                                                                  EntityDisplay.EnumValues.HIDE)));
    assertAll(
        () -> assertEquals("«enumeration»", shown.lines().getFirst().text()),
        () -> assertEquals(List.of("NEW", "SOLD"), shown.lines().subList(2, shown.lines().size()).stream()
                                                        .map(EntityFigure.Line::text).toList()),
        () -> assertEquals(1, shown.lines().getLast().index()),
        () -> assertEquals(2, hidden.lines().size()));
  }

  /**
   * The line at a point is found, nothing outside the lines.
   */
  @Test
  @DisplayName("Classifier: the line of text at a point is found, nothing elsewhere")
  void testLineAt() {
    final EntityFigure figure = layout(book(), NODE);
    final Point onName = figure.lines().getFirst().bounds().center();
    assertAll(
        () -> assertEquals(EntityFigure.NAME, figure.lineAt(onName).orElseThrow().index()),
        () -> assertTrue(figure.lineAt(Point.ORIGIN).isEmpty()));
  }

  /**
   * The classifier is filled with its colour, outlined, its compartments separated, and its static members
   * underlined.
   */
  @Test
  @DisplayName("Classifier: drawn filled, outlined, with separators, static members underlined")
  void testPaint() {
    final EntityFigure figure = layout(book(), NODE);
    final RecordingPainter painter = new RecordingPainter();
    figure.paint(painter, STYLE);
    final Rectangle bounds = figure.bounds();
    final EntityFigure.Line attribute = figure.lines().get(1);
    final Point start = attribute.baseline().translate(0, EntityFigure.LINE_PADDING / 2);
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
    final EntityFigure figure = EntityFigure.layout(new ClassEntity(1, "Shelf"), NODE.withColor(DARK),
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
    final ClassEntity book = book();
    final EntityFigure free = layout(book, NODE);
    final EntityFigure snapped = EntityFigure.layout(book, NODE, ClassDisplay.DEFAULT, STYLE, MEASURER, GRID);
    assertAll(
        () -> assertEquals(Math.ceil(free.bounds().width() / GRID) * GRID, snapped.bounds().width()),
        () -> assertEquals(Math.ceil(free.bounds().height() / GRID) * GRID, snapped.bounds().height()),
        () -> assertEquals(free.bounds().location(), snapped.bounds().location()),
        () -> assertEquals(free.lines().size(), snapped.lines().size()));
  }

}
