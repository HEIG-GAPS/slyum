package ch.heig.sipa.slyum.render.uml;

import ch.heig.sipa.slyum.geometry.Doubles;
import ch.heig.sipa.slyum.geometry.Point;
import ch.heig.sipa.slyum.geometry.Rectangle;
import ch.heig.sipa.slyum.geometry.Rgb;
import ch.heig.sipa.slyum.model.project.NodeLayout;
import ch.heig.sipa.slyum.model.uml.Property;
import ch.heig.sipa.slyum.model.uml.ClassDisplay;
import ch.heig.sipa.slyum.model.uml.Classifier;
import ch.heig.sipa.slyum.model.uml.Enumeration;
import ch.heig.sipa.slyum.model.uml.EnumerationLiteral;
import ch.heig.sipa.slyum.model.uml.Member;
import ch.heig.sipa.slyum.model.uml.Operation;
import ch.heig.sipa.slyum.model.uml.ParametersView;
import ch.heig.sipa.slyum.model.uml.Reception;
import ch.heig.sipa.slyum.model.uml.SimpleClassifier;
import ch.heig.sipa.slyum.model.uml.UmlClass;
import ch.heig.sipa.slyum.render.FontSpec;
import ch.heig.sipa.slyum.render.LineStyle;
import ch.heig.sipa.slyum.render.Painter;
import ch.heig.sipa.slyum.render.TextMeasurer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The figure of a classifier in a class diagram, in the UML 2.5.1 notation (§2.2 of AGENTS.md) laid out as Slyum 5.x:
 * a rectangle with the keyword in guillemets ({@code «interface»}, §9.2.4) and the name centred at the top (in italics
 * for an abstract class), then one compartment per kind of member shown, each opened by a separator line; a static
 * member is underlined, an abstract operation followed by {@code {abstract}} ({@link Operation#toText}).
 *
 * <p><b>Layout</b> ({@link #layout}): the width is the one of the layout of the node (its preferred width if it is
 * zero); the height follows the content: a margin of {@value #TOP_MARGIN}, the stereotype, a margin, the name and a
 * gap of {@value #COMPARTMENT_GAP}, then for each compartment its separator, a margin of {@value #MEMBER_MARGIN}, one
 * line per member and the same margin, so that the members are as far from the separator above them as from the
 * separator or the side below them. A classifier without compartment ends with the gap of {@value #COMPARTMENT_GAP}
 * under its name, so that its name stays centred vertically (issue 126 of GitLab). The width and the height are then
 * rounded up to a multiple of the step of the grid of the diagram, so that the figure fills whole steps of the grid,
 * and the content is centred vertically in the room added: half of it above, half below, instead of all of it under
 * the last member. The texts too wide are shortened with an ellipsis.</p>
 *
 * <p>Immutable, safe for concurrent use once laid out.</p>
 */
public final class ClassifierFigure {

  /** The margin above the stereotype. */
  public static final double TOP_MARGIN = 5;
  /** The margin between the stereotype and the name. */
  public static final double NAME_MARGIN = 5;
  /** The gap between the name and the first separator, or the bottom side without compartment. */
  public static final double COMPARTMENT_GAP = 10;
  /** The margin above the first member of a compartment and below its last one. */
  public static final double MEMBER_MARGIN = 5;
  /** The left margin of the members. */
  public static final double MEMBER_INDENT = 8;
  /** The horizontal room taken by the margins of a text: the width of a text is the width of the figure minus it. */
  public static final double TEXT_MARGINS = 15;
  /** The extra height of a line of the name or of a member. */
  public static final double LINE_PADDING = 2;
  /** The smallest width of a figure laid out at its preferred width. */
  public static final double MIN_WIDTH = 100;
  /** The width of the border, as Slyum 5.x. */
  private static final double BORDER_WIDTH = 1.2;
  /** The factor of the half of a length. */
  private static final double HALF = 0.5;
  /** The index of the line of the stereotype. */
  public static final int STEREOTYPE = -2;
  /** The index of the line of the name. */
  public static final int NAME = -1;

  /**
   * A line of text of the figure.
   *
   * @param text the text, possibly shortened.
   * @param baseline the start of its baseline.
   * @param font its font.
   * @param underline {@code true} for a static member.
   * @param bounds the rectangle of the line, where it is clicked and edited.
   * @param index the index of the member in {@link Classifier#getMembers()}, or {@link #NAME}, or {@link #STEREOTYPE}.
   */
  public record Line(String text, Point baseline, FontSpec font, boolean underline, Rectangle bounds, int index) {

    /**
     * Returns the line moved vertically.
     *
     * @param dy the vertical move.
     *
     * @return the same line, its baseline and its rectangle moved by {@code dy}.
     */
    private Line movedDown(final double dy) {
      return new Line(text, baseline.translate(0, dy), font, underline, bounds.translate(0, dy), index);
    }

  }

  /** The bounds of the figure, its height computed. */
  private final Rectangle bounds;
  /** The colour of the background. */
  private final Rgb fill;
  /** The lines of text. */
  private final List<Line> lines;
  /** The ordinates of the separators of the compartments. */
  private final List<Double> separators;

  /**
   * Creates a figure laid out.
   *
   * @param bounds the bounds.
   * @param fill the colour of the background.
   * @param lines the lines of text.
   * @param separators the ordinates of the separators.
   */
  private ClassifierFigure(final Rectangle bounds, final Rgb fill, final List<Line> lines,
                           final List<Double> separators) {
    this.bounds = bounds;
    this.fill = fill;
    this.lines = List.copyOf(lines);
    this.separators = List.copyOf(separators);
  }

  /**
   * Lays out the figure of a classifier.
   *
   * @param classifier the classifier.
   * @param node the layout of its node: location, width, colour and compartments.
   * @param display the display of the project.
   * @param style the style of the diagram.
   * @param measurer the measure of the texts.
   * @param grid the step of the grid of the diagram, to which the width and the height are rounded up; zero for none.
   *
   * @return the figure.
   */
  public static ClassifierFigure layout(final Classifier classifier, final NodeLayout node, final ClassDisplay display,
                                        final DiagramStyle style, final TextMeasurer measurer, final double grid) {
    final List<Text> texts = texts(classifier, node, display, style);
    final double width = Doubles.ceil(node.bounds().width() > 0 ? node.bounds().width()
                                                                : preferredWidth(texts, measurer), grid);
    final double left = node.bounds().x();
    final List<Line> lines = new ArrayList<>();
    final List<Double> separators = new ArrayList<>();
    final double content = place(texts, left, width, measurer, lines, separators);
    final double height = Doubles.ceil(content, grid);
    final double top = node.bounds().y() + (height - content) * HALF;
    return new ClassifierFigure(new Rectangle(left, node.bounds().y(), width, height), node.color(),
                                lines.stream().map(line -> line.movedDown(top)).toList(),
                                separators.stream().map(separator -> separator + top).toList());
  }

  /**
   * Places the lines and the separators of the texts from the ordinate zero: the margins of the name, then for each
   * separator the gap above it ({@value #COMPARTMENT_GAP} under the name, {@value #MEMBER_MARGIN} under a member or
   * an empty compartment) and the margin under it, and finally the gap under the last text.
   *
   * @param texts the texts, the stereotype and the name first.
   * @param left the abscissa of the left side of the figure.
   * @param width the width of the figure.
   * @param measurer the measure of the texts.
   * @param lines receives the lines placed.
   * @param separators receives the ordinates of the separators.
   *
   * @return the height of the content, its margins included.
   */
  private static double place(final List<Text> texts, final double left, final double width,
                              final TextMeasurer measurer, final List<Line> lines, final List<Double> separators) {
    double offset = TOP_MARGIN;
    boolean nameLast = false;
    for (final Text text : texts) {
      if (text.separator) {
        offset += nameLast ? COMPARTMENT_GAP : MEMBER_MARGIN;
        separators.add(offset);
        offset += MEMBER_MARGIN;
      } else {
        if (text.index == NAME) {
          offset += NAME_MARGIN;
        }
        final Line line = lineOf(text, left, width, offset, measurer);
        lines.add(line);
        offset += (text.index < 0) ? line.bounds().height() : measurer.lineHeight(text.font);
      }
      nameLast = text.index == NAME;
    }
    return offset + (nameLast ? COMPARTMENT_GAP : MEMBER_MARGIN);
  }

  /**
   * Lays out a line of text: the stereotype and the name centred on the whole width, a member indented and
   * shortened to the width of the texts.
   *
   * @param text the text, not a separator.
   * @param left the abscissa of the left side of the figure.
   * @param width the width of the figure.
   * @param top the ordinate of the top of the line.
   * @param measurer the measure of the texts.
   *
   * @return the line, its rectangle as high as the text with its padding (without padding for the stereotype).
   */
  private static Line lineOf(final Text text, final double left, final double width, final double top,
                             final TextMeasurer measurer) {
    final double textWidth = Math.max(0, width - TEXT_MARGINS);
    final String shown = measurer.truncate(text.text, text.font, textWidth);
    final double height = measurer.lineHeight(text.font) + ((text.index == STEREOTYPE) ? 0 : LINE_PADDING);
    final double baseline = top + measurer.ascent(text.font) + LINE_PADDING * HALF;
    if (text.index < 0) {
      final double x = left + (width - measurer.width(shown, text.font)) * HALF;
      return new Line(shown, new Point(x, baseline), text.font, text.underline, new Rectangle(left, top, width, height),
                      text.index);
    }
    return new Line(shown, new Point(left + MEMBER_INDENT, baseline), text.font, text.underline,
                    new Rectangle(left + MEMBER_INDENT, top, textWidth, height), text.index);
  }

  /**
   * A text to lay out, or a separator.
   *
   * @param text the text.
   * @param font its font.
   * @param underline {@code true} if underlined.
   * @param index the index of the member, or {@link #NAME}, or {@link #STEREOTYPE}.
   * @param separator {@code true} for a separator of compartment (the other values are then ignored).
   */
  private record Text(String text, FontSpec font, boolean underline, int index, boolean separator) {

    /** A separator of compartment. */
    private static final Text COMPARTMENT_BREAK = new Text("", new FontSpec("System", 1, false, false), false, 0, true);

  }

  /**
   * Returns the texts of a classifier in order, with the separators of its compartments.
   *
   * @param classifier the classifier.
   * @param node the layout of its node.
   * @param display the display of the project.
   * @param style the style of the diagram.
   *
   * @return the texts.
   */
  private static List<Text> texts(final Classifier classifier, final NodeLayout node, final ClassDisplay display,
                                  final DiagramStyle style) {
    final List<Text> texts = new ArrayList<>();
    final FontSpec font = style.font();
    if (!classifier.getStereotype().isEmpty()) {
      texts.add(new Text(keyword(classifier.getStereotype()), style.stereotypeFont(), false, STEREOTYPE, false));
    }
    texts.add(new Text(classifier.getName(), font.withBold(true).withItalic(classifier.isNameItalic()), false, NAME,
                       false));
    if (classifier instanceof SimpleClassifier simple) {
      addFeatures(texts, simple, node, display, font);
    } else {
      addValues(texts, (Enumeration) classifier, node, display, font);
    }
    return texts;
  }

  /**
   * Returns a keyword in the UML 2.5.1 notation: between guillemets (§7.2.4, §9.2.4).
   *
   * @param keyword the keyword, e.g. {@code interface}.
   *
   * @return e.g. {@code «interface»}.
   */
  public static String keyword(final String keyword) {
    return "«" + keyword + "»";
  }

  /**
   * Adds the compartments of the attributes and of the operations of a class or an interface, those shown, and the
   * compartment of the receptions of a class that has some, shown with the operations.
   *
   * @param texts receives the separator and the texts of each compartment shown.
   * @param entity the class or the interface.
   * @param node the layout of its node.
   * @param display the display of the project.
   * @param font the font of the diagram.
   */
  private static void addFeatures(final List<Text> texts, final SimpleClassifier entity, final NodeLayout node,
                                  final ClassDisplay display, final FontSpec font) {
    final List<? extends Member> members = entity.getMembers();
    if (node.display().showsAttributes(display)) {
      texts.add(Text.COMPARTMENT_BREAK);
      for (final Property property : entity.getAttributes()) {
        final String text = display.types() ? property.toText() : property.toTextWithoutType();
        texts.add(new Text(text, font, property.isStatic(), members.indexOf(property), false));
      }
    }
    if (node.display().showsMethods(display)) {
      texts.add(Text.COMPARTMENT_BREAK);
      for (final Operation operation : entity.getOperations()) {
        final ParametersView view = display.parametersOf(operation);
        final String text = display.types() ? operation.toText(view) : operation.toTextWithoutType(view);
        texts.add(new Text(text, font, operation.isStatic(), members.indexOf(operation), false));
      }
      if (entity instanceof UmlClass umlClass && !umlClass.getReceptions().isEmpty()) {
        addReceptions(texts, umlClass, members, display, font);
      }
    }
  }

  /**
   * Adds the compartment of the receptions of a class, below its operations (UML 2.5.1, §10.3.4), each one
   * {@code «signal» visibility name (parameters)}, its parameters shown as the diagram shows those of the operations.
   *
   * @param texts receives the separator and the receptions.
   * @param umlClass the class, with at least one reception.
   * @param members the members of the class, giving the index of each reception.
   * @param display the display of the project.
   * @param font the font of the diagram.
   */
  private static void addReceptions(final List<Text> texts, final UmlClass umlClass,
                                    final List<? extends Member> members, final ClassDisplay display,
                                    final FontSpec font) {
    texts.add(Text.COMPARTMENT_BREAK);
    for (final Reception reception : umlClass.getReceptions()) {
      texts.add(new Text(reception.toText(display.parameters()), font, false, members.indexOf(reception), false));
    }
  }

  /**
   * Adds the compartment of the literals of an enumeration, if shown.
   *
   * @param texts receives the separator and the literals.
   * @param entity the enumeration.
   * @param node the layout of its node.
   * @param display the display of the project.
   * @param font the font of the diagram.
   */
  private static void addValues(final List<Text> texts, final Enumeration entity, final NodeLayout node,
                                final ClassDisplay display, final FontSpec font) {
    if (!node.display().showsEnumValues(display)) {
      return;
    }
    final List<? extends Member> members = entity.getMembers();
    texts.add(Text.COMPARTMENT_BREAK);
    for (final EnumerationLiteral value : entity.getLiterals()) {
      texts.add(new Text(value.getName(), font, false, members.indexOf(value), false));
    }
  }

  /**
   * Returns the width that shows every text of a classifier without shortening it, as the command "Adjust the width"
   * of Slyum 5.x.
   *
   * @param classifier the classifier.
   * @param node the layout of its node.
   * @param display the display of the project.
   * @param style the style of the diagram.
   * @param measurer the measure of the texts.
   *
   * @return the width, at least {@value #MIN_WIDTH}.
   */
  public static double preferredWidth(final Classifier classifier, final NodeLayout node, final ClassDisplay display,
                                      final DiagramStyle style, final TextMeasurer measurer) {
    return preferredWidth(texts(classifier, node, display, style), measurer);
  }

  /**
   * Returns the width that shows every text without shortening it.
   *
   * @param texts the texts.
   * @param measurer the measure of the texts.
   *
   * @return the width, at least {@value #MIN_WIDTH}.
   */
  private static double preferredWidth(final List<Text> texts, final TextMeasurer measurer) {
    final double widest = texts.stream().filter(text -> !text.separator)
                               .mapToDouble(text -> measurer.width(text.text, text.font)
                                                    + (text.index < 0 ? 0 : MEMBER_INDENT))
                               .max().orElse(0);
    return Math.max(MIN_WIDTH, Math.ceil(widest + TEXT_MARGINS));
  }

  /**
   * Returns the bounds of the figure.
   *
   * @return the bounds, of the height of the content.
   */
  public Rectangle bounds() {
    return bounds;
  }

  /**
   * Returns the lines of text.
   *
   * @return the lines, in order, unmodifiable.
   */
  public List<Line> lines() {
    return lines;
  }

  /**
   * Returns the line of text at a point: the name, the stereotype or a member.
   *
   * @param point a point of the diagram.
   *
   * @return the line whose rectangle holds the point, or nothing.
   */
  public Optional<Line> lineAt(final Point point) {
    return lines.stream().filter(line -> line.bounds().contains(point)).findFirst();
  }

  /**
   * Draws the figure.
   *
   * @param painter the surface.
   * @param style the style of the diagram.
   */
  public void paint(final Painter painter, final DiagramStyle style) {
    painter.setFill(fill);
    painter.fillRectangle(bounds);
    painter.setStroke(style.border(), BORDER_WIDTH, LineStyle.SOLID);
    painter.strokeRectangle(bounds);
    for (final double y : separators) {
      painter.strokeLine(new Point(bounds.x(), y), new Point(bounds.maxX(), y));
    }
    final Rgb text = style.textOn(fill);
    painter.setFill(text);
    for (final Line line : lines) {
      painter.fillText(line.text(), line.baseline(), line.font());
      if (line.underline()) {
        final double width = painter.measurer().width(line.text(), line.font());
        final Point start = line.baseline().translate(0, LINE_PADDING / 2);
        painter.setStroke(text, Ends.LINE_WIDTH, LineStyle.SOLID);
        painter.strokeLine(start, start.translate(width, 0));
      }
    }
  }

}
