package ch.heig.sipa.slyum.render.uml14;

import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.model.uml14.Attribute;
import ch.heig.sipa.slyum.model.uml14.ClassDisplay;
import ch.heig.sipa.slyum.model.uml14.ClassEntity;
import ch.heig.sipa.slyum.model.uml14.Entity;
import ch.heig.sipa.slyum.model.uml14.EntityDisplay;
import ch.heig.sipa.slyum.model.uml14.EnumEntity;
import ch.heig.sipa.slyum.model.uml14.EnumValue;
import ch.heig.sipa.slyum.model.uml14.InterfaceEntity;
import ch.heig.sipa.slyum.model.uml14.Method;
import ch.heig.sipa.slyum.model.uml14.Type;
import ch.heig.sipa.slyum.model.uml14.Visibility;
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
  /** The height of the line of the name: a line and its padding. */
  private static final double NAME_HEIGHT = FixedMeasurer.LINE_HEIGHT + EntityFigure.LINE_PADDING;
  /** The height of a compartment of one member: its gap and a line. */
  private static final double COMPARTMENT = EntityFigure.COMPARTMENT_GAP + FixedMeasurer.LINE_HEIGHT;
  /** The height of a classifier without compartment. */
  private static final double EMPTY_HEIGHT = EntityFigure.TOP_MARGIN + EntityFigure.NAME_MARGIN + NAME_HEIGHT
                                             + EntityFigure.BOTTOM_MARGIN;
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
    return EntityFigure.layout(entity, node, ClassDisplay.DEFAULT, STYLE, MEASURER);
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
   * A static member is underlined, an abstract operation in italics; the others are not.
   */
  @Test
  @DisplayName("Classifier: static members are underlined, abstract operations in italics")
  void testMembers() {
    final EntityFigure figure = layout(book(), NODE);
    final EntityFigure.Line attribute = figure.lines().get(1);
    final EntityFigure.Line method = figure.lines().get(METHOD_LINE);
    assertAll(
        () -> assertTrue(attribute.underline()),
        () -> assertFalse(attribute.font().italic()),
        () -> assertFalse(method.underline()),
        () -> assertTrue(method.font().italic()),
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
   * An interface shows its stereotype above its name, in a smaller font.
   */
  @Test
  @DisplayName("Classifier: an interface shows << interface >> above its name, in a smaller font")
  void testStereotype() {
    final EntityFigure figure = layout(new InterfaceEntity(1, "Readable"), NODE);
    final EntityFigure.Line stereotype = figure.lines().getFirst();
    assertAll(
        () -> assertEquals("<< interface >>", stereotype.text()),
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
   * A node that hides its compartments shows the name only.
   */
  @Test
  @DisplayName("Classifier: a node hiding its compartments shows its name only")
  void testHiddenCompartments() {
    final EntityFigure figure = layout(book(), NODE.withDisplay(new EntityDisplay(false, false, false,
                                                                                  EntityDisplay.EnumValues.HIDE)));
    assertAll(
        () -> assertEquals(1, figure.lines().size()),
        () -> assertEquals(EMPTY_HEIGHT, figure.bounds().height()));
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
        () -> assertEquals("<< enum >>", shown.lines().getFirst().text()),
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
        () -> assertTrue(painter.calls(RecordingPainter.FILL_GRADIENT).isEmpty()));
  }

  /**
   * With the option of a gradient, the classifier goes from its colour to a darker one; on a dark colour, its texts
   * are white.
   */
  @Test
  @DisplayName("Classifier: the gradient goes to a darker colour, the texts are white on a dark colour")
  void testGradient() {
    final DiagramStyle gradient = new DiagramStyle(STYLE.font(), STYLE.text(), STYLE.border(), STYLE.background(),
                                                   true);
    final EntityFigure figure = EntityFigure.layout(new ClassEntity(1, "Shelf"), NODE.withColor(DARK),
                                                    ClassDisplay.DEFAULT, gradient, MEASURER);
    final RecordingPainter painter = new RecordingPainter();
    figure.paint(painter, gradient);
    final RecordingPainter.Call call = painter.calls(RecordingPainter.FILL_GRADIENT).getFirst();
    final Rgb bottom = call.argument(2, Rgb.class);
    assertAll(
        () -> assertEquals(DARK, call.argument(1, Rgb.class)),
        () -> assertTrue(bottom.blue() < DARK.blue()),
        () -> assertEquals(DARK.alpha(), bottom.alpha()),
        () -> assertTrue(painter.calls(RecordingPainter.FILL_RECTANGLE).isEmpty()),
        () -> assertEquals(Rgb.WHITE, painter.calls(RecordingPainter.FILL_TEXT).getFirst().fill()));
  }

}
